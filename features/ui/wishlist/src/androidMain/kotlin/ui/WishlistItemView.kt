package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.currency.common.utils.formatItemPriceWithAmount
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.wishlist.common.models.displayText
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 read-only view for a single wishlist item. */
class WishlistItemView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistItemViewConfig,
) : ComposeView<WishlistItemViewConfig, ViewConfig, WishlistItemViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistItemViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistItemView)
    }

    override val title: String
        @Composable get() {
            val resources = LocalResources.current
            val item by viewModel.itemState.collectAsState()
            return item?.title ?: WishlistStrings.viewItemTitle.translation(resources)
        }

    /** Places the selected image first and only mounts booking for eligible non-owners. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val item by viewModel.itemState.collectAsState()
        val backLabel by viewModel.backLabelState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val isOwner by viewModel.isOwnerState.collectAsState()
        val canCopy by viewModel.canCopyState.collectAsState()
        val currencyEnabled by viewModel.currencyEnabledState.collectAsState()
        val currencies by viewModel.currenciesState.collectAsState()
        val selectedCurrency by viewModel.selectedCurrencyState.collectAsState()
        val rates by viewModel.ratesState.collectAsState()

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BackButton(
                backLabel ?: WishlistStrings.backButton.translation(resources),
                viewModel::onBack,
            )
            if (loading) {
                Text(WishlistStrings.loading.translation(resources))
                return@Column
            }
            val gift = item ?: return@Column
            var selected by remember(
                gift.id,
                gift.imageIds,
            ) {
                mutableStateOf(0)
            }
            val media = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium)
            val image = gift.imageIds.getOrNull(selected)
            if (image == null) {
                WishlistItemImagePlaceholder(
                    modifier = media,
                    contentDescription = WishlistStrings.itemImagePlaceholderAlt.translation(resources),
                )
            } else {
                RemoteImage(
                    key = image.string,
                    loader = {
                        viewModel.loadImageBytes(image)
                    },
                    contentDescription = gift.title,
                    modifier = media,
                )
            }
            if (gift.imageIds.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gift.imageIds.forEachIndexed {
                        index, id ->
                        RemoteImage(
                            key = id.string,
                            loader = {
                                viewModel.loadImageBytes(id)
                            },
                            contentDescription = "${gift.title} · ${index + 1}/${gift.imageIds.size}",
                            modifier = Modifier.size(50.dp).clip(MaterialTheme.shapes.small)
                                .border(
                                    2.dp,
                                    if (selected == index) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    MaterialTheme.shapes.small,
                                )
                                .selectable(selected == index) {
                                    selected = index
                                },
                        )
                    }
                }
            }

            SectionCard {
                Text(
                    gift.title,
                    style = MaterialTheme.typography.titleLarge,
                )
                PriorityBadge(gift.priority)
                if (isOwner) {
                    Button(
                        onClick = viewModel::onEditItem,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(WishlistStrings.editButton.translation(resources))
                    }
                }
                if (canCopy) {
                    Button(
                        onClick = viewModel::onCopyItem,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(WishlistStrings.copyItemButton.translation(resources))
                    }
                }
                if (gift.description.isNotBlank()) Text(gift.description)
                val price = formatItemPriceWithAmount(
                    gift.approximatePrice,
                    gift.priceUnits,
                    gift.amount,
                    selectedCurrency,
                    rates,
                )
                Text(
                    price.ifEmpty {
                        WishlistStrings.noPrice.translation(resources)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (currencyEnabled && currencies.isNotEmpty()) {
                    CurrencySelector(
                        currencies = currencies,
                        selected = selectedCurrency,
                        onCurrencySelected = viewModel::onCurrencySelected,
                    )
                }
                if (gift.links.isNotEmpty()) {
                    Text(
                        WishlistStrings.linksLabel.translation(resources),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    gift.links.forEach {
                        link ->
                        Text(link.displayText)
                    }
                }
            }
            if (canCopy) {
                viewModel.additionalConfigsProviders.forEach {
                    provider ->
                    WishlistItemAdditionalConfigView(
                        provider,
                        gift,
                        this@WishlistItemView,
                    )
                }
            }
        }
    }
}
