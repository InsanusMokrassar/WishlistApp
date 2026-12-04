package dev.inmo.wishlist.features.common.server.configurators

import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.staticFiles
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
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
        val file = Files.createTempFile(
            "custom-favicon",
            ".ico",
        ).toFile()
        try {
            val expected = bundledIcon + byteArrayOf(1)
            file.writeBytes(expected)
            assertFavicon(
                file.absolutePath,
                expected,
            )
        } finally {
            file.delete()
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
            with(FaviconConfigurator(path)) {
                configure()
            }
            routing {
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
                expected,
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
}
