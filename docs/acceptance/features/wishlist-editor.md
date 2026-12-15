# Wishlist editor

WLE-R01 keeps title, custom units, the preset selector and owner actions usable
on compact Web screens. WLE-C01 keeps the two unit controls together and the
actions on a single row at 320 and 375 CSS pixels.

- **WLE-ST01** is the create form. A blank title disables Save. Delete is absent.
- **WLE-ST02** is the edit form for an existing wishlist. Its parent is normally
  the matching detail view, including when Web restores an edit URL.
- **WLE-T01** saves a nonblank title and the default unit, returning to the
  preceding screen after a confirmed write while the editor remains active.
  A failed save retains the draft for retry. Web displays a localized alert.
  Browser error classification and uncertain-commit limits are described in the
  [shared write boundary](../../../features/common/client/README.md#editor-write-boundary).
  See [Android AA-T05](android-client.md). Cancel on a clean form returns immediately.
  Cancel with changes asks for confirmation. Dismissing the prompt keeps the
  draft, and confirming leaves without saving. Sign-out bypasses the prompt.
  These exits pop WLE-ST01. In WLE-ST02, Cancel (Back on native clients),
  confirmed discard and sign-out resume the adjacent matching detail or
  return to an earlier match. If none exists, the detail replaces the editor.
- **WLE-T02** opens a delete confirmation only from WLE-ST02. Cancellation
  retains the form. If deletion succeeds, the client removes the matching
  detail immediately below the editor before closing the editor. A rejected
  deletion closes only the editor, so the original detail remains available.
  Success preserves unrelated predecessors. The client checks that the
  editor is active before removing the detail and again before popping.
- **WLE-SC01** creates a wishlist using a preset, edits it with custom units,
  reopens it and exercises both confirmation dialogs and a rejected deletion
  before confirming a successful delete.

At revision `5126f57`, the [Web editor](../../../features/ui/wishlist/src/jsMain/kotlin/ui/WishlistEditView.kt)
binds the [shared state and callbacks](../../../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistEditViewModel.kt).
The [client bindings](../../../client/src/commonMain/kotlin/ClientPlugin.kt)
own stack changes in the [navigation diagrams](../../../NAVIGATION.md).
The [Web URL parser](../../../client/src/jsMain/kotlin/UrlNavigationConfigsRepo.kt)
restores the detail and editor with the same wishlist ID.

WLE-CK01 runs WLE-SC01 in [responsiveWishlistEditor](../../../browserTests/src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt).
WLE-E01 passed in served Chromium at 320, 375 and 1280 CSS pixels, including
reopening both saved values and recovering from [simulated rejection](../../../browserTests/README.md#wishlist-editor).
All six desktop control bounds matched the baseline. A separate Web reload
check returned to Users after deletion. [WishlistEditNavigationTest](../../../client/src/commonTest/kotlin/WishlistEditNavigationTest.kt)
passed six stack cases on JVM, JS browser, Node and Android debug and release
unit targets. Native interaction, Activity recreation and automatic dialog
focus remain unverified.
