# Feature: Auth Server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Auth service, bearer authentication and HTTP route registration.

## Routes

See the [Auth route table](../README.md#routes).

## Models

See the [shared Auth models](../README.md#models).

## Architecture Notes

Auth and password-change configurators compose Auth segments under the common `/api` mount. Issuance requires bearer authentication. Completion accepts anonymous requests and uses the persisted approval for authorization. [Routes and responses](../README.md#routes)

The route configurators are [Auth](src/commonMain/kotlin/configurators/AuthRoutingsConfigurator.kt) and [password change](src/commonMain/kotlin/configurators/PasswordChangeRoutingsConfigurator.kt).
