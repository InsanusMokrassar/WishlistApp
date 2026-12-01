# Module: Users Common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This module owns shared user identity models, the public `UsersFeatureUser` projection, the owner-private `EmailProfile` projection, and users repository contracts. Shared source contains the cache wrapper. JVM source contains the Exposed users repository, durable write lock, and repository bindings. It depends on email common for email values and checked lifecycle timestamp utilities. The [users feature guide](../README.md) describes the models, lifecycle, transaction boundaries, publication, and duplicate handling.

## Routes

The module defines the users route constants. The users server module registers the public route. See the [feature routes](../README.md#routes).

## Models

The shared API includes `UserId`, `Username`, `NewUser`, `RegisteredUser`, `UsersFeatureUser`, `EmailProfile`, and the read and write repository interfaces. The public projection carries only IDs and usernames. Fresh owner lifecycle reads bypass the cache. See the [feature models](../README.md#models).

## Architecture Notes

The JVM plugin binds the Exposed implementation backed by the shared database and exposes its cache wrapper through the users repository interfaces. The users server JVM plugin invokes this binding and installs the route configurator. Database mutation ordering and exception contracts are documented in the [feature architecture notes](../README.md#architecture-notes).

## Verification

Run `./gradlew :wishlist.features.users.common:jvmTest` for common JVM models, SQLite repository, and cache tests. Run `./gradlew :wishlist.features.users.common:postgresEmailLifecycleTest` with the disposable PostgreSQL fixture described in the [repository verification guide](../../../README.md#disposable-postgresql-for-integration-tests) for PostgreSQL locking and lifecycle coverage. The full build supplies the broader integration gate.
