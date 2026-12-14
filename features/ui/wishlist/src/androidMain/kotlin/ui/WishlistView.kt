package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the wishlist detail screen. */
class WishlistView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistViewConfig,
) : ComposeView<WishlistViewConfig, ViewConfig, WishlistViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistView)
    }

    override val title: String
        @Composable get() {
            val wishlist by viewModel.wishlistState.collectAsState()
            return wishlist?.title ?: ""
        }

    /** Keeps the toolbar, request feedback and item collection in a single scrolling grid. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val wishlist by viewModel.wishlistState.collectAsState()
        val backLabel by viewModel.backLabelState.collectAsState()
        val items by viewModel.itemsState.collectAsState()
        val sortMode by viewModel.sortModeState.collectAsState()
        val sortedItems by viewModel.sortedItemsState.collectAsState()
        val viewMode by viewModel.viewModeState.collectAsState()
        val isOwner by viewModel.isOwnerState.collectAsState()
        val canCopy by viewModel.canCopyState.collectAsState()
        val copyRequested by viewModel.copyRequestedState.collectAsState()
        val copyFailed by viewModel.copyFailedState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val currencyEnabled by viewModel.currencyEnabledState.collectAsState()
        val currencies by viewModel.currenciesState.collectAsState()
        val selectedCurrency by viewModel.selectedCurrencyState.collectAsState()
        val rates by viewModel.ratesState.collectAsState()
        val costSortAvailable by viewModel.costSortAvailableState.collectAsState()
        val sortSelectorVisible by viewModel.sortSelectorVisibleState.collectAsState()

        WishlistCollection(viewMode) {
            wishlist?.let {
                current ->
                fullWidth {
                    Text(
                        current.title,
                        modifier = Modifier.semantics {
                            heading()
                        },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }

            fullWidth {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(
                        backLabel ?: WishlistStrings.backButton.translation(resources),
                        viewModel::onBack,
                    )
                    if (isOwner && !loading) {
                        Button(onClick = viewModel::onAddItem) {
                            Text(WishlistStrings.addItemButton.translation(resources))
                        }
                        OutlinedButton(onClick = viewModel::onEditWishlist) {
                            Text(WishlistStrings.editButton.translation(resources))
                        }
                    }
                    if (canCopy && !loading) {
                        Button(
                            onClick = viewModel::onCopyWishlist,
                            enabled = !copyRequested,
                        ) {
                            Text(WishlistStrings.copyWishlistButton.translation(resources))
                        }
                    }
                    if (!loading && items.isNotEmpty()) {
                        DisplayOptions {
                            ViewModeSelector(
                                selected = viewMode,
                                onViewModeSelected = viewModel::onViewModeSelected,
                            )
                            if (sortSelectorVisible) {
                                WishlistSortSelector(
                                    selected = sortMode,
                                    onSortModeSelected = viewModel::onSortModeSelected,
                                    noneLabel = WishlistStrings.sortDefault,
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
            if (copyRequested) {
                fullWidth {
                    Text(WishlistStrings.copyQueued.translation(resources))
                }
            }
            if (copyFailed) {
                fullWidth {
                    Text(
                        WishlistStrings.copyFailed.translation(resources),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            when {
                loading -> fullWidth {
                    Text(WishlistStrings.loading.translation(resources))
                }
                items.isEmpty() -> fullWidth {
                    Text(WishlistStrings.emptyItems.translation(resources))
                }
                else -> gridItems(sortedItems) {
                    item ->
                    CollectionItem(
                        viewMode,
                        item,
                        null,
                        selectedCurrency,
                        rates,
                        viewModel::loadImageBytes,
                    ) {
                        viewModel.onViewItem(item.id)
                    }
                }
            }
        }
    }
}
