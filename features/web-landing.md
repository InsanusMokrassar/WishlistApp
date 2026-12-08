# Web landing

The Web scaffold restores a recognized URL on launch or reload. At the app root
or when the URL repository returns no recognized route, the scaffold selects its
main slot from the stored session. This selection does not validate the session
with the server. Android and Desktop use the common Users fallback.
[Scaffold guide](ui/scaffold/README.md#architecture-notes) ·
[Client navigation diagrams](../NAVIGATION.md)

## States

| ID | State |
| --- | --- |
| WP170-WEB-START | The browser launches or reloads and the Web scaffold resolves its main slot. |
| WP170-WEB-DISCOVER | Discover is the initial main screen. |
| WP170-WEB-MY-LISTS | My Lists is the initial main screen. |
| WP170-WEB-RESTORED | The recognized URL's screen is focused in its restored main stack, rooted in Discover. |

## Transitions

Realization was reviewed at revision `0edbaa83d1701130620069cae7ee5c47f32d5c9a`.

| ID and endpoints | Trigger and guard | Observable outcome and side effects | Realization |
| --- | --- | --- | --- |
| WP170-WEB-GUEST · WP170-WEB-START → WP170-WEB-DISCOVER | Launch or reload at the root or an unrecognized URL without stored credentials. | Mount Users in the main slot. Anonymous startup makes zero requests to the protected own-list endpoint. | `ClientJSPlugin.startPlugin` installs a scaffold provider supplying `UsersListViewConfig` when `AuthCredentialsStorage.userAuthorised.value` is false. [Web bootstrap](../client/src/jsMain/kotlin/ClientJSPlugin.kt) |
| WP170-WEB-SESSION · WP170-WEB-START → WP170-WEB-MY-LISTS | Launch or reload at the root or an unrecognized URL with stored credentials. | Mount My Lists in the main slot. The screen resolves the caller's list context through its existing authorization flow. | The same provider supplies `WishlistsListViewConfig` when the stored-session flag is true. [Web bootstrap](../client/src/jsMain/kotlin/ClientJSPlugin.kt) · [List ownership](ui/wishlist/README.md#architecture-notes) |
| WP170-WEB-RESTORE · WP170-WEB-START → WP170-WEB-RESTORED | Launch or reload with a URL recognized by the repository, regardless of the fallback selection. | Restore the route's stack with its available ancestors and focus the linked screen. Reattach existing scaffold slots under their stable IDs. | `parsePath` restores `MainNavigationChainId`, and `ScaffoldSlot` reattaches it. [URL repository](../client/src/jsMain/kotlin/UrlNavigationConfigsRepo.kt) · [Web scaffold](ui/scaffold/src/jsMain/kotlin/ui/ScaffoldView.kt) |

## Conformance

The [served browser gate](../README.md#served-web-browser-verification) passed
all seven served tests and six response-classifier tests on JDK 17 at the
reviewed revision. The listed checks use an isolated Ktor and Chromium
fixture. Detailed execution evidence is kept with task progress.

| Transition | Executed browser coverage | Evidence limits |
| --- | --- | --- |
| WP170-WEB-GUEST | PASSED. `rendersApplication` checks Users on root launch and reload, the responsive shell, and zero anonymous own-list requests. | Unrecognized URL fallback was inspected in source and remains unverified in the served browser. |
| WP170-WEB-SESSION | PASSED. `registersAndReachesAuthenticatedUi` registers a fixture account and checks the My Wishlists heading and creation control after reload. | Unrecognized URL fallback was inspected in source and remains unverified in the served browser. |
| WP170-WEB-RESTORE | PASSED. `responsiveShellKeepsNavigationAndScrolls` opens and reloads a public wishlist and the profile-edit route. Back from the edit screen reaches the profile. | These browser scenarios cover representative routes. The shared parser establishes the route precedence in source. |

[Browser test source](../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
