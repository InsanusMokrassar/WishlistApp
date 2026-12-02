# Module: DeepLinks common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

This module owns the shared deeplink identifiers, handler and result contracts, repository interfaces and the JVM Exposed storage implementation. The [feature guide](../README.md) owns the cross-module behavior and maintenance invariant.

## Routes

This module installs no routes. The server module owns [link resolution](../README.md#routes); creation and maintenance are in-process operations.

## Models

`DeepLinkId`, `DeepLinkHandlerId`, `DeepLinkHandlerInfo`, `HandleResult` and `DeepLinkHandler` define the shared dispatch contract. `DeepLinksRepo` maps identifiers to handler information. `MaintainableDeepLinksRepo` adds conditional consumption and bounded raw scans via `DeepLinkStorageCursor`, `DeepLinkStorageRecord` and `DeepLinkStoragePage`. Raw cursor content is private to storage maintenance. See the [feature models](../README.md#models) and [maintenance contract](../README.md#architecture-notes).

## Architecture Notes

`ExposedDeepLinksRepo` maps the existing `deeplinks` table through the aggregated JSON serializer and implements the optional maintenance capability. Private helpers share stored-pair ordering and raw cursor conversion between high-water capture and page scans. The [feature guide](../README.md#architecture-notes) describes bounds, consumption and the Email cleanup ownership. The common JVM plugin binds `DeepLinksRepo`, using the database and JSON supplied by the shared common plugins; the deeplinks server JVM plugin delegates to it. The module depends on shared common contracts and has no dependency on Email.

## Verification

Prepare the disposable PostgreSQL fixture in the [project verification guide](../../../README.md#verification-commands-and-evidence), then run from the repository root:

```bash
./gradlew --no-parallel :wishlist.features.deeplinks.common:jvmTest --console=plain
```

The repository tests exercise mapped storage, conditional consumption and raw paging. PostgreSQL independent connections are required for the concurrency guarantee described in the feature guide.
