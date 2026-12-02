package dev.inmo.wishlist.features.roles.server

import dev.inmo.kroles.repos.RolesRepo
import dev.inmo.micro_utils.repos.versions.VersionsRepo
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.JsonObject
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.Koin
import org.koin.core.module.Module

/** JVM entry point that resolves Roles startup dependencies and delegates the startup sequence. */
object JVMPlugin : StartPlugin {
    override fun Module.setupDI(config: JsonObject) {
        with(dev.inmo.wishlist.features.roles.common.JVMPlugin) { setupDI(config) }
        with(Plugin) { setupDI(config) }
    }

    /** Starts the delegated plugins, then resolves and starts the Roles lifecycle using [koin]. */
    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
        dev.inmo.wishlist.features.roles.common.JVMPlugin.startPlugin(koin)
        Plugin.startPlugin(koin)

        val usersRepo = koin.get<UsersRepo>()
        val rolesRepo = koin.get<RolesRepo>()
        val scope = koin.get<CoroutineScope>()
        val versionsRepo = koin.get<VersionsRepo<Database>>()

        startRoles(usersRepo, rolesRepo, scope, versionsRepo)
    }
}
