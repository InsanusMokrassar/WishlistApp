# Feature: Served Web browser tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This module owns Playwright checks against the Web bundle served by a disposable Ktor server. The suite includes the owner wishlist index at compact and desktop widths, including navigation, creation and keyboard access. The public `/user/<id>/wishlists` route opens the separate All Items overview. See the [wishlist UI guide](../features/ui/wishlist/README.md) for screen behavior.

## Architecture Notes

The root `browserTest` task builds the Web bundle, provisions the pinned Chromium and starts isolated server state. Tests and response classifiers live under `src/test`. Initial desktop root login waits for the visible Register control, indicating guest configuration is ready. The responsive shell check waits for tracked requests to settle before entering its viewport-width loop. For gate configuration and artifact handling, see the [served Web browser guide](../README.md#served-web-browser-verification).

## Verification

Run `./gradlew browserTest` from the repository root. Follow the [environment and verification guide](../README.md#development-and-test-environment) for prerequisites and failure artifacts.

Before copying a public item, [`responsiveItemCopyPicker`](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt) checks [reservation controls](../features/ui/booking/README.md#screens) at 320, 375 and 1280 CSS pixels. Owners and guests see no reservation controls. A signed-in visitor reserves and cancels by touch on phones or Enter on desktop. The test checks focus, disabled actions while requests are pending, one request per action, persistence after reload and anonymous status for another visitor.

The test checks alignment and bounds against the surrounding fields and saves `free-<width>.png`, `mine-<width>.png` and `other-<width>.png` under `browserTests/build/artifacts/<invocation>/reservation/`.
