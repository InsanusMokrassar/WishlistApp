package dev.inmo.wishlist.features.files.server.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.wishlist.features.auth.server.utils.getCallerUserIdOrAnswerUnauthorized
import dev.inmo.wishlist.features.files.common.FilesConstants
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.files.common.models.requests.FinalizeFileRequest
import dev.inmo.wishlist.features.files.server.FilesFeature
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.models.UserId
import io.ktor.http.ContentDisposition
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.auth.authenticate
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

/**
 * Ktor routing configurator registering the files endpoints under `/files`.
 *
 * **Public routes** (no auth):
 * - `GET /files/{id}` — streams the raw payload with its stored `Content-Type`
 * - `GET /files/meta/{id}` — returns the [dev.inmo.wishlist.features.files.common.models.FilesFeatureMetaInfo] as JSON
 * - `GET /files/avatar/{userId}` — returns the user's avatar file identifier
 *
 * **Auth-required routes** (valid bearer token):
 * - `POST /files/finalize` — promotes a temporal upload into permanent storage; body: [FinalizeFileRequest]
 * - `PUT /files/avatar/{userId}` — sets the avatar for the caller or, with the
 *   `files.avatarChangeForOthers` capability, another user; body: a file identifier
 *
 * Status codes: `200 OK` on success, `400 Bad Request` on malformed id / rejected finalize
 * (missing temp file or non-image MIME), `404 Not Found` when a file id is unknown,
 * `401 Unauthorized` when authentication is absent, and `403 Forbidden` when the caller cannot
 * update another user's avatar. Avatar updates return `400 Bad Request` for an invalid user ID or
 * unknown file; avatar lookup returns `404 Not Found` when no association exists.
 *
 * The shared temporal upload endpoint (`POST /temp_upload`) is registered separately via the
 * MicroUtils `TemporalFilesRoutingConfigurator` in the feature [dev.inmo.wishlist.features.files.server.Plugin].
 *
 * @param filesService Service performing storage, metadata and ownership work.
 * @param rolesFeature Used to resolve whether the authenticated caller may change another user's
 * avatar (the `files.avatarChangeForOthers` functionality).
 */
class FilesRoutingsConfigurator(
    private val filesService: FilesFeature,
    private val rolesFeature: RolesFeature
) : APIApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        get(FilesConstants.metaPathTemplate) {
            val id = call.parameters[FilesConstants.fileIdParameter]?.let(::FileId) ?: run {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            val meta = filesService.getMeta(id) ?: run {
                call.respond(HttpStatusCode.NotFound)
                return@get
            }
            call.respond(meta)
        }
        get(FilesConstants.filePathTemplate) {
            val id = call.parameters[FilesConstants.fileIdParameter]?.let(::FileId) ?: run {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            val meta = filesService.getMeta(id) ?: run {
                call.respond(HttpStatusCode.NotFound)
                return@get
            }
            val bytes = filesService.getBytes(id) ?: run {
                call.respond(HttpStatusCode.NotFound)
                return@get
            }
            call.response.headers.append(
                "X-Content-Type-Options",
                "nosniff"
            )
            call.response.headers.append(
                HttpHeaders.ContentDisposition,
                ContentDisposition.Attachment
                    .withParameter(
                        ContentDisposition.Parameters.FileName,
                        meta.fileName.string
                    )
                    .toString()
            )
            call.respondBytes(
                bytes,
                ContentType.parse(meta.mimeType)
            )
        }
        get(FilesConstants.avatarPathTemplate) {
            val userId = call.parameters[FilesConstants.userIdParameter]?.toLongOrNull()?.let(::UserId) ?: run {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            val fileId = filesService.getAvatar(userId) ?: run {
                val missingAvatarStatus = if (call.request.queryParameters[FilesConstants.optionalAvatarQueryParameter] == "true") {
                    HttpStatusCode.NoContent
                } else {
                    HttpStatusCode.NotFound
                }
                call.respond(missingAvatarStatus)
                return@get
            }
            call.respond(fileId)
        }
        authenticate {
            post(FilesConstants.finalizePath) {
                val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@post
                val request = call.receive<FinalizeFileRequest>()
                val result = filesService.finalize(
                    request.temporalFileId,
                    request.fileName,
                    request.mimeType,
                    callerId
                )
                if (result == null) {
                    call.respond(HttpStatusCode.BadRequest)
                } else {
                    call.respond(result)
                }
            }
            put(FilesConstants.avatarPathTemplate) {
                val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@put
                val userId = call.parameters[FilesConstants.userIdParameter]?.toLongOrNull()?.let(::UserId) ?: run {
                    call.respond(HttpStatusCode.BadRequest)
                    return@put
                }
                if (callerId != userId && !rolesFeature.isFunctionalityAvailable(
                        callerId,
                        FilesConstants.avatarChangeForOthersFunctionalityId
                    )) {
                    call.respond(HttpStatusCode.Forbidden)
                    return@put
                }
                val fileId = call.receive<FileId>()
                if (filesService.setAvatar(
                        userId,
                        fileId
                    )) {
                    call.respond(HttpStatusCode.OK)
                } else {
                    call.respond(HttpStatusCode.BadRequest)
                }
            }
        }
    }
}
