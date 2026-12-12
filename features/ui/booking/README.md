# Feature: UI / Booking

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Client-only UI scenario for gift booking, extracted from `features/ui/wishlist` (issue #29, PR #31). Wraps `features/booking/client` via `BookingModel`. Web (JS) views rebuilt to Calm Studio markup; JVM uses Material v2; Android uses Material3. New Calm-Studio-only string resources in `BookingStrings` keep existing Material copy untouched.

## Screens

| Screen | ViewConfig | ViewModel | Description |
|--------|-----------|-----------|-------------|
| Book item (view A) | `BookingViewConfig(itemId, wishlistId)` | `BookingViewModel` | **Compact, embedded-inline** gift-reservation control rendered as `.btn` / `.pill` siblings in the wishlist item screen's `.actbar`. Renders only when `BookingViewModel.bookingState` is non-null; server hides state for item owner and anonymous (rule 3 / authorized-only), so those callers see nothing. States (sealed `BookingState`): `Free` → primary ".btn" with "Reserve this gift" copy; `BookedByMe` → green `.pill` "Reserved by you" + ".btn" "Cancel reservation"; `Booked` → green `.pill` "Reserved by someone" (no booker identity exposed). This is the config returned by the booking `WishlistAdditionalConfigsProvider` from the wishlist item screen. |
| My presents (view B) | `MyPresentsBooksViewConfig()` | `MyPresentsBooksViewModel` | **Reserved items section** — lists every wishlist item the caller has booked (the presents the caller plans to make). Reachable via sidebar primary "Reserved" entry; wired through `SidebarViewInteractor.onSelectReserved` → `MyPresentsBooksViewConfig` (bound in `client/ClientPlugin`). Sidebar shows live reserved-count badge sourced from `BookingModel.myPresentsBooks().size`. Web view renders `.content-inner` + `.pagehead` (title + subline) over `.grid` of `.card`s, each bearing `.reserved-flag` in Calm Studio green; empty state displays `CalmIcons.bookmark` glyph. Dropped in-content back button (now primary sidebar section). Exposes only caller's own bookings; no other user identity leaked. |

## Models

| Type | Description |
|------|-------------|
| `BookingModel` | Interface wrapping `features/booking/client` `BookingFeature`; methods `getBookingState(itemId)`, `bookItem(itemId)` → `BookingFeature.tryBook`, `cancelBooking(itemId)` → `BookingFeature.cancelBooking`, `myPresentsBooks(): List<BookingFeatureItem>`. `DefaultBookingModel` receives `BookingFeature` privately and is registered as an interface `single` in the feature's common `Plugin.kt`. |
| `MyPresentsBooksViewInteractor` | `suspend fun onSelectReserved(config)` wires view B to sidebar "Reserved" entry; impl in `client/ClientPlugin`. |

> `BookingViewInteractor` was REMOVED: view A is embedded inline with no back navigation, so `BookingViewModel` takes only `(node, model)` and the `client/ClientPlugin` binding is gone.

## Action behavior and verification

`BookingViewModel` reads the configured item on initial subscription and on resume. `onBook` and `onCancelBooking` call their respective `BookingModel` mutations through one private action sequence. Each mutation and subsequent read has its own loading interval. Any normal mutation return, including `false`, triggers a refresh. A thrown or cancelled mutation clears loading and skips the refresh. A failed refresh clears loading and retains the previous state. The views disable their action controls while loading. The ViewModel accepts each dispatch, and the Web view shows its toast immediately after dispatch.

Run `./gradlew :wishlist.features.ui.booking:jvmTest` from the repository root to exercise action ordering, item IDs, loading, failures, cancellation, resume and hidden state. The project browser smoke covers application startup and authentication. A separate Robolectric fixture checks the registered Android booking control and remounts the selected item after recreating the test activity. [ViewModel tests](src/commonTest/kotlin/ui/BookingViewModelTest.kt) · [Project verification guide](../../../README.md#verification-commands-and-evidence)

## Architecture Notes

- View A (`BookingView`) is compact and embedded inline — renders `.btn` / `.pill` as `.actbar` flex siblings; owns NO top-bar title and NO back button. View B (`MyPresentsBooksView`) is now a primary sidebar section; renders `.content-inner` + `.pagehead` shell + `.grid` card layout (web-only Calm Studio).
- The server booking feature owns authorization, privacy, persistence and other booking business rules. The views render `BookingState` and forward user intents. The wishlist UI owns the inline provider and host. [Booking feature](../../booking/README.md#architecture-notes) · [Wishlist UI](../wishlist/README.md#architecture-notes)
- On Web, the wishlist item host mounts the booking provider only after the parent wishlist resolves and the caller is an authenticated non-owner. Other providers are unaffected. [Wishlist UI](../wishlist/README.md#architecture-notes)
- View A self-gates: when server hides booking state (owner / anonymous) `bookingState` is `null` and view renders nothing (defense-in-depth on top of server gate).
- `BookingViewModel` / `MyPresentsBooksViewModel` are Koin `factory` registrations; both views registered as `NavigationNodeFactory.Typed` in each platform plugin (`JSPlugin`, `JVMPlugin`, `AndroidPlugin`).
- Web (JS) views use Calm Studio markup (`.btn`, `.pill`, `.card`, `.reserved-flag`, `.content-inner`, `.grid`). JVM and Android views unchanged; Material v2 and Material3 copy untouched.
- Localized strings live in `BookingStrings` (EN + RU). Calm-Studio-only strings (reserveGiftButton, cancelReservationButton, reservedByYouLabel, reservedBySomeoneLabel, reservedTitle, reservedSubline, reservedEmptyTitle, reservedEmptyBody, reservedFlag) kept separate from Material strings.
- Privacy: owner-hidden / booker-anonymous rules server-enforced in `features/booking`. Owners see only THAT item is reserved (item card marker + count), never WHO. Reserved section lists only caller's own bookings.
- **Feature Interface Return Model Rule:** `BookingModel.myPresentsBooks()` and `MyPresentsBooksViewModel.presentsState` now hold `BookingFeatureItem` (from `booking.common.models`) instead of `RegisteredWishlistItem`, per `agents/CODING.md`'s Feature Interface Return Model Rule — `BookingFeature.myPresentsBooks` (client) and `BookingService.myPresentsBooks` (server) were retyped to match. `MyPresentsBooksView`'s `ReservedCard(item: BookingFeatureItem)` field access is unchanged since the new model mirrors `RegisteredWishlistItem`'s display fields.
