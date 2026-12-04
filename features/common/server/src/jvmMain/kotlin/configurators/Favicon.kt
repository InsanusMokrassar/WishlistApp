package dev.inmo.wishlist.features.common.server.configurators

import io.ktor.http.ContentType
import io.ktor.server.application.call
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import org.slf4j.LoggerFactory
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Selects a local ICO at startup. Invalid overrides fall back to the bundled icon. */
internal fun loadFavicon(path: String?): ByteArray {
    val default = checkNotNull(object {}.javaClass.getResourceAsStream("/dev/inmo/wishlist/favicon.ico")) {
        "Bundled favicon resource is missing"
    }.use { it.readBytes() }
    if (path == null) return default

    val custom = runCatching {
        val file = File(path)
        require(path.isNotBlank() && file.isFile && file.canRead())
        file.readBytes().also { require(isIco(it)) }
    }.getOrNull()
    if (custom == null) {
        LoggerFactory.getLogger("Favicon").warn("Using the bundled favicon because faviconPath could not be loaded")
    }
    return custom ?: default
}

/** Checks the ICO directory and each image payload before publishing configured bytes. */
internal fun isIco(bytes: ByteArray): Boolean {
    if (bytes.size < 22) return false
    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    if (buffer.short.toInt() != 0 || buffer.short.toInt() != 1) return false
    val count = buffer.short.toInt() and 0xffff
    if (count == 0 || 6L + count * 16L > bytes.size) return false
    repeat(count) { index ->
        val entry = 6 + index * 16
        val size = buffer.getInt(entry + 8).toLong() and 0xffffffffL
        val offset = buffer.getInt(entry + 12).toLong() and 0xffffffffL
        if (size < 4 || offset < 6L + count * 16L || offset + size > bytes.size) return false
        val start = offset.toInt()
        val png = size >= 8 && bytes.copyOfRange(start, start + 8).contentEquals(
            byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
        )
        val dib = buffer.getInt(start) in setOf(12, 40, 52, 56, 108, 124)
        if (!png && !dib) return false
    }
    return true
}

/** Installs the fixed anonymous favicon endpoint independently of the static SPA mount. */
internal fun Route.installFavicon(bytes: ByteArray) {
    get("/favicon.ico") {
        call.respondBytes(bytes, ContentType.parse("image/vnd.microsoft.icon"))
    }
}
