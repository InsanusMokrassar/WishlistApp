# Served Web browser tests

This JVM test module owns the Playwright browser suite and response classifier
tests. It depends on Playwright and JUnit. The root `browserTest` task builds the
Web bundle, provisions managed Chromium, and runs the application with an isolated
loopback server. No separate application configuration is required.

Run `./gradlew browserTest` from the repository root. The
[root verification guide](../README.md#served-web-browser-verification) describes
Linux prerequisites, headed mode, browser caching and failure artifacts. The
`responsiveAdminDashboard` scenario covers the admin wishlist list at 320,
375 and 1280 CSS pixels, including loading, empty and populated states, title and owner
layout, mouse and keyboard selection, creation, cancellation and return.
