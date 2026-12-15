# Feature: AdminPanel UI

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Admin panel UI scenario. Full CRUD for users, wishlists, and wishlist items via a `List → View → Edit` canvas. The dashboard loads a live registered-user list with loading, empty, and retryable error states, and provides a root-only SMTP test form only when delivery is enabled. Accessible only to authenticated admins.

On the Web dashboard, the Users and Wishlists shortcuts share a row below the title in the compact shell and sit alongside the title on desktop. The Recent users panel shows up to five registrations ordered by descending database-assigned ID. Each button opens that user's admin details. The Users shortcut opens the full directory. The SMTP panel appears below the user section and shows delivery availability or the test form and its feedback.

On compact Web screens, the user editor keeps Back and Save in a fixed row above the navigation bar. On desktop, Back stays in the header and Save appears below the form fields. Creating a user requires a username and password. Editing an existing user changes only the username. If you select Back with unsaved changes, the editor asks whether to discard them. Cancel keeps your edits.

## Routes

No server routes — UI-only feature. Consumes `features/admin/client` via `AdminFeature` and `features/email/client` via `EmailFeature`.

## Models

| Type | Description |
|---|---|
| `AdminPanelViewConfig` | Dashboard entry point — live registered-user list plus navigation actions |
| `AdminUsersListViewConfig` | List of all users |
| `AdminUserViewConfig(userId)` | User detail with inline wishlists list |
| `AdminUserEditViewConfig(userId?)` | Create/edit user form; `null` = create mode |
| `AdminWishlistsListViewConfig` | List of all wishlists |
| `AdminWishlistViewConfig(wishlistId)` | Wishlist detail with inline items list |
| `AdminWishlistEditViewConfig(wishlistId?, preselectedUserId?)` | A null `wishlistId` starts creation with an optional preselected owner. An existing ID opens the wishlist for editing. |
| `AdminWishlistItemEditViewConfig(itemId?, wishlistId)` | Create/edit wishlist item |
| `AdminPanelModel.getAllUsers(): List<AdminUser>` / `getUserById(): AdminUser?` / `createUser(): AdminUser?` | Delegate to `AdminFeature.usersManagement`; return the `admin.common` feature model, not `RegisteredUser` |
| `AdminPanelModel.getAllWishlists(): List<AdminWishlist>` / `getWishlistsByUser()` / `getWishlistById()` / `createWishlist()` | Delegate to `AdminFeature.wishlists`; return `AdminWishlist`, not `RegisteredWishlist` |
| `AdminPanelModel.getItemsByWishlist(): List<AdminWishlistItem>` / `createWishlistItem()` | Delegate to `AdminFeature.wishlistItems`; return `AdminWishlistItem`, not `RegisteredWishlistItem` |
| `AdminPanelModel.sendTestEmail(recipient: Email): Boolean` | Delegates to `EmailFeature.sendTestEmail` |
| `AdminPanelModel.isEmailFeatureEnabled(): Boolean` | Delegates to `EmailFeature.isFeatureEnabled` |
| `AdminPanelModel.updateUsername(id, username)` | Delegates to the safe username-only admin endpoint, preserving email approval state |

## Android management

With admin permission, open **More → Admin Panel**. The
[dashboard](src/androidMain/kotlin/ui/AdminPanelView.kt) links to both full
directories and up to five recent users. System Back from a directory returns
to the dashboard. Details return to the preceding screen.

Forms scroll with their actions. The user creation password is masked.
Wishlist creation accepts an owner, preselected from user detail. Editing
keeps the owner read-only. Wishlist and item editors admit one save at a
time. Failure leaves the draft and retry feedback. Web shows a localized alert.
See the [shared write boundary](../../common/client/README.md#editor-write-boundary)
for browser classification and retry limits. Success closes only the
active editor. Back with changes asks before discarding. On
[wishlist detail](src/androidMain/kotlin/ui/AdminWishlistView.kt), confirm the
named item before deleting it. Cancel leaves the list untouched.

Run `./gradlew :wishlist.features.ui.adminPanel:jvmTest` for dashboard and
editor checks. Verify the [phone navigation](../sidebar/README.md#android-navigation)
with both authorized and ordinary accounts.

## Wishlist item editor

From wishlist detail, **Add Item** opens a blank form and **Edit** loads the selected item.
Through 760 CSS pixels, the [Web editor](src/jsMain/kotlin/ui/AdminWishlistItemEditView.kt)
stacks title, description, price and currency in a scrollable area. Back and Save stay
above bottom navigation as the fields scroll. Wider layouts place price and currency
side by side with the actions below the form. Resizing keeps the same draft.

A blank title disables Save. Loading disables all four fields and Save. Back returns
directly for an unchanged form. With unsaved changes, Cancel keeps the draft and
Confirm returns to wishlist detail without writing.

On Web, Android and Desktop, the [admin ViewModel](src/commonMain/kotlin/ui/AdminWishlistItemEditViewModel.kt)
trims the price before creating or updating an item. Blank or nonnumeric input omits
the price. For plain decimals with a whole part from −2147483647 to 2147483647
and up to 14 fractional digits, `Amount.fromString` preserves the entered value,
including `1249.95`. Other accepted numbers, including `.5` and `1e3`, use the
existing `Amount(Double)` conversion, which can round or clamp the value.

## Architecture Notes

On the Web All Wishlists screen, loading takes precedence over the empty or populated
list, while Add Wishlist remains available. Rows wrap long titles and retain a visible
right-aligned owner ID. Each native button opens its corresponding wishlist by mouse or keyboard.
The compact header and row styling are owned by the [common client](../../common/client/README.md).
The served [browser scenario](../../../browserTests/README.md) checks these states and navigation.

On the Web All Users screen, each row wraps long usernames and keeps its ID badge aligned at the trailing edge. Selecting a row opens the user detail. Add User opens the create form and stays available while users load or the list is empty.

On Web wishlist detail, Back and Edit wishlist remain in the page header. The item area shows loading, an empty message, or rows with a title, optional price, and visible Edit and Delete actions. Compact rows stack the title above the price and actions and wrap long titles. Desktop rows keep the controls alongside the title. Add Item is available when loading finishes. Deletion refreshes the current wishlist's items. The existing view model does not display a failure message when deletion returns false.

- The views can use the shared `ScreenTitle` / `BackButton` / `ListRow` components from `features/common/client` (`ui.components`) for titles, back buttons, and list rows. List rows with badges/prices use the `ListRow(onSelect, trailing) { content }` custom-primary overload; item edit/delete buttons are passed via the `trailing` slot.
- Single `AdminPanelModel` interface consumed by all 8 ViewModels; implemented by `DefaultAdminPanelModel` in the common UI package and registered as an interface `single` in `Plugin.kt`. Its constructor receives `AdminFeature`, `EmailFeature`, and `AuthCredentialsStorage`.
- All 8 `*ViewInteractor` interfaces are implemented in `client/src/commonMain/kotlin/ClientPlugin.kt` as stateless anonymous objects (push/pop on `node.chain`).
- `AdminPanelViewConfig` is reachable from the web client via the sidebar's root-only Admin item
  (`features/ui/sidebar`, issue #66) — it is not the navigation root; the actual root pushed by
  `InjectNavigationNode` in `ClientPlugin.startPlugin` is `mainScaffoldConfig`
  (`ScaffoldViewConfig`).
- Android `AndroidPlugin` registers all 8 `NavigationNodeFactory` entries (same as JS and JVM plugins).
- JS views use Calm Studio components. JVM and Android use Compose Desktop / Material3.
- Web user detail uses compact rows through 760 CSS pixels. Back and Edit appear above the username, Add Wishlist sits beside the section heading when space permits, and long wishlist titles wrap beside their IDs. On desktop, the username and its actions share the page header. The [served Web browser gate](../../../README.md#served-web-browser-verification) covers both layouts.
- Dashboard refresh jobs use structured coroutine cancellation so that replacing an active refresh does not log a browser error when entering the dashboard.
- Each `AdminPanelViewModel` owns a private `UsersLoader` for user refresh requests. The loader uses the serial scope that inherits the navigation ViewModel lifecycle job. Production uses `Dispatchers.Main.immediate` and deterministic tests inject a shared serial dispatcher. Initial display, resume, retry, and authenticated-session restoration request a refresh. On logout, a separate authorization collector cancels pending work, empties the list and resets the loading and failure flags. Request generations prevent stale results from changing current state. The dashboard shows loading, empty, and retryable failure states. Selecting a row opens `AdminUserViewConfig(userId)` through the dashboard interactor.
- **Email section (added in issue #44):** Dashboard (`AdminPanelView`) probes `EmailFeature.isFeatureEnabled()` and hides the complete SMTP test form when delivery is unavailable. When enabled, every platform labels the field **SMTP test recipient**, explains that the entered address receives only the test and does not alter any account email, validates with `Email.parse(...)`, and disables duplicate sends while the request is active. `AdminPanelViewModel.sendTestEmailState: StateFlow<Boolean?>` holds the result (`null` = not yet attempted). Real authorization is server-side (`requireRoot` on `POST /api/email/sendTest`). Requires `api project(":wishlist.features.email.client")` in `build.gradle`.
- **Username-only admin edits:** `AdminUserEditViewModel` calls `AdminPanelModel.updateUsername` for existing users rather than building a partial `NewUser`; this preserves the server-owned email and approval fields.
- **Feature Interface Return Model Rule:** `AdminPanelModel` and its ViewModels' state flows now hold `AdminUser`/`AdminWishlist`/`AdminWishlistItem` (from `admin.common.models`) instead of the `users`/`wishlist` features' `RegisteredUser`/`RegisteredWishlist`/`RegisteredWishlistItem` persistence entities — `DefaultAdminPanelModel` and `AdminUsersListViewModel`/`AdminUserViewModel`/`AdminWishlistsListViewModel`/`AdminWishlistViewModel`/`AdminWishlistEditViewModel`'s state flows were retyped accordingly. Field access (`.username`, `.title`, `.email`, etc.) is unchanged since the new models mirror the old ones' display fields.
- **Logout exits open admin editors (issue #53):** `AdminUserEditViewModel`, `AdminWishlistEditViewModel`, and `AdminWishlistItemEditViewModel` route logout-exit through `AdminPanelModel.userAuthorisedState` and subscribe `model.userAuthorisedState.subscribeOnLoggedOut(scope) { interactor.onNavigateBack(node) }` (helper in `features/common/client` `utils/`) in `init`. On logout each admin editor requests a pop and Android returns to Browse on caller loss, **bypassing the dirty-changes confirm dialog**. The model exposes `userAuthorisedState: StateFlow<Boolean>` so edit ViewModels exit via the model layer (MVVM boundary) instead of importing auth storage directly. Reuses existing `interactor.onNavigateBack` surface — no new interactor methods.

### Web wishlist editor

**Add Wishlist** from All Wishlists starts with no owner. From a user’s details it
preselects that user. Open the owner picker below the title to see the directory
inline. Long usernames wrap above their IDs. A check mark identifies the current
choice. Choosing a user or clearing the selection with **Select owner** closes
the list and returns focus to the picker.

**Edit Wishlist** shows the existing owner as read-only because the update API
accepts only the title. The [view model](src/commonMain/kotlin/ui/AdminWishlistEditViewModel.kt)
trims the title before saving. Save is disabled while loading or saving, when the
title is blank, or when the owner ID is missing.

The [Web view](src/jsMain/kotlin/ui/AdminWishlistEditView.kt) keeps Back beside
the heading. On compact screens, full-width Save sits at the bottom of the
available space and scrolls with the form below the owner choices. After changes,
Back asks for confirmation. Cancel keeps the draft and Confirm leaves without saving.
