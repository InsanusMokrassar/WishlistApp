package dev.inmo.wishlist.features.auth.client.configurators

import dev.inmo.micro_utils.coroutines.runCatchingLogging
import dev.inmo.wishlist.features.auth.client.AuthServerSwitch
import dev.inmo.wishlist.features.auth.client.ServerUrlStorage
import io.ktor.client.HttpClientConfig
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import dev.inmo.wishlist.features.auth.client.AuthCredentialsStorage
import dev.inmo.wishlist.features.auth.common.AuthConstants
import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.RefreshRequest
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import dev.inmo.wishlist.features.common.client.configurators.HttpClientConfigurator

class BearerAuthHttpClientConfigurator(
    private val storage: AuthCredentialsStorage,
    private val serverSwitch: AuthServerSwitch? = null,
    private val serverAddress: ServerUrlStorage? = null,
) : HttpClientConfigurator {
    override fun HttpClientConfig<*>.configure() {
        val storage = storage
        install(Auth) {
            if (serverSwitch != null && serverAddress != null) {
                reAuthorizeOnResponse {
                    response ->
                    val request = response.call.request
                    response.status == HttpStatusCode.Unauthorized &&
                        request.attributes.getOrNull(requestServerAddress)?.let {
                            it == serverAddress.getServerUrl()
                        } == true &&
                        storage.get()?.let {
                            request.headers[HttpHeaders.Authorization] == "Bearer ${it.token.string}"
                        } == true
                }
            }
            bearer {
                cacheTokens = false
                loadTokens {
                    val credentials = storage.get()
                    credentials ?: return@loadTokens null
                    BearerTokens(credentials.token.string, credentials.refreshToken.string)
                }
                refreshTokens {
                    val oldRefresh = oldTokens ?.refreshToken ?: storage.get()?.refreshToken?.string
                    if (oldRefresh == null) return@refreshTokens null
                    val refreshToken = RefreshToken(oldRefresh)
                    val request: suspend () -> BearerTokens? = request@{
                        if (serverSwitch != null && serverAddress != null &&
                            response.call.request.attributes.getOrNull(requestServerAddress) != serverAddress.getServerUrl()
                        ) return@request null
                        if (serverSwitch?.isCurrent(refreshToken) == false) return@request null
                        val refreshResponse: HttpResponse? = runCatchingLogging {
                            client.post(AuthConstants.refreshPath) {
                                markAsRefreshTokenRequest()
                                contentType(ContentType.Application.Json)
                                setBody(RefreshRequest(refreshToken))
                            }
                        }.getOrNull()
                        val credentials: AuthCredentials? = if (refreshResponse != null && refreshResponse.status.isSuccess()) {
                            refreshResponse.body()
                        } else {
                            null
                        }
                        when {
                            serverSwitch == null -> storage.save(credentials)
                            !serverSwitch.saveRefresh(
                                refreshToken,
                                credentials,
                            ) -> return@request null
                        }
                        credentials?.let {
                            BearerTokens(
                                it.token.string,
                                it.refreshToken.string
                            )
                        }
                    }
                    if (serverSwitch == null) request() else serverSwitch.runAuth(request)
                }
                sendWithoutRequest { request ->
                    val path = request.url.encodedPath
                    !path.endsWith(AuthConstants.loginPath) &&
                        !path.endsWith(AuthConstants.refreshPath) &&
                        !path.endsWith(AuthConstants.registerPath) &&
                        !path.endsWith(AuthConstants.isRegistrationAvailablePath)
                }
            }
        }
        if (serverSwitch != null && serverAddress != null) {
            // Each actual send, including a Ktor retry, must carry credentials only to its own server.
            install(
                createClientPlugin("WishlistBearerServerAddress") {
                    on(Send) {
                        request ->
                        val originalAddress = request.attributes.getOrNull(requestServerAddress)
                        if (originalAddress == null || originalAddress != serverAddress.getServerUrl()) {
                            request.headers.remove(HttpHeaders.Authorization)
                        }
                        proceed(request)
                    }
                }
            )
        }
    }
}
