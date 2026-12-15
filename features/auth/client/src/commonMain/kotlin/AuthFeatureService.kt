package dev.inmo.wishlist.features.auth.client

import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.AuthConfig
import dev.inmo.wishlist.features.auth.common.models.AuthFeatureUser
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import dev.inmo.wishlist.features.auth.common.models.RegistrationResult
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.Username

/**
 * Persists confirmed credentials and coordinates with the host's optional address-switch guard.
 *
 * @param storage The active credentials store.
 * @param feature The remote auth transport.
 * @param serverSwitch The guard used by hosts that require explicit logout before switching.
 */
class AuthFeatureService(
    private val storage: AuthCredentialsStorage,
    private val feature: ClientAuthFeature,
    private val serverSwitch: AuthServerSwitch? = null,
) : ClientAuthFeature {
    /** Installs credentials returned by the active server. */
    override suspend fun login(
        username: Username,
        password: Password
    ): AuthCredentials? = authRequest {
        val credentials = feature.login(
            username,
            password
        ) ?: return@authRequest null
        save(credentials)
        credentials
    }

    /** Only updates current credentials after a successful refresh. */
    override suspend fun refresh(refreshToken: RefreshToken): AuthCredentials? = authRequest {
        if (serverSwitch?.isCurrent(refreshToken) == false) return@authRequest null
        val credentials = feature.refresh(refreshToken) ?: return@authRequest null
        when {
            serverSwitch == null -> storage.save(credentials)
            !serverSwitch.saveRefresh(
                refreshToken,
                credentials,
            ) -> return@authRequest null
        }
        credentials
    }

    /** Clears local credentials only after logout completes on the current server. */
    override suspend fun logout() {
        authRequest {
            feature.logout()
            save(null)
        }
    }

    /** Delegates the legacy registration surface to the email-aware service flow. */
    override suspend fun register(username: Username, password: Password): RegistrationResult? =
        register(username, password, null)

    /** Persists credentials only for an authorized registration result. */
    override suspend fun register(
        username: Username,
        password: Password,
        email: Email?
    ): RegistrationResult? =
        authRequest {
            val result = feature.register(
                username,
                password,
                email
            ) ?: return@authRequest null
            if (result is RegistrationResult.Authorized) save(result.credentials)
            result
        }

    /** Keeps address switches and credential operations from overlapping. */
    private suspend fun <T> authRequest(request: suspend () -> T): T? =
        if (serverSwitch == null) request() else serverSwitch.runAuth(request)

    /** Commits through the host guard when possible so refresh cannot overwrite a completed logout. */
    private suspend fun save(credentials: AuthCredentials?) {
        if (serverSwitch == null) storage.save(credentials) else serverSwitch.saveCredentials(credentials)
    }

    override suspend fun getConfig(): AuthConfig = feature.getConfig()

    override suspend fun isRegistrationAvailable(): Boolean = feature.isRegistrationAvailable()

    override suspend fun getMe(): AuthFeatureUser? {
        if (storage.userAuthorised.value == false) {
            return null
        }
        return feature.getMe()
    }
}
