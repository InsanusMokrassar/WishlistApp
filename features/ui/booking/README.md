# Feature: UI / Booking

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Client-only UI scenario for gift booking, extracted from `features/ui/wishlist` (issue #29, PR #31). Wraps `features/booking/client` via `BookingModel`. Web (JS) views rebuilt to Calm Studio markup; JVM uses Material v2; Android uses Material3. Android shares the localized Reserved labels with Web.

## Screens

| Screen | ViewConfig | ViewModel | Description |
|--------|-----------|-----------|-------------|
| Book item (view A) | `BookingViewConfig(itemId, wishlistId)` | `BookingViewModel` | Inline on item detail. A null state shows no controls. `Free` offers “Reserve this gift”. `BookedByMe` pairs “Reserved by you” with “Cancel reservation”. `Booked` shows only “Reserved by someone”, keeping the booker anonymous. |
| My presents (view B) | `MyPresentsBooksViewConfig()` | `MyPresentsBooksViewModel` | Lists only the signed-in caller’s bookings. `SidebarViewInteractor.onSelectReserved` opens the section through `client/ClientPlugin`. The Web sidebar badge shows `BookingModel.myPresentsBooks().size`. |

### Android reservations

On a loaded item, the [wishlist host](../wishlist/README.md#android-collections-and-editors)
mounts [BookingView](src/androidMain/kotlin/ui/BookingView.kt) only for a signed-in
non-owner with a known parent. Reserve a free item or cancel your own booking.
A different visitor sees anonymous occupancy without cancellation.

**Saved** opens [Reserved](src/androidMain/kotlin/ui/MyPresentsBooksView.kt).
The privacy message remains visible while loading replaces previous results.
Empty guidance or read-only cards follow. To verify, reserve as a visitor,
reopen Saved, check anonymity as another user and cancel from the booker's
item detail. Confirm removal on the next visit to Saved.

### Reserved on Web

Open **Saved** in compact navigation or **Reserved** in the desktop sidebar. [MyPresentsBooksView](src/jsMain/kotlin/ui/MyPresentsBooksView.kt) keeps the heading and privacy message visible while loading and hides previous results. An empty list shows a bookmark and an explanation. Each reserved gift gets one read-only card.

At widths up to and including 760 px, cards stack in one column. A tinted header pairs the green reservation flag with the approximate price when available. The price includes nonblank units and a quantity when greater than one. The title and optional description wrap across the full card width, including unbroken text. Wider screens use the standard grid with prices in the card body. Scoped styles reposition the same fields on resize without another list request.

## Models

| Type | Description |
|------|-------------|
| `BookingModel` | Interface wrapping `features/booking/client` `BookingFeature`; methods `getBookingState(itemId)`, `bookItem(itemId)` → `BookingFeature.tryBook`, `cancelBooking(itemId)` → `BookingFeature.cancelBooking`, `myPresentsBooks(): List<BookingFeatureItem>`. `DefaultBookingModel` receives `BookingFeature` privately and is registered as an interface `single` in the feature's common `Plugin.kt`. |
| `MyPresentsBooksViewInteractor` | `suspend fun onSelectReserved(config)` wires view B to sidebar "Reserved" entry; impl in `client/ClientPlugin`. |

> `BookingViewInteractor` was REMOVED: view A is embedded inline with no back navigation, so `BookingViewModel` takes only `(node, model)` and the `client/ClientPlugin` binding is gone.

## Action behavior and verification

`BookingViewModel` reads the configured item on initial subscription and on resume. `onBook` and `onCancelBooking` call their respective `BookingModel` mutations through one private action sequence. Each mutation and subsequent read has its own loading interval. Any normal mutation return, including `false`, triggers a refresh. A thrown or cancelled mutation clears loading and skips the refresh. A failed refresh clears loading and retains the previous state. The views disable their action controls while loading. The ViewModel accepts each dispatch, and the Web view shows its toast immediately after dispatch.

Run `./gradlew :wishlist.features.ui.booking:jvmTest` from the repository root to exercise action ordering, item IDs, loading, failures, cancellation, resume and hidden state. The [served Web tests](../../../browserTests/README.md#verification) cover Reserved navigation and responsive cards. The served browser test `responsiveItemDetail` checks reservation, cancellation and the absence of item booking state requests for guests and owners. The [item-copy fixture](../../../browserTests/README.md#verification) also checks the responsive booking row and state persistence. A separate Robolectric fixture checks the registered Android booking control and remounts the selected item after recreating the test activity. [ViewModel tests](src/commonTest/kotlin/ui/BookingViewModelTest.kt) · [Project verification guide](../../../README.md#verification-commands-and-evidence)

## Architecture Notes

- On Web, [BookingView](src/jsMain/kotlin/ui/BookingView.kt) groups the controls inside the item action bar. Through 760 CSS pixels, the group spans the available width. The status and Cancel button share one vertically centered row with at least 8 px between them. Buttons are at least 44 px tall and the status pill at least 28 px. Long labels can wrap. On wider screens, [BookingViewStylesheet](src/jsMain/kotlin/ui/BookingViewStylesheet.kt) uses `display: contents` so the action bar lays out the controls directly.
- View B (`MyPresentsBooksView`) is now a primary sidebar section; renders `.content-inner` + `.pagehead` shell + `.grid` card layout (web-only Calm Studio).
- The server booking feature owns authorization, privacy, persistence and other booking business rules. The views render `BookingState` and forward user intents. The wishlist UI owns the inline provider and host. [Booking feature](../../booking/README.md#architecture-notes) · [Wishlist UI](../wishlist/README.md#architecture-notes)
- The [Web item host](../wishlist/README.md#web-item-detail) mounts View A only for signed-in non-owners. On every platform, View A hides the controls when `bookingState` is null.
- `BookingViewModel` / `MyPresentsBooksViewModel` are Koin `factory` registrations; both views registered as `NavigationNodeFactory.Typed` in each platform plugin (`JSPlugin`, `JVMPlugin`, `AndroidPlugin`).
- Web (JS) views use Calm Studio markup (`.btn`, `.pill`, `.card`, `.reserved-flag`, `.content-inner`, `.grid`). Android uses Material 3 cards.
- Localized strings live in `BookingStrings` (EN + RU). Web and Android presentation strings (reserveGiftButton, cancelReservationButton, reservedByYouLabel, reservedBySomeoneLabel, reservedTitle, reservedSubline, reservedEmptyTitle, reservedEmptyBody, reservedFlag) kept separate from Material strings.
- Privacy: owner-hidden / booker-anonymous rules server-enforced in `features/booking`. Owners see only THAT item is reserved (item card marker + count), never WHO. Reserved section lists only caller's own bookings.
- **Feature Interface Return Model Rule:** `BookingModel.myPresentsBooks()` and `MyPresentsBooksViewModel.presentsState` now hold `BookingFeatureItem` (from `booking.common.models`) instead of `RegisteredWishlistItem`, per `agents/CODING.md`'s Feature Interface Return Model Rule — `BookingFeature.myPresentsBooks` (client) and `BookingService.myPresentsBooks` (server) were retyped to match. `MyPresentsBooksView`'s `ReservedCard(item: BookingFeatureItem)` field access is unchanged since the new model mirrors `RegisteredWishlistItem`'s display fields.
