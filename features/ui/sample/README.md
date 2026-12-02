# Feature: UI / Sample

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The Sample UI is a registered reference view and MVVM scaffold. It displays text from the [Sample feature](../../sample/README.md) and server status from the common echo capability. Stock clients start the main scaffold: Desktop and Android default to users, while Web defaults to wishlists. Sample is not the startup root.

## Routes

This client-only module defines no server routes. The [Sample feature guide](../../sample/README.md#routes) owns the authenticated text endpoint.

## Models

| Type | Description |
|------|-------------|
| `SampleViewConfig` | Empty serializable identifier for the reference view. |
| `SampleModel` | Provides a suspending text fetch and a flow of nullable server status strings. |
| `SampleViewModel` | Exposes `textState`, initially `Loading...`, for the platform view. |

## Architecture Notes

- The common plugin registers the configuration serializer for `Any` and `ViewConfig`, a node-parameterized ViewModel factory, and a `SampleModel` singleton backed by `DefaultSampleModel`. Platform plugins register typed view factories.
- The ViewModel fetches the sample text once before collecting status. Until the first status emission it displays `Loading...`; a failed initial fetch leaves that state and does not start status collection. Each emission displays the fetched text followed by two newlines and ` - Server status answer: ` plus the status, including literal `null`. A private formatter owns this presentation string.
- `DefaultSampleModel` delegates the text request to the Sample client and polls the common echo client immediately and then one second after each emission. An echo failure is logged and emits null; later polls continue.
- Android, Desktop and Web render the collected state using Material 3 Text, Material Text and Compose DOM Text respectively. The Web view treats the result as text. No Sample-specific interactor is required.
- The module depends on the common client and Sample client. The owning [Sample guide](../../sample/README.md) describes endpoint, authentication and startup context.

## Verification

Run the focused model and ViewModel tests from the repository root:

```sh
./gradlew :wishlist.features.ui.sample:jvmTest
```

The [project verification guidance](../../../README.md#verification-commands-and-evidence) covers wider build and browser checks. The served browser smoke exercises stock startup, not direct Sample rendering.
