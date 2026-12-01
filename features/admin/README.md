# Feature: Admin

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

* Only `root` user must have access to the admin panel and features
* If `root` use is not registered - it must be registered in server `Plugin`

Expected opportunities:

* Full users management access
* Full wishlists management access
* It is expected that on server and client sides will be created `AdminFeature` which will allow all required operations
* For users management must be created feature (in the admin module) named `UsersManagementFeature`. It must contain CRUD operations for working with users management: getting of all users, creating new one, updating users info and removing users. Creating of users must be made with provided password
* All other operations inside of `AdminFeature` on server side MUST call exists functionality. No new functionality must be created. For example, for management of wishlists must be used `WishlistsFeature`

## Overview

The admin feature provides a root-only management API for users and wishlists. All endpoints require bearer authentication and the `admin.panel` capability, registered for `SuperAdminRole`. A caller without the capability receives `403 Forbidden`.

Root user bootstrapping is handled by `features/auth/server/src/jvmMain/kotlin/JVMPlugin.kt`: if no users exist, a `root` account is created with a randomly generated password printed to server logs (printed once, store it immediately).

### Modules

| Module | Path | Purpose |
|---|---|---|
| `wishlist.features.admin.common` | `features/admin/common` | Shared constants and models |
| `wishlist.features.admin.server` | `features/admin/server` | Server-side feature, services, routing |
| `wishlist.features.admin.client` | `features/admin/client` | Client-side feature interfaces and Ktor implementations |

## Routes

> All paths below are served under the global `/api` prefix (e.g. `/api/admin/users/getAll`). The prefix is applied centrally by `features/common/server` (`InternalApplicationRoutingConfigurator`) and added on the client by `DefaultUrlHttpClientConfigurator`, which appends `/api` to the configured server base URL.

All routes are under `/admin` and require bearer authentication and the `admin.panel` capability. Missing authentication yields `401`. A caller without the capability receives `403`. A non-numeric or overflowing ID on a matched route yields an empty `400`. An omitted required path segment leaves the route unmatched and yields `404`. Successful status-only operations return an empty `200`.

### Users Management (`/admin/users/...`)

| Method | Path | Body | Response | Description |
|---|---|---|---|---|
| GET | `/admin/users/getAll` | — | `List<AdminUser>` | Get all registered users |
| GET | `/admin/users/getById/{id}` | — | `AdminUser` / `404` | Get one user by id |
| POST | `/admin/users/create` | `NewUserWithPassword` | `AdminUser` / `500` / `409` | Create user with plaintext password; `409` when the username is already taken |
| PUT | `/admin/users/update/{id}` | `NewUser` | `200 OK` / `404` / `409` / typed `429` / `500` | Update user info by id; `409` when the new username or email is already taken, or typed `429 Too Many Requests` with `emailChangeAllowedAt` while a state-changing email mutation is in cooldown. The response never returns pending email state. |
| PUT | `/admin/users/setUsername/{id}` | `Username` | `200 OK` / `404` / `409` / `500` | Rename a user without reading or rewriting any email-owned lifecycle state |
| PUT | `/admin/users/setPassword/{id}` | `Password` | `200 OK` / `404` / `500` | Replace a user's password; delegates to existing `AuthFeatureService.setPassword` |
| DELETE | `/admin/users/delete/{id}` | — | `200 OK` / `404` / `500` | Delete user by id; cascades all related data (wishlists, items, password, sessions) |

### Wishlists Management (`/admin/wishlists/...`)

Ownership checks are bypassed on mutating routes — admin can update or delete any wishlist regardless of owner. Read and create routes delegate to the existing `WishlistService`. Write routes that bypass ownership use `WishlistRepo` directly (existing functionality, no new repos created).

| Method | Path | Body | Response | Description |
|---|---|---|---|---|
| GET | `/admin/wishlists/getAll` | — | `List<AdminWishlist>` | Get all wishlists |
| GET | `/admin/wishlists/getByUserId/{userId}` | — | `List<AdminWishlist>` | Get all wishlists for a user |
| GET | `/admin/wishlists/getById/{id}` | — | `AdminWishlist` / `404` | Get one wishlist by id |
| POST | `/admin/wishlists/create` | `NewWishlist` | `AdminWishlist` / `500` | Create wishlist for any user (userId in body) |
| PUT | `/admin/wishlists/update/{id}` | `NewWishlistInFeature` | `AdminWishlist` / `404` / `500` | Update any wishlist; owner preserved |
| DELETE | `/admin/wishlists/delete/{id}` | — | `200 OK` / `404` | Delete any wishlist |

### Wishlist items management (`/admin/wishlistItems/...`)

These routes delegate directly to the existing `WishlistItemRepo`, including writes without an ownership check.

| Method | Path | Body | Response | Description |
|---|---|---|---|---|
| GET | `/admin/wishlistItems/getByWishlistId/{wishlistId}` | — | `List<AdminWishlistItem>` | Get items for a wishlist |
| POST | `/admin/wishlistItems/create` | `NewWishlistItem` | `AdminWishlistItem` / `500` | Create an item |
| PUT | `/admin/wishlistItems/update/{id}` | `NewWishlistItem` | `AdminWishlistItem` / `404` | Update an item |
| DELETE | `/admin/wishlistItems/delete/{id}` | — | `200 OK` / `404` | Delete an item |

## Models

### `AdminUser` / `AdminWishlist` / `AdminWishlistItem` (`admin.common.models`)

`@Serializable` feature models returned by the admin surfaces above, per the Feature Interface
Return Model Rule — root-only, so `AdminUser` keeps only `id`, `username`, `email`, and `emailApproved`.
Pending email, requested-at, and cooldown deadline remain email-owned and are never returned by admin
user reads. `AdminWishlist` has **two** mapper overloads: `RegisteredWishlist.asAdminWishlist()`
(used by the repository-backed global list and update routes) and
`WishlistsFeatureWishlist.asAdminWishlist()` (used by the routes that go through
`WishlistService`, which itself now returns `WishlistsFeatureWishlist` — see `features/wishlist/README.md`).
Each admin feature model also provides its reverse mapper onto the persistence entity
(`AdminUser.asRegisteredUser()`, `AdminWishlist.asRegisteredWishlist()`,
`AdminWishlistItem.asRegisteredWishlistItem()`), taking no arguments since these models mirror
their bases verbatim.

```kotlin
@Serializable
data class AdminUser(
    val id: UserId, val username: Username, val email: Email?, val emailApproved: Boolean = false
)

@Serializable
data class AdminWishlist(val id: WishlistId, val userId: UserId, val title: String, val defaultPriceUnits: String)

@Serializable
data class AdminWishlistItem(
    val id: WishlistItemId, val wishlistId: WishlistId, val title: String, val amount: UInt,
    val approximatePrice: Amount?, val priceUnits: String, val links: List<WishlistItemLink>,
    val description: String, val priority: Priority, val imageIds: List<FileId>
)
```

### `NewUserWithPassword` (`admin.common.models`)

Used as POST body for admin user creation.

```kotlin
@Serializable
data class NewUserWithPassword(
    val username: Username,
    val password: Password   // plaintext; hashed server-side via BCrypt
)
```

### `NewWishlist` (`wishlist.common.models`) — reused

Used as POST body for admin wishlist creation. Contains explicit `userId` so admin can create for any user.

```kotlin
@Serializable
data class NewWishlist(
    val userId: UserId,
    val title: String
)
```

## Architecture Notes

### Server side

- `UsersManagementFeature` — service class; wraps `UsersRepo` (CRUD) + `AuthFeatureService` (password hashing via BCrypt) + `WishlistRepo` + `WishlistItemRepo` + the shared `EmailVerificationAccountCoordinator`. No new repo or table. `delete(id)` cascades: for each wishlist owned by the user it deletes all items then the wishlist, then `AuthFeatureService.purgeUser(id)` removes the password hash and all active access/refresh sessions, then the user record is removed. `getAll()`/`create(...)` return `AdminUser`, not `RegisteredUser` (Feature Interface Return Model Rule). `updateUsername` and full updates use the coordinator, preserving or changing lifecycle state owned by the separate users-feature owner `EmailProfile` atomically as requested; full updates apply email cooldown and map a blocked mutation to typed `429` with the persisted deadline. Authorization is checked before the deadline is disclosed, the root guard remains required, and no admin pending-email read or response is added.
- **Feature Interface Return Model Rule:** every admin capability (`UsersManagementFeature`, `AdminWishlistsFeature`, `AdminWishlistItemsFeature`, and `AdminRoutingsConfigurator`'s inline handlers that bypass those services) now returns `AdminUser`/`AdminWishlist`/`AdminWishlistItem` instead of the `users`/`wishlist` features' persistence entities directly. `features/admin/common/build.gradle` gained `api project(":wishlist.features.wishlist.common")` to declare these new models' dependency on `WishlistId`/`RegisteredWishlist`/`WishlistsFeatureWishlist`.
- `AdminFeature` — thin wrapper holding `UsersManagementFeature`. Injected into `AdminRoutingsConfigurator`.
- `AdminRoutingsConfigurator` — registers user, wishlist and item route groups under `authenticate { }`. Uses `requireAdmin()` helper (private `RoutingContext` extension) to verify caller holds the SuperAdmin role via `rolesFeature.isFunctionalityAvailable(callerId, Constants.adminPanelFunctionalityId)` (issue #68) — replaces the previous inline `username == "root"` comparison. Authorization runs before a typed cooldown response can disclose `emailChangeAllowedAt`; `AdminUser` responses contain no pending email, requested-at, or deadline. `usersRepo: ReadUsersRepo` is kept on the constructor only for the unrelated `GET /admin/users/getById/{id}` route.
  - The global wishlist list uses `WishlistRepo`. Owner-scoped and detail reads and creation delegate to `WishlistService`.
  - Wishlist update and delete use `WishlistRepo`. Item operations use `WishlistItemRepo` directly. These paths bypass ownership checks. User detail uses `ReadUsersRepo`. Other user operations delegate to `UsersManagementFeature`.
  - On a matched route, the shared parameter parser returns an empty `400` for a non-numeric or overflowing ID. An omitted required segment leaves the route unmatched and yields `404`. User mutations map true, false and null to empty `200`, `500` and `404` respectively. Individual handlers retain their specific conflict, cooldown and entity response mappings.
- **Role requirement (issue #68):** this feature owns the `admin.panel` gate. `Constants.adminPanelFunctionalityId` (`admin/common`) declares the `FunctionalityId`, and `admin/server` `Plugin.setupDI` registers `FeatureRolesRegistry.Requirement(adminPanelFunctionalityId, SuperAdminRole)` via `singleRequirement` — a gate's requirement lives in the feature it gates. `admin/common` therefore `api`-depends on `roles/common`. The actual `requireAdmin()` enforcement uses `RolesFeature.isFunctionalityAvailable` with the same functionality id, so registration and enforcement both use the same mechanism.
- **Duplicate username/email → 409:** The create, username update and full user update handlers catch `DuplicateUserFieldException` and return `409 Conflict` before their normal response mapping. The exception originates in the users repository and propagates through `UsersManagementFeature`. See the duplicate-key convention in the [users guide](../users/README.md). Full updates also map `EmailChangeCooldownException` to typed `429` with `emailChangeAllowedAt` after authorization.
- `Plugin` — registers `UsersManagementFeature`, `AdminFeature`, and `AdminRoutingsConfigurator` as `ApplicationRoutingConfigurator.Element`.
- `JVMPlugin` — delegates to `Plugin`.
- **Identity versus owner lifecycle:** AdminUser carries ordinary user identity, current email, and current-email approval. Pending replacement, requested-at, and cooldown deadline belong to the private external users-feature EmailProfile and are not returned by admin user reads. Root full updates still enter the shared coordinator and lifecycle-aware repository, while username-only changes preserve lifecycle state. The owner-only email read remains the existing route; no admin pending-profile endpoint is added.

Register in `server/sample.config.json` plugins list:
```json
"dev.inmo.wishlist.features.admin.server.JVMPlugin"
```
Must come after `wishlist.server.JVMPlugin`.

### Client side

- `UsersManagementFeature` — interface: `getAll(): List<AdminUser>`, `getById(): AdminUser?`, `create(): AdminUser?`, full `update`, `updateUsername`, `setPassword`, `delete`. `setPassword(id, Password)` delegates server-side to the existing `AuthFeatureService.setPassword` (no new functionality), used by the public profile-edit screen when `root` changes another user's password.
- `AdminWishlistsFeature` — interface: `getByUserId(): List<AdminWishlist>`, `getById(): AdminWishlist?`, `create(): AdminWishlist?`, `update`, `delete`.
  Create takes `NewWishlist` (explicit `userId`) unlike the regular `WishlistsFeature.create`.
- `AdminWishlistItemsFeature` — interface: `getByWishlistId(): List<AdminWishlistItem>`, `create(): AdminWishlistItem?`, `update`, `delete`.
- `AdminFeature` — interface: `val usersManagement: UsersManagementFeature`, `val wishlists: AdminWishlistsFeature`, `val wishlistItems: AdminWishlistItemsFeature`.
- `KtorUsersManagementFeature` — Ktor impl; calls `/admin/users/...` endpoints.
- `KtorAdminWishlistsFeature` — Ktor impl; calls `/admin/wishlists/...` endpoints.
- `KtorAdminWishlistItemsFeature` — Ktor implementation. Calls `/admin/wishlistItems/...` endpoints.
- `KtorAdminFeature` — concrete impl of `AdminFeature` composing the three Ktor features.
- `Plugin` — registers all three Ktor implementations + interface bindings in Koin.
- `JVMPlugin`, `JSPlugin`, `AndroidPlugin` — delegate to the corresponding `admin.common` platform plugin then to `Plugin`.
