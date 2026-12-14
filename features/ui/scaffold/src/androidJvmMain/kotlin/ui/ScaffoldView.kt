package dev.inmo.wishlist.features.ui.scaffold.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.inmo.navigation.compose.InjectNavigationChain
import dev.inmo.navigation.compose.InjectNavigationNode
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationChainId
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.LeftNavigationChainId
import dev.inmo.wishlist.features.common.client.models.MainNavigationChainId
import dev.inmo.wishlist.features.common.client.models.TopNavigationChainId
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Compose view for Android and Desktop for the scaffold layout.
 *
 * Renders up to three navigation sub-chains laid out as:
 * - top slot: full-width row at the top of the screen
 * - left slot: fixed left column on Desktop or bottom navigation on Android
 * - main slot: flexible [Box] filling remaining width and height
 *
 * A slot is only rendered when the corresponding config in [ScaffoldViewConfig] is non-null.
 *
 * Each slot is given a stable [dev.inmo.navigation.core.NavigationChainId]
 * (`TopNavigationChainId` / `LeftNavigationChainId` / `MainNavigationChainId`) so the chains are
 * addressable by slot — e.g. the top bar locates the main chain by id, and a restored hierarchy can
 * be matched to the correct slot. Reattaching the Android host keeps the current screen and drafts.
 *
 * @param navigationBelowContent Moves the optional navigation slot under the main pane on phones.
 */
class ScaffoldView(
    chain: NavigationChain<ViewConfig>,
    config: ScaffoldViewConfig,
    private val navigationBelowContent: Boolean = false,
) : ComposeView<ScaffoldViewConfig, ViewConfig, ScaffoldViewModel>(config, chain) {

    override val viewModel: ScaffoldViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@ScaffoldView)
    }

    /**
     * Android mounts a chain directly on this scaffold so that even its first node provides its
     * own context to nested controls. A returning host draws that chain without injecting a seed.
     */
    @Composable
    private fun Slot(
        id: NavigationChainId,
        initial: ViewConfig?,
    ) {
        if (initial == null) return
        if (!navigationBelowContent) {
            InjectNavigationChain<ViewConfig>(id = id) {
                InjectNavigationNode(initial)
            }
            return
        }
        val slot = remember(
            this,
            id,
        ) {
            subchainsFlow.value.firstOrNull {
                it.id == id
            } ?: createSubChain(
                initial,
                id,
            )?.second
        }
        SubchainsHost {
            it === slot
        }
    }

    /** Reuses the navigation slot for both placements. */
    @Composable
    private fun navigationSlot() {
        Slot(
            LeftNavigationChainId,
            viewModel.config.leftConfig,
        )
    }

    /** Measures the pinned chrome before assigning the remaining height to the main chain. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val cfg = viewModel.config

        Column(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
            Slot(
                TopNavigationChainId,
                cfg.topConfig,
            )
            Row(modifier = androidx.compose.ui.Modifier.fillMaxWidth().weight(1f)) {
                if (!navigationBelowContent) navigationSlot()
                cfg.mainConfig?.let { mainConfig ->
                    Box(modifier = androidx.compose.ui.Modifier.weight(1f).fillMaxHeight()) {
                        Slot(
                            MainNavigationChainId,
                            mainConfig,
                        )
                    }
                }
            }
            if (navigationBelowContent) navigationSlot()
        }
    }
}
