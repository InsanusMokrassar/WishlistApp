# Feature: UI / ServerUrl

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This UI scenario owns the Desktop and Android server address editor. It uses the
shared Auth client storage and delegates application navigation to the client.
It has no server routes. [Auth storage ownership](../../auth/README.md#architecture-notes)

On native clients, the host watches the navigation subtree. When a scaffold
exists, the stored address is null and the scaffold chain has no editor, the
host pushes the editor on that chain. A saved address bypasses that push. The
client also allows reopening the editor from the top bar. After a successful
save, the client ensures a scaffold exists on the root stack and removes editor
nodes from the subtree. The native journey is currently unmodeled in the shared
navigation graph. [Desktop host](../../../client/src/jvmMain/kotlin/ClientJVMPlugin.kt) · [Android host](../../../client/android/src/main/kotlin/ClientAndroidPlugin.kt) · [Client navigation](../../../client/src/commonMain/kotlin/ClientPlugin.kt)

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

The ViewModel initially exposes empty input and a disabled Save action. It reads
storage asynchronously and prefills the field verbatim, using an empty string
for null. Edits remain untrimmed in the field. Save is enabled for nonblank
input when no save is loading. The save worker snapshots the input when it
runs, rejects blank input, trims an accepted value and writes it before calling
the interactor. Loading is cleared after the write and callback, including on
failure or cancellation. A failed write does not invoke the callback. A failed
callback does not undo the completed write. [ViewModel](src/commonMain/kotlin/ui/ServerUrlViewModel.kt)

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
