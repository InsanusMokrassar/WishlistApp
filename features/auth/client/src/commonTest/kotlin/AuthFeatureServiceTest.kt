package dev.inmo.wishlist.features.auth.client

import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.wishlist.features.auth.client.configurators.BearerAuthHttpClientConfigurator
import dev.inmo.wishlist.features.auth.client.configurators.DefaultUrlHttpClientConfigurator
import dev.inmo.wishlist.features.auth.common.models.AuthConfig
import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.AuthFeatureUser
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import dev.inmo.wishlist.features.auth.common.models.RegistrationResult
import dev.inmo.wishlist.features.auth.common.models.Token
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.Username
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Verifies that only authorized registration results are persisted as sessions. */
class AuthFeatureServiceTest {
    /** Default transports retain the established local logout on returned HTTP responses. */
    @Test
    fun defaultLogoutClearsCredentialsForSuccessAndServerError() = runTest {
        for (status in listOf(
            HttpStatusCode.OK,
            HttpStatusCode.InternalServerError
        )) {
            val storage = RecordingStorage()
            val client = HttpClient(
                MockEngine {
                    respond(
                        "",
                        status
                    )
                }
            )
            try {
                storage.save(
                    AuthCredentials(
                        Token("fixture"),
                        RefreshToken("refresh")
                    )
                )
                AuthFeatureService(
                    storage,
                    KtorAuthFeature(client)
                ).logout()
                assertNull(storage.get())
                assertFalse(storage.userAuthorised.value)
            } finally {
                client.close()
            }
        }
    }

    /** A transport exception leaves credentials intact on the default policy as well. */
    @Test
    fun disconnectedLogoutRetainsCredentials() = runTest {
        val storage = RecordingStorage()
        val credentials = AuthCredentials(
            Token("fixture"),
            RefreshToken("refresh")
        )
        val client = HttpClient(
            MockEngine {
                throw IllegalStateException("offline")
            }
        )
        try {
            storage.save(credentials)
            assertFailsWith<IllegalStateException> {
                AuthFeatureService(
                    storage,
                    KtorAuthFeature(client)
                ).logout()
            }
            assertEquals(
                credentials,
                storage.get()
            )
        } finally {
            client.close()
        }
    }

    /** Logout uses the old bearer and the next policy read goes to the new address as a guest. */
    @Test
    fun switchesPolicyAndSessionUsingTheConfiguredHttpClient() = runTest {
        val storage = RecordingStorage()
        val switch = AuthServerSwitch(storage)
        val urlStorage = object : ServerUrlStorage {
            private var address: String? = "https://before.example"
            override suspend fun getServerUrl(): String? = address
            override suspend fun saveServerUrl(url: String?) {
                address = url
            }
        }
        val requests = mutableListOf<Triple<String, String, String?>>()
        val firstPolicyEntered = CompletableDeferred<Unit>()
        val releaseFirstPolicy = CompletableDeferred<Unit>()
        val oldIdentityEntered = CompletableDeferred<Unit>()
        val releaseOldIdentity = CompletableDeferred<Unit>()
        var rejectLogout = true
        val client = HttpClient(
            MockEngine {
                request ->
                val host = request.url.host
                val path = request.url.encodedPath
                requests += Triple(
                    host,
                    path,
                    request.headers[HttpHeaders.Authorization]
                )
                when (path) {
                    "/api/auth/logout" -> respond(
                        "",
                        if (rejectLogout) HttpStatusCode.ServiceUnavailable else HttpStatusCode.OK,
                    )
                    "/api/auth/config" -> {
                        if (host == "before.example") {
                            firstPolicyEntered.complete(Unit)
                            releaseFirstPolicy.await()
                        }
                        respond(
                            """{"enableRegistration":${host == "before.example"}}""",
                            headers = headersOf(
                                HttpHeaders.ContentType,
                                ContentType.Application.Json.toString()
                            ),
                        )
                    }
                    "/api/auth/getMe" -> {
                        oldIdentityEntered.complete(Unit)
                        releaseOldIdentity.await()
                        respond(
                            "",
                            HttpStatusCode.Unauthorized
                        )
                    }
                    "/api/auth/refresh" -> respond(
                        "",
                        HttpStatusCode.ServiceUnavailable
                    )
                    else -> error("Unexpected synthetic route: $path")
                }
            }
        ) {
            install(ContentNegotiation) {
                json()
            }
            with(DefaultUrlHttpClientConfigurator(urlStorage)) {
                configure()
            }
            with(
                BearerAuthHttpClientConfigurator(
                    storage,
                    switch,
                    urlStorage
                )
            ) {
                configure()
            }
        }
        try {
            val feature = AuthFeatureService(
                storage,
                KtorAuthFeature(
                    client,
                    strictLogout = true
                ),
                switch
            )
            val before = AuthCredentials(
                Token("fixture"),
                RefreshToken("fixture-refresh")
            )
            storage.save(before)
            val oldPolicy = async {
                feature.getConfig()
            }
            firstPolicyEntered.await()
            val oldIdentity = async {
                feature.getMe()
            }
            oldIdentityEntered.await()

            assertFailsWith<io.ktor.client.plugins.ServerResponseException> {
                feature.logout()
            }
            assertEquals(
                before,
                storage.get()
            )
            assertFalse(
                switch.changeServer {
                    error("Must not write")
                }
            )
            rejectLogout = false
            feature.logout()
            assertNull(storage.get())
            assertTrue(
                switch.changeServer {
                    urlStorage.saveServerUrl("https://after.example")
                }
            )
            assertFalse(feature.getConfig().enableRegistration)
            val newCredentials = AuthCredentials(
                Token("next-fixture"),
                RefreshToken("next-fixture-refresh")
            )
            storage.save(newCredentials)
            releaseOldIdentity.complete(Unit)
            assertNull(oldIdentity.await())
            assertEquals(
                newCredentials,
                storage.get()
            )
            releaseFirstPolicy.complete(Unit)
            assertTrue(oldPolicy.await().enableRegistration)

            assertEquals(
                listOf(
                    Triple(
                        "before.example",
                        "/api/auth/config",
                        "Bearer fixture"
                    ),
                    Triple(
                        "before.example",
                        "/api/auth/getMe",
                        "Bearer fixture"
                    ),
                    Triple(
                        "before.example",
                        "/api/auth/logout",
                        "Bearer fixture"
                    ),
                    Triple(
                        "before.example",
                        "/api/auth/logout",
                        "Bearer fixture"
                    ),
                    Triple(
                        "after.example",
                        "/api/auth/config",
                        null
                    ),
                ),
                requests,
            )
        } finally {
            releaseFirstPolicy.complete(Unit)
            releaseOldIdentity.complete(Unit)
            client.close()
        }
    }

    /** An in-flight login blocks changing address, and a rejected logout preserves the session. */
    @Test
    fun switchRequiresCompletedGuestSession() = runTest {
        val storage = RecordingStorage()
        val switch = AuthServerSwitch(storage)
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val credentials = AuthCredentials(
            Token("guest-test-access"),
            RefreshToken("guest-test-refresh")
        )
        val transport = object : ClientAuthFeature by FakeTransport(null) {
            override suspend fun login(
                username: Username,
                password: Password
            ): AuthCredentials {
                entered.complete(Unit)
                release.await()
                return credentials
            }

            override suspend fun logout() {
                error("Synthetic rejection")
            }
        }
        val feature = AuthFeatureService(
            storage,
            transport,
            switch
        )
        val login = async {
            feature.login(
                Username("synthetic"),
                Password("synthetic")
            )
        }
        entered.await()
        assertFalse(
            switch.changeServer {
                error("Must not write")
            }
        )
        release.complete(Unit)
        assertEquals(
            credentials,
            login.await()
        )
        assertFailsWith<IllegalStateException> {
            feature.logout()
        }
        assertEquals(
            credentials,
            storage.get()
        )
        assertFalse(
            switch.changeServer {
                error("Must not write")
            }
        )

        AuthFeatureService(
            storage,
            FakeTransport(null),
            switch
        ).logout()
        assertTrue(
            switch.changeServer {
                assertNull(
                    feature.login(
                        Username("synthetic"),
                        Password("synthetic")
                    )
                )
            }
        )
        assertNull(storage.get())
        assertFalse(
            switch.saveRefresh(
                credentials.refreshToken,
                credentials
            )
        )
    }

    /** Pending registration leaves empty credential storage untouched. */
    @Test
    fun pendingRegistrationDoesNotWriteCredentials() = runTest {
        val storage = RecordingStorage()
        val transport = FakeTransport(RegistrationResult.PendingEmailVerification)

        val result = AuthFeatureService(storage, transport).register(Username("alice"), Password("password"))

        assertEquals(RegistrationResult.PendingEmailVerification, result)
        assertEquals(0, storage.saveCalls)
        assertFalse(storage.userAuthorised.value)
    }

    /** Authorized registration persists the returned credentials exactly once. */
    @Test
    fun authorizedRegistrationPersistsCredentialsOnce() = runTest {
        val credentials = AuthCredentials(Token("access"), RefreshToken("refresh"))
        val storage = RecordingStorage()
        val transport = FakeTransport(RegistrationResult.Authorized(credentials))

        val result = AuthFeatureService(storage, transport).register(Username("alice"), Password("password"))

        assertEquals(RegistrationResult.Authorized(credentials), result)
        assertEquals(1, storage.saveCalls)
        assertEquals(credentials, storage.get())
        assertTrue(storage.userAuthorised.value)
    }
}

/** Minimal in-memory credentials storage that records writes. */
private class RecordingStorage : AuthCredentialsStorage {
    /** Reactive authorization flag derived from the stored credential value. */
    private val authorised = MutableRedeliverStateFlow(false)
    /** Last credentials received by the fixture. */
    private var credentials: AuthCredentials? = null

    /** Number of storage writes. */
    var saveCalls = 0
        private set

    override val userAuthorised: StateFlow<Boolean> = authorised.asStateFlow()

    override suspend fun get(): AuthCredentials? = credentials

    override suspend fun save(credentials: AuthCredentials?) {
        saveCalls++
        this.credentials = credentials
        authorised.value = credentials != null
    }
}

/** Client transport fixture returning a configured registration outcome. */
private class FakeTransport(
    /** Registration outcome emitted by every registration request. */
    private val registrationResult: RegistrationResult?,
) : ClientAuthFeature {
    override suspend fun login(username: Username, password: Password): AuthCredentials? = null
    override suspend fun refresh(refreshToken: RefreshToken): AuthCredentials? = null
    override suspend fun logout() = Unit
    override suspend fun getMe(): AuthFeatureUser? = null
    override suspend fun register(username: Username, password: Password): RegistrationResult? = registrationResult
    override suspend fun isRegistrationAvailable(): Boolean = false
    override suspend fun getConfig(): AuthConfig = AuthConfig()
}
