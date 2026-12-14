# Feature: Auth Client

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Configured Auth and password-change transports, platform storage and client dependency bindings.

## Routes

See the [Auth route table](../README.md#routes).

## Models

See the [shared Auth models](../README.md#models).

## Architecture Notes

The shared plugin binds the Auth and password-change features to Ktor transports. JS installs the serving-origin completion URL. Native clients use the configured server. [Destination and isolation details](../README.md#route-ownership-and-client-destinations)

The JS binding test resolves production DI in browser and Node. The transport tests exercise request behavior. [Binding test](src/jsTest/kotlin/PasswordChangeCompletionUrlBindingTest.kt) · [Transport tests](src/commonTest/kotlin/KtorPasswordChangeFeatureTest.kt)

## Android session and address changes

The Android host binds [AuthServerSwitch](src/commonMain/kotlin/AuthServerSwitch.kt).
It counts pending credential operations, including nested refresh, and admits
a server change only when idle, signed out and storage is empty. New auth
operations cannot start during the switch. Android opts into strict HTTP
status handling for logout in [KtorAuthFeature](src/commonMain/kotlin/KtorAuthFeature.kt).
The service clears credentials after successful completion. Web and Desktop
retain the default response policy.

[AuthFeatureService.refresh](src/commonMain/kotlin/AuthFeatureService.kt)
returns without writing on a missing result. [Bearer refresh](src/commonMain/kotlin/configurators/BearerAuthHttpClientConfigurator.kt)
can store null on failure. Guarded refresh writes require the original refresh
token to remain current. A refused write returns null. Hosts without the
guard write directly.

Run `./gradlew :wishlist.features.auth.client:jvmTest` for response policy,
credential races and storage checks.
