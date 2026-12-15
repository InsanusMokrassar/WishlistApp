package dev.inmo.wishlist.features.currency.client

import dev.inmo.wishlist.features.currency.common.CurrencyFeature
import dev.inmo.wishlist.features.currency.common.models.CurrencyCode
import dev.inmo.wishlist.features.currency.common.models.CurrencyInfo
import dev.inmo.wishlist.features.currency.common.models.CurrencyRates
import korlibs.time.DateTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Verifies server-scoped currency cache ownership. */
class CurrencyServiceTest {
    /** A switch resets true and false flags, lists, rates and the target. */
    @Test
    fun switchClearsAllCachesAndSelection() = runTest {
        val source = Fixture()
        val service = CurrencyService(source)
        assertTrue(service.isFeatureEnabled())
        assertEquals(
            source.currencies,
            service.getCurrencies()
        )
        assertEquals(
            source.rates,
            service.getRates()
        )
        service.select(CurrencyCode("EUR"))
        source.enabled = false
        source.currencies = listOf(
            CurrencyInfo(
                CurrencyCode("GBP"),
                "Pound"
            )
        )
        source.rates = rates(0.5)
        assertTrue(service.isFeatureEnabled())
        service.invalidate()
        assertNull(service.selectedCurrency.value)
        assertFalse(service.isFeatureEnabled())
        assertEquals(
            source.currencies,
            service.getCurrencies()
        )
        assertEquals(
            source.rates,
            service.getRates()
        )
        source.enabled = true
        assertFalse(service.isFeatureEnabled())
        service.invalidate()
        assertTrue(service.isFeatureEnabled())
    }

    /** Delayed results remain invalid after an A to B to A transition. */
    @Test
    fun delayedResponsesFromFirstServerRemainObsoleteAfterReturning() = runTest {
        val source = Fixture()
        val service = CurrencyService(source)
        source.gate = CompletableDeferred()
        val enabled = async {
            service.isFeatureEnabled()
        }
        val currencies = async {
            service.getCurrencies()
        }
        val rates = async {
            service.getRates()
        }
        source.entered.await()
        while (source.calls < 3) kotlinx.coroutines.yield()
        service.invalidate()
        service.invalidate()
        source.enabled = false
        source.currencies = listOf(
            CurrencyInfo(
                CurrencyCode("GBP"),
                "Pound"
            )
        )
        source.rates = rates(0.5)
        source.gate!!.complete(Unit)
        assertFalse(enabled.await())
        assertEquals(
            emptyList(),
            currencies.await()
        )
        assertNull(rates.await())
        source.gate = null
        assertFalse(service.isFeatureEnabled())
        assertEquals(
            source.currencies,
            service.getCurrencies()
        )
        assertEquals(
            source.rates,
            service.getRates()
        )
    }

    private class Fixture : CurrencyFeature {
        var enabled = true
        var currencies = listOf(
            CurrencyInfo(
                CurrencyCode("EUR"),
                "Euro"
            )
        )
        var rates = rates(0.8)
        var gate: CompletableDeferred<Unit>? = null
        val entered = CompletableDeferred<Unit>()
        var calls = 0
        private suspend fun pause() {
            calls++
            entered.complete(Unit)
            gate?.await()
        }
        override suspend fun isFeatureEnabled(): Boolean {
            val value = enabled
            pause()
            return value
        }
        override suspend fun getCurrencies(): List<CurrencyInfo> {
            val value = currencies
            pause()
            return value
        }
        override suspend fun getRates(): CurrencyRates? {
            val value = rates
            pause()
            return value
        }
    }
}

private fun rates(value: Double) = CurrencyRates(
    CurrencyCode("USD"),
    mapOf("EUR" to value),
    DateTime.fromUnixMillis(1_700_000_000_000L),
)
