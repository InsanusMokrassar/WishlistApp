package dev.inmo.wishlist.features.auth.client.configurators

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.api.createClientPlugin
import dev.inmo.wishlist.features.auth.client.ServerUrlStorage
import dev.inmo.wishlist.features.auth.client.utils.skipDefaultServerUrl
import dev.inmo.wishlist.features.common.client.configurators.HttpClientConfigurator
import dev.inmo.wishlist.features.common.client.utils.appendOrSetPartsWith
import dev.inmo.wishlist.features.common.client.utils.set
import dev.inmo.wishlist.features.common.common.apiPathPart
import io.ktor.http.DEFAULT_PORT
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.origin
import io.ktor.util.AttributeKey

/** Records which configured base address owns the completed request and any authentication retry. */
internal val requestServerAddress = AttributeKey<String>("WishlistRequestServerAddress")

/**
 * [HttpClientConfigurator] that points every outgoing request at the user-configured server.
 *
 * Resolves relative requests against the saved server, including its scheme's default port
 * when no explicit port was saved. When [useDefaultUrlPrefix] is set it also
 * guarantees the base URL begins with the `/api` path prefix, so bare feature paths resolve under the
 * server's `/api` routing root.
 *
 * @param storage Source of the user-configured server URL.
 * @param useDefaultUrlPrefix Whether to prepend the `/api` path prefix to the base URL (default `true`);
 * disable when the configured URL already targets the API root.
 */
class DefaultUrlHttpClientConfigurator(
    private val storage: ServerUrlStorage,
    private val useDefaultUrlPrefix: Boolean = true
) : HttpClientConfigurator {
    /** Installs request URL rewriting that applies the configured server URL and API prefix. */
    override fun HttpClientConfig<*>.configure() {
        val storage = storage
        val origin = Url(URLBuilder.origin)
        val plugin = createClientPlugin("DefaultServerUrlPlugin") {
            onRequest { request, _ ->
                if (request.attributes.contains(skipDefaultServerUrl)) return@onRequest
                val currentUrl = storage.getServerUrl() ?: return@onRequest
                request.attributes.put(
                    requestServerAddress,
                    currentUrl
                )
                val schemeFixedUrl = if (currentUrl.contains("://")) {
                    currentUrl
                } else {
                    "http://$currentUrl"
                }
                // Ensure the base URL carries `/api` as the FIRST path segment (the server mounts every
                // route under `route("api")` at the routing root). Parse the URL first so an existing
                // path / query / fragment is preserved rather than matched by a fragile string suffix;
                // skip when disabled or when `/api` is already the leading segment.
                val fixedCurrentUrl = when {
                    useDefaultUrlPrefix.not() -> schemeFixedUrl
                    else -> {
                        val builder = URLBuilder(schemeFixedUrl)
                        val pathSegments = builder.encodedPathSegments.filter { it.isNotEmpty() }
                        when (pathSegments.firstOrNull()) {
                            apiPathPart -> schemeFixedUrl
                            else -> {
                                builder.encodedPathSegments = listOf(apiPathPart) + pathSegments
                                builder.buildString()
                            }
                        }
                    }
                }
                val newUrlBuilder = URLBuilder(fixedCurrentUrl)
                // Ktor's DefaultRequest can resolve a relative path against the platform origin
                // before this plugin runs. Its port (80 on Android) belongs to that origin.
                if (request.url.host == origin.host &&
                    request.url.protocol == origin.protocol &&
                    request.url.port == origin.port
                ) {
                    request.url.port = DEFAULT_PORT
                }
                newUrlBuilder.appendOrSetPartsWith(request.url)
                request.url.set(newUrlBuilder)
            }
        }
        install(plugin)
    }
}
