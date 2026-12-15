# Feature: UI / Users

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

User-facing screens for browsing and managing user profiles. The users list, profile, editor, and
password-change form share one navigation
chain (the scaffold main slot). On JS the list + profile views render **Calm Studio** markup (the
Discover people grid `.people`/`.person`, the profile `.pagehead` header; class names mirror the
design skill's `ui_kits/calm-studio` reference so the phase-1 shell CSS styles them); the profile
**edit** screen uses existing Calm Studio form components on JS and Material fields on JVM/Android.

- **Users list** (Discover) — main page content; the global list of registered users from the public
  `UsersFeature.getAll()`, shown as Calm Studio `.people` entries with an uploaded avatar or a deterministic tint when unset.
  Web displays compact rows through 760 CSS pixels and a tile grid above that width. Selecting an entry pushes
  that user's `UserWishlistsViewConfig(userId)` (their all-items view). A **My profile** button
  (visible only when logged in) opens the caller's own profile.
- **User profile view** (`UserViewConfig(userId)`) — public, readable by anyone (anonymous
  included). Shows the username and avatar (when set). Shows an **Edit** button only to the profile
  owner and a SuperAdmin.
- **User profile edit** (`UserEditViewConfig(userId)`) — reachable by the owner and a SuperAdmin. A
  non-root owner cannot edit administrator-managed username/password fields but may upload an avatar
  and store or replace a missing, pending, or approved private email. The authoritative saved email
  and approval status remain separate from the editable replacement draft. SMTP enables verification
  delivery, but disabled SMTP still permits storage. A SuperAdmin may edit the username, set a new
  password (with a confirmation field that must match), upload an avatar, and **delete** the user.
   The user id is never editable. User *creation* is not done here (admin panel). The owner can request
   a password-change email for the approved current address, including while a replacement is pending;
   a pending replacement is never used as the authorization address.

No auth required to view the users list or a profile.

## Routes

None — client-only UI feature. Consumes `features/users/client` (public read), `features/auth/client`
(current caller identity, credentials, and roles), `features/email/client` (owner `EmailProfile` read,
email storage, and verification request), `features/admin/client` (root-only username/password/delete) and
`features/files/client` (avatar storage).

## Models

| Type | Description |
|------|-------------|
| `UsersListViewConfig` | Empty `@Serializable class` — main slot root identifier |
| `UserViewConfig` | `data class(userId: UserId)` — public profile detail |
| `UserEditViewConfig` | `data class(userId: UserId)` — profile edit (owner/root) |
| `PasswordChangeViewConfig` | `Pending(userId, approvalId)` keeps the immutable approval until confirmed completion; `Completed` contains no approval or entered password. |
| `UsersModel` | Single feature model (renamed from `UsersListModel`). Wraps `UsersFeature.getAll()` (returns `UsersFeatureUser` — no email, see `features/users/README.md`), auth's `meState` only for caller identity/authorization, `EmailFeature.getMyEmail()` for the private users-owned `EmailProfile` (`email`, `emailApproved`, `pendingEmail`, `emailChangeRequestedAt`, `emailChangeAllowedAt`), `PasswordChangeFeature` for approval issuance/completion, admin `AdminFeature.usersManagement` (`updateUsername`, `setPassword`, `deleteUser`), and `FilesClientService` (`getAvatar`, `uploadAvatar`, `apiFileUrl`, `downloadBytes`). The model exposes `imageUrl` and `loadImageBytes` wrappers for the latter two methods. The public list and auth `getMe` model are never used to read or reconstruct pending email state. |
| `UsersListViewInteractor` | `onUserSelected(node, userId)` (→ user's all-items view), `onOpenProfile(node, userId)` (→ profile view) |
| `UserViewInteractor` | `onBack(node)`, `onEditUser(node)` (→ edit) |
| `UserEditViewInteractor` | `onNavigateBack(node)`, `onSaved(node)`, `onDeleted(node)` |
| `UsersListViewModel` | `usersState`, `avatarsState` (`Map<UserId, FileId>`), `loadingState`, `failedState`, `currentUserIdState`; `retry`, `onUserSelected`, `onMyProfile`, `imageUrl`/`loadImageBytes` |
| `UserViewModel` | `userState`, `avatarIdState`, `canEditState`, `loadingState`; auto-`onBack` when the user is gone after reload |
| `UserEditViewModel` | Existing profile/avatar/admin-edit state plus owner-only saved-email profile, replacement draft, shared storage/delivery eligibility, loading/busy/error state, saved confirmation, and explicit verification result state |

## Architecture Notes

### Directory loading and recovery

The shared [list ViewModel](src/commonMain/kotlin/ui/UsersListViewModel.kt) loads the public directory on startup and resume. Android, desktop and Web show a loading indicator until the request completes. A failed request offers Retry. Only a successful response with no users shows the empty message. Reads are serialized, and a successful response publishes names before avatar lookups finish. A failed avatar lookup leaves the name selectable with its placeholder. Selection and signed-in My profile behavior remain unchanged. The [users feature](../../users/README.md) checks the HTTP status before decoding the response.

Run `./gradlew :wishlist.features.ui.users:jvmTest` for [directory tests](src/jvmTest/kotlin/ui/UsersDirectoryTest.kt), including HTTP failure, retry, avatar fallback and successful empty results.

### Android directory and account

[Browse](src/androidMain/kotlin/ui/UsersListView.kt) uses compact rows with
photos or initials. My profile opens the centered [profile card](src/androidMain/kotlin/ui/UserView.kt).
More → Settings pushes the caller's [editor](src/androidMain/kotlin/ui/UserEditView.kt).
Scroll to the owner-only email and password sections or authorized admin
fields. Password inputs are masked and use Next and Done. Back checks dirty
changes. On avatar selection, `UserEditViewModel.onPickAvatar` checks the
active editor and permission before and after picking, then releases the file.

Run `./gradlew :wishlist.features.ui.users:testDebugUnitTest` for picker and
[password renderer checks](src/androidUnitTest/kotlin/ui/PasswordChangeViewTest.kt).
The installed app can request a password email. Its launcher has no external
approval link entry. Test that form separately from the installed journey.

### Web user directory layout

Discover displays native buttons for user entries. At widths through 760 CSS pixels, entries form a single column of rows with a 38-pixel avatar and a single-line, ellipsized username. The full username remains the button's accessible name. Wider layouts retain the multi-column avatar-over-name grid. Uploaded avatars and deterministic tinted placeholders remain supported. Loading uses the same centered icon and heading layout as the empty state. Its circular indicator rotates when reduced motion is disabled. My profile is available only to a signed-in caller. Selecting a user opens that user's wishlists. My profile opens the caller's profile.

The served browser gate exercises loading and empty states at 320 and 375 CSS pixels, populated rows at those widths, and the populated desktop grid at 1280 CSS pixels. Its controlled directory response uses registered accounts and uploaded avatars to check touch or keyboard selection and both destinations. See the [browser gate guide](../../../README.md#served-web-browser-verification) for setup and scope.

### Web profile layout

Through 760 CSS pixels, Back and the conditional Edit action appear above a centered 72-pixel avatar and username. The full username wraps, including names without spaces. An uploaded image fills the circular frame. Profiles without an image use a deterministic tint in the same frame.

Back opens the viewed user's all-items screen. Above 760 CSS pixels, the avatar and username sit side by side, Edit appears on the right for the owner or a SuperAdmin, and the desktop breadcrumb provides ancestor navigation.

### Web profile editor layout

The Web editor presents profile controls alongside separate owner-only email and password sections. The email section groups verification actions and the editable address. The password section offers the existing password-email action. The verification row wraps its outlined Resend and neutral Refresh controls. The email save action is primary. Both private sections render only when owner eligibility and both the collected and immediate navigation targets match the bound user. Avatar and administrator controls retain their independent permissions.

The footer follows the editor grid. Administrators receive Save, Back, and Delete in that order, with the existing save and loading guards. Other users receive Back. The wrapping row keeps actions reachable at narrow widths. Back retains the existing dirty-edit confirmation behavior.

At widths of 760 CSS pixels or less, the editor uses the stacked-card design. The profile, password and email cards retain their surfaces, borders, rounded corners and 16-pixel inner padding. A 20-pixel gap separates the last card from the footer, which scrolls with the form. The shared shell supplies the outer gutters, scroll pane and bottom navigation. Wider screens use two columns with 24-pixel card padding. [Scaffold shell](../scaffold/README.md#architecture-notes)

The served profile editor checks cover 320 × 800, 375 × 812 and 1280 × 800 CSS-pixel viewports, owner and administrator controls, footer reachability, discard confirmation, and layout after returning from Settings to My Wishlists. The approved and pending email addresses come from a synthetic fixture. See the [browser gate guide](../../../README.md#served-web-browser-verification) for setup.

The advisory clock constructor accepts DateTime directly; legacy Long-clock overloads are not supported.

- **Email timestamps:** Owner-email snapshots, cooldown restriction state, and the advisory clock use
  `korlibs.time.DateTime`. The UTC formatter consumes DateTime directly and retains displayed text.
  DateTime comparison preserves before-active/equality-allowed cooldown behavior, including Refresh and
  synchronous IME admission. Requested-at remains snapshot identity only, without a timestamp widget.
  Owner confinement, retarget/logout state removal, draft preservation, and feedback reconciliation remain unchanged.

- **Users-feature owner projection:** The editor consumes `dev.inmo.wishlist.features.users.common.models.EmailProfile`, a private external users-feature model, through `EmailFeature.getMyEmail()`. Model ownership does not broaden visibility: auth remains identity/authorization only, the anonymous public users projection remains id/username, and root editing another account does not receive private pending state. Profile helpers come from users/common. Current/pending/draft separation, the five-field feedback snapshot, requested-at reconciliation, DateTime cooldown admission, fresh reads, dispatcher confinement, cancellation, and renderer privacy remain unchanged.

- All views use the shared `ScreenTitle` / `BackButton` / `ListRow` components from `features/common/client` (`ui.components`).
- Screen interactors are implemented in `client/ClientPlugin` (intra-feature push/pop). `onOpenProfile`/`UserViewInteractor.onEditUser` push `UserViewConfig`/`UserEditViewConfig` onto `node.chain`.
- `build.gradle` deps: `features/auth/client` (caller/me state), `features/admin/client` (`AdminFeature`), `features/email/client` (`EmailFeature`), `features/files/client` (`FilesClientService`), and `features/roles/client` (`RolesFeature`).
- **Single model**: `UsersListModel` was renamed to `UsersModel` and expanded to back all four screen families (matching the one-model-per-UI-feature convention used by `wishlist`/`adminPanel`).
- **Model implementation:** `DefaultUsersModel` implements `UsersModel` in the common UI package and is registered as an interface `single` in `Plugin.kt`. Its private constructor dependencies are `UsersFeature`, `EmailFeature`, `PasswordChangeFeature`, the auth `meStateFlow` (identity/roles only), `AdminFeature`, `FilesClientService`, `CoroutineScope`, `AuthCredentialsStorage`, and `RolesFeature`. `getMyEmailProfile()` delegates to the users-feature owner projection via `EmailFeature.getMyEmail()`; it does not reconstruct a profile from auth state.
- **Permission state:** `DefaultUsersModel` owns two independent eager state flows in the injected
  scope. `isCurrentUserRootFlow` checks `adminPanelFunctionalityId`, while
  `canChangeAvatarForOthersFlow` checks `avatarChangeForOthersFunctionalityId`. Each starts as false,
  skips the lookup for an anonymous caller and cancels a superseded lookup when the caller changes.
  Each retains its previous value while a replacement lookup is pending. An upstream failure terminates
  that sharing coroutine and follows the injected scope's exception handling. A private helper creates
  each flow separately. The profile and editor use the admin permission for administrative controls;
  avatar admission uses profile ownership or the separate avatar permission. The platform upload controls
  use that state, and `onAvatarPicked` does nothing when admission is denied. The server checks permission
  on each administrative endpoint and checks ownership or the separate avatar permission on avatar `PUT`.
  An authenticated caller who fails either check receives HTTP 403. [Model implementation](src/commonMain/kotlin/ui/DefaultUsersModel.kt) · [Admin routes](../../admin/server/src/commonMain/kotlin/configurators/AdminRoutingsConfigurator.kt) · [Avatar route](../../files/server/src/commonMain/kotlin/configurators/FilesRoutingsConfigurator.kt)
- **My profile**: `UsersListViewModel` loads `currentUserIdState` (= `me.value?.id`); the header button is shown only when non-null and pushes `UserViewConfig(currentUserId)`.
- **Profile edit gating** (`UserEditViewModel`):
  - `isRootState` gates the editable username/password fields, the delete button, and `canSaveState`. Non-root owners see read-only username + a "no editable fields" note + the avatar uploader.
  - `canSaveState` = root && username non-blank && not loading && (password blank or password == confirm). `passwordMismatchState` drives the inline error. `onSave` requires a confirmed username result before it attempts an optional password change and navigates only after every requested mutation succeeds. Username and password failures render separate feedback; a password failure after a successful username is intentionally a visible partial commit rather than a rollback.
  - **Avatar upload** (owner or avatar permission): shown only when `canUploadAvatarState` is true (owner OR has `avatarChangeForOthers` functionality). The feature exposes `utils/pickImageFile` (`expect`/`actual`; JS hidden input, JVM `JFileChooser`, Android `AvatarImagePicker` registered by `MainActivity`). The platform implementations delegate to the [common client image utilities and Android host lifecycle](../../common/client/README.md#android-picker-lifecycle). `onAvatarPicked` → `model.uploadAvatar(userId, file)` (finalize + associate) → refresh `avatarIdState`. Avatar changes persist immediately and do not set the dirty flag.
  - **Owner email storage and verification:** the editor derives owner-only visibility from the current authorized caller, immutable bound user id, and the actual rendered navigation node. Each renderer collects that node's `configState` and also compares its immediate raw target before emitting private controls, feedback, status, or interruption copy; a stale owner collector therefore cannot expose an old target during retargeting. A matching users-feature owner `EmailProfile` under `Enabled` or `Disabled` permits storage; SMTP is a delivery capability, not a storage prerequisite. Root editing another account never sees private controls or state. Each owner operation captures caller identity, selected target, and an owner generation, is cancelled on identity/session loss or retargeting, and rechecks ownership after every suspension so an obsolete PUT/POST/reconciliation cannot publish or issue a later request. The private five-field email snapshot contains current `email`, `emailApproved`, pending candidate `pendingEmail`, accepted-candidate `emailChangeRequestedAt`, and persisted UTC cooldown deadline `emailChangeAllowedAt`; the editable draft remains separate. Requested-at is part of reconciliation and feedback identity but is not rendered as a timestamp or used as a cooldown. The retained approved current remains visible while a replacement is pending. Pending/current status, restriction deadline, Refresh behavior, expiry, and candidate resend are rendered privately. Active cooldown disables Save and mutation admission, including the synchronous IME callback; exact expiry is re-evaluated on Refresh and re-enables editing. A well-formed typed cooldown is authoritative feedback; malformed/uncertain errors remain generic. Completed saved/delivery feedback is bound to the exact checked five-field lifecycle snapshot, so a new accepted request timestamp retires old positive claims while a current negative outcome or uncertain storage failure remains visible. Raw trimmed draft dirtiness is independent from parsing: malformed nonblank input is immediately invalid, survives refresh/resume, and triggers Back confirmation. Replacement approval promotes pending email to current, clears pending email and requested-at, and does not reset approval of the retained current; lifecycle transitions are owned by the repository. Enabled save confirms the exact refreshed address before optional verification; resend targets only the saved pending address. A false, 409, or transport-uncertain Boolean result is reported generically as unconfirmed storage, preserves the draft, and never posts automatically; refresh may later reveal a committed write. POST failures become the distinct `DeliveryFailed` result, while storage and delivery feedback remain separate. Confirmed `Disabled` capability displays the existing delivery-unavailable copy once while retaining save-only storage. The JS, JVM, and Android implementations use the same state and controls; shared tests cover owner privacy, lifecycle transitions, cooldown expiry, and cross-platform rendering contracts.
  - **Owner lifecycle confinement:** owner generations, refresh versions, mutation tokens/jobs, authorization checks, and private-state publications run in a `Dispatchers.Main.immediate` child scope that retains the navigation ViewModel lifecycle job. UI callbacks enter on that same UI dispatcher; tests inject one shared serial dispatcher. This prevents a worker that passed an old ownership check from publishing after invalidation while retaining node-destruction cancellation.
  - **Delete** (root only) was **moved here from the users list** (per the requirement). A single confirmation dialog → `model.deleteUser(id)` → `interactor.onDeleted(node)` pops the edit screen; `UserViewModel` then reloads, finds the user gone, and auto-`onBack`s.
- Avatar rendering: JS uses `<img src=imageUrl>`; JVM/Android use the common client `RemoteImage` composable (Skia / `BitmapFactory`) through the feature delegate. The **Desktop users list** loads each user's avatar id via `UsersModel.getAvatar` into `avatarsState` during `loadUsers` and renders it as the `ListRow` `leading` slot (circular 48dp thumbnail, neutral placeholder box when none), mirroring the `UserWishlistsView` item-avatar pattern.
- JS uses Bootstrap modals; JVM uses Material v2 `AlertDialog`; Android uses Material3 `AlertDialog`.
- **Default avatar placeholder (issue #39):** when a user has no uploaded photo (`avatarId == null`),
  the silhouette-based views (UsersListView 48dp circular thumbnail, UserView and UserEditView 160dp
  previews) shows a Compose-drawn gray profile silhouette instead of a neutral box / nothing. The
  placeholder is the per-platform `UserAvatarPlaceholder` composable
  (`src/{jsMain,androidJvmMain}/kotlin/ui/UserAvatarPlaceholder.kt`): JS renders an inline-SVG
  `data:` URI through `Img` (params `sizePx`, `circle`, `alt`); JVM/Android draw the silhouette with
  `androidx.compose.foundation.Canvas` (`drawRect` background + `drawCircle` head + `drawPath`
  shoulders, neutral `Color` literals so the same body compiles under both material v2 and material3),
  taking a `Modifier`+`contentDescription` mirroring `RemoteImage`'s call shape. No static assets and
  no image-loader dependency. New localized string `UsersListStrings.avatarPlaceholderAlt` (EN+RU)
  supplies the `alt`/`contentDescription`.
- **Contextual Back navigation (issue #43):** `UserView` Back is now REPLACE semantics: `UserViewInteractor.onBack` does `node.chain.replaceLastOrBackUntil(UserWishlistsViewConfig(userId))` (navigate to that user's all-items screen, popping back to it if already in the chain) instead of pop. `UserViewModel` exposes `backLabelState: StateFlow<String?>` derived from the loaded `userState` (= `username.string`); the JVM view uses that label when available. Android uses a localized Back label. Compact Web uses the translated Back label.
  - **Logout exits the open editor (issue #53):** `UserEditViewModel` routes logout-exit through `UsersModel.userAuthorisedState` and subscribes `model.userAuthorisedState.subscribeOnLoggedOut(scope) { interactor.onNavigateBack(node) }` (helper in `features/common/client` `utils/`) in `init`. On logout the editor requests a return to its predecessor and Android resets to Browse on caller loss, **bypassing the dirty-changes confirm dialog**. The model exposes `userAuthorisedState: StateFlow<Boolean>` so the edit ViewModel exits via the model layer (MVVM boundary) instead of importing auth storage directly. Reuses the existing `onNavigateBack` surface — no new interactor method.
  - **Test coverage and limits:** focused shared state tests cover replacement promotion retaining approved current, complete five-field email-profile snapshots including requested-at, immediate malformed-input feedback, raw partial-draft preservation/Back confirmation, disabled-SMTP storage, Boolean 409/transport ambiguity, typed cooldown feedback, active cooldown and exact expiry, owner/caller/live-target boundaries, cancellation, and stale-publication suppression. `UserEditEmailRenderTest` uses the existing desktop Compose raster host to render the production `OwnerEmailEditor`; it proves retained-current plus pending/draft widgets, active UTC cooldown with disabled mutation controls and captured IME behavior, confirmed Disabled copy, and immediate private-semantics removal after live retargeting. Requested-at participates in reconciliation but has no timestamp widget. Pure ViewModel cases use one controlled scheduler; the desktop privacy case deliberately separates ViewModel, composition, and test-body schedulers. HTTP client/route tests cover exact PUT/GET/POST/GET sequencing, bearer ownership, typed 429/409 mapping; existing SQLite tests cover repository invariants. Run `./gradlew --no-parallel :wishlist.features.ui.users:jvmTest --tests '*UserEditViewModelEmailTest'`, `./gradlew --no-parallel :wishlist.features.ui.users:jvmTest --tests '*UserEditEmailRenderTest'`, `./gradlew --no-parallel :wishlist.features.email.client:jvmTest --tests '*KtorEmailFeatureTest'`, and `./gradlew --no-parallel :wishlist.features.email.server:jvmTest --tests '*EmailRoutingsConfiguratorTest'` for focused proof. The Boolean contract cannot identify duplicate causes; a lost response may be followed by a refresh that reveals a committed write; same-owner credential epochs are not observable; accepted PUTs have no client rollback. Existing platform compiles and state tests do not claim live SMTP, browser DOM, Android device, or physical Android IME execution. No browser/device renderer harness or dependency is introduced.


**Web password-change layout:** The [password-change view](src/jsMain/kotlin/ui/PasswordChangeView.kt)
uses a bounded Calm Studio card for direct-link entry and completion. The form stacks the new
password and confirmation fields, shows the policy beneath the new password and validation below
confirmation, and uses a full-width submit button. Success and terminal errors use tinted messages
with a full-width Continue button. The [served browser check](../../../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
covers the form and terminal layouts at 320, 375 and 1280 CSS pixels using synthetic completion responses.

**Password-change terminal state:** A null or ordinary failed completion response means the password may already have changed. The current pending ViewModel permanently stops submission, retains Unconfirmed feedback, and clears its active password and confirmation values. InvalidApproval also clears those values and permanently stops the form. Field callbacks, direct submit, native form submit, and IME admission use the same raw terminal guard; an asynchronous enabled-button value cannot authorize another request. JS, JVM, and Android show terminal feedback and Continue without editable password controls. Continue uses the existing safe users-list navigation and does not claim success. InvalidPassword and local mismatch remain retryable. Confirmed Changed alone replaces the approval-bearing node with Completed. Clearing immutable Kotlin strings removes active references but does not guarantee physical memory zeroization. The reviewed defect concerns resubmission from the existing `Unconfirmed` form. A local terminal state plus persisted safe exit repairs that defect. Browser refresh before exit can recreate a Pending route, and reopening the original email can create another page; the plan must not claim durable prevention across arbitrary reloads without a separately specified credential-free unknown-result route or persisted submission receipt. Such a broader receipt design is outside this proposal’s selected narrow remedy.

**Password-email outcome versus profile read:** The owner editor publishes the checked password-email domain result before its independent owner-profile reconciliation. Sent remains a historical send outcome if the subsequent GET fails; the UI shows the separate profile-read error rather than a delivery failure. Actual DeliveryFailed keeps its delivery wording. An unknown request response uses uncertainty wording and advises checking the inbox before another request. Fresh authoritative approved-address changes can retire address-bound feedback; caller, target, authorization, or node changes remove all private feedback. Password-email feedback retains the approved recipient captured for the admitted request separately from the temporary profile-read state. A loading placeholder or failed read does not retire the acknowledged result; a successful checked address or approval change can retire the result. Private-state and newly admitted-operation clearing remove both the result and its companion recipient, and the recipient is never rendered or persisted. No profile read automatically requests another email. Approved-current targeting, pending replacement separation, cooldown exemption, dirty drafts, and owner-generation cancellation remain unchanged.

**Review-fix verification:** Shared state regressions cover unknown-completion resubmission suppression, terminal secret clearing, raw callback admission, and delivery/read independence. Production browser, JVM Compose, and Android Robolectric tests cover terminal Continue and renderer feedback wiring. Browser tests require jsBrowserTest because jsNodeTest excludes the production browser classes. These tests do not claim immutable-string physical zeroization or real-device keyboard behavior.
