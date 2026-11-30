# Feature: Admin Server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The server module registers the admin HTTP routes and user management service. The [admin feature guide](../README.md#routes) owns the route inventory, authorization and response contract.

## Routes

See the [admin route inventory](../README.md#routes) for paths, authorization and responses.

## Models

See the [admin feature models](../README.md#models) for shared request and response types.

## Architecture Notes

`Plugin` binds `UsersManagementFeature`, `AdminFeature`, the `admin.panel` requirement for `SuperAdminRole`, and `AdminRoutingsConfigurator` through Koin. `JVMPlugin` delegates to `Plugin`. The [sample configuration](../../../server/sample.config.json) shows plugin registration order. The configurator groups the authenticated user, wishlist and item routes and delegates to the existing services and repositories described in the feature guide. The module depends on admin common, auth, email, wishlist and roles server modules.

The route fixture in [AdminRoutingsConfiguratorTest](src/commonTest/kotlin/configurators/AdminRoutingsConfiguratorTest.kt) exercises the mounted routes and their guards and response mappings. Run `./gradlew :wishlist.features.admin.server:jvmTest` for the module tests.
