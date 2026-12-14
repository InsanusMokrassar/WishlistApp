package dev.inmo.wishlist.features.ui.topBar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.compose.InjectNavigationChain
import dev.inmo.navigation.compose.InjectNavigationNode
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.auth.ui.AuthViewConfig
import dev.inmo.wishlist.features.ui.auth.ui.LocalAuthHeader
import dev.inmo.wishlist.features.ui.topBar.TopBarStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Android Compose-Material3 view for the top bar.
 *
 * Renders the current destination title and embeds the
 * auth widget via a nested navigation chain pointing at [AuthViewConfig].
 */
class TopBarView(
    chain: NavigationChain<ViewConfig>,
    config: TopBarViewConfig,
) : ComposeView<TopBarViewConfig, ViewConfig, TopBarViewModel>(config, chain) {
    override val viewModel: TopBarViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@TopBarView)
    }

    /** Provides the same title row to new and retained account nodes, leaving a separate line for errors. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val titleProviders by viewModel.titleProviders.collectAsState()
        val header: @Composable (@Composable () -> Unit) -> Unit = {
            actions ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(
                        horizontal = 16.dp,
                        vertical = 6.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    titleProviders.lastOrNull()?.title?.takeIf {
                        it.isNotBlank()
                    } ?: TopBarStrings.appTitle.translation(resources),
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                    },
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                actions()
            }
        }

        Column {
            CompositionLocalProvider(LocalAuthHeader provides header) {
                val account = remember(this@TopBarView) {
                    subchainsFlow.value.firstOrNull {
                        it.stackFlow.value.lastOrNull()?.config is AuthViewConfig
                    }
                }
                if (account != null) {
                    SubchainsHost {
                        it === account
                    }
                } else {
                    InjectNavigationChain<ViewConfig> {
                        val initial = remember {
                            AuthViewConfig()
                        }
                        InjectNavigationNode(initial)
                    }
                }
            }
        }
    }
}
