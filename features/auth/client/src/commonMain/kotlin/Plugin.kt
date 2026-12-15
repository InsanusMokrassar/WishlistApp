package dev.inmo.wishlist.features.auth.client

import dev.inmo.kslog.common.e
import dev.inmo.kslog.common.logger
import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.runCatchingLogging
import dev.inmo.micro_utils.koin.singleWithRandomQualifier
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module
import dev.inmo.wishlist.features.auth.client.configurators.BearerAuthHttpClientConfigurator
import dev.inmo.wishlist.features.auth.client.configurators.DefaultUrlHttpClientConfigurator
import dev.inmo.wishlist.features.auth.common.AuthFeature
import dev.inmo.wishlist.features.auth.client.utils.PasswordChangeCompletionUrl
import dev.inmo.wishlist.features.common.client.configurators.HttpClientConfigurator
import dev.inmo.wishlist.features.auth.common.models.AuthFeatureUser
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Registers shared Auth client transport, credentials, and password-change bindings. */
object Plugin : StartPlugin {
    /** Registers Auth transport, credentials, and password-change client bindings. */
    override fun Module.setupDI(config: JsonObject) {
        singleWithRandomQualifier<HttpClientConfigurator> {
            DefaultUrlHttpClientConfigurator(get())
        }

        singleWithRandomQualifier<HttpClientConfigurator> {
            BearerAuthHttpClientConfigurator(
                storage = get(),
                serverSwitch = getOrNull(),
                serverAddress = get(),
            )
        }

        single {
            KtorAuthFeature(
                get(),
                strictLogout = getOrNull<AuthServerSwitch>() != null,
            )
        }
        single { KtorPasswordChangeFeature(get(), getOrNull<PasswordChangeCompletionUrl>()) }
        single {
            AuthFeatureService(
                get(),
                get<KtorAuthFeature>(),
                getOrNull()
            )
        }
        single<ClientAuthFeature> { get<AuthFeatureService>() }
        single<AuthFeature> { get<AuthFeatureService>() }
        single<PasswordChangeFeature> { get<KtorPasswordChangeFeature>() }

        singleSecretMeMutableStateFlow { MutableRedeliverStateFlow<AuthFeatureUser?>(null) }
        singleMeStateFlow {
            secretMeMutableStateFlow.asStateFlow()
        }
    }

    /** Starts Auth client state synchronization after dependency registration. */
    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)

        val storage = koin.get<AuthCredentialsStorage>()
        val feature = koin.get<ClientAuthFeature>()
        val mutableMe = koin.secretMeMutableStateFlow
        val scope = koin.get<CoroutineScope>()
        scope.launch {
            storage.userAuthorised.collectLatest {
                authorised ->
                if (!authorised) {
                    mutableMe.value = null
                    return@collectLatest
                }
                val user = runCatchingLogging {
                    feature.getMe()
                }.getOrElse {
                    logger.e(
                        "Unable to get me",
                        it
                    )
                    null
                }
                currentCoroutineContext().ensureActive()
                if (storage.userAuthorised.value) mutableMe.value = user
            }
        }
    }
}
