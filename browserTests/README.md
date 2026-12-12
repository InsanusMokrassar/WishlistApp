# Feature: Served Web browser tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This module owns Playwright checks against the Web bundle served by a disposable Ktor server. The suite includes the owner wishlist index at compact and desktop widths, including navigation, creation and keyboard access. The public `/user/<id>/wishlists` route opens the separate All Items overview. See the [wishlist UI guide](../features/ui/wishlist/README.md) for screen behavior.

## Architecture Notes

The root `browserTest` task builds the Web bundle, provisions the pinned Chromium and starts isolated server state. Tests and response classifiers live under `src/test`. For gate configuration and artifact handling, see the [served Web browser guide](../README.md#served-web-browser-verification).

## Verification

Run `./gradlew browserTest` from the repository root. Follow the [environment and verification guide](../README.md#development-and-test-environment) for prerequisites and failure artifacts.
