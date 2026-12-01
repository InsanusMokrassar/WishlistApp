# Feature: Currency Server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The JVM server module implements the shared currency feature using Open Exchange Rates
and exposes its read-only HTTP routes. The [currency feature guide](../README.md)
describes the feature and its configuration.

## Routes

The server registers the public endpoints described in the [feature routes](../README.md#routes).

## Models

The server implements `CurrencyFeature` using the [shared models](../README.md#models).

## Architecture Notes

The server plugin decodes `CurrencyConfig` from the root server configuration, binds
`OpenExchangeRatesService` as `CurrencyFeature`, and registers the routing configurator.
It supplies a dedicated OkHttp client with JSON content negotiation under the Koin
qualifier `currencyHttpClient`. A missing or blank App ID disables the feature.

The service keeps rates and the currency dictionary in separate in-memory caches. Each
cache has its own mutex, allowing refreshes of the two data sets to progress independently.
A shared private refresh function holds the selected mutex through freshness evaluation,
fetch and publication. The configured `openExchangeRatesRefreshTTLMillis` controls both
caches and defaults to one hour. Entries expire when elapsed time reaches the TTL.

Refresh runs on demand when a value is absent or expired. A failed fetch returns the
previous value when available, and the next access can retry. An unavailable dictionary
returns an empty list and unavailable rates return `null`. The dictionary is published
before its retrieval timestamp is sampled. The rates timestamp is sampled during the
fetch and published with the snapshot. Freshness checks and publication sit outside the
logged fetch boundary.

Run `./gradlew :wishlist.features.currency.server:jvmTest :wishlist.features.currency.common:jvmTest`
to check the server cache behavior and shared serialization contract.
