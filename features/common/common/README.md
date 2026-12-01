# Feature: Common shared module

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This multiplatform module owns shared models and utilities used across features. See the [Common feature guide](../README.md) for shared behavior and dependency constraints.

## Routes

The Common server exposes the echo endpoint described in the [Common feature guide](../README.md#routes).

## Models

[`Amount`](src/commonMain/kotlin/models/Amount.kt) is the shared fixed-point model. Its representation and arithmetic constraints are described in the [Common feature guide](../README.md#architecture-notes).

## Architecture Notes

The module targets JVM, JS, and Android through the shared multiplatform configuration. Its [build descriptor](build.gradle) declares dependencies. It owns the model and arithmetic. Consuming features own transport and persistence choices.

Run the shared model tests from the repository root.

```sh
./gradlew --console=plain \
  :wishlist.features.common.common:jvmTest \
  :wishlist.features.common.common:jsNodeTest \
  :wishlist.features.common.common:jsBrowserTest \
  :wishlist.features.common.common:testDebugUnitTest \
  :wishlist.features.common.common:testReleaseUnitTest
```

See the [repository verification guide](../../../README.md#verification-commands-and-evidence) for the full build and platform requirements. [Amount tests](src/commonTest/kotlin/models/AmountTests.kt) cover the shared model.
