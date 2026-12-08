# Feature: Files Server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The server exposes Files routes, validates and stores uploads, serves files and maintains avatar associations. The [Files guide](../README.md) owns the shared behavior.

## Routes

The routing configurator exposes the [Files routes](../README.md#routes). A public avatar lookup with `optional=true` returns 204 when the requested user ID has no avatar mapping. Finalization and avatar updates require bearer authentication. The route checks the caller's avatar capability when updating another user.

## Models

The server `FilesFeature` takes domain values and an authenticated caller ID for finalization. It returns `FilesFeatureMetaInfo` and exposes bytes, metadata and avatar operations. The route decodes `FinalizeFileRequest` at the transport boundary.

## Architecture Notes

Koin binds `FilesService` as the server `FilesFeature`. The temporal configurator is shared between the route and service. Successful finalization records the bearer caller as `uploaderId`. Avatar updates replace the previous association only when finalized metadata exists. The JVM plugin supplies disk and Exposed repository bindings. See [Files architecture](../README.md#architecture-notes) for validation, cleanup and storage details.
