package dev.inmo.wishlist.client

import android.app.Application
import android.content.Context
import android.content.res.Resources
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.extensions.findInSubTree
import dev.inmo.navigation.core.repo.ConfigHolder
import dev.inmo.navigation.core.repo.NavigationConfigsRepo
import dev.inmo.wishlist.features.auth.client.AuthServerSwitch
import dev.inmo.wishlist.features.auth.client.ServerUrlStorage
import dev.inmo.wishlist.features.common.client.models.MainNavigationChainId
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.scaffold.ui.ScaffoldViewConfig
import dev.inmo.wishlist.features.ui.auth.ui.AuthModel
import dev.inmo.wishlist.features.ui.serverUrl.ui.ServerUrlEditPolicy
import dev.inmo.wishlist.features.ui.serverUrl.ui.ServerUrlViewConfig
import dev.inmo.wishlist.features.ui.sidebar.ui.AndroidNavigation
import dev.inmo.wishlist.features.ui.sidebar.ui.SidebarViewConfig
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarViewConfig
import dev.inmo.wishlist.features.ui.users.ui.UserEditViewConfig
import dev.inmo.wishlist.features.ui.users.ui.UsersListViewConfig
import dev.inmo.wishlist.features.users.common.models.UserId
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * Android shell with a process-owned scaffold and an optional first-run server editor.
 *
 * @param application Supplies process-scoped storage and resources across Activity recreation.
 */
class ClientAndroidPlugin(
    private val application: Application
) : StartPlugin {
    /** Keeps Settings on the current stack so that discarding an edit returns to a real screen. */
    override fun Module.setupDI(config: JsonObject) {
        with(ClientPlugin) {
            setupDI(config)
        }

        single {
            AuthServerSwitch(get())
        }
        single<ServerUrlEditPolicy> {
            AndroidServerUrlEditPolicy(
                get<AuthModel>(),
                get<AuthServerSwitch>(),
                get<CoroutineScope>(),
            )
        }

        single<NavigationConfigsRepo<ViewConfig>> {
            val root = get<NavigationChain<ViewConfig>>()
            val snapshots = NavigationConfigsRepo.InMemory<ViewConfig>()
            object : NavigationConfigsRepo<ViewConfig> by snapshots {
                /**
                 * The library appends restored nodes. An empty restore over a live root restarts
                 * observation without replacing the existing nodes or their editor ViewModels.
                 */
                override fun get(): ConfigHolder<ViewConfig>? = if (root.stackFlow.value.isEmpty()) {
                    snapshots.get()
                } else {
                    ConfigHolder.Chain(null)
                }
            }
        }
        single<AndroidNavigation> {
            val root = get<NavigationChain<ViewConfig>>()
            object : AndroidNavigation {
                /** Opens the profile editor only when the scaffold has a main navigation slot. */
                override suspend fun settings(userId: UserId) {
                    root.findInSubTree(MainNavigationChainId)?.push(UserEditViewConfig(userId))
                }

                /** Keeps one server editor above the scaffold, including for read-only access. */
                override suspend fun server() {
                    if (root.stackFlow.value.lastOrNull()?.config is ScaffoldViewConfig) {
                        root.push(ServerUrlViewConfig())
                    }
                }
            }
        }
        single<Context> {
            application
        }
        single<Resources> {
            application.resources
        }
        single<Application> {
            application
        }
    }

    /**
     * Seeds one root before drawing. The server editor covers the scaffold until its first save,
     * so setup does not mount a second scaffold or start an anonymous directory before selection.
     */
    override suspend fun startPlugin(koin: Koin) {
        ClientPlugin.mainScaffoldConfigProvider = {
            ScaffoldViewConfig(
                topConfig = TopBarViewConfig(),
                leftConfig = SidebarViewConfig(),
                mainConfig = UsersListViewConfig(),
            )
        }
        val firstRun = koin.get<ServerUrlStorage>().getServerUrl().isNullOrBlank()
        val editor = if (firstRun) {
            ConfigHolder.Node<ViewConfig>(
                config = ServerUrlViewConfig(),
                subnode = null,
                subchains = emptyList(),
            )
        } else {
            null
        }
        val scaffold = ConfigHolder.Node<ViewConfig>(
            config = ClientPlugin.mainScaffoldConfig,
            subnode = editor,
            subchains = emptyList(),
        )
        koin.get<NavigationConfigsRepo<ViewConfig>>().save(ConfigHolder.Chain(scaffold))
        ClientPlugin.startPlugin(koin)
        super.startPlugin(koin)
    }
}
