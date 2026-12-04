package dev.inmo.wishlist.features.common.server.configurators

import io.ktor.http.ContentType
import io.ktor.server.application.call
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import org.slf4j.LoggerFactory
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

/**
 * Selects a local ICO at startup and uses the bundled icon when the override fails to load or validate.
 * Validation checks ICO bounds and DIB storage and decodes embedded PNG images. The selected bytes are served unchanged.
 *
 * @throws IllegalStateException if the bundled favicon resource is missing.
 */
internal fun loadFavicon(path: String?): ByteArray {
    val default = checkNotNull(object {
    }.javaClass.getResourceAsStream("/dev/inmo/wishlist/favicon.ico")) {
        "Bundled favicon resource is missing"
    }.use {
        it.readBytes()
    }
    if (path == null) return default

    val custom = runCatching {
        val file = File(path)
        require(path.isNotBlank() && file.isFile && file.canRead())
        file.readBytes().also {
            require(isIco(it))
        }
    }.getOrNull()
    if (custom == null) {
        LoggerFactory.getLogger("Favicon").warn("Using the bundled favicon because faviconPath could not be loaded")
    }
    return custom ?: default
}

/** Checks each ICO entry's bounds and image representation. */
internal fun isIco(bytes: ByteArray): Boolean {
    if (bytes.size < 22) return false
    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    if (buffer.short.toInt() != 0 || buffer.short.toInt() != 1) return false
    val count = buffer.short.toInt() and 0xffff
    val directoryEnd = 6L + count * 16L
    if (count == 0 || directoryEnd > bytes.size) return false
    for (index in 0 until count) {
        val entry = 6 + index * 16
        val size = buffer.getInt(entry + 8).toLong() and 0xffffffffL
        val offset = buffer.getInt(entry + 12).toLong() and 0xffffffffL
        if (size < 4 || offset < directoryEnd || offset + size > bytes.size) return false
        val width = (bytes[entry].toInt() and 255).let {
            if (it == 0) 256 else it
        }
        val height = (bytes[entry + 1].toInt() and 255).let {
            if (it == 0) 256 else it
        }
        val start = offset.toInt()
        val end = (offset + size).toInt()
        val png = validPng(
            bytes,
            start,
            end,
            width,
            height,
        )
        val dib = !png && validDib(
            buffer,
            start,
            end,
            width,
            height,
        )
        if (!png && !dib) return false
    }
    return true
}

/** Checks PNG chunk framing and dimensions before decoding the bounded image. */
private fun validPng(
    bytes: ByteArray,
    start: Int,
    end: Int,
    width: Int,
    height: Int,
): Boolean {
    val signature = byteArrayOf(
        0x89.toByte(),
        0x50,
        0x4e,
        0x47,
        0x0d,
        0x0a,
        0x1a,
        0x0a,
    )
    if (end - start < 8 || !bytes.copyOfRange(
            start,
            start + 8,
        ).contentEquals(signature)) return false
    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
    var position = start + 8
    var first = true
    var dataSize = 0L
    while (end - position >= 12) {
        val length = buffer.getInt(position).toLong() and 0xffffffffL
        if (length > end.toLong() - position - 12) return false
        val type = buffer.getInt(position + 4)
        val data = position + 8
        val crcPosition = (data + length).toInt()
        val crc = CRC32().apply {
            update(
                bytes,
                position + 4,
                (length + 4).toInt(),
            )
        }.value
        if (crc != (buffer.getInt(crcPosition).toLong() and 0xffffffffL)) return false
        if (first) {
            if (type != 0x49484452 || length != 13L || buffer.getInt(data) != width || buffer.getInt(data + 4) != height) return false
            first = false
        } else {
            if (type == 0x49484452) return false
        }
        if (type == 0x49444154) dataSize += length
        position = crcPosition + 4
        if (type == 0x49454e44) {
            return length == 0L && dataSize > 0 && position == end && decodesPng(
                bytes,
                start,
                end - start,
            )
        }
    }
    return false
}

/** Checks that the JDK PNG reader can decode the entry's image data in memory. */
private fun decodesPng(
    bytes: ByteArray,
    start: Int,
    length: Int,
): Boolean {
    val readers = ImageIO.getImageReadersByFormatName("png")
    if (!readers.hasNext()) return false
    val reader = readers.next()
    return try {
        MemoryCacheImageInputStream(
            ByteArrayInputStream(
                bytes,
                start,
                length,
            ),
        ).use {
            reader.setInput(
                it,
                false,
                true,
            )
            reader.read(0) != null
        }
    } catch (_: IOException) {
        false
    } finally {
        reader.dispose()
    }
}

/** Checks supported DIB headers, palette, XOR pixels and AND mask within one entry. */
private fun validDib(
    buffer: ByteBuffer,
    start: Int,
    end: Int,
    width: Int,
    height: Int,
): Boolean {
    val header = buffer.getInt(start)
    if (header !in setOf(
        12,
        40,
        52,
        56,
        108,
        124,
    ) || end - start < header) return false
    val core = header == 12
    val dibWidth = if (core) buffer.getShort(start + 4).toInt() and 0xffff else buffer.getInt(start + 4)
    val dibHeight = if (core) buffer.getShort(start + 6).toInt() and 0xffff else buffer.getInt(start + 8)
    val planes = buffer.getShort(start + if (core) 8 else 12).toInt() and 0xffff
    val bits = buffer.getShort(start + if (core) 10 else 14).toInt() and 0xffff
    if (dibWidth != width || dibHeight.toLong() != height * 2L || planes != 1 || bits !in setOf(
            1,
            4,
            8,
            16,
            24,
            32,
        )) return false
    val compression = if (core) 0 else buffer.getInt(start + 16)
    if (compression != 0 && !(compression == 3 && bits in setOf(
            16,
            32,
        ) && !core)) return false
    val colors = if (core) 0L else buffer.getInt(start + 32).toLong() and 0xffffffffL
    val maxColors = if (bits <= 8) 1L shl bits else 0L
    if (maxColors > 0 && colors > maxColors) return false
    val paletteEntries = if (colors != 0L) colors else maxColors
    val masks = if (compression == 3 && header == 40) 12L else 0L
    val palette = paletteEntries * if (core) 3L else 4L
    val xorRow = ((width.toLong() * bits + 31) / 32) * 4
    val andRow = ((width.toLong() + 31) / 32) * 4
    val pixelEnd = start.toLong() + header + masks + palette + xorRow * height
    val maskEnd = pixelEnd + andRow * height
    return if (bits == 32) pixelEnd <= end && (pixelEnd == end.toLong() || maskEnd <= end) else maskEnd <= end
}

/** Installs the fixed anonymous favicon endpoint independently of the static SPA mount. */
internal fun Route.installFavicon(bytes: ByteArray) {
    get("/favicon.ico") {
        call.respondBytes(
            bytes,
            ContentType.parse("image/vnd.microsoft.icon"),
        )
    }
}
