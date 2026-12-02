# Feature: DeepLinks

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Server-only feature. It stores declared deeplink UUIDs together with attached handler info, mints
deeplinks in-process, and resolves an opened `links/{deeplink_uuid}` by dispatching it to the handler
registered under the stored `DeepLinkHandlerId`.

The email feature provides concrete handlers: registration verification links carry an
`EmailVerificationPayload`, conditionally approve the referenced account's current exact email, and
then promote a still-pending `NewUser` to `User` without restoring a revoked role; password-change
links carry Email's server-only approval payload and redirect read-only to a fixed client route.

The feature ships **zero** concrete handlers — it only declares the `DeepLinkHandler` interface and
the dispatch infrastructure. Other features provide their own handlers (registered in their own
server plugins) and mint links via the in-process `DeepLinksService.createDeepLink` API.

The client side is **template scaffold only** (no client code): per issue #45 this is a server-only
feature. The four generated client plugins exist solely so the client dependency graph stays uniform
with every other feature and compiles.

## Routes

| Method | Path | Auth | Body / Response | Description |
|--------|------|------|-----------------|-------------|
| GET | `/api/links/{deeplink_uuid}` | none | empty `200` for common handling; `302 Location` for redirects; `404` not-found or unhandled; `400` matched blank id; sanitized `500` on lookup or handler failure | User-clickable deeplink, served under the standard `/api` prefix via a normal `ApplicationRoutingConfigurator.Element`, auto-wrapped by `InternalApplicationRoutingConfigurator`. Matched outcomes set `Cache-Control: no-store` and `Referrer-Policy: no-referrer`; an omitted segment is an unmatched `404`. |

There is **no HTTP create endpoint**. Creating a deeplink is the in-process
`DeepLinksService.createDeepLink(handlerId, value)` API, called by other server features (avoids
unauthenticated link minting). A present-but-bogus id is a normal lookup miss (`404`), since
`DeepLinkId` is an opaque string and UUID format is not validated.

## Models

Key data types:

- `DeepLinkId` — `@Serializable @JvmInline value class DeepLinkId(val string: String)`; opaque
  server-generated UUID, the `{deeplink_uuid}` path part and the repo primary key.
- `DeepLinkHandlerId` — `@Serializable @JvmInline value class DeepLinkHandlerId(val string: String)`;
  type-safe identifier of a handler, used as the map key in the dispatch service and stored in each
  deeplink record. Handler ids MUST be globally unique; duplicate ids cause startup failure.
- `DeepLinkHandlerInfo` — `@Serializable data class DeepLinkHandlerInfo(val handlerId: DeepLinkHandlerId, @Polymorphic val value: Any)`;
  the record stored as JSON for each deeplink. `handlerId` identifies the owning handler; `value` is
  that handler's own payload, serialized polymorphically via the global `Json` aggregated
  `SerializersModule` (all handler-providing features register their value type via
  `polymorphic(Any::class, T::class, T.serializer())`).
- `DeepLinkHandler` — interface in `common` with `val id: DeepLinkHandlerId` and
  `suspend fun tryHandle(deeplinkId: DeepLinkId, value: Any): HandleResult.Handled?`. The service
  selects the handler by `id` (map lookup), then passes the decoded `value` (no wrapper, no id).
  The handler returns `null` when it cannot process the payload, `Handled.Common` for an ordinary
  success, or `Handled.Redirect(url)` for a trusted handler-owned redirect destination.
- `DeepLinksRepo : KeyValueRepo<DeepLinkId, DeepLinkHandlerInfo>` — persistent store (Exposed-backed
  `ExposedDeepLinksRepo`, `deeplinks` table, JSON blob value column).
- `HandleResult` — `@Serializable` sealed interface in `deeplinks/common`: `NotFound` /
  `Unhandled` / `Handled.Common` / `Handled.Redirect(url)`; mapped to `404` / `404` / `200` /
  temporary `302 Location` by the server route.

## Architecture Notes

- **Map-based dispatch by `DeepLinkHandlerId`.** The service builds `handlersById: Map<DeepLinkHandlerId, DeepLinkHandler>`
  at construction and looks up the handler directly by `info.handlerId`. Unknown handler ids → `Unhandled`
  (→ `404`). No list scan, no first-true-wins.
- **Polymorphic value serialization via aggregated `SerializersModule`.** `@Polymorphic val value: Any`
  is resolved through the global `Json` (`features/common/common/.../Plugin.kt`, `useArrayPolymorphism = true`)
  which aggregates every Koin-registered `SerializersModule` via `getAllDistinct<SerializersModule>()`.
  Each handler-providing feature MUST register its concrete value type in its server plugin:
  `singleWithRandomQualifier { SerializersModule { polymorphic(Any::class, T::class, T.serializer()) } }`.
  Unregistered value types fail fast with `SerializationException`.
- **Duplicate handler ids throw at service construction.** Registering two handlers under the same `DeepLinkHandlerId`
  causes startup failure (fail-fast during Koin `single{}` build); handler ids MUST be globally unique.
- **Standard `Element` under `/api`.** The route is a normal `ApplicationRoutingConfigurator.Element`,
  auto-wrapped under `/api` by `InternalApplicationRoutingConfigurator`, so the full path is
  `/api/links/{deeplink_uuid}`. No exception or special routing — deeplinks follow the same pattern as
  every other feature.
- **Plain `KeyValueRepo`, no cache.** Deeplinks are write-once (mint) and read-rarely (only when a
  link is opened); there is no hot-read or list traffic, so no `FullCRUDCacheRepo` wrapper is used —
  matching `FilesMetaInfoRepo`.
- **`DeepLinkHandler` lives in `deeplinks/common`** (it references only `DeepLinkId` and `Any`, no
  server/Ktor types) so a handler-providing feature depends only on `deeplinks/common`, never on
  `deeplinks/server`. Handlers register via `singleWithRandomQualifier<DeepLinkHandler> { ... }` in
  their own server plugin; the dispatch infra in `deeplinks/server` collects them.
- **In-process create, no public POST.** `createDeepLink` is a server-only Kotlin API; minting a
  link is not exposed over HTTP to avoid unauthenticated link creation.
- **Failure cleanup is in-process.** A feature that mints a link and then fails its downstream
  operation removes the link through `removeDeepLink`; public callers cannot delete or mint links.
- **Exact-id mint cleanup and private inspection:** `DeepLinksService.getDeepLinkInfo(id)` is an
  in-process read for owning services only; it is not an HTTP inspection endpoint. Once
  `createDeepLink` allocates an id, a persistence failure or cancellation attempts
  non-cancellable removal of that exact id and suppresses a cleanup failure onto the original error.
  Successful minting and generic opaque-id behavior are unchanged.
- **Required-email invite ownership:** After successful SMTP acceptance, the email feature transfers
  exact-link rollback ownership to a request-local Auth delivery handle. The handle captures only
  the relevant `DeepLinkId` and `DeepLinksService`; no shared user-to-link map, singleton registry,
  or thread-local ownership state exists.
- **Empty handler list is correct.** With zero handlers registered, `handle` returns `Unhandled`
  (→ `404`) for any stored link until a feature provides a handler. This is expected infra behavior.
- **Email verification handler:** `features/email/server` registers `email.registration_verification`
  and its polymorphic payload when the email plugin is loaded. The deeplinks core remains generic; the
  handler delegates current-email equality checking, conditional approval, and revocation-safe pending
  role promotion to the email account coordinator.
- **Email password handler:** `features/email/server` also registers `email.password_change` and its
  server-only payload through the aggregated polymorphic serializer. Its GET is deliberately
  repeatable and only returns a fixed `/password-change/{userId}/{sameId}` redirect after current
  validation. Email consumes that exact record only during an authorized Auth completion POST. The generic dispatcher does not consume on GET; persistent conditional consumption is a separate in-process storage capability and does not combine deletion with a password-write transaction.
- **Handler-owned redirect safety.** The dispatcher preserves `Handled.Redirect(url)` without parsing
  or rewriting it. A concrete handler owns destination safety; the email handler emits only its fixed
  same-origin root path, never payload-controlled text.
- **Public GET failures.** Lookup and handler failures are sanitized to HTTP 500 while cancellation,
  policy headers, and in-process exception propagation remain preserved.


**Additive storage maintenance capability:** The [common module](common/README.md) owns the storage contract and JVM implementation. `MaintainableDeepLinksRepo` extends the existing generic store with semantic expected-info comparison followed by a conditional DELETE over the observed id and raw JSON, returning true only after one committed row deletion. No read-plus-unconditional-unset fallback is permitted. Raw comparison preserves changed records and tolerates equivalent stored JSON representations through prior semantic decoding. The existing table and mapped KeyValueRepo operations remain unchanged. Bounded scans capture the greatest stored key/value pair in descending database order, then read ascending pages of 1–100 rows using an exclusive lower cursor and inclusive high-water bound. Each query uses its own transaction; raw cursor values preserve ordering and allow malformed or unknown payloads to advance progress. Email owns interpretation and expiry cleanup. Owning features interpret purpose and expiry. No new HTTP creation, inspection, consumption, or deletion endpoint is exposed, and deeplinks does not depend on Email.

**Deployment and verification:** All server writers must use conditional consumption before a shared-storage one-use claim is made; old writers must be stopped during rollout. Independent PostgreSQL connections and repository instances test concurrent consumption, committed row-count authorization, replacement preservation, and rollback failures. Process-local test mutexes and SQLite-only runs do not establish that property. This storage guarantee does not advertise complete multi-process application support.
