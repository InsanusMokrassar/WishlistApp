package dev.inmo.wishlist.features.roles.server

import dev.inmo.micro_utils.koin.singleWithRandomQualifier
import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.wishlist.features.roles.server.configurators.RolesRoutingsConfigurator
import dev.inmo.wishlist.features.roles.server.services.RolesFeatureService
import dev.inmo.wishlist.features.auth.server.RegistrationRoleLifecycle
import dev.inmo.wishlist.features.auth.server.UserRoleAuthorization
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * Common (JVM) startup plugin for the `roles` server feature.
 *
 * Registers [RolesFeatureService] bound to [RolesFeature] (consulting `FeatureRolesRegistry` +
 * `ReadRolesRepo`, both wired by `roles/common`), and [RolesRoutingsConfigurator] as an
 * [APIApplicationRoutingConfigurator.Element] so the `/roles/isFunctionalityAvailable/{...}` endpoint is
 * served.
 */
object Plugin : StartPlugin {
    override fun Module.setupDI(config: JsonObject) {
        single<RegistrationRoleLifecycle> { RolesRegistrationRoleLifecycle(get()) }
        single<UserRoleAuthorization> { RolesUserRoleAuthorization(get()) }
        single<RolesFeature> { RolesFeatureService(get(), get()) }
        singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element> {
            RolesRoutingsConfigurator(get())
        }
    }

    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
    }
}
