package dev.inmo.wishlist.features.files.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import dev.inmo.micro_utils.repos.set
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.files.common.models.RegisteredFileMetaInfo
import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.wishlist.features.files.common.repo.FilesMetaInfoRepo
import dev.inmo.wishlist.features.files.common.repo.FilesRepo
import dev.inmo.wishlist.features.files.common.repo.UserAvatarsRepo
import dev.inmo.wishlist.features.files.server.Plugin
import dev.inmo.wishlist.features.files.server.services.FakeFilesMetaInfoRepo
import dev.inmo.wishlist.features.files.server.services.FakeFilesRepo
import dev.inmo.wishlist.features.files.server.services.FakeUserAvatarsRepo
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.models.UserId
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.bodyAsText
import io.ktor.client.call.body
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.bearer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.testing.testApplication
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.core.KoinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Exercises the registered Files plugin and its shared temporal store over Ktor. */
class FilesRoutesTest {
    /** Exercises registered file routes, authentication, storage, and avatar outcomes. */
    @Test
    fun uploadAndAvatarRoutesPreserveContracts() = testApplication {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val files = FakeFilesRepo()
        val metadata = FakeFilesMetaInfoRepo()
        val app = KoinApplication.init()
        app.modules(
            module {
                single<CoroutineScope> {
                    scope
                }
                single<FilesRepo> {
                    files
                }
                single<FilesMetaInfoRepo> {
                    metadata
                }
                single<UserAvatarsRepo> {
                    FakeUserAvatarsRepo()
                }
                single<RolesFeature> {
                    object : RolesFeature {
                        /** Grant the avatar-change-for-others capability only to fixture user 99. */
                        override suspend fun isFunctionalityAvailable(
                            userId: UserId,
                            functionalityId: dev.inmo.wishlist.features.roles.common.models.FunctionalityId
                        ) = userId == UserId(99) && functionalityId.string == "files.avatarChangeForOthers"
                    }
                }
                with(Plugin) {
                    setupDI(
                        buildJsonObject {
                        }
                    )
                }
            }
        )
        val api = APIApplicationRoutingConfigurator(app.koin.getAll<APIApplicationRoutingConfigurator.Element>())
        application {
            install(ContentNegotiation) {
                json()
            }
            install(Authentication) {
                bearer {
                    authenticate {
                        credential -> credential.token.toLongOrNull()?.let(::UserId)
                    }
                }
            }
            with(ApplicationRoutingConfigurator(listOf(api))) {
                configure()
            }
        }
        try {
            val png = byteArrayOf(
                0x89.toByte(),
                0x50,
                0x4e,
                0x47,
                0x0d,
                0x0a,
                0x1a,
                0x0a,
                1,
                2,
                3
            )
            /** Uploads [bytes] through the registered temporal route and returns its identifier. */
            suspend fun upload(bytes: ByteArray): String {
                val result = client.submitFormWithBinaryData(
                    "/api/temp_upload",
                    formData {
                        append(
                            "file",
                            bytes,
                            Headers.build {
                                append(
                                    HttpHeaders.ContentDisposition,
                                    "filename=avatar.png"
                                )
                            }
                        )
                    }
                )
                assertEquals(
                    HttpStatusCode.OK,
                    result.status
                )
                return result.bodyAsText().trim('"')
            }
            /** Finalizes a temporal [id] using the supplied authentication [token] and image [mime]. */
            suspend fun finalize(
                id: String,
                token: String? = "44",
                mime: String = "image/png"
            ) = client.post("/api/files/finalize") {
                if (token != null) header(
                    HttpHeaders.Authorization,
                    "Bearer $token"
                )
                contentType(ContentType.Application.Json)
                setBody("""{"temporalFileId":"$id","fileName":"avatar.png","mimeType":"$mime"}""")
            }
            val baselineId = FileId("baseline-1")
            val baseline = Json.decodeFromString<RegisteredFileMetaInfo>(
                """{"id":"baseline-1","fileName":"old.png","mimeType":"image/png","size":11,"uploaderId":44}"""
            )
            metadata.set(
                baselineId,
                baseline
            )
            files.put(
                baselineId,
                png
            )
            assertEquals(
                "old.png",
                Json.parseToJsonElement(
                    client.get("/api/files/meta/baseline-1").bodyAsText()
                ).jsonObject.getValue("fileName").jsonPrimitive.content
            )
            assertContentEquals(
                png,
                client.get("/api/files/baseline-1").body()
            )
            val pending = upload(png)
            assertEquals(
                HttpStatusCode.Unauthorized,
                finalize(
                    pending,
                    null
                ).status
            )
            val finalized = finalize(pending)
            assertEquals(
                HttpStatusCode.OK,
                finalized.status
            )
            val meta = Json.parseToJsonElement(finalized.bodyAsText()).jsonObject
            assertEquals(
                setOf(
                    "id",
                    "fileName",
                    "mimeType",
                    "size",
                    "uploaderId"
                ),
                meta.keys
            )
            assertEquals(
                JsonPrimitive(44),
                meta.getValue("uploaderId")
            )
            assertEquals(
                JsonPrimitive(11),
                meta.getValue("size")
            )
            assertEquals(
                JsonPrimitive("avatar.png"),
                meta.getValue("fileName")
            )
            assertEquals(
                JsonPrimitive("image/png"),
                meta.getValue("mimeType")
            )
            val id = meta.getValue("id").jsonPrimitive.content
            assertEquals(
                HttpStatusCode.BadRequest,
                finalize(pending).status
            )
            val file = client.get("/api/files/$id")
            assertEquals(
                HttpStatusCode.OK,
                file.status
            )
            assertContentEquals(
                png,
                file.body<ByteArray>()
            )
            assertEquals(
                "image/png",
                file.headers[HttpHeaders.ContentType]
            )
            assertEquals(
                "nosniff",
                file.headers["X-Content-Type-Options"]
            )
            assertEquals(
                "attachment; filename=avatar.png",
                file.headers[HttpHeaders.ContentDisposition]
            )
            assertEquals(
                meta,
                Json.parseToJsonElement(client.get("/api/files/meta/$id").bodyAsText())
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.get("/api/files/meta/missing").status
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.get("/api/files/missing").status
            )
            val binaryWrites = files.writes
            val metadataWrites = metadata.writes
            val invalid = upload("invalid".encodeToByteArray())
            assertEquals(
                HttpStatusCode.BadRequest,
                finalize(invalid).status
            )
            assertEquals(
                HttpStatusCode.BadRequest,
                finalize(invalid).status
            )
            val unsupported = upload(png)
            assertEquals(
                HttpStatusCode.BadRequest,
                finalize(
                    unsupported,
                    mime = "image/svg+xml"
                ).status
            )
            assertEquals(
                HttpStatusCode.BadRequest,
                finalize(unsupported).status
            )
            assertEquals(
                binaryWrites,
                files.writes
            )
            assertEquals(
                metadataWrites,
                metadata.writes
            )
            /** Sets [fileId] as user 44's avatar with the supplied authentication [token]. */
            suspend fun avatar(
                token: String?,
                fileId: String
            ) = client.put("/api/files/avatar/44") {
                if (token != null) header(
                    HttpHeaders.Authorization,
                    "Bearer $token"
                )
                contentType(ContentType.Application.Json)
                setBody("\"$fileId\"")
            }
            assertEquals(
                HttpStatusCode.NotFound,
                client.get("/api/files/avatar/44").status
            )
            val missingOptionalAvatar = client.get("/api/files/avatar/44?optional=true")
            assertEquals(HttpStatusCode.NoContent, missingOptionalAvatar.status)
            assertEquals("", missingOptionalAvatar.bodyAsText())
            assertEquals(
                HttpStatusCode.Unauthorized,
                avatar(
                    null,
                    id
                ).status
            )
            assertEquals(
                HttpStatusCode.OK,
                avatar(
                    "44",
                    id
                ).status
            )
            assertEquals(
                HttpStatusCode.Forbidden,
                avatar(
                    "45",
                    "baseline-1"
                ).status
            )
            assertEquals(
                "\"$id\"",
                client.get("/api/files/avatar/44").bodyAsText()
            )
            assertEquals(
                HttpStatusCode.BadRequest,
                avatar(
                    "44",
                    "missing"
                ).status
            )
            assertEquals(
                "\"$id\"",
                client.get("/api/files/avatar/44").bodyAsText()
            )
            assertEquals(
                HttpStatusCode.OK,
                avatar(
                    "99",
                    "baseline-1"
                ).status
            )
            assertEquals(
                "\"baseline-1\"",
                client.get("/api/files/avatar/44").bodyAsText()
            )
            assertEquals(
                HttpStatusCode.BadRequest,
                client.get("/api/files/avatar/not-a-number").status
            )
        } finally {
            scope.cancel()
            app.close()
        }
    }
}
