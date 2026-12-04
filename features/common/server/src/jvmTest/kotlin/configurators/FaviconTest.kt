package dev.inmo.wishlist.features.common.server.configurators

import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.staticFiles
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import java.net.HttpURLConnection
import java.net.URI
import java.nio.ByteBuffer
import java.nio.file.Files
import java.util.Base64
import java.util.zip.CRC32
import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Exercises default and operator-selected favicon files. */
class FaviconTest {
    /** The literal route wins over a conflicting static file and keeps the SPA fallback. */
    @Test
    fun iconRouteTakesPrecedenceOverStaticMount() {
        val directory = Files.createTempDirectory("favicon-route").toFile()
        val icon = loadFavicon(null)
        directory.resolve("index.html").writeText("shell")
        directory.resolve("favicon.ico").writeText("wrong")
        val server = embeddedServer(
            Netty,
            port = 0,
        ) {
            routing {
                installFavicon(icon)
                staticFiles(
                    "/",
                    directory,
                ) {
                    default("index.html")
                }
            }
        }.start(wait = false)
        try {
            val port = runBlocking {
                server.engine.resolvedConnectors().single().port
            }
            val response = URI("http://127.0.0.1:$port/favicon.ico").toURL().openConnection() as HttpURLConnection
            assertEquals(
                200,
                response.responseCode,
            )
            assertEquals(
                "image/vnd.microsoft.icon",
                response.contentType,
            )
            assertContentEquals(
                icon,
                response.inputStream.use {
                    it.readBytes()
                },
            )
            assertEquals(
                "shell",
                URI("http://127.0.0.1:$port/users").toURL().readText(),
            )
        } finally {
            server.stop(
                100,
                1000,
            )
            directory.deleteRecursively()
        }
    }

    /** Complete PNG and DIB entries are accepted. Truncated payloads use the bundle. */
    @Test
    fun validatesCompleteImagePayloads() {
        val default = loadFavicon(null)
        val png = Base64.getDecoder().decode(
            "AAABAAEAEBAAAAEAIABSAAAAFgAAAIlQTkcNChoKAAAADUlIRFIAAAAQAAAAEAgGAAAAH/P/YQAAABlJREFUeNpjEJiW8p8SzDBqwKgBowYMFwMAPH8JH4VtF94AAAAASUVORK5CYII=",
        )
        val directory = Files.createTempDirectory("favicon-payload").toFile()
        try {
            val file = directory.resolve("custom.ico")
            for (valid in listOf(
                png,
                default + byteArrayOf(1),
            )) {
                file.writeBytes(valid)
                assertContentEquals(
                    valid,
                    loadFavicon(file.path),
                )
            }
            val firstDibSize = java.nio.ByteBuffer.wrap(
                default,
                14,
                4,
            ).order(java.nio.ByteOrder.LITTLE_ENDIAN).int
            val dib = default.copyOfRange(
                0,
                22,
            ) + default.copyOfRange(
                38,
                38 + firstDibSize,
            )
            dib[4] = 1
            java.nio.ByteBuffer.wrap(dib).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(
                18,
                22,
            )
            for ((original, size) in listOf(
                png to 8,
                png to 35,
                dib to 4,
                dib to 100,
            )) {
                val truncated = original.copyOf(22 + size)
                java.nio.ByteBuffer.wrap(truncated).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(
                    14,
                    size,
                )
                file.writeBytes(truncated)
                assertFalse(isIco(truncated))
                assertContentEquals(
                    default,
                    loadFavicon(file.path),
                )
            }
            val mismatch = png.clone().apply {
                this[6] = 15
            }
            assertFalse(isIco(mismatch))
            val overflow = png.clone().apply {
                java.nio.ByteBuffer.wrap(this).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(
                    18,
                    -1,
                )
            }
            assertFalse(isIco(overflow))

            val undecodable = png.copyOf()
            val pngChunks = ByteBuffer.wrap(undecodable)
            val ihdr = 22 + 8
            val idat = ihdr + 12 + pngChunks.getInt(ihdr)
            val dataStart = idat + 8
            val length = pngChunks.getInt(idat)
            check(pngChunks.getInt(idat + 4) == 0x49444154)
            undecodable.fill(
                0,
                dataStart,
                dataStart + length,
            )
            val crc = CRC32().apply {
                update(
                    undecodable,
                    idat + 4,
                    length + 4,
                )
            }
            pngChunks.putInt(
                dataStart + length,
                crc.value.toInt(),
            )
            file.writeBytes(undecodable)
            assertFalse(isIco(undecodable))
            assertContentEquals(
                default,
                loadFavicon(file.path),
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    /** POSIX denial triggers fallback when the effective identity honors permission bits. */
    @Test
    fun unreadableFileFallsBackWhenPermissionsAreEnforced() {
        val file = Files.createTempFile(
            "favicon-unreadable",
            ".ico",
        )
        if (!Files.getFileStore(file).supportsFileAttributeView("posix")) {
            Files.deleteIfExists(file)
            println("POSIX denial unavailable on the temporary filesystem")
            return
        }
        val permissions = Files.getPosixFilePermissions(file)
        try {
            Files.write(
                file,
                loadFavicon(null),
            )
            assertTrue(Files.readAllBytes(file).isNotEmpty())
            Files.setPosixFilePermissions(
                file,
                emptySet(),
            )
            if (runCatching {
                    Files.readAllBytes(file)
                }.isSuccess) {
                println("POSIX denial unavailable: effective identity can read mode 000")
                return
            }
            assertContentEquals(
                loadFavicon(null),
                loadFavicon(file.toString()),
            )
        } finally {
            Files.setPosixFilePermissions(
                file,
                permissions,
            )
            Files.deleteIfExists(file)
        }
    }

    /** Valid custom bytes survive selection, while invalid paths fall back. */
    @Test
    fun selectsCustomOrBundledIcon() {
        val default = loadFavicon(null)
        assertTrue(isIco(default))
        val directory = Files.createTempDirectory("favicon-test").toFile()
        try {
            val custom = directory.resolve("custom.ico")
            val customBytes = default + byteArrayOf(
                1,
                2,
                3,
            )
            custom.writeBytes(customBytes)
            assertContentEquals(
                customBytes,
                loadFavicon(custom.path),
            )
            assertContentEquals(
                default,
                loadFavicon(directory.path),
            )
            assertContentEquals(
                default,
                loadFavicon(directory.resolve("missing.ico").path),
            )
            custom.writeText("not an icon")
            assertFalse(isIco(custom.readBytes()))
            assertContentEquals(
                default,
                loadFavicon(custom.path),
            )
        } finally {
            directory.deleteRecursively()
        }
    }
}
