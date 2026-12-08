package dev.inmo.wishlist.features.files.client

import dev.inmo.micro_utils.common.FileName
import dev.inmo.micro_utils.ktor.common.TemporalFileId
import dev.inmo.wishlist.features.auth.client.ServerUrlStorage
import dev.inmo.wishlist.features.auth.client.configurators.DefaultUrlHttpClientConfigurator
import dev.inmo.wishlist.features.common.common.Plugin as CommonPlugin
import dev.inmo.wishlist.features.common.client.configurators.SerializationConfigurator
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.users.common.models.UserId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import org.koin.core.KoinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Exercises the actual sender with independently specified wire paths and payloads. */
class KtorFilesFeatureTest {
    /** Verifies sender paths, payloads, and failure mappings with both supported base URLs. */
    @Test
    fun wirePathsBodiesAndFailures() = runTest {
        for (base in listOf(
            "https://example.test",
            "https://example.test/api"
        )) {
            val app = KoinApplication.init()
            app.modules(
                module {
                    with(CommonPlugin) {
                        setupDI(
                            buildJsonObject {
                            }
                        )
                    }
                }
            )
            val json = app.koin.get<Json>()
            val seen = mutableListOf<Pair<HttpMethod, String>>()
            var body = ""
            var avatarBody = ""
            var failure = false
            var missingAvatar = false
            val client = HttpClient(
                MockEngine {
                    request ->
                    seen += request.method to request.url.encodedPath
                    if (request.method == HttpMethod.Post) {
                        body = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    }
                    if (request.method == HttpMethod.Put) {
                        avatarBody = (request.body as OutgoingContent.ByteArrayContent).bytes().decodeToString()
                    }
                    val isAvatarLookup = request.url.encodedPath.endsWith("/avatar/44") && request.method == HttpMethod.Get
                    if (isAvatarLookup) {
                        assertEquals(emptySet(), request.url.parameters.names())
                    }
                    val response = when {
                        isAvatarLookup && missingAvatar -> ""
                        failure -> ""
                        isAvatarLookup -> "\"stored-1\""
                        request.url.encodedPath.endsWith("/files/stored-1") -> "image bytes"
                        else -> """{"id":"stored-1","fileName":"avatar.png","mimeType":"image/png","size":11,"uploaderId":44}"""
                    }
                    respond(
                        response,
                        when {
                            isAvatarLookup && missingAvatar -> HttpStatusCode.NoContent
                            failure -> HttpStatusCode.BadRequest
                            else -> HttpStatusCode.OK
                        },
                        headersOf(
                            HttpHeaders.ContentType,
                            ContentType.Application.Json.toString()
                        )
                    )
                }
            ) {
                with(SerializationConfigurator(json)) {
                    configure()
                }
                with(
                    DefaultUrlHttpClientConfigurator(
                        object : ServerUrlStorage {
                            /** Return the fixed fixture base URL. */
                            override suspend fun getServerUrl(): String = base
                            /** Ignore saved URLs so the fixture base URL remains fixed. */
                            override suspend fun saveServerUrl(url: String?) = Unit
                        }
                    )
                ) {
                    configure()
                }
            }
            try {
                val feature = KtorFilesFeature(client)
                val service = FilesClientService(
                    client,
                    feature
                )
                assertEquals(
                    FileId("stored-1"),
                    feature.finalize(
                        TemporalFileId("pending-1"),
                        FileName("avatar.png"),
                        "image/png"
                    )?.id
                )
                assertEquals(
                    Json.parseToJsonElement("""{"temporalFileId":"pending-1","fileName":"avatar.png","mimeType":"image/png"}"""),
                    Json.parseToJsonElement(body)
                )
                assertEquals(
                    FileId("stored-1"),
                    feature.getMeta(FileId("stored-1"))?.id
                )
                assertEquals(
                    FileId("stored-1"),
                    feature.getAvatar(UserId(44))
                )
                assertTrue(
                    feature.setAvatar(
                        UserId(44),
                        FileId("stored-1")
                    )
                )
                assertEquals(
                    "\"stored-1\"",
                    avatarBody
                )
                assertEquals(
                    "image bytes",
                    service.downloadBytes(FileId("stored-1"))?.decodeToString()
                )
                assertEquals(
                    "/api/files/stored-1",
                    service.apiFileUrl(FileId("stored-1"))
                )
                assertEquals(
                    listOf(
                        HttpMethod.Post to "/api/files/finalize",
                        HttpMethod.Get to "/api/files/meta/stored-1",
                        HttpMethod.Get to "/api/files/avatar/44",
                        HttpMethod.Put to "/api/files/avatar/44",
                        HttpMethod.Get to "/api/files/stored-1"
                    ),
                    seen
                )
                missingAvatar = true
                assertNull(feature.getAvatar(UserId(44)))
                missingAvatar = false
                failure = true
                assertNull(
                    feature.finalize(
                        TemporalFileId("missing"),
                        FileName("x"),
                        "image/png"
                    )
                )
                assertNull(feature.getMeta(FileId("missing")))
                assertNull(feature.getAvatar(UserId(44)))
                assertFalse(
                    feature.setAvatar(
                        UserId(44),
                        FileId("missing")
                    )
                )
                assertNull(service.downloadBytes(FileId("missing")))
            } finally {
                client.close()
                app.close()
            }
        }
    }
}
