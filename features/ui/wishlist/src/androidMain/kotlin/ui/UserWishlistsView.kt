package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 list of every item across a user's wishlists. Uses the shared [ListRow]. */
class UserWishlistsView(
    chain: NavigationChain<ViewConfig>,
    config: UserWishlistsViewConfig,
) : ComposeView<UserWishlistsViewConfig, ViewConfig, UserWishlistsViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserWishlistsViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserWishlistsView)
    }

    override val title: String
        @Composable get() {
            val resources = LocalResources.current
            val userName by viewModel.userNameState.collectAsState()
            return userName?.let {
                WishlistStrings.userWishesTitleFormat.translation(resources).replace("{name}", it)
            } ?: WishlistStrings.allItemsTitle.translation(resources)
        }

    /** Shares the grid and row rendering path for grouped and sorted results. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val sections by viewModel.sectionsState.collectAsState()
        val backLabel by viewModel.backLabelState.collectAsState()
        val sortMode by viewModel.sortModeState.collectAsState()
        val sortedItems by viewModel.sortedItemsState.collectAsState()
        val viewMode by viewModel.viewModeState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val currencyEnabled by viewModel.currencyEnabledState.collectAsState()
        val currencies by viewModel.currenciesState.collectAsState()
        val selectedCurrency by viewModel.selectedCurrencyState.collectAsState()
        val rates by viewModel.ratesState.collectAsState()
        val costSortAvailable by viewModel.costSortAvailableState.collectAsState()
        val isOwner by viewModel.isOwnerState.collectAsState()
        val sortSelectorVisible by viewModel.sortSelectorVisibleState.collectAsState()

        WishlistCollection(viewMode) {
            fullWidth {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(
                        backLabel ?: WishlistStrings.usersListBackLabel.translation(resources),
                        viewModel::onBack,
                    )
                    CreateWishlistButton(
                        isOwner,
                        viewModel::onCreateWishlist,
                    )
                    OutlinedButton(onClick = viewModel::onOpenProfile) {
                        Text(WishlistStrings.profileButton.translation(resources))
                    }
                    if (!loading && sections.isNotEmpty()) {
                        DisplayOptions {
                            ViewModeSelector(
                                selected = viewMode,
                                onViewModeSelected = viewModel::onViewModeSelected,
                            )
                            if (sortSelectorVisible) {
                                WishlistSortSelector(
                                    selected = sortMode,
                                    onSortModeSelected = viewModel::onSortModeSelected,
                                    availableModes = sortModesFor(costSortAvailable),
                                )
                            }
                            if (currencyEnabled && currencies.isNotEmpty()) {
                                CurrencySelector(
                                    currencies = currencies,
                                    selected = selectedCurrency,
                                    onCurrencySelected = viewModel::onCurrencySelected,
                                )
                            }
                        }
                    }
                }
            }
            when {
                loading -> fullWidth {
                    Text(WishlistStrings.loading.translation(resources))
                }
                sections.isEmpty() -> fullWidth {
                    Text(WishlistStrings.emptyItems.translation(resources))
                }
                sortMode == WishlistSortMode.None -> sections.forEach {
                    section ->
                    fullWidth {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    viewModel.onWishlistSelected(section.wishlist)
                                },
                            ) {
                                Text(
                                    section.wishlist.title,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            if (isOwner) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.onCreateItem(section.wishlist)
                                    },
                                ) {
                                    Text(WishlistStrings.addItemButton.translation(resources))
                                }
                            }
                        }
                    }
                    if (section.items.isEmpty()) {
                        fullWidth {
                            Text(WishlistStrings.emptyItems.translation(resources))
                        }
                    }
                    gridItems(section.items) {
                        item ->
                        CollectionItem(
                            viewMode,
                            item,
                            null,
                            selectedCurrency,
                            rates,
                            viewModel::loadImageBytes,
                        ) {
                            viewModel.onItemSelected(item)
                        }
                    }
                }
                else -> gridItems(sortedItems) {
                    sorted ->
                    CollectionItem(
                        viewMode,
                        sorted.item,
                        sorted.wishlistTitle,
                        selectedCurrency,
                        rates,
                        viewModel::loadImageBytes,
                    ) {
                        viewModel.onItemSelected(sorted.item)
                    }
                }
            }
        }
    }
}
