package dev.inmo.wishlist.features.ui.sidebar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.sidebar.SidebarStrings
import dev.inmo.wishlist.features.ui.topBar.TopBarStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Bottom navigation on phones, with a dismissible sheet for account and server settings.
 *
 * @param chain The Android scaffold's navigation slot.
 * @param config Configuration identifying this sidebar node.
 */
class SidebarView(
    chain: NavigationChain<ViewConfig>,
    config: SidebarViewConfig,
) : ComposeView<SidebarViewConfig, ViewConfig, PhoneNavigationViewModel>(
    config,
    chain,
) {
    /** Navigation state belongs to the stable scaffold slot. */
    override val viewModel: PhoneNavigationViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@SidebarView)
    }

    /** Editors handle their own navigation. The IME takes priority on short displays. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val caller by viewModel.caller.collectAsState()
        val admin by viewModel.admin.collectAsState()
        val section by viewModel.section.collectAsState()
        var more by remember(caller) {
            mutableStateOf(false)
        }
        if (section == null || WindowInsets.ime.getBottom(LocalDensity.current) > 0) return

        val backDestination by viewModel.backDestination.collectAsState()
        BackHandler(enabled = backDestination != null) {
            backDestination?.let(viewModel::select)
        }

        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Destination(
                    SidebarStrings.home.translation(resources),
                    Icons.Outlined.Home,
                    !more && section == SidebarSection.MyLists,
                    caller != null,
                ) {
                    viewModel.select(SidebarSection.MyLists)
                }
                Destination(
                    SidebarStrings.browse.translation(resources),
                    Icons.Outlined.Explore,
                    !more && section == SidebarSection.Discover,
                ) {
                    viewModel.select(SidebarSection.Discover)
                }
                Destination(
                    SidebarStrings.saved.translation(resources),
                    Icons.Outlined.BookmarkBorder,
                    !more && section == SidebarSection.Reserved,
                    caller != null,
                ) {
                    viewModel.select(SidebarSection.Reserved)
                }
                Destination(
                    SidebarStrings.more.translation(resources),
                    Icons.Outlined.MoreHoriz,
                    more || section == SidebarSection.Admin,
                ) {
                    more = true
                }
            }
        }

        if (more) {
            ModalBottomSheet(
                onDismissRequest = {
                    more = false
                },
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                ) {
                    Text(
                        SidebarStrings.more.translation(resources),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    TextButton(
                        onClick = {
                            more = false
                            viewModel.select(SidebarSection.Settings)
                        },
                        enabled = caller != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            SidebarStrings.settings.translation(resources),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (caller != null && admin) {
                        TextButton(
                            onClick = {
                                more = false
                                viewModel.select(SidebarSection.Admin)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                SidebarStrings.adminPanel.translation(resources),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    HorizontalDivider()
                    TextButton(
                        onClick = {
                            more = false
                            viewModel.openServer()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.Outlined.Dns,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            TopBarStrings.changeServerUrlButton.translation(resources),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/** Gives each labeled action a quarter of the bar and exposes selection to assistive technology. */
@Composable
private fun RowScope.Destination(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean = true,
    onSelect: () -> Unit,
) {
    val palette = MaterialTheme.colorScheme
    val color = when {
        !enabled -> palette.onSurface.copy(alpha = 0.38f)
        selected -> palette.primary
        else -> palette.onSurfaceVariant
    }
    Column(
        modifier = Modifier.weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) palette.primaryContainer else palette.surface)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                onClick = onSelect,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = color,
        )
        Text(
            label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = color,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
