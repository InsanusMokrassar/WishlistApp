# Feature: UI / TopBar

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Top bar feature shown in the scaffold's `topConfig` slot. Hosts the auth widget
(login button / logout button — see `features/ui/auth`) embedded as a
sub-navigation chain, plus a "Change server URL" action on Desktop.

JS does not show the URL change button because the browser controls the origin.
On JS the bar follows the Calm Studio shell: a global search field
(people / lists / items) on the left and the auth action on the right, with a
slim breadcrumb rendered under the bar for content depth. The
breadcrumb is still fed by the main chain's `TopBarTitleProvider`s.
The JS search field is currently disabled (non-interactive, `<input disabled>`) with a native browser tooltip "This feature will be implemented soon" shown on hover.

## Routes

None — client-only UI feature.

## Models

| Type | Description |
|------|-------------|
| `TopBarViewConfig` | Empty `@Serializable class` |
| `TopBarViewModel` | Tracks `titleProviders` (breadcrumb) and `searchQueryState`; `onChangeServerUrl()` / `onSearchQueryChanged()` / `onCrumbSelected(provider)` events |
| `TopBarViewInteractor` | `onChangeServerUrl(node)` — pushes `ServerUrlViewConfig` on the root chain |

## Architecture Notes

- On Web the top bar stays in the scaffold's main column while content scrolls;
  compact breadcrumbs use a single current-title row. [Shell layout](../scaffold/README.md#architecture-notes)

- `TopBarView` per platform renders the auth widget via
  `InjectNavigationChain<ViewConfig> { InjectNavigationNode(AuthViewConfig()) }`.
  The embedded chain delegates authentication presentation and state to the existing auth feature. [Auth guide](../auth/README.md)
- Android supplies `LocalAuthHeader` to both retained and newly injected account chains.
  The current title is a single ellipsized heading with an app-title fallback.
  The account actions keep their width and logout errors appear below the row.
  Verify the heading and retry control after a failed logout at both phone widths.
  Use [More → Server](../sidebar/README.md#android-navigation) to inspect the address.
- The `TopBarViewInteractor` implementation lives in `client/ClientPlugin`
  and operates on the root `NavigationChain<ViewConfig>`.
- The private Web `Breadcrumbs` composable reads each provider title during composition in stack order. It filters blank titles before choosing the last visible title as the static current crumb. When no titles remain, it omits the breadcrumb strip. Earlier titles retain their original providers in click callbacks and render through the shared `Breadcrumb` component on desktop. [Web view](src/jsMain/kotlin/ui/TopBarView.kt) · [Shared component](../../common/client/src/jsMain/kotlin/ui/components/CalmPage.kt)
- At widths up to and including 760 CSS pixels, the current title occupies one line and truncates with an ellipsis. Its full text remains in the title attribute. When titled ancestors exist, a localized “Parent pages” button exposes their full, wrapping labels in stack order in a scrollable overlay. The button reports its expanded state. Selecting a parent closes the overlay and invokes the existing provider callback. With no ancestors, the disclosure is omitted. Above the breakpoint the inline breadcrumb remains. [Shared responsive styles](../../common/README.md#architecture-notes)
- `TopBarViewModel` observes root subtree changes, resolves the main chain and publishes its title providers in stack order. It caches the resolved chain alongside the provider update. A selection does nothing when the chain is unresolved, the provider is not a navigation node, the target is absent or the target is already current.
- For a valid selection, the model computes the suffix above the identity-matched node once, including nodes without titles. It drops that suffix from the top down and waits for each node to leave the stack before issuing the next drop. `NavigationChain.drop` snapshots the current stack at call time. The wait gives each subsequent drop the updated stack and prevents stale snapshots from reintroducing a removed node. [ViewModel](src/commonMain/kotlin/ui/TopBarViewModel.kt)
- The common plugin registers the config serializer and ViewModel factory. Platform plugins register their respective views. The module exposes common client and UI auth dependencies and is supplied to the scaffold top slot by the client. [Common plugin](src/commonMain/kotlin/Plugin.kt) · [Scaffold guide](../scaffold/README.md)
- Desktop renders slash-separated titles with an application-title fallback and keeps its server URL action. [Desktop view](src/jvmMain/kotlin/ui/TopBarView.kt) · [Android view](src/androidMain/kotlin/ui/TopBarView.kt)

## Verification

Run the repository build and served browser gate using the documented fixture setup. The served browser checks cover the application journeys named in that guide, while focused breadcrumb checks should exercise blank filtering, literal labels, ordering and selection by provider identity. The served regression `compactBreadcrumbsReachEveryParent` exercises long labels, parent selections, keyboard disclosure, shell fit, and the signed-in top row at 320 and 375 pixels, plus the inline trail at 1280 pixels. The anonymous startup test checks disabled search and opens the login and registration forms at both compact widths. Its runtime result is recorded as `TOPBAR-146-WEB` with task progress. Native interaction and visual equivalence require separate checks. [Verification commands](../../../README.md#verification-commands-and-evidence) · [Served Web gate](../../../README.md#served-web-browser-verification)
