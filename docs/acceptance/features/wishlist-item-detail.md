# Web wishlist item detail

**WI-R01** requires a gallery above the details on compact screens. **WI-R03**
requires readable text, intact links and accessible actions at 320 and 375 CSS
pixels, with two columns at 1280. The [item guide](../../../features/ui/wishlist/README.md#web-item-detail)
describes photo selection and layout.

**WI-R02** limits inline booking to signed-in non-owners. **WI-ST01** is a
loaded item opened from a [wishlist or overview](user-wishlists-overview.md)
or restored from an item URL. **WI-T01** mounts **WI-ST02**, the embedded
booking view for that item, only when the parent wishlist is known and the
signed-in user differs from its owner. The host creates one inline chain
with the item and wishlist IDs. Mounting reads booking state and leaves the
item URL unchanged. Guests and owners stay in WI-ST01 without a booking read.

**WI-SC01** opens the same item as owner, guest and signed-in visitor.
Verify Edit for the owner and no item actions for the guest. As the visitor,
verify Copy, reserve the gift, switch photos and check that the reservation
persists. Cancel the reservation and verify that Reserve returns. Only the
reservation actions write booking data. See [booking states](../../../features/ui/booking/README.md#screens).

WI-T01 is implemented in the Web revision based on `78fa2f0` with the
OpenProject 156 changes. [WishlistItemView.Actions](../../../features/ui/wishlist/src/jsMain/kotlin/ui/WishlistItemView.kt)
uses [canCopyState](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistItemViewModel.kt)
before [inline injection](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistItemAdditionalConfigView.kt)
of [BookingView](../../../features/ui/booking/src/jsMain/kotlin/ui/BookingView.kt).
See the [Web diagram](../../../NAVIGATION.md).

WI-CK01 through WI-CK03 passed in served Chromium. WI-E01 covers touch and
keyboard selection, image removal and empty and single-photo galleries.
WI-E02 covers WI-SC01, owner and guest request counts, Edit, Copy and missing
item recovery. WI-E03 covers the three widths, long text, link destinations
and currency conversion with synthetic rates. The [served tests](../../../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
are `responsiveItemDetail` and `responsiveItemCopyPicker`. Run them with
the [browser gate](../../../README.md#served-web-browser-verification).
