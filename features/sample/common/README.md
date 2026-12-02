# Sample common

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Responsibility and API

This module owns the transport-independent `SampleFeature` contract, whose suspend function `getSampleText()` returns a string. `SampleConstants` owns the `sample` and `getSampleText` route segments and their combined path relative to the API prefix. The legacy `Constants` object forwards its original compile-time constants to those definitions for existing consumers.

The module exposes the common feature dependency and has no Sample-specific configuration or DI bindings. Platform plugin wrappers delegate to the common plugin. The [feature guide](../README.md) describes the endpoint and verification. The [client](../client/README.md) and [server](../server/README.md) guides describe the implementations.
