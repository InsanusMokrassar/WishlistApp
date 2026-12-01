package dev.inmo.wishlist.features.currency.server.services

import dev.inmo.micro_utils.coroutines.runCatchingLogging
import dev.inmo.wishlist.features.currency.common.CurrencyFeature
import dev.inmo.wishlist.features.currency.common.models.CurrencyCode
import dev.inmo.wishlist.features.currency.common.models.CurrencyInfo
import dev.inmo.wishlist.features.currency.common.models.CurrencyRates
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import korlibs.time.DateTime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlin.collections.plus

/**
 * Server-side [CurrencyFeature] implementation backed by the Open Exchange Rates (OXR) REST API.
 *
 * Responsibilities:
 * - Fetches the latest rates (`/api/latest.json`) and the currency dictionary (`/api/currencies.json`).
 * - Caches both answers in-memory; each cache entry is invalidated once [ttlMillis] (default one hour)
 *   has elapsed since its own last successful retrieval, so the next access triggers a fresh fetch.
 * - Is a no-op when [appId] is `null` or blank: the feature reports itself disabled and returns empty/`null`.
 *
 * Upstream failures are swallowed (logged) and fall back to the last good cache, or to
 * empty/`null` when nothing was ever fetched, so the server never crashes on an OXR outage.
 *
 * @param appId Open Exchange Rates App ID; `null` or blank disables the feature.
 * @param httpClient HTTP client used to call OXR. Content negotiation (JSON) must be installed on it.
 * @param ttlMillis Cache lifetime in milliseconds; defaults to one hour.
 * @param now Clock used for retrieval instants and deterministic cache tests.
 */
class OpenExchangeRatesService(
    private val appId: String?,
    private val httpClient: HttpClient,
    private val ttlMillis: Long = 60L * 60L * 1000L,
    private val now: () -> DateTime = { DateTime.fromUnixMillis(DateTime.now().unixMillis.toLong()) },
) : CurrencyFeature {
    /** Wire-format DTO for the OXR `latest.json` response (only the parts the feature needs). */
    @Serializable
    private data class OxrLatest(
        val base: String,
        val rates: Map<String, Double>
    )

    private val ratesMutex = Mutex()
    private var cachedRates: CurrencyRates? = null

    private val currenciesMutex = Mutex()
    private var cachedCurrencies: List<CurrencyInfo>? = null
    private var currenciesFetchedAtMillis: DateTime = DateTime.EPOCH

    private val baseUrl = "https://openexchangerates.org/api"

    private fun buildUrl(block: URLBuilder.() -> Unit): Url? {
        val builder = URLBuilder(baseUrl)
        builder.parameters.set("app_id", appId ?: return null)
        builder.block()
        return builder.build()
    }

    /** @return `true` only when a non-blank [appId] is configured. */
    override suspend fun isFeatureEnabled(): Boolean = !appId.isNullOrBlank()

    /**
     * Holds the cache lock across the freshness check, fetch and publication.
     * Fetch failures are logged and return the stale value or null when absent.
     * Freshness checks and publication run outside the caught fetch boundary.
     */
    private suspend fun <T : Any> refresh(
        mutex: Mutex,
        cachedValue: () -> T?,
        fetchedAt: (T) -> DateTime,
        fetch: suspend () -> T?,
        publish: (T) -> Unit,
    ): T? = mutex.withLock {
        val cached = cachedValue()
        if (cached != null && (now() - fetchedAt(cached)).inWholeMilliseconds < ttlMillis) {
            cached
        } else {
            val fetched = runCatchingLogging {
                fetch()
            }.getOrNull()
            if (fetched != null) {
                publish(fetched)
                fetched
            } else {
                cached
            }
        }
    }

    /**
     * Returns the cached currency dictionary, refreshing it from OXR when missing or stale.
     *
     * @return Available currencies sorted by code, or an empty list when disabled or unavailable.
     */
    override suspend fun getCurrencies(): List<CurrencyInfo> {
        if (!isFeatureEnabled()) return emptyList()
        return refresh(
            mutex = currenciesMutex,
            cachedValue = {
                cachedCurrencies
            },
            fetchedAt = {
                currenciesFetchedAtMillis
            },
            fetch = {
                val map: Map<String, String> = httpClient.get(
                    buildUrl {
                        pathSegments += "currencies.json"
                    } ?: return@refresh null
                ).body()
                map.entries
                    .map {
                        CurrencyInfo(
                            CurrencyCode.of(it.key),
                            it.value,
                        )
                    }
                    .sortedBy {
                        it.code.code
                    }
            },
            publish = {
                cachedCurrencies = it
                currenciesFetchedAtMillis = now()
            },
        ) ?: emptyList()
    }

    /**
     * Returns the cached rates snapshot, refreshing it from OXR when missing or stale.
     *
     * @return Latest [CurrencyRates], or `null` when disabled or unavailable.
     */
    override suspend fun getRates(): CurrencyRates? {
        if (!isFeatureEnabled()) return null
        return refresh(
            mutex = ratesMutex,
            cachedValue = {
                cachedRates
            },
            fetchedAt = {
                it.fetchedAtMillis
            },
            fetch = {
                val latest: OxrLatest = httpClient.get(
                    buildUrl {
                        pathSegments += "latest.json"
                    } ?: return@refresh null
                ).body()
                CurrencyRates(
                    base = CurrencyCode.of(latest.base),
                    rates = latest.rates,
                    fetchedAtMillis = now(),
                )
            },
            publish = {
                cachedRates = it
            },
        )
    }
}
