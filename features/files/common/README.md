# Feature: Files Common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Shared Files models, repository contracts and route constants are owned by this module. The [Files guide](../README.md) describes the complete upload, storage and avatar behavior.

## Routes

The common module declares paths without serving them. See the [Files routes](../README.md#routes).

## Models

`FileId`, file metadata models and repository interfaces describe persisted files and avatar associations. `FilesFeatureMetaInfo` is the feature response. `FinalizeFileRequest` is the serialized transport body, while feature methods take its domain values separately.

## Architecture Notes

`FilesConstants` owns Files route templates, the optional avatar query parameter, and the avatar capability ID. The temporal upload path aliases the shared MicroUtils constant. The module depends on Roles common for the capability ID. See the [Files guide](../README.md#architecture-notes) for storage and validation details.
