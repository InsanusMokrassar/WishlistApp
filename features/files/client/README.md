# Feature: Files Client

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The client composes temporal upload, finalization, file access and avatar operations. The [Files guide](../README.md) owns the shared behavior and route contract.

## Routes

`KtorFilesFeature` calls finalize, metadata and avatar endpoints. Avatar lookups request `optional=true` and map a 204 response to a missing avatar. `FilesClientService` uploads to the shared temporal endpoint and downloads bytes. See the [Files routes](../README.md#routes).

## Models

The client `FilesFeature.finalize` takes a temporal ID, file name and MIME type and returns nullable `FilesFeatureMetaInfo`. The Ktor adapter creates `FinalizeFileRequest` only for transport. `FilesClientService` provides upload, download, URL and avatar helpers.

## Architecture Notes

The shared HTTP client supplies the API prefix for ordinary calls and JVM and Android temporal uploads. JS temporal upload uses XMLHttpRequest and the explicit `/api/temp_upload` path. Browser image URLs use the origin-relative `/api/files/{id}` path. See [Files architecture](../README.md#architecture-notes) for the full path and validation rules.
