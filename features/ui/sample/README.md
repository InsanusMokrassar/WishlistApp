# Feature: UI / Sample

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The Sample UI is a registered MVVM reference view. It displays text from the Sample feature and server status from the common echo capability. Stock clients start the main scaffold. Desktop and Android open users by default, and Web opens wishlists. [Sample feature](../../sample/README.md)

## Routes

The client-only view fetches text from the Sample feature's authenticated endpoint. [Sample routes](../../sample/README.md#routes)

## Models

| Type | Description |
|------|-------------|
| `SampleViewConfig` | Empty serializable identifier for the reference view. |
| `SampleModel` | Provides a suspending text fetch and a flow of nullable server status strings. |
| `SampleViewModel` | Exposes `textState`, initially `Loading...`, for the platform view. |

## Architecture Notes

- The common plugin registers the configuration serializer for `Any` and `ViewConfig`, a node-parameterized ViewModel factory, and a `SampleModel` singleton backed by `DefaultSampleModel`. Platform plugins register typed view factories.
- The ViewModel fetches the sample text once before collecting status. It displays `Loading...` until the first status emission and retains that state if the initial fetch fails. The private formatter combines the fetched text, two newlines, ` - Server status answer: ` and the status, including literal `null`.
- `DefaultSampleModel` delegates the text request to the Sample client. It polls the common echo client immediately and again one second after each emission. It logs an echo failure, emits null and continues polling.
- Android, Desktop and Web render the collected state using Material 3 Text, Material Text and Compose DOM Text respectively. The Web view displays the result as plain text. Data flows through the model and ViewModel to each renderer.
- The module depends on the common client and Sample client. [Sample endpoint, authentication and startup guide](../../sample/README.md)

## Verification

Run `./gradlew :wishlist.features.ui.sample:jvmTest` from the repository root for the focused model and ViewModel tests. The served Chromium smoke checks stock startup. The Android API 35 Robolectric fixture mounts the registered Sample view, recreates the activity and checks the text after remounting. [Project verification guide](../../../README.md#verification-commands-and-evidence)
