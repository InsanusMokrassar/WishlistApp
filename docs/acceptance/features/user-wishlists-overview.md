# Web user wishlists overview

UWO-R01 gives visitors and owners direct access to each visible wishlist in
Grouped sort. UWO-C01 requires the wishlist title to open details through 760
CSS pixels. At wider widths, Open provides that action.

- **UWO-ST01** is the loaded overview with a visible wishlist section in Grouped
  sort. Owner actions are available when the signed-in user owns the overview.
- **UWO-ST02** is the detail screen for the selected wishlist.
- **UWO-T01** moves from UWO-ST01 to UWO-ST02 when the viewer activates the
  section title at compact widths or Open at wider widths. The action pushes
  the selected wishlist ID and performs no data writes.
- **UWO-SC01** starts with a visible grouped wishlist. Activate its section title
  at 320 or 375 CSS pixels or Open at 1280 CSS pixels and verify that the
  corresponding wishlist detail opens.

UWO-T01 is implemented in the Web overview and its shared navigation binding.
The reviewed source is baseline `007520b` with the OpenProject 153 change.
[Web overview](../../../features/ui/wishlist/src/jsMain/kotlin/ui/UserWishlistsView.kt) · [Client bindings](../../../client/src/commonMain/kotlin/ClientPlugin.kt) · [Navigation diagrams](../../../NAVIGATION.md)

UWO-CK01 passed in served Chromium using the `responsiveUserWishlistsOverview`
and `compactBreadcrumbsReachEveryParent` browser checks. UWO-E01 records route
activation at 320, 375 and 1280 CSS pixels, plus adjacent item and owner-action
checks. The overview test exercises the native Display options modal at all three
widths, including immediate selector updates and dismissal by Close, Escape and
backdrop. It also checks equal-sized New Wishlist and Display options actions and
Add Item alignment at 320 and 375 CSS pixels. The Profile action is available
above 760 CSS pixels, with navigation verified at 1280 CSS pixels. Currency
responses are synthetic. [Browser checks](../../../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt) · [Verification guide](../../../README.md#served-web-browser-verification)
