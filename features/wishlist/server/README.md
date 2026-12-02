# Wishlist server module

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The server module owns wishlist and item services, HTTP routing, and the persistent whole-wishlist copy worker. Shared models and repository contracts belong to the Wishlist common module; client interfaces and HTTP implementations belong to the client module. The feature guide documents routes, models, ownership guards, storage, and copy behavior. [Wishlist feature guide](../README.md)

## Ownership and configuration

The public owner route parses the selected user ID, while the protected own-list route resolves the caller from the bearer principal. Both reach the same owner-scoped read through `WishlistService`; its result preserves the repository's order and projects all four feature DTO fields. The service also enforces ownership on mutations. The admin consumer uses the owner read behind its own admin guard and maps the result to its own response. [Wishlist routes](src/commonMain/kotlin/configurators/WishlistRoutingsConfigurator.kt) · [Service](src/commonMain/kotlin/services/WishlistService.kt) · [Feature guide](../README.md#architecture-notes)

The server `Plugin` registers the services and routing configurators in Koin. `JVMPlugin` installs the common JVM repositories and server bindings, binds the copy-job repository, and starts the copy worker. The server configuration registers that JVM plugin. The module depends on Wishlist common, common server, and auth server; it introduces no separate configuration for the owner read. [Server plugin](src/commonMain/kotlin/Plugin.kt) · [JVM plugin](src/jvmMain/kotlin/JVMPlugin.kt) · [Sample configuration](../../../server/sample.config.json) · [Build dependencies](build.gradle)

## Verification

Run the focused service suite from the repository root:

```sh
./gradlew :wishlist.features.wishlist.server:jvmTest --tests dev.inmo.wishlist.features.wishlist.server.services.WishlistServiceTest
```

The owner-read test checks two owners, ordered four-field projections, blank and populated units, empty results, and one lookup per invocation. The repository-wide verification guide describes the build and served browser fixture setup. [Service tests](src/commonTest/kotlin/services/WishlistServiceTest.kt) · [Verification guide](../../../README.md#verification-commands-and-evidence)
