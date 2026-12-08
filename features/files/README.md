# Feature: Files

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Generic binary file storage with metadata. Stores file payloads on disk and metadata in Postgres. Provides a single shared temporal-upload endpoint (`POST /temp_upload`) reusable by any feature. Wishlist items consume the feature to attach images. File finalization is constrained to image MIME types only. Follows a two-step upload pattern: clients upload raw bytes to the shared temporal endpoint, receive a `TemporalFileId`, then call `/files/finalize` to move the temp file into permanent storage and record ownership.

## Routes

> All paths below are served under the global `/api` prefix applied by `features/common/server` (e.g. `/api/files/{id}`, `/api/temp_upload`). The client adds the prefix by appending `/api` to the configured server base URL (`DefaultUrlHttpClientConfigurator`), except browser-loaded image `<img src>` URLs (which bypass the shared client), for which `FilesClientService.apiFileUrl` bakes in `/api` directly.

| Method | Path | Auth | Body / Response | Description |
|--------|------|------|-----------------|-------------|
| POST | `/temp_upload` | None | multipart binary → `TemporalFileId` | Shared temporal upload endpoint (MicroUtils `TemporalFilesRoutingConfigurator`); single reusable entry point for all features |
| POST | `/files/finalize` | Bearer | `FinalizeFileRequest` → `FilesFeatureMetaInfo \| 400` | Promote temporal upload to permanent storage. Returns `FilesFeatureMetaInfo` (200) or `400` when the temp file is missing or expired or the payload is not an allowlisted raster image (see Architecture Notes). The bearer principal is recorded as uploader. |
| GET | `/files/{id}` | None | → raw bytes with `Content-Type` \| 404 | Stream persisted file payload; no auth required. Sent with `X-Content-Type-Options: nosniff` and `Content-Disposition: attachment` so a direct hit cannot be MIME-sniffed or rendered inline as active content |
| GET | `/files/meta/{id}` | None | → `FilesFeatureMetaInfo` JSON \| 404 | Fetch file metadata; no auth required; 404 when unknown |
| GET | `/files/avatar/{userId}` | None | → `FileId` JSON \| 204 \| 404 | Resolve a user's avatar file ID. If the user ID has no avatar mapping, `optional=true` requests an empty 204 response. The default response is 404. |
| PUT | `/files/avatar/{userId}` | Bearer | `FileId` → `200` \| `400` \| `403` | Associate an already-finalized file as the user's avatar; allowed only for the user themselves or a SuperAdmin; `400` when the file is unknown, `403` for any other caller |

## Models

| Type | Package | Description |
|------|---------|-------------|
| `FileId` | common | `@JvmInline value class(val string: String)` — server-generated UUID, primary key for binary and metadata stores |
| `FileMetaInfo` | common | Sealed interface with `fileName: FileName`, `mimeType: String`, `size: Long`, `uploaderId: UserId`; variants `NewFileMetaInfo` and `RegisteredFileMetaInfo(id, ...)` |
| `NewFileMetaInfo` | common | Temporary metadata before persistence (fileName, mimeType, size, uploaderId) |
| `RegisteredFileMetaInfo` | common | Persisted metadata with `id: FileId`; stored by `FilesMetaInfoRepo` — no longer returned directly by `FilesFeature`/`FilesService` (see `FilesFeatureMetaInfo`) |
| `FilesFeatureMetaInfo` | common | `@Serializable` feature model mirroring `RegisteredFileMetaInfo` verbatim, returned by `FilesFeature.finalize`/`getMeta` and the server-side `FilesService` equivalents instead of the persistence entity directly, per the Feature Interface Return Model Rule |
| `FinalizeFileRequest` | common `models.requests` | JSON body for `POST /files/finalize`: `temporalFileId: TemporalFileId`, `fileName: FileName`, `mimeType: String` |
| `FilesRepo` | common | Interface: `put(FileId, ByteArray)`, `get(FileId): ByteArray?`, `remove(FileId)` |
| `FilesMetaInfoRepo` | common | Interface: `KeyValueRepo<FileId, RegisteredFileMetaInfo>` |
| `UserAvatarsRepo` | common | Interface: `KeyValueRepo<UserId, FileId>` — maps a user to that user's avatar file; Exposed impl `ExposedUserAvatarsRepo` (`user_avatars` table: `user_id` long PK, `file_id` text) |
| `FilesFeature` | client | Client contract: `finalize(TemporalFileId, FileName, String): FilesFeatureMetaInfo?`, `getMeta(FileId): FilesFeatureMetaInfo?`, `getAvatar(UserId)`, `setAvatar(UserId, FileId)` |
| `FilesClientService` | client | High-level client service: `uploadFile(MPPFile): FilesFeatureMetaInfo?`, `apiFileUrl(FileId)` (browser-ready `/api/files/{id}`), `fileUrl(FileId)` (bare `files/{id}` for the shared client), `downloadBytes(FileId)`, `getAvatar(UserId)`, `uploadAvatar(UserId, MPPFile)` |
| `KtorFilesFeature` | client | HTTP implementation of `FilesFeature` |

## Architecture Notes

- **Temporal cleanup timestamps:** `TimedTemporalFilesUtilizer` stores upload tracking instants as
  `korlibs.time.DateTime` and accepts a defaulted DateTime clock for deterministic tests. TTL and sweep
  interval remain Long durations. Expiry uses elapsed DateTime differences and includes equality; map
  removal remains mutex-protected and disk deletion follows removal. Finalized files are not deleted by
  cleanup, and cancelling the lifecycle job stops collection and sweeping. No persisted timestamp, route,
  upload authentication, or finalization contract changes.

  Each repeated temporal-file notification replaces the tracked instant with the latest observation; expiry includes exact TTL equality.

- **Two-step upload**: Client uploads bytes to `/temp_upload` (shared `TemporalFilesRoutingConfigurator` from MicroUtils; JS implementation uses XMLHttpRequest for large-file support), receives `TemporalFileId`, then calls `/files/finalize` referencing that id.
- **Binary storage**: `DiskFilesRepo` persists payloads on disk under a directory from `FilesConfig.filesFolder` (decoded from root server config JSON; key `filesFolder`, default `./uploaded_files`). Guarded by `SmartRWLocker`.
- **Metadata storage**: `ExposedFilesMetaInfoRepo` (Exposed-backed `KeyValueRepo`) persists `RegisteredFileMetaInfo` as JSON text in the `files_meta` table (`file_id` text PK, `meta_json` text); mirrors `ExposedPasswordsRepo` pattern.
- **Finalize constraints**: `FilesService.finalize` accepts only an allowlist of raster image types (`image/png`, `image/jpeg`, `image/gif`, `image/bmp`, `image/webp`) AND verifies the payload's leading magic bytes match the declared type. Vector formats such as `image/svg+xml` (which can carry active script) and any byte/MIME mismatch are rejected. The temp file is always read then deleted before validation, so a rejected upload leaves nothing behind. Records the uploader from the authenticated `UserId` parameter.
- **Uploader field rename**: `FileMetaInfo.ownerId` was renamed to `uploaderId` (the field captures *who uploaded* a file, not domain ownership). NOTE: persisted `files_meta` JSON written before the rename uses the `ownerId` key and will not decode after the rename — wipe/migrate the `files_meta` table on existing dev databases.
- **User avatars**: `UserAvatarsRepo : KeyValueRepo<UserId, FileId>` (Exposed `ExposedUserAvatarsRepo`, table `user_avatars`) maps each user to one avatar file. `FilesService.getAvatar(userId)` / `setAvatar(userId, fileId)` back the routes; `setAvatar` rejects (`false`/`400`) a `FileId` with no finalized metadata. The `PUT /files/avatar/{userId}` route authorizes the caller as the user themselves or via `rolesFeature.isFunctionalityAvailable(callerId, avatarChangeForOthersFunctionalityId)` (issue #68, injected into `FilesRoutingsConfigurator`; the constructor no longer takes `ReadUsersRepo`, which this was its only use of); `GET /files/avatar/{userId}` is public so any profile view can render the avatar. Avatar upload reuses the normal finalize flow then associates the resulting id, so avatars are ordinary finalized files plus a mapping row.
- **Role requirement (issue #68):** this feature owns the `files.avatarChangeForOthers` gate. `FilesConstants.avatarChangeForOthersFunctionalityId` (`files/common`) declares the `FunctionalityId`, and `files/server` `Plugin.setupDI` registers `FeatureRolesRegistry.Requirement(avatarChangeForOthersFunctionalityId, SuperAdminRole)` via `singleRequirement` — a gate's requirement lives in the feature it gates. `files/common` therefore `api`-depends on `roles/common`. The actual `PUT /files/avatar/{userId}` enforcement uses `RolesFeature.isFunctionalityAvailable` with the same functionality id, so registration and enforcement both use the same mechanism.
- **Server contract**: The server `FilesFeature` accepts domain arguments and a separate authenticated caller ID for finalization. `FilesService` implements this interface and Koin binds it as `FilesFeature`. The routing configurator resolves authorization and passes the bearer caller as the uploader. `FinalizeFileRequest` is a transport-only JSON body created by the client HTTP adapter and decoded by the route.
- **Feature return models**: Client and server `FilesFeature` operations return `FilesFeatureMetaInfo` for finalization and metadata reads. `FilesService` maps persisted `RegisteredFileMetaInfo` to that projection, while `FilesMetaInfoRepo` stores the persistence model. `FilesClientService.uploadFile` returns the same feature model.
- **Temporal-file management**: The shared `TemporalFilesRoutingConfigurator` is registered as a Koin singleton so `FilesService` can retrieve pending temp files. An `APIApplicationRoutingConfigurator.Element` delegates to that singleton to install `/api/temp_upload`. It is built with `TimedTemporalFilesUtilizer` (in `server/.../services/`), which purges any temporal upload not finalized within a one-hour TTL from the in-memory map and from disk — without it, abandoned uploads would survive until process exit and grow unbounded. (`/api/temp_upload` itself stays unauthenticated: the JS web client uploads it via a raw `XMLHttpRequest` that does not carry the bearer token, so requiring auth there would break web uploads.)
- **Client service composition**: `FilesClientService` wraps the two-step flow (tempUpload via MicroUtils `tempUpload`, then finalize via `FilesFeature`). Higher-level concerns (MIME type inference, URL building, byte downloads) live in the service, not in the HTTP feature interface.
- **`/api` prefix split**: HTTP calls through the shared client use bare paths and `DefaultUrlHttpClientConfigurator` adds `/api` to the configured server base URL. JVM and Android temporal uploads use `/temp_upload` through that client. JS temporal uploads use `/api/temp_upload` because XMLHttpRequest bypasses the client configuration. Browser `<img>` requests also bypass the client, so `apiFileUrl(id)` returns the origin-relative `/api/files/{id}`. Adding `/api` twice would produce `/api/api/...`.
- **Dependencies**: Server module depends on `features/auth/server` (bearer caller resolution) and `micro_utils.ktor.server`. Client module depends on `micro_utils.ktor.client`.

Module guides describe the [common](common/README.md), [client](client/README.md) and [server](server/README.md) responsibilities.
