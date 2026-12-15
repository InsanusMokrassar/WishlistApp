# Currency client

## Operator Notes

<!-- Human operator writes here. Agents MUST read and respect before making any changes. Agents MUST NOT modify this section. -->

## Overview

The Koin plugin shares one [CurrencyService](src/commonMain/kotlin/CurrencyService.kt)
between the wishlist model and application client. It wraps the Ktor transport
using the common HTTP client. Configuration belongs to the [currency feature](../README.md).

## Routes and models

See the [public reads](../README.md#routes) and [currency types](../README.md#models).
`selectedCurrency` publishes the optional display target.

## Architecture notes

[Android server changes](../../../client/README.md#architecture-notes) call
`invalidate()` to reset the target, enabled flag, currencies and rates under
the write lock. Reads capture the generation before fetching and check it again
before accepting a result, even after switching back to the original server.

Run `./gradlew :wishlist.features.currency.client:jvmTest` for
[cache and late-response tests](src/commonTest/kotlin/CurrencyServiceTest.kt).
