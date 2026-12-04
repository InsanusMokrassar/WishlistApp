package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.staticFiles
import io.ktor.server.netty.Netty
import kotlinx.coroutines.runBlocking
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Exercises the fixed icon route over HTTP with the bundled and configured files. */
class FaviconConfiguratorTest {
    private val bundledIcon = checkNotNull(javaClass.getResourceAsStream("/dev/inmo/wishlist/favicon.ico")).use {
        it.readBytes()
    }

    /** An absent setting or missing override keeps the bundled icon. */
    @Test
    fun servesBundledIconWhenOverrideIsUnavailable() {
        assertFavicon(
            null,
            bundledIcon,
        )
        val directory = Files.createTempDirectory("missing-favicon").toFile()
        try {
            assertFavicon(
                directory.resolve("favicon.ico").absolutePath,
                bundledIcon,
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    /** A configured ICO is served byte for byte. */
    @Test
    fun servesConfiguredIconAsProvided() {
        val directory = Files.createTempDirectory("custom-favicon").toFile()
        try {
            val file = directory.resolve("branding.ico")
            val expected = bundledIcon + byteArrayOf(1)
            file.writeBytes(expected)
            directory.resolve("neighbor.txt").writeText("neighboring file")
            assertFavicon(
                file.absolutePath,
                expected,
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    /** Checks the exact icon route and its precedence over the SPA fallback. */
    private fun assertFavicon(
        path: String?,
        expected: ByteArray,
    ) {
        val directory = Files.createTempDirectory("favicon-route").toFile()
        directory.resolve("index.html").writeText("shell")
        directory.resolve("favicon.ico").writeText("static file")
        val server = embeddedServer(
            Netty,
            port = 0,
        ) {
            val staticFolder = ApplicationRoutingConfigurator.Element {
                staticFiles("/", directory) {
                    default("index.html")
                }
            }
            with(ApplicationRoutingConfigurator(listOf(FaviconConfigurator(path), staticFolder))) {
                configure()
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
                expected,
                response.inputStream.use {
                    it.readBytes()
                },
            )
            assertEquals(
                "shell",
                URI("http://127.0.0.1:$port/users").toURL().readText(),
            )
            assertEquals(
                "shell",
                URI("http://127.0.0.1:$port/favicon.ico/neighbor.txt").toURL().readText(),
            )
        } finally {
            server.stop(
                100,
                1000,
            )
            directory.deleteRecursively()
        }
    }
}
