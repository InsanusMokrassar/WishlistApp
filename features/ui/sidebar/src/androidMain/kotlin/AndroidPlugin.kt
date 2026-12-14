package dev.inmo.wishlist.features.ui.sidebar

import dev.inmo.micro_utils.koin.singleWithRandomQualifier
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.sidebar.ui.PhoneNavigationViewModel
import dev.inmo.wishlist.features.ui.sidebar.ui.SidebarView
import dev.inmo.wishlist.features.ui.sidebar.ui.SidebarViewConfig
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module

/** Registers the native navigation bar with the shared sidebar model and config. */
object AndroidPlugin : StartPlugin {
    /** Keeps Android independent of the Web pinned-list and count reloads. */
    override fun Module.setupDI(config: JsonObject) {
        with(Plugin) {
            setupDI(config)
        }
        factory {
            PhoneNavigationViewModel(
                node = it.get(),
                model = get(),
                auth = get(),
                interactor = get(),
                navigation = get(),
            )
        }
        singleWithRandomQualifier<NavigationNodeFactory<ViewConfig>> {
            NavigationNodeFactory.Typed<SidebarViewConfig, ViewConfig> {
                chain, cfg ->
                SidebarView(
                    chain,
                    cfg,
                )
            }
        }
    }

    /** Starts the shared sidebar after platform setup. */
    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
        Plugin.startPlugin(koin)
    }
}
