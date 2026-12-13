# Served Web tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Run `./gradlew browserTest` from the repository root. The JVM suite uses
JUnit Jupiter and Playwright to exercise the development Web bundle served
by Ktor with disposable SQLite data. See [browser setup, diagnostics and cleanup](../README.md#served-web-browser-verification)
for Chromium prerequisites, headed mode and failure artifacts.

## Wishlist editor

[ServedWebSmokeTest.responsiveWishlistEditor](src/test/kotlin/dev/inmo/wishlist/browser/ServedWebSmokeTest.kt)
registers a disposable owner and exercises the [editor scenario](../docs/acceptance/features/wishlist-editor.md)
at 320, 375 and 1280 CSS pixels. Inspect create, edit, discard and delete
captures under `browserTests/build/artifacts/<invocation>/wishlist-editor/`.
The test intercepts one delete with HTTP 300 to exercise the client's false
result, reopens the surviving detail and retries against the real server.
Server authorization requires separate verification.
