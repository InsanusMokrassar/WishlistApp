# Feature: Served Web browser tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This module owns Playwright checks against the Web bundle served by a disposable Ktor server. The suite includes the owner wishlist index at compact and desktop widths, including navigation, creation and keyboard access. The public `/user/<id>/wishlists` route opens the separate All Items overview. See the [wishlist UI guide](../features/ui/wishlist/README.md) for screen behavior.

The continuous item-editor journey checks creation and editing at 320, 375 and 1280 CSS pixels. It covers attachments, confirmations, price preview and persistence, and owner controls. At 320 CSS pixels, it also checks that a signed-in visitor sees Copy and Reserve actions and no Edit button.

The `responsiveAdminDashboard` scenario covers the admin wishlist list at 320,
375 and 1280 CSS pixels, including loading, empty and populated states, title and owner
layout, mouse and keyboard selection, creation, cancellation and return.

The admin wishlist detail fixture exercises the loading, empty and populated views, management actions, and retry after a failed deletion. See the [admin UI guide](../features/ui/adminPanel/README.md#architecture-notes).

The admin user editor tests cover create and edit, responsive actions, confirmation, pending saves and retry at compact and desktop widths. The fixture creates an isolated browser context for each journey.

## Architecture Notes

The root `browserTest` task builds the Web bundle, provisions the pinned Chromium and starts isolated server state. Tests and response classifiers live under `src/test`. Initial desktop root login waits for the visible Register control, indicating guest configuration is ready. The responsive shell check waits for tracked requests to settle before entering its viewport-width loop. For gate configuration and artifact handling, see the [served Web browser guide](../README.md#served-web-browser-verification).

## Verification

Run `./gradlew browserTest` from the repository root. Follow the [environment and verification guide](../README.md#development-and-test-environment) for prerequisites and failure artifacts.

[`adminWishlistEditor`](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
checks the [Web wishlist editor](../features/ui/adminPanel/README.md#web-wishlist-editor)
at 320, 375 and 1280 CSS pixels. It distinguishes similar long usernames by ID,
checks keyboard selection and clearing, and pauses creation to verify disabled
controls. At each width it sends one POST and one PUT to the disposable server,
reopens the editor to verify the trimmed titles and owner, and checks cancellation,
discard and clean Back. Compact checks also measure Save against the title field
and bottom navigation. Create, expanded picker, edit and discard screenshots appear
under `browserTests/build/artifacts/<invocation>/admin-wishlist-editor/`.

[ServedWebSmokeTest.reservedCards](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt) enters [Reserved](../features/ui/booking/README.md#reserved-on-web) through signed-in navigation at 320, 375 and 1280 px. It delays and fulfills `myPresentsBooks` with synthetic responses to check loading, empty and populated states. The fixture tests rendering and leaves server authorization outside its scope.

At both mobile widths the test checks header alignment, optional fields, long unbroken text and clearance above navigation after scrolling. At 1280 px it checks the grid and body price, then resizes to 760 px and verifies the compact layout without another list request. Screenshots appear under `reserved/` in the run’s artifact directory.

Before copying a public item, [`responsiveItemCopyPicker`](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt) checks [reservation controls](../features/ui/booking/README.md#screens) at 320, 375 and 1280 CSS pixels. Owners and guests see no reservation controls. A signed-in visitor reserves and cancels by touch on phones or Enter on desktop. The test checks focus, disabled actions while requests are pending, one request per action, persistence after reload and anonymous status for another visitor.

The test checks alignment and bounds against the surrounding fields and saves `free-<width>.png`, `mine-<width>.png` and `other-<width>.png` under `browserTests/build/artifacts/<invocation>/reservation/`.

## Wishlist editor

[ServedWebSmokeTest.responsiveWishlistEditor](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
registers a disposable owner and exercises the [editor scenario](../docs/acceptance/features/wishlist-editor.md)
at 320, 375 and 1280 CSS pixels. Inspect create, edit, discard and delete
captures under `browserTests/build/artifacts/<invocation>/wishlist-editor/`.
The test intercepts one delete with HTTP 300 to exercise the client's false
result, reopens the surviving detail and retries against the real server.
The owner and admin wishlist and item editors also exercise refused creates and
one-shot fetch rejection before dispatch on edit. The draft and alert remain,
then keyboard retry persists the edit. This does not establish idempotency after
a remote commit. Server authorization requires separate verification.

## Admin wishlist item editor

[`responsiveAdminWishlistItemEditor`](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
uses the [admin editor](../features/ui/adminPanel/README.md#wishlist-item-editor)
on another synthetic user's wishlist at 320, 375 and 1280 CSS pixels. It pauses
each write to check disabled controls, then forwards it to Ktor. Each Save sends
one POST to create or one PUT for the same item ID. Reopening checks title,
description, price and currency. The test verifies `1249.95` exactly. At 320 px
it also checks that a fraction with 63 zeros followed by 1 reopens as `0` and
`2147483648` reopens as `2147483647`.

The test checks blank titles, Cancel retaining edits, discard without writes and
draft retention across 760 and 761 px. At both mobile widths it checks keyboard
access to the docked buttons at 400 px tall. Screenshots appear under
`browserTests/build/artifacts/<invocation>/admin-item-editor/`.
