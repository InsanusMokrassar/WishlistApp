package dev.inmo.wishlist.features.ui.adminPanel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the admin wishlist detail screen. Shows items inline. */
class AdminWishlistView(
    chain: NavigationChain<ViewConfig>,
    config: AdminWishlistViewConfig,
) : ComposeView<AdminWishlistViewConfig, ViewConfig, AdminWishlistViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: AdminWishlistViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminWishlistView)
    }

    override val title: String
        @Composable get() {
            val wishlist by viewModel.wishlistState.collectAsState()
            return wishlist?.title ?: "#${config.wishlistId.long}"
        }

    /** Stacks item details and separately confirmed deletion controls under the wishlist actions. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val wishlist by viewModel.wishlistState.collectAsState()
        val items by viewModel.itemsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(
                        AdminPanelStrings.backButton.translation(resources),
                        viewModel::onBack,
                    )
                    OutlinedButton(
                        onClick = viewModel::onEditWishlist,
                        enabled = !loading,
                    ) {
                        Text(AdminPanelStrings.editButton.translation(resources))
                    }
                }
            }
            if (loading) {
                item {
                    CircularProgressIndicator()
                }
                return@LazyColumn
            }
            item {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                )
                wishlist?.let {
                    value ->
                    Text("${AdminPanelStrings.ownerIdLabel.translation(resources)} #${value.userId.long}")
                }
            }
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        AdminPanelStrings.itemsSection.translation(resources),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = viewModel::onAddItem) {
                        Text(AdminPanelStrings.addItemButton.translation(resources))
                    }
                }
            }
            if (items.isEmpty()) {
                item {
                    Text(AdminPanelStrings.emptyItems.translation(resources))
                }
            }
            items(
                items,
                key = {
                    it.id.long
                },
            ) {
                item ->
                var deleting by remember(item.id) {
                    mutableStateOf(false)
                }
                SectionCard {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (item.approximatePrice != null) {
                        Text("${item.approximatePrice} ${item.priceUnits}".trim())
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                viewModel.onEditItem(item.id)
                            },
                        ) {
                            Text(AdminPanelStrings.editButton.translation(resources))
                        }
                        TextButton(
                            onClick = {
                                deleting = true
                            },
                        ) {
                            Text(
                                AdminPanelStrings.deleteButton.translation(resources),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                if (deleting) {
                    AlertDialog(
                        onDismissRequest = {
                            deleting = false
                        },
                        title = {
                            Text(AdminPanelStrings.deleteButton.translation(resources))
                        },
                        text = {
                            Text(item.title)
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    deleting = false
                                    viewModel.onDeleteItem(item.id)
                                },
                            ) {
                                Text(AdminPanelStrings.confirmButton.translation(resources))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    deleting = false
                                },
                            ) {
                                Text(AdminPanelStrings.cancelButton.translation(resources))
                            }
                        },
                    )
                }
            }
        }
    }
}
