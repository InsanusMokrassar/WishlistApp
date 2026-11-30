package dev.inmo.wishlist.features.common.client.configurators

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout

/**
 * Configures the client's [HttpTimeout] plugin.
 *
 * @param connectionTimeouts Time allowed to establish a connection, in milliseconds.
 * @param requestTimeouts Time allowed for the entire request, in milliseconds.
 * @param socketTimeouts Time allowed between packets, in milliseconds.
 */
class TimeoutsHttpClientConfigurator(
    private val connectionTimeouts: Long = 5000L,
    private val requestTimeouts: Long = 120000L,
    private val socketTimeouts: Long = 20000L,
) : HttpClientConfigurator {
    override fun HttpClientConfig<*>.configure() {
        install(HttpTimeout) {
            connectTimeoutMillis = connectionTimeouts
            requestTimeoutMillis = requestTimeouts
            socketTimeoutMillis = socketTimeouts
        }
    }
}