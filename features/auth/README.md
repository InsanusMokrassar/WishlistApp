# Feature: Auth

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

End-to-end bearer-token authentication. Handles login (BCrypt password check), optional self-service registration, token issuance (UUID), token refresh, logout, and `getMe`. Client-side installs bearer auth automatically on every `HttpClient` request and transparently refreshes expired tokens. Depends on `features/users` for `UsersRepo` and `Username`.

## Routes

> All paths below are served under the global `/api` prefix (e.g. `/api/auth/login`). The prefix is applied centrally by `features/common/server` (`APIApplicationRoutingConfigurator`) and added on the client by `DefaultUrlHttpClientConfigurator`, which appends `/api` to the configured server base URL.

| Method | Path | Auth | Body / Response | Description |
|--------|------|------|-----------------|-------------|
| GET | `/auth/is_registration_available` | None | `→ Boolean` | Returns `true` when self-service registration is open |
| GET | `/auth/config` | None | `→ AuthConfig` | Returns registration availability and email-policy flags |
| POST | `/auth/register` | None | `RegisterRequest → RegistrationResult \| 400` | Creates an approved account or a pending required-email account; 400 covers unavailable registration, invalid fields, duplicate values, and failed invite delivery |
| POST | `/auth/login` | None | `LoginRequest → AuthCredentials \| 401` | Validates credentials, returns token + refreshToken |
| POST | `/auth/refresh` | None | `RefreshRequest → AuthCredentials \| 401` | Exchanges refreshToken for new credentials |
| POST | `/auth/logout` | Bearer | `→ 200` | Invalidates the bearer token |
| GET | `/auth/getMe` | Bearer | `→ AuthFeatureUser \| 401` | Returns the caller's own record for the current token |
| POST | `/auth/requestPasswordChangeEmail` | Bearer | `PasswordChangeEmailRequest → PasswordChangeEmailRequestResult` | Requests approval for the owner's approved current email |
| POST | `/auth/completePasswordChange` | None | `CompletePasswordChangeRequest → PasswordChangeResult` | Completes the password change using the persisted approval |

Both password-change handlers set `Cache-Control: no-store` and `Referrer-Policy: no-referrer`. Malformed bodies return HTTP 400. Unexpected service failures return HTTP 500. Missing password-change infrastructure returns a typed unavailable or invalid-approval result.

### Route ownership and client destinations

`AuthConstants` owns the nine API-relative paths used by the client and the segments used to register server routes. The original `Constants` keeps its twelve segment fields for compatibility. The pending-link builder returns `/password-change/{userId}/{approvalId}` for a positive user ID and a lower-case canonical UUID-v4 approval ID. Invalid inputs return `null`. [Canonical paths](common/src/commonMain/kotlin/AuthConstants.kt) · [Compatibility fields](common/src/commonMain/kotlin/Constants.kt)

The configured client sends ordinary Auth requests and password-change issuance to the saved server under `/api`. For relative requests, an [explicit saved port](client/README.md#server-url-resolution) takes precedence over the scheme default (443 for HTTPS, 80 for HTTP). The JS Auth plugin binds completion to `window.location.origin` plus `/api/auth/completePasswordChange`. Completion requests with that binding bypass default server URL rewriting and bearer refresh. Native completion uses the configured server and also bypasses bearer refresh. [Client guide](client/README.md) · [Server guide](server/README.md)

The focused checks cover configured senders, server routes, and the production JS binding in browser and Node. The served Chromium checks cover startup and registration. [Issue #94](https://github.com/InsanusMokrassar/WishlistApp/issues/94)

## Models

| Type | Description |
|------|-------------|
| `Token` | `@JvmInline value class(String)` — short-lived access token |
| `RefreshToken` | `@JvmInline value class(String)` — long-lived refresh token |
| `Password` | `@JvmInline value class(String)` — BCrypt-hashed at rest |
| `AuthCredentials` | Wire DTO: `token: Token`, `refreshToken: RefreshToken` |
| `RegistrationResult` | Polymorphic successful-registration DTO: `authorized` wraps `AuthCredentials`; credential-free `pendingEmailVerification` means the password was stored and email verification is still required. |
| `AuthConfig` | Common wire DTO: `enableRegistration: Boolean`, `requireEmailForRegistration: Boolean` |
| `LoginRequest` | Wire DTO: `username: Username`, `password: Password` |
| `RegisterRequest` | Wire DTO: `username: Username`, `password: Password`, `email: Email?` — used for registration |
| `RefreshRequest` | Wire DTO: `refreshToken: RefreshToken` |
| `AuthFeatureUser` | `@Serializable` private auth model returned by `getMe`/`getUser`/the "me" state flow: `id`, `username`, current `email`, and `emailApproved`. Pending email, requested-at, and cooldown deadline belong to the email-owned `EmailProfile` returned by `EmailFeature.getMyEmail`; auth remains the source of caller identity, credentials, and roles. |
| `AuthFeature` | Shared interface: `login`, `refresh`, two-argument legacy `register`, email-aware `register`, `getConfig(): AuthConfig`, `isRegistrationAvailable`; the email-aware overload and `getConfig()` default to the legacy surfaces for source compatibility |
| `RegistrationEmailSender` | Server hook invoked for a provisional required-email account; after a successful invite the password is stored and registration returns credential-free `pendingEmailVerification`; normal login after verification is the first credential-producing step. |
| `CompensableRegistrationEmailSender` | Additive server capability extending `RegistrationEmailSender`; returns a request-local `RegistrationEmailDeliveryHandle` after successful delivery while retaining the legacy Boolean fallback for existing senders. |
| `RegistrationEmailDeliveryHandle` | Request-local rollback handle that removes exactly the delivered invite artifact when later required-email finalization fails or is cancelled. |
| `RegistrationRoleLifecycle` | Auth-owned dependency-inversion contract implemented by `features/roles`; marks a required self-registration pending and removes direct roles during compensation |
| `UserRoleAuthorization` | Auth-owned server port implemented by `features/roles`; synchronously ensures optional registration has direct `User` and checks current direct `User` membership. Missing binding denies access. |
| `ClientAuthFeature` | Client-only extension: `logout`, `getMe(): AuthFeatureUser?` |
| `ServerAuthFeature` | Server-only extension: `logout`, `getUser(token): AuthFeatureUser?` |
| `ServerUrlStorage` | Client-side interface: `getServerUrl / saveServerUrl` (platform-specific impls) |
| `AuthCredentialsStorage` | Client-side interface: `get / save AuthCredentials` (platform-specific impls) |

## Architecture Notes

- Tokens are in-memory `MapKeyValueRepo` on the server — **tokens are lost on server restart**.
- `BearerAuthenticationConfigurator` installs `bearer()` Ktor auth block. Protect routes with `authenticate() { ... }`.
- `getCallerUserIdOrAnswerUnauthorized()` utility (in `auth/server/utils/`) resolves `UserIdPrincipal → UserId` and auto-responds 401 on failure. All ownership-guarded routes must use this.
- `BearerAuthHttpClientConfigurator` installs Ktor `Auth` plugin on `HttpClient`; `refreshTokens` calls the refresh endpoint using the inner `client` (avoids recursion).
- `sendWithoutRequest` skips preemptive auth for `/auth/login`, `/auth/refresh`, `/auth/register`, and `/auth/is_registration_available` endpoints.
- `Config.enableRegistration` (default `false`) gates the register endpoint; disabled → service returns `null` → router responds 400.
- `Config.requireEmailForRegistration` (default `false`) requires a validated `Email` in `RegisterRequest`. Required-email registration is a compensated two-phase flow: under the global auth write lock it creates a provisional user without a password/session and marks the id pending through `RegistrationRoleLifecycle`; BCrypt hashing and `RegistrationEmailSender` delivery then run outside that lock; a final locked phase verifies the same user and email still exist before installing the password and returns credential-free `pendingEmailVerification`. Missing infrastructure, a false/ordinary failed delivery, or a failed pending transition removes the user, auth state, and direct roles so the same username can be retried. Cancellation performs cleanup in a non-cancellable context and then propagates. Optional-email registration synchronously ensures direct `User` through `UserRoleAuthorization`, then returns `authorized` only after guarded credential issuance.
- **Required-email create consistency:** provisional account creation and immediate user-compensation enrollment run in a bounded non-cancellable region bracketed by parent-context active checks. Cancellation received while the repository is returning propagates before the pending-role transition, after rollback ownership exists. The repository must eventually return; optional registration is unchanged, while process termination or a post-commit repository exception that withholds the created identity still requires repository-owned compensation or a durable commit receipt.
- **Delivered-invite compensation:** Auth detects `CompensableRegistrationEmailSender` at runtime without changing the existing `RegistrationEmailSender` binding or Boolean method. A successful capability call enrolls the returned request-local handle after the provisional-user and pending-role rollback actions, so reverse rollback removes the exact link first, then pending-role state, then user/password/session/direct roles. A Boolean-only sender preserves legacy behavior. Link cleanup runs in `NonCancellable`; a link-cleanup failure is suppressed on the original failure so later account cleanup still runs. Process termination after SMTP acceptance and before finalization remains outside this in-process rollback guarantee.
- Every credential issuance plus login, refresh, bearer authentication, and token-to-user lookup requires current direct `User` membership through `UserRoleAuthorization`. The absent bridge fails closed; role checks are not cached in token entries, so revocation invalidates still-unexpired bearer tokens immediately.
- `DuplicateUserFieldException` from the narrow registration create call maps to the existing `null`/HTTP 400 failure contract without disclosing whether username or email collided; other repository failures still propagate.
- `AuthFeatureService.register` enforces a password length policy (8..72): too-short/empty passwords are refused, and the upper bound avoids BCrypt silently ignoring input past 72 bytes. Returns `null` (→ 400) on violation. Admin-set passwords (root-only path) are not subject to this check.
- `AuthFeature.isRegistrationAvailable()` is the cross-cutting flag; server impl returns `enableRegistration` directly; client impl calls `GET /auth/is_registration_available` and deserializes the `Boolean` body.
- `GET /auth/config` returns the common `AuthConfig` DTO, allowing JS/JVM/Android registration forms to show and validate the email field consistently. A new client falls back to `GET /auth/is_registration_available` when the config request/status/body fails and treats the legacy server as optional-email; a successful config response does not make the fallback request.
- `AuthFeatureService` (server) requires `WriteUsersRepo` in addition to `ReadUsersRepo` to create accounts during registration.
- `AuthFeatureService.purgeUser(userId)` (server-only) removes the stored password hash and every active access/refresh session for a user; used by the admin user-delete cascade (`features/admin`).
- **Private identity projection:** `getMe`/`getUser` and the me state flow return `AuthFeatureUser` with identity, current email, and current-email approval only. `AuthFeatureService.getUser` uses a fresh identity read and never carries pending email, requested-at, or cooldown deadline. User-profile editing obtains the complete private lifecycle through `EmailFeature.getMyEmail`, whose `EmailProfile` is a separate external users-feature model in users/common. The public `UsersFeatureUser` listing remains username/id only; ownership and privacy boundaries are unchanged.
- **Email-authorized password change:** an authenticated owner requests approval for the exact approved current email, even while a separate replacement is pending or email-change cooldown is active. Anonymous completion treats `userId` as an assertion against the persisted one-use approval, not a target selector. Email coordination precedes Auth's password write lock; the final operation checks account, direct User membership, approved current address, expiry, and credential fingerprint, then consumes the exact approval before the password write. It creates no session or role changes. The new password must have at least eight Kotlin characters and at most 72 UTF-8 bytes; registration and admin password policies are unchanged.
- Role assignment for newly created/bootstrapped users (issue #68 and #73) is handled separately by `features/roles` — see `roles/README.md`.
- `SerializationConfigurator` sets `defaultRequest { contentType(ContentType.Application.Json) }` so individual request builders need not repeat it.
- `ServerUrlStorage` and `AuthCredentialsStorage` use `SmartRWLocker` for concurrent access safety.
- JS `LocalStorageServerUrlStorage` takes `useFallbackToWindowAddress` (default `true`): when no URL is stored in `localStorage`, `getServerUrl()` falls back to `window.location.origin` so a web client served from the same host as the API works without explicit configuration. Pass `false` to disable and return `null` on absence.


**Password-change commit preservation:** Email's final authorization callback now succeeds only after persistent conditional approval consumption. Auth retains its existing account/role/credential checks and local password write lock, and writes only after that callback succeeds. Consumption and password persistence remain separate commits: a failure after consumption requires another approval and does not restore the old approval. The operation issues no new session or role change and keeps pre-existing sessions. An uncertain client response cannot prove whether the password write happened; the UI stops the current form and offers safe navigation. Shared-storage same-approval protection does not change Auth's documented process-local session ownership.

The [Auth client](client/README.md#android-session-and-address-changes) coordinates credential writes with Android server changes and selects the logout response policy per host.

## Client-side "me" State

- New `features/auth/client/src/commonMain/kotlin/Me.kt` defines `meQualifier = named("me")` (Koin qualifier) and extensions `Koin.meStateFlow` / `Scope.meStateFlow` returning `StateFlow<AuthFeatureUser?>`.
- `features/auth/client/.../Plugin.kt` registers `MutableRedeliverStateFlow<AuthFeatureUser?>(null)` under internal qualifier `secretMeMutablemeStateFlowQualifier = named("secret_me")`; exposes read-only `StateFlow<AuthFeatureUser?>` under `meQualifier` via `asStateFlow()`.
- Internal accessors `Koin.secretMeMutableStateFlow` / `Scope.secretMeMutableStateFlow` return `MutableStateFlow<AuthFeatureUser?>` for write access.
- In `startPlugin`: on authorised → wraps `feature.getMe()` in `runCatchingLogging { }.getOrElse { null }` (failure → flow value=null); on logout → sets flow to `null`.
- Consumers should read the "me" flow via `Scope.meStateFlow` instead of calling `getMe()` per request, reducing redundant API calls. Login gate check in `features/ui/auth` still uses raw `getMe()` request intentionally (requires fresh auth validation).
