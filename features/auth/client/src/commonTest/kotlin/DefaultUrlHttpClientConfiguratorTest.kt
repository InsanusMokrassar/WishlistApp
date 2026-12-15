package dev.inmo.wishlist.features.auth.client

import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.common.client.Plugin as CommonClientPlugin
import dev.inmo.wishlist.features.common.common.Plugin as CommonPlugin
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.koin.core.KoinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

/** Exercises saved server selection with the common and auth plugins registered as on Android. */
class DefaultUrlHttpClientConfiguratorTest {
    /** Relative API calls follow the stored scheme and port, including after a server change. */
    @Test
    fun relativeRequestsUseTheConfiguredServerPort() = runTest {
        var server = "https://directory.example"
        val application = KoinApplication.init()
        val config = JsonObject(emptyMap())
        application.modules(
            module {
                with(CommonPlugin) {
                    setupDI(config)
                }
                with(CommonClientPlugin) {
                    setupDI(config)
                }
                with(Plugin) {
                    setupDI(config)
                }
                single<HttpClientEngineFactory<*>> {
                    MockEngine.config {
                        addHandler {
                            respond("[]")
                        }
                    }
                }
                single<ServerUrlStorage> {
                    object : ServerUrlStorage {
                        override suspend fun getServerUrl() = server
                        override suspend fun saveServerUrl(url: String?) = error("Unexpected address write")
                    }
                }
                single<AuthCredentialsStorage> {
                    object : AuthCredentialsStorage {
                        override val userAuthorised = MutableStateFlow(false)
                        override suspend fun get(): AuthCredentials? = null
                        override suspend fun save(credentials: AuthCredentials?) = error("Unexpected credential write")
                    }
                }
            }
        )

        val client = application.koin.get<HttpClient>()
        try {
            val engine = client.engine as MockEngine
            client.get("users/getAll")
            client.get("https://other.example:9443")
            server = "https://directory.example:80"
            client.get("users/getAll")
            server = "https://directory.example:8443/api/tenant"
            client.get("users/getAll?page=2")
            server = "directory.example"
            client.get("users/getAll")

            assertEquals(
                listOf(
                    "https://directory.example/api/users/getAll",
                    "https://directory.example:9443/api",
                    "https://directory.example:80/api/users/getAll",
                    "https://directory.example:8443/api/tenant/users/getAll?page=2",
                    "http://directory.example/api/users/getAll",
                ),
                engine.requestHistory.map {
                    it.url.toString()
                },
            )
        } finally {
            client.close()
            application.close()
        }
    }
}
