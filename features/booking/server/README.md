# Feature: Booking Server

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The booking server owns the HTTP routes and service rules for reserving wishlist items. The feature guide describes the shared endpoint and response contract. [Booking routes](../README.md#routes)

## Routes

The shared server routing configurator mounts the booking route tree under `/api`. The tree requires authentication. After resolving the caller, the state, book and cancel item handlers share a private decoder that parses the selected item ID as a signed `Long` and constructs a `WishlistItemId`. A malformed or overflowing ID receives one `400 Bad Request` response and the handler returns before calling the service. The API mount responds with `404 Not Found` for unmatched paths.

## Models

The routes pass `WishlistItemId` and the authenticated `UserId` to `BookingService`. The service returns the shared booking result and state models. [Booking models](../README.md#models)

## Architecture Notes

The server's main source set depends on booking common, common server, auth server and wishlist common. The server plugin registers the singleton `BookingService` and its routing element. The JVM plugin also installs booking common bindings. The service uses booking and wishlist repository interfaces, and booking common supplies the cached persistent booking repository. Common server owns the `/api` mount and auth server supplies caller resolution. The feature guide describes the ownership, locking and persistence rules. [Booking architecture](../README.md#architecture-notes)

## Verification

Run both focused JVM suites from the repository root.

```bash
./gradlew --no-parallel :wishlist.features.booking.server:jvmTest --rerun :wishlist.features.booking.common:jvmTest --rerun --console=plain
```

The mounted routing tests exercise caller rejection, item decoding, wire responses and booking outcomes through the real API mount, booking routes and service. The fixture supplies a deterministic bearer provider and in-memory repositories. The existing service and common tests cover booked-item projection and serialization. The served browser gate covers application startup, public browsing and registration. [Served browser gate](../../../README.md#served-web-browser-verification)
