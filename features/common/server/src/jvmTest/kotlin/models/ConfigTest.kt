package dev.inmo.wishlist.features.common.server.models

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Verifies the server configuration defaults and explicit overrides. */
class ConfigTest {
    /** Favicon configuration remains optional and preserves an explicit local path. */
    @Test
    fun faviconPathIsOptionalAndDecoded() {
        assertNull(Json.decodeFromString<Config>("{}").faviconPath)
        assertNull(Json.decodeFromString<Config>("""{"faviconPath":null}""").faviconPath)
        assertEquals(
            "branding/custom.ico",
            Json.decodeFromString<Config>("""{"faviconPath":"branding/custom.ico"}""").faviconPath,
        )
    }

    /** Existing callers can still pass the static directory in its original position. */
    @Test
    fun positionalStaticDirectoryRetainsItsMeaning() {
        val config = Config(
            "127.0.0.1",
            8196,
            DatabaseConfig(),
            false,
            "127.0.0.1",
            "http://127.0.0.1:8196",
            "web",
        )

        assertEquals(
            mapOf(defaultWebClientSubPath to "web"),
            config.staticFolders,
        )
        assertNull(config.faviconPath)
    }

    /** Omission derives the compatibility development origin from public host and bind port. */
    @Test
    fun omittedPublicHttpOriginUsesCompatibilityDefault() {
        val config = Json.decodeFromString<Config>(
            """{"publicHost":"127.0.0.1","port":8196}"""
        )

        assertEquals("http://127.0.0.1:8196", config.publicHttpOrigin)
    }

    /** An explicit reverse-proxy origin survives decoding without a bind-port rewrite. */
    @Test
    fun explicitPublicHttpOriginIsPreserved() {
        val config = Json.decodeFromString<Config>(
            """{"publicHost":"internal","port":8196,"publicHttpOrigin":"https://wishlist.example"}"""
        )

        assertEquals("https://wishlist.example", config.publicHttpOrigin)
    }
}
