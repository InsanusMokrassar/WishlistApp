package dev.inmo.wishlist.features.common.server.configurators

import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.staticFiles
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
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
        val server = embeddedServer(Netty, port = 0) {
            routing {
                installFavicon(icon)
                staticFiles("/", directory) { default("index.html") }
            }
        }.start(wait = false)
        try {
            val port = runBlocking { server.engine.resolvedConnectors().single().port }
            val response = URI("http://127.0.0.1:$port/favicon.ico").toURL().openConnection() as HttpURLConnection
            assertEquals(200, response.responseCode)
            assertEquals("image/vnd.microsoft.icon", response.contentType)
            assertContentEquals(icon, response.inputStream.use { it.readBytes() })
            assertEquals("shell", URI("http://127.0.0.1:$port/users").toURL().readText())
        } finally {
            server.stop(100, 1000)
            directory.deleteRecursively()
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
            val customBytes = default + byteArrayOf(1, 2, 3)
            custom.writeBytes(customBytes)
            assertContentEquals(customBytes, loadFavicon(custom.path))
            assertContentEquals(default, loadFavicon(directory.path))
            assertContentEquals(default, loadFavicon(directory.resolve("missing.ico").path))
            custom.writeText("not an icon")
            assertFalse(isIco(custom.readBytes()))
            assertContentEquals(default, loadFavicon(custom.path))
        } finally {
            directory.deleteRecursively()
        }
    }
}
