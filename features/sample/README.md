# Feature: Sample

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

Sample is the canonical reference for new feature scaffolding. It demonstrates a shared contract, a client HTTP implementation, a server route and plugin wiring. Its registered Sample UI is a reference view. Stock clients start the main scaffold, with the users list by default on Desktop and Android and the wishlists list on Web.

The [common module](common/README.md) owns the contract and canonical route constants. The [client](client/README.md) and [server](server/README.md) retain their distinct nominal interfaces and dependency injection bindings.

## Routes

The server mounts the feature under the centrally configured `/api` prefix. The client HTTP configuration supplies the same prefix to its base URL.

| Method | Path | Authentication | Response |
|--------|------|----------------|----------|
| GET | `/api/sample/getSampleText` | Bearer | Plain text generated when the server service singleton is created |

The service returns the same text for repeated requests during that singleton's lifetime. The text contains a randomly generated unsigned integer.

## Models

The feature has no domain models or persistent data. It uses plain strings.

## Architecture Notes

The common module owns the shared contract and route constants. The client and server retain their nominal interfaces and DI keys. The route uses the existing authentication guard and the service generates its response when the singleton is created.

## Verification

From a fresh checkout, compile the client and server JVM modules and run the existing Sample UI JVM tests:

```sh
./gradlew :wishlist.features.sample.client:compileKotlinJvm :wishlist.features.sample.server:compileKotlinJvm :wishlist.features.ui.sample:jvmTest
```

The repository's [build and test guidance](../../README.md) describes the wider project checks. The route requires the server's authentication and Sample plugins to be configured.
