# Feature: UI / ServerUrl

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This UI scenario owns the Desktop and Android server address editor. It uses the
shared Auth client storage and delegates application navigation to the client.
It has no server routes. [Auth storage ownership](../../auth/README.md#architecture-notes)

Desktop opens setup when storage is empty and reopens it from the top bar.
Android seeds setup above the scaffold before first use. Choose
[More → Server](../sidebar/README.md#android-navigation) to reopen it.
[Desktop host](../../../client/src/jvmMain/kotlin/ClientJVMPlugin.kt) · [Android host](../../../client/android/src/main/kotlin/ClientAndroidPlugin.kt) · [Client navigation](../../../client/src/commonMain/kotlin/ClientPlugin.kt)

Web does not register this editor. Auth storage defaults to the serving origin
when no address is stored. Desktop preferences and Android shared preferences
return null when no address is stored. [Auth storage details](../../auth/README.md#architecture-notes)

## Routes

None. This module provides client UI and makes no endpoint of its own.

## Models

`ServerUrlViewConfig` is the empty serializable screen configuration.
`ServerUrlModel` exposes suspend reads and writes. `DefaultServerUrlModel`
wraps `ServerUrlStorage`, converts null or blank writes to null, and passes a
nonblank argument through without trimming. `ServerUrlViewInteractor` delegates
the post-save action to the client. [Model implementation](src/commonMain/kotlin/ui/DefaultServerUrlModel.kt) · [Interactor](src/commonMain/kotlin/ui/ServerUrlViewInteractor.kt)

## Architecture Notes

The ViewModel prefills the saved address and reserves a single nonblank,
trimmed submission after initialization. Desktop writes it and calls `onSaved`.
Android's [policy](../../../client/android/src/main/kotlin/AndroidServerUrlEditPolicy.kt)
locks edits while signed in or busy. Log out successfully before switching.
The policy checks HTTP(S), a host, no embedded credentials and no whitespace.
New bare addresses default to HTTPS. Stored legacy bare addresses are compared
using their effective HTTP fallback, so resaving a bare value switches it to
HTTPS. Explicit HTTP is accepted only where Android network security policy
permits cleartext. It compares normalized addresses including host case and
trailing slashes. Saving does not verify connectivity or certificate trust.

Cancel or Back with an existing address and no pending save dismisses the editor.
An equivalent save also resumes the prior screen without writing. Invalid input
or a failed write leaves the draft for retry. For a changed address the
[session guard](../../auth/client/README.md#android-session-and-address-changes)
rechecks storage before a non-cancellable write and [client reset](../../../client/README.md#architecture-notes).
A callback failure cannot undo a completed write. [ViewModel](src/commonMain/kotlin/ui/ServerUrlViewModel.kt)

The common plugin registers a node-parameterized ViewModel factory, the model
singleton and the configuration serializer. Desktop and Android register their
own view factories. Their views observe the same state and forward edits and
Save actions. Desktop uses Compose Material and Android uses Material 3. Both
disable the field while loading and use a URI keyboard. The module depends on
Common Client and Auth Client. [Plugin](src/commonMain/kotlin/Plugin.kt) · [Build configuration](build.gradle) · [Desktop view](src/jvmMain/kotlin/ui/ServerUrlView.kt) · [Android view](src/androidMain/kotlin/ui/ServerUrlView.kt)

## Verification

Run `./gradlew :wishlist.features.ui.serverUrl:jvmTest` for the focused common
model and ViewModel tests. The ViewModel tests cover blank submission, prefill,
trimmed saves, ordering, failure, retry and cancellation. Platform builds and
served browser checks have a broader but different scope. [Model tests](src/commonTest/kotlin/ui/ServerUrlModelTest.kt) · [ViewModel tests](src/commonTest/kotlin/ui/ServerUrlViewModelTest.kt) · [Project verification](../../../README.md#verification-commands-and-evidence)
