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
