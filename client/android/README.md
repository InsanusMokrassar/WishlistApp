# Android application

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

`:wishlist.client.android` packages the [application client](../README.md).
[MainActivity](src/main/kotlin/MainActivity.kt) starts Koin once per process,
observes the asynchronous drawing block and registers the [image pickers](../../features/common/client/README.md#android-picker-lifecycle)
on every creation. Application context and resources outlive the Activity.
The [manifest](src/main/AndroidManifest.xml) grants Internet access and requests
keyboard resizing. The themed host applies safe drawing insets once.

## Routes and models

[ClientAndroidPlugin](src/main/kotlin/ClientAndroidPlugin.kt) seeds one in-memory
scaffold. Without an address, [setup](../../features/ui/serverUrl/README.md)
covers it before the directory mounts. The [phone navigation](../../features/ui/sidebar/README.md#android-navigation)
uses the existing slot IDs. Recreation reattaches the live root and drafts.
Process restart reads stored settings and credentials and starts a fresh stack.

## Architecture notes

The host binds [AuthServerSwitch](../../features/auth/client/README.md) and
[AndroidServerUrlEditPolicy](src/main/kotlin/AndroidServerUrlEditPolicy.kt).
Use a reachable HTTPS base URL. A newly entered address without a scheme is
saved as HTTPS. A legacy stored bare address still resolves as HTTP. Resaving
it without a scheme switches it to HTTPS. Explicit HTTP is accepted only when
Android network security policy permits cleartext for that host. The stock
app does not opt into cleartext. Saving an address does not test connectivity
or trust of its certificate.

## Verification

Follow [setup and installation](../../README.md#running-the-android-client).
Run `./gradlew :wishlist.client.android:testDebugUnitTest :wishlist.client.android:assembleDebug`
for [recreation](src/test/kotlin/MainActivityRecreationTest.kt) and packaging.
On compact and wider phones, rotate with a draft open, scroll with the keyboard,
check Back and discard, then verify logout, Server and a cold restart.

For guest Browse, use a trusted test server on 443 with synthetic users. Start
with cleared test data separately for a bare hostname and an HTTPS URL without
a port. After each Save, verify an anonymous `GET /api/users/getAll` on 443
and a selectable name. Force-stop and relaunch with preferences intact and
repeat. An [explicit port](../../features/auth/client/README.md#server-url-resolution)
exercises a different case. Also check empty success, failure, Retry and
avatar fallback. The [Android conformance record](../../docs/acceptance/features/android-client.md#conformance)
distinguishes the stock APK from checks with test-only trust and a proxy.
