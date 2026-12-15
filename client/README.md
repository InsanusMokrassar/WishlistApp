# Application client

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

`:wishlist.client` assembles the Web, Desktop and Android clients. Platform
entry points register feature plugins and views. [ClientPlugin.setupDI](src/commonMain/kotlin/ClientPlugin.kt)
binds feature interactor interfaces in Koin so screens can request navigation
without depending on the application host.

## Routes and models

The [navigation diagrams](../NAVIGATION.md) show the screens reachable on each
platform. The [Web URL repository](src/jsMain/kotlin/UrlNavigationConfigsRepo.kt)
rebuilds `wishlist/new` above Users and `wishlist/<id>/edit` above Users and
the corresponding detail. A null `WishlistEditViewConfig` ID selects creation.

## Architecture notes

The [wishlist UI](../features/ui/wishlist/README.md#architecture-notes) owns
confirmation and mutation decisions. Its [editor interactor](../features/ui/wishlist/src/commonMain/kotlin/ui/WishlistEditViewInteractor.kt)
passes the current node to the client. On successful deletion the client checks
that the editor is active, waits for the matching adjacent detail to leave the
stack if present, then rechecks the editor before popping. This prevents a
reload of the deleted detail and protects screens opened during deletion.

The [Android host](android/README.md) seeds Browse under a first-run server editor
when necessary. On an effective server change, `ClientPlugin` retires the old
scaffold descendants from the leaves up, invalidates the shared
[currency service](../features/currency/client/README.md) and replaces the active
scaffold before dismissing setup. The fallback without an active scaffold/editor
pair still invalidates currency before completing the save. Cancel and an
[equivalent address](../features/ui/serverUrl/README.md) preserve the current hierarchy.

The shared client closes a saved owner or admin wishlist or item editor only
if that same node is still on top. A delayed save cannot pop a newer screen.

The Android host registers both image pickers during activity creation. Follow the [registration and recreation contract](../features/common/client/README.md#android-picker-lifecycle) when changing the host.

## Verification

Run `./gradlew :wishlist.client:jvmTest --tests '*WishlistEditNavigationTest'`
from the repository root. [Common tests](src/commonTest/kotlin/WishlistEditNavigationTest.kt)
exercise the production binding with matching, missing and unrelated details
and a covered editor. See [setup and platform tests](../README.md#development-and-test-environment).
