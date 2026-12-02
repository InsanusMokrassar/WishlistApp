package dev.inmo.wishlist.features.sample.client

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import dev.inmo.wishlist.features.sample.common.SampleConstants

/**
 * Fetches sample text over the configured HTTP client.
 *
 * @param client HTTP client with the configured API base URL.
 */
class KtorSampleFeature(
    private val client: HttpClient
) : SampleFeature {
    /** Returns the response body as text and propagates request failures. */
    override suspend fun getSampleText(): String {
        return client.get(SampleConstants.getSampleTextPath).bodyAsText()
    }
}
