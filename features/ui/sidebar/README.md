# Feature: UI / Sidebar

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Web sidebar and [Android bottom navigation](#android-navigation). On Web the Calm Studio sidebar is rendered in the scaffold's
`leftConfig` slot (wired on JS in `client/ClientJSPlugin`). Provides the app's
primary navigation and the signed-in caller's context:

- Primary items: **My Lists**, **Discover**, **Reserved** (with a live count), **Settings**, and
  (root-only) **Admin Panel**.
- The caller's own wishlists pinned below, plus a **New list** affordance.
- A bottom profile row when signed in; the inline login widget (`features/ui/auth`) when anonymous.

Desktop does not mount this feature.

## Android navigation

[SidebarView](src/androidMain/kotlin/ui/SidebarView.kt) mounts in the scaffold's
left slot below the main content. Browse is public. Home and Saved require a
resolved signed-in caller. More opens a scrolling sheet with Server, Settings
for the current caller and Admin Panel only with admin permission.
[PhoneNavigationViewModel](src/androidMain/kotlin/ui/PhoneNavigationViewModel.kt)
rechecks access at dispatch without fetching pinned lists or a badge count.

Home, Browse, Saved and Admin reset the main stack through the shared interactor.
Losing the active caller returns to Browse. The [Android host](../../../client/android/README.md)
pushes Settings on the main stack and Server on the root. System Back returns
from either admin directory to the dashboard, and from the dashboard, Home or
Saved to Browse. Details and editors handle Back themselves. Editors and the
visible keyboard hide the bar. Run `./gradlew :wishlist.features.ui.sidebar:testDebugUnitTest`
for [Back and editor cases](src/androidUnitTest/kotlin/ui/PhoneNavigationTest.kt).

## Routes

None — client-only UI feature.

## Models

| Type | Description |
|------|-------------|
| `SidebarViewConfig` | Empty `@Serializable class` placed in the scaffold left slot |
| `SidebarSection` | Enum of primary destinations used for the active-item highlight |
| `SidebarModel` | Composes `WishlistsModel` + `BookingModel`: current user, my lists, reserved count, user name |
| `SidebarViewModel` | Holds caller/lists/reserved-count/active-section state; delegates navigation to the interactor |
| `SidebarViewInteractor` | Drives the scaffold **main** chain (My Lists / Discover / Reserved / Settings / wishlist / new list / profile / admin panel (root-only)) |

## Architecture Notes

### Web sidebar

- At widths up to and including 760 CSS pixels, Home, Browse and Saved reuse
  My Lists, Discover and Reserved actions. The chosen Shortcuts + More layout
  keeps all three sections directly reachable. More opens a bounded, scrolling
  panel with Settings, root-only Admin Panel, pinned lists, New list and Profile,
  or the inline login when signed out. Browse remains available to guests.
  Home, Saved and Settings require sign-in. The current section is highlighted
  and identified by `aria-current` on its destination. More is highlighted while
  open and when Settings or Admin Panel is the current section.
- More is a disclosure button. Focus stays on More when it opens, and Tab reaches
  the enabled panel controls.
  Escape and panel destination selection close the panel and return focus to More.
  Pressing More again, clicking or tapping outside the sidebar, or crossing to
  desktop width also closes the panel. Above 760 CSS pixels the desktop sidebar
  shows its controls directly. [Shared shell](../scaffold/README.md#architecture-notes)
- Run the [served Chromium suite](../../../README.md#served-web-browser-verification)
  to check compact and desktop navigation, focus, and role visibility.

- The sidebar lives in its own navigation chain (the scaffold left slot) but every action
  navigates the **main** chain, located by `MainNavigationChainId`. Every sidebar action
  **resets** the main chain to a single node holding the target (via `resetToSingleNode`), so
  however deep the user had navigated a click leaves exactly one node — a single top-bar
  breadcrumb crumb. Clicking the already-active section is a no-op.
- `SidebarViewInteractor` is implemented in the top-level `client/ClientPlugin` (it needs the
  configs of destinations the feature itself cannot see). Section destinations:
  My Lists → `WishlistsListViewConfig()`, Discover → `UsersListViewConfig()`,
  Reserved → `MyPresentsBooksViewConfig()`, Settings → `UserEditViewConfig(me)`,
  profile row → `UserViewConfig(me)`, New list → `WishlistEditViewConfig(null)`.
- `DefaultSidebarModel` implements `SidebarModel` in the common UI package and is registered as an interface `single` in this feature's `Plugin`. Its constructor receives `WishlistsModel`, `BookingModel`, and `UsersModel`; the Plugin resolves those dependencies lazily without cross-feature `setupDI` delegation.
- **Feature Interface Return Model Rule:** `SidebarModel.getMyWishlists(): List<WishlistsFeatureWishlist>`
  (was `List<RegisteredWishlist>`) — this feature is a genuine V4 (`features/wishlist`) consumer via
  `WishlistsModel.getMyWishlists()`, confirmed to have zero `RegisteredUser`/`meStateFlow`/`AuthFeature`
  references (not a V1/auth consumer). `SidebarViewModel.myListsState` retyped to match.
- `SidebarViewModel` reloads pinned lists, reserved count, and the active section on first show,
  on login/logout (`currentUserIdFlow`), and on every navigation change (`changesInSubTreeFlow`).
- Nav glyphs are inline [Lucide](https://lucide.dev) SVGs (`LucideIcons` / `LucideIcon`), injected
  via a Compose-HTML `ref` because Compose-HTML has no SVG DOM builder. Class names match the
  Calm Studio shell CSS (`.sidebar`, `.navsec`, `.navitem`, `.me`, …).
- The shared common-client `tintClass` helper selects the existing `t0` through `t7` tokens for
  pinned wishlist swatches and the signed-in avatar. Both classes remain keyed by their original
  IDs. [Shared tint helper](../../common/client/src/jsMain/kotlin/ui/components/CalmIcons.kt)
- Register `JSPlugin` on Web and `AndroidPlugin` on Android.
- Added a 5th primary item, **Admin** (root-only), gated by `SidebarModel.isCurrentUserRootFlow` →
  `SidebarViewModel.isRootState`, which delegates to the already-existing
  `UsersModel.isCurrentUserRootFlow`. [DefaultUsersModel](../users/src/commonMain/kotlin/ui/DefaultUsersModel.kt)
  derives the flag from the admin panel permission.
- Unlike the other primary items (which stay visible-but-disabled while signed out), the Admin item is
  fully **absent** — not disabled — for non-root/anonymous callers, per the issue's wording ("If user is
  root, left panel must include item").
- `onSelectAdminPanel()` navigates to `AdminPanelViewConfig` via the existing `navigateSection` /
  `resetToSingleNode` mechanism, same as the other four primary items — one click always leaves the main
  chain with exactly one node.
- `SidebarSection` gained an `Admin` case; `SidebarViewModel`'s active-section resolver logic was
  extracted into a pure, package-internal `resolveActiveSectionForStack(configs: List<ViewConfig>):
  SidebarSection` function (in `SidebarViewModel.kt`) specifically so it could be unit-tested without a
  live `NavigationNode`/`NavigationChain` — the first test coverage in this module (and in any
  `features/ui/*` module). See `features/ui/sidebar/src/commonTest/kotlin/ui/SidebarViewModelTest.kt`.
- New dependency: `features/ui/sidebar/build.gradle` now also depends on `:wishlist.features.ui.adminPanel`
  (needed for `AdminPanelViewConfig`, used both by the interactor call site in `ClientPlugin.kt` and by
  the new `SidebarSection.Admin` mapping).
- Security note: this only closes a UX/discoverability gap. Client-side hiding is not a new
  authorization boundary — every admin-panel server call is still independently gated by
  `AdminRoutingsConfigurator`'s server-side SuperAdmin-role check (via `roles.server`'s
  `RolesFeature.isFunctionalityAvailable(callerId, adminPanelFunctionalityId)`, issue #68 — replaced the
  previous inline `rootUsername` comparison), matching the pattern already relied on by
  `UserEditViewModel.isRootState`.
