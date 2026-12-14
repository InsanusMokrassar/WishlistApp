package dev.inmo.wishlist.features.auth.client

import dev.inmo.micro_utils.coroutines.runCatchingLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import dev.inmo.wishlist.features.auth.common.AuthConstants
import dev.inmo.wishlist.features.auth.common.models.AuthConfig
import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.LoginRequest
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.auth.common.models.RefreshRequest
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import dev.inmo.wishlist.features.auth.common.models.AuthFeatureUser
import dev.inmo.wishlist.features.auth.common.models.RegisterRequest
import dev.inmo.wishlist.features.auth.common.models.RegistrationResult
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.Username

/**
 * Sends Auth requests to the shared endpoints through the configured Ktor client.
 *
 * @param client HTTP client that applies the configured server URL and bearer policy.
 * @param strictLogout Reject non-success logout responses when true.
 */
class KtorAuthFeature(
    private val client: HttpClient,
    private val strictLogout: Boolean = false,
) : ClientAuthFeature {
    /**
     * Submits credentials for an existing account.
     *
     * @param username Account username.
     * @param password Account password.
     * @return Decoded credentials for a successful response, or `null` for a returned non-success status.
     */
    override suspend fun login(username: Username, password: Password): AuthCredentials? {
        val response: HttpResponse = client.post(AuthConstants.loginPath) {
            setBody(LoginRequest(username, password))
        }
        return if (response.status.isSuccess()) response.body() else null
    }

    /**
     * Exchanges a refresh token for credentials.
     *
     * @param refreshToken Token to exchange.
     * @return Decoded credentials for a successful response, or `null` for a returned non-success status.
     */
    override suspend fun refresh(refreshToken: RefreshToken): AuthCredentials? {
        val response: HttpResponse = client.post(AuthConstants.refreshPath) {
            setBody(RefreshRequest(refreshToken))
        }
        return if (response.status.isSuccess()) response.body() else null
    }

    /** Posts logout through the configured client so the current bearer can identify the session. */
    override suspend fun logout() {
        client.post(AuthConstants.logoutPath) {
            if (strictLogout) expectSuccess = true
        }
    }

    /** Delegates the legacy registration surface to the email-aware request. */
    override suspend fun register(username: Username, password: Password): RegistrationResult? =
        register(username, password, null)

    /**
     * Submits self-service registration with the supplied optional email.
     *
     * @param username Requested account username.
     * @param password Requested account password.
     * @param email Optional registration address.
     * @return Decoded registration outcome for a successful response, or `null` for a returned non-success status.
     */
    override suspend fun register(username: Username, password: Password, email: Email?): RegistrationResult? {
        val response: HttpResponse = client.post(AuthConstants.registerPath) {
            setBody(RegisterRequest(username, password, email))
        }
        return if (response.status.isSuccess()) response.body() else null
    }

    /**
     * Reads the current registration policy with a fallback to the legacy availability endpoint.
     *
     * @return The decoded policy or a fallback using legacy availability and optional email.
     */
    override suspend fun getConfig(): AuthConfig {
        val config = runCatchingLogging {
            val response = client.get(AuthConstants.configPath)
            if (!response.status.isSuccess()) return@runCatchingLogging null
            response.body<AuthConfig>()
        }.getOrNull()
        return config ?: AuthConfig(
            enableRegistration = isRegistrationAvailable(),
            requireEmailForRegistration = false,
        )
    }

    /**
     * Reads registration availability from the legacy endpoint.
     *
     * @return The decoded availability, or `false` when the request fails.
     */
    override suspend fun isRegistrationAvailable(): Boolean = runCatchingLogging {
        val response = client.get(AuthConstants.isRegistrationAvailablePath)
        if (!response.status.isSuccess()) return@runCatchingLogging false
        response.body<Boolean>()
    }.getOrDefault(false)

    /**
     * Reads the identity associated with the configured client's bearer.
     *
     * @return The decoded identity or `null` for an unauthorized or returned non-success response.
     * @throws ClientRequestException if Ktor rejects a client-error status other than unauthorized.
     */
    override suspend fun getMe(): AuthFeatureUser? {
        val response = runCatchingLogging {
            client.get(AuthConstants.getMePath) {
                expectSuccess = true
            }
        }.onFailure {
            if (it is ClientRequestException && it.response.status == HttpStatusCode.Unauthorized) {
                return null
            }
        }.getOrThrow()
        return if (response.status.isSuccess()) response.body() else null
    }
}
