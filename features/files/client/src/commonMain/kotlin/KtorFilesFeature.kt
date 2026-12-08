package dev.inmo.wishlist.features.files.client

import dev.inmo.wishlist.features.files.common.FilesConstants
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.files.common.models.FilesFeatureMetaInfo
import dev.inmo.micro_utils.common.FileName
import dev.inmo.micro_utils.ktor.common.TemporalFileId
import dev.inmo.wishlist.features.files.common.models.requests.FinalizeFileRequest
import dev.inmo.wishlist.features.users.common.models.UserId
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess

/**
 * Ktor HTTP client implementation of [FilesFeature].
 *
 * Issues requests against the paths in [FilesConstants] and relies on the shared [client]'s
 * `HttpClientConfigurator` chain for base URL and bearer auth. Performs no additional logic —
 * temporal upload and URL building are handled by [FilesClientService].
 *
 * @param client Preconfigured Ktor [HttpClient] injected from Koin.
 */
class KtorFilesFeature(
    private val client: HttpClient
) : FilesFeature {
    override suspend fun finalize(
        temporalFileId: TemporalFileId,
        fileName: FileName,
        mimeType: String
    ): FilesFeatureMetaInfo? {
        val response = client.post(FilesConstants.finalizePath) {
            setBody(
                FinalizeFileRequest(
                    temporalFileId,
                    fileName,
                    mimeType
                )
            )
        }
        return if (response.status.isSuccess()) response.body() else null
    }

    override suspend fun getMeta(id: FileId): FilesFeatureMetaInfo? {
        val response = client.get(FilesConstants.metaPath(id.string))
        return if (response.status.isSuccess()) response.body() else null
    }

    override suspend fun getAvatar(userId: UserId): FileId? {
        val response = client.get(FilesConstants.avatarPath(userId.long)) {
            parameter(FilesConstants.optionalAvatarQueryParameter, true)
        }
        return if (response.status.isSuccess() && response.status != HttpStatusCode.NoContent) {
            response.body()
        } else {
            null
        }
    }

    override suspend fun setAvatar(userId: UserId, fileId: FileId): Boolean {
        val response = client.put(FilesConstants.avatarPath(userId.long)) {
            setBody(fileId)
        }
        return response.status.isSuccess()
    }
}
