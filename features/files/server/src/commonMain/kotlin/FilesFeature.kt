package dev.inmo.wishlist.features.files.server

import dev.inmo.micro_utils.common.FileName
import dev.inmo.micro_utils.ktor.common.TemporalFileId
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.files.common.models.FilesFeatureMetaInfo
import dev.inmo.wishlist.features.users.common.models.UserId

/** Server operations on files. Authorization is enforced by the transport. */
interface FilesFeature {
    /**
     * Consumes the temporal upload before validating its image content and records the authenticated
     * caller as uploader when storage succeeds.
     *
     * @param temporalFileId Identifier of the previously uploaded temporary file.
     * @param fileName Original file name to record.
     * @param mimeType Declared image MIME type to validate against the content.
     * @param callerId Authenticated uploader supplied by the transport.
     * @return Stored metadata, or null when the upload is missing or invalid.
     */
    suspend fun finalize(
        temporalFileId: TemporalFileId,
        fileName: FileName,
        mimeType: String,
        callerId: UserId
    ): FilesFeatureMetaInfo?
    /** Return stored metadata for [id], or null when absent. */
    suspend fun getMeta(id: FileId): FilesFeatureMetaInfo?
    /** Return stored bytes for [id], or null when absent. */
    suspend fun getBytes(id: FileId): ByteArray?
    /** Return the avatar associated with [userId], or null when absent. */
    suspend fun getAvatar(userId: UserId): FileId?
    /**
     * Replaces the avatar for [userId] with [fileId].
     * Returns `false` when the finalized file is unknown.
     */
    suspend fun setAvatar(
        userId: UserId,
        fileId: FileId
    ): Boolean
}
