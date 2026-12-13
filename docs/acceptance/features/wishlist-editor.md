# Wishlist editor

WLE-R01 keeps title, custom units, the preset selector and owner actions usable
on compact Web screens. WLE-C01 keeps the two unit controls together and the
actions on a single row at 320 and 375 CSS pixels.

- **WLE-ST01** is the create form. A blank title disables Save. Delete is absent.
- **WLE-ST02** is the edit form for an existing wishlist. Its parent is normally
  the matching detail view, including when Web restores an edit URL.
- **WLE-T01** saves a nonblank title and the default unit, returning to the
  preceding screen after the write. Cancel on a clean form returns immediately.
  Cancel with changes asks for confirmation. Dismissing the prompt keeps the
  draft, and confirming leaves without saving.
- **WLE-T02** opens a delete confirmation only from WLE-ST02. Cancellation
  retains the form. If deletion succeeds, the client removes the matching
  detail immediately below the editor before closing the editor. A rejected
  deletion closes only the editor, so the original detail remains available.
- **WLE-SC01** creates a wishlist using a preset, edits it with custom units,
  reopens it and exercises both confirmation dialogs and a rejected deletion
  before confirming a successful delete.

The [Web editor](../../../features/ui/wishlist/src/jsMain/kotlin/ui/WishlistEditView.kt)
binds the [shared state and callbacks](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistEditViewModel.kt).
The [client bindings](../../../client/src/commonMain/kotlin/ClientPlugin.kt)
own stack changes in the [navigation diagrams](../../../NAVIGATION.md).
The [Web URL parser](../../../client/src/jsMain/kotlin/UrlNavigationConfigsRepo.kt)
restores the detail and editor with the same wishlist ID.

WLE-CK01 runs WLE-SC01 in [responsiveWishlistEditor](../../../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt).
WLE-E01 passed in served Chromium at 320, 375 and 1280 CSS pixels. Native
interaction coverage remains unverified.
