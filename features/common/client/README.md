# Common client

This multiplatform module owns shared client navigation models, HTTP client setup,
utilities and UI components. Its public navigation and component interfaces are
listed in the [common feature guide](../README.md). It depends on common models,
navigation, Koin, Ktor and Compose. Platform source sets supply their respective
client engines and UI implementations. HTTP configurators are collected by the
client plugin, and the Web client registers `CalmStudioStyleSheet` at startup.

The Compose template compiles `src/androidJvmMain/kotlin` as an additional source
directory for both Android and Desktop. The shared Material3 list components live there.
The Web components remain in `src/jsMain/kotlin`.

The platform utilities supply the Web file input and Desktop Swing image chooser.
On Android, `AndroidContentImagePicker` manages a GetContent launcher and copies
the selected content into a temporary file with the caller's prefix and the MIME
type's extension. Each feature owns its own picker instance. Android and Desktop
also share the feature-facing image rendering contract through platform
`RemoteImage` implementations that use BitmapFactory and Skia respectively.

## Android presentation

[WishlistTheme and SectionCard](src/androidMain/kotlin/ui/components/WishlistTheme.kt)
map the light mobile palette to Material 3, with a bold 20 sp heading, rounded
surfaces and bordered groups with 16 dp padding and 12 dp gaps. Android and
Desktop share [list components](src/androidJvmMain/kotlin/ui/components/ListComponents.kt).
Features supply content and actions. The [Android host](../../../client/android/README.md)
owns system insets.

## Android picker lifecycle

[MainActivity](../../../client/android/src/main/kotlin/MainActivity.kt) registers `AndroidImagePicker` followed by `AvatarImagePicker` in `onCreate`, before the activity reaches STARTED. Repeat the same order on recreation so activity result registrations remain aligned. Each feature wrapper owns a separate [AndroidContentImagePicker](src/androidMain/kotlin/utils/AndroidContentImagePicker.kt) instance, including its own launcher and pending result. A host integrating these features must register both wrappers under the same lifecycle and ordering contract.

Each picker accepts one request at a time. Cancelling the waiting coroutine
keeps its slot occupied until the native callback arrives, preventing delivery
to a later request. Activity destruction clears only its own launcher. A non-configuration
destruction also resolves the pending request, while recreation preserves it.
Content copies use the application context and run on the IO dispatcher. Failed
partial copies and copies abandoned by cancellation are deleted. Successfully
returned cache files remain available to the caller. Run
`./gradlew :wishlist.features.ui.users:testDebugUnitTest` for
[picker tests](../../ui/users/src/androidUnitTest/kotlin/utils/AndroidContentImagePickerTest.kt).

## Editor write boundary

[attemptEditorWrite](src/commonMain/kotlin/utils/AttemptEditorWrite.kt) wraps only
the owner and admin wishlist and item mutations. It returns false for ordinary
failures and for browser Kotlin errors with a cause, including Ktor-wrapped
fetch rejections. Cancellation, cause-free Kotlin errors, and Kotlin errors
outside the browser propagate. The browser classification can also catch an
unrelated caused error. A retry after an uncertain remote commit is not
guaranteed idempotent. Navigation remains outside the boundary.

## Web admin wishlist styles

The Web stylesheet owns `adminWishlists` and `adminWishlistRow` styles scoped to
the admin wishlist screen. They provide compact header layout, wrapping titles,
owner pill placement and button interaction states. The admin view renders
ViewModel state and delegates selection and creation to the ViewModel. See the [admin panel guide](../../ui/adminPanel/README.md).

Run `./gradlew :wishlist.features.ui.adminPanel:jsBrowserTest` for client unit
checks and `./gradlew browserTest` for the served Web scenario. See the
[browser test guide](../../../browserTests/README.md) for prerequisites and artifacts.
