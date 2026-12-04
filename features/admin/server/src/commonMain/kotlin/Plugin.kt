package dev.inmo.wishlist.features.admin.server

import dev.inmo.micro_utils.koin.singleWithRandomQualifier
import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.wishlist.features.admin.common.Constants
import dev.inmo.wishlist.features.admin.server.configurators.AdminRoutingsConfigurator
import dev.inmo.wishlist.features.auth.server.services.AuthFeatureService
import dev.inmo.wishlist.features.email.server.services.EmailVerificationAccountCoordinator
import dev.inmo.wishlist.features.roles.common.FeatureRolesRegistry
import dev.inmo.wishlist.features.roles.common.models.SuperAdminRole
import dev.inmo.wishlist.features.roles.common.utils.singleRequirement
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistItemRepo
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistRepo
import dev.inmo.wishlist.features.wishlist.server.services.WishlistService
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module

object Plugin : StartPlugin {
    override fun Module.setupDI(config: JsonObject) {
        single {
            UsersManagementFeature(
                usersRepo = get<UsersRepo>(),
                authService = get<AuthFeatureService>(),
                wishlistRepo = get<WishlistRepo>(),
                wishlistItemRepo = get<WishlistItemRepo>(),
                accountCoordinator = get<EmailVerificationAccountCoordinator>(),
            )
        }
        single { AdminFeature(get()) }

        singleRequirement {
            FeatureRolesRegistry.Requirement(Constants.adminPanelFunctionalityId, SuperAdminRole)
        }

        singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element> {
            AdminRoutingsConfigurator(
                adminFeature = get(),
                usersRepo = get<UsersRepo>(),
                wishlistService = get<WishlistService>(),
                wishlistRepo = get<WishlistRepo>(),
                wishlistItemRepo = get<WishlistItemRepo>(),
                rolesFeature = get<RolesFeature>()
            )
        }
    }

    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
    }
}
