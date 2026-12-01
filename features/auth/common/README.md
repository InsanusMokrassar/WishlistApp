# Feature: Auth Common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Shared Auth contracts, route constants, models and password approval link validation.

## Routes

See the [Auth route table](../README.md#routes).

## Models

See the [shared Auth models](../README.md#models).

## Architecture Notes

`AuthConstants` defines canonical segments and API-relative paths. `Constants` retains the original segment fields. The feature guide covers route ownership and pending-link validation. [Canonical paths](src/commonMain/kotlin/AuthConstants.kt) · [Compatibility fields](src/commonMain/kotlin/Constants.kt) · [Feature guide](../README.md#route-ownership-and-client-destinations)

Common tests include [literal route and compatibility checks](src/commonTest/kotlin/AuthConstantsTest.kt).
