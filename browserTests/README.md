# Feature: Browser Tests

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The served Chromium suite exercises the built Web application against an isolated local server. The module also tests browser response classification. The continuous item-editor journey covers responsive create and edit, attachments, confirmations, price preview and persistence, and owner and visitor controls.

## Verification

Run `./gradlew browserTest` from the repository root. The [root verification guide](../README.md#served-web-browser-verification) documents prerequisites, isolation, artifacts, diagnostics and the suite coverage.
