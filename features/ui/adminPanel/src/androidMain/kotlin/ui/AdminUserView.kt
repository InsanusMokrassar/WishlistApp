package dev.inmo.wishlist.features.ui.adminPanel.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the admin user detail screen. */
class AdminUserView(
    chain: NavigationChain<ViewConfig>,
    config: AdminUserViewConfig,
) : ComposeView<AdminUserViewConfig, ViewConfig, AdminUserViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: AdminUserViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminUserView)
    }

    override val title: String
        @Composable get() {
            val user by viewModel.userState.collectAsState()
            return user?.username?.string ?: "#${config.userId.long}"
        }

    /** Keeps the account name, edit action and each wishlist reachable in one scrolling list. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val user by viewModel.userState.collectAsState()
        val wishlists by viewModel.wishlistsState.collectAsState()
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
                        onClick = viewModel::onEditUser,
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
            }
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        AdminPanelStrings.userWishlistsSection.translation(resources),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(onClick = viewModel::onAddWishlist) {
                        Text(AdminPanelStrings.addWishlistForUserButton.translation(resources))
                    }
                }
            }
            if (wishlists.isEmpty()) {
                item {
                    Text(AdminPanelStrings.noWishlistsForUser.translation(resources))
                }
            }
            items(wishlists) {
                wishlist ->
                ListRow(
                    onSelect = {
                        viewModel.onOpenWishlist(wishlist.id)
                    },
                ) {
                    Row {
                        Text(
                            wishlist.title,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "#${wishlist.id.long}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
