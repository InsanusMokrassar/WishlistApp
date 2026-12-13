package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.ActionBar
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.DetailField
import dev.inmo.wishlist.features.common.client.ui.components.DetailLayout
import dev.inmo.wishlist.features.common.client.ui.components.DetailMedia
import dev.inmo.wishlist.features.common.client.ui.components.LinkRow
import dev.inmo.wishlist.features.common.client.ui.components.PriceTag
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.currency.common.utils.formatItemPriceWithAmount
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.wishlist.common.models.WishlistsFeatureItem
import dev.inmo.wishlist.features.wishlist.common.models.displayText
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Shows the gallery above item details on compact screens and alongside them on desktop.
 *
 * @param chain Parent navigation chain for the item and inline extensions.
 * @param config Identifies the item and its wishlist.
 */
class WishlistItemView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistItemViewConfig,
) : ComposeView<WishlistItemViewConfig, ViewConfig, WishlistItemViewModel>(config, chain), TopBarTitleProvider {
    /** Owns item data, permissions and navigation. */
    override val viewModel: WishlistItemViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistItemView)
    }

    /** Uses a generic breadcrumb while the item loads. */
    override val title: String
        @Composable get() {
            val item by viewModel.itemState.collectAsState()
            return item?.title ?: WishlistStrings.viewItemTitle.translation()
        }

    /**
     * Selection belongs to this item and photo list only. Empty galleries retain the shared
     * placeholder. A single image needs no controls.
     */
    @Composable
    private fun Gallery(item: WishlistsFeatureItem) {
        val images = item.imageIds
        if (images.isEmpty()) {
            DetailMedia(tintClass(item.id.long))
            return
        }

        var selected by remember(
            item.id,
            images,
        ) {
            mutableStateOf(0)
        }

        // DetailMedia only supports a tint, so position a real image and count together.
        Div({
            classes(WishlistItemViewStylesheet.preview)
        }) {
            Img(
                src = viewModel.imageUrl(images[selected]),
                alt = item.title,
            ) {
                classes(CalmStudioStyleSheet.`main-img`)
            }
            if (images.size > 1) {
                Span({
                    classes(WishlistItemViewStylesheet.counter)
                }) {
                    Text("${selected + 1} / ${images.size}")
                }
            }
        }

        if (images.size > 1) {
            val label = WishlistStrings.imagesLabel.translation()
            Div({
                classes(WishlistItemViewStylesheet.thumbStrip)
            }) {
                images.forEachIndexed { index, id ->
                    // CalmButton has no image slot or pressed state.
                    Button({
                        type(ButtonType.Button)
                        attr(
                            "aria-label",
                            "$label ${index + 1} / ${images.size}",
                        )
                        attr(
                            "aria-pressed",
                            (selected == index).toString(),
                        )
                        onClick {
                            selected = index
                        }
                    }) {
                        Img(
                            src = viewModel.imageUrl(id),
                            alt = "",
                        )
                    }
                }
            }
        }
    }

    /**
     * Mount the booking chain only for authenticated visitors. Owner reads are forbidden
     * and guests have no session. Other extensions retain their own visibility rules.
     */
    @Composable
    private fun Actions(item: WishlistsFeatureItem) {
        val isOwner by viewModel.isOwnerState.collectAsState()
        val canCopy by viewModel.canCopyState.collectAsState()
        val providers = viewModel.additionalConfigsProviders.filter { provider ->
            provider !is BookingConfigsProvider || canCopy
        }
        if (!isOwner && !canCopy && providers.isEmpty()) {
            return
        }

        ActionBar {
            if (isOwner) {
                CalmButton(
                    text = WishlistStrings.editButton.translation(),
                    onClick = viewModel::onEditItem,
                    leadingIcon = CalmIcons.edit,
                )
            }
            if (canCopy) {
                CalmButton(
                    text = WishlistStrings.copyItemButton.translation(),
                    onClick = viewModel::onCopyItem,
                )
            }
            providers.forEach { provider ->
                WishlistItemAdditionalConfigView(
                    provider,
                    item,
                    this@WishlistItemView,
                )
            }
        }
    }

    /** Render a single responsive layout only after the item finishes loading. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        Style(WishlistItemViewStylesheet)
        val item by viewModel.itemState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val currencyEnabled by viewModel.currencyEnabledState.collectAsState()
        val currencies by viewModel.currenciesState.collectAsState()
        val selectedCurrency by viewModel.selectedCurrencyState.collectAsState()
        val rates by viewModel.ratesState.collectAsState()

        ContentColumn {
            val current = item
            if (loading || current == null) {
                Subline(WishlistStrings.loading.translation())
                return@ContentColumn
            }

            // DetailLayout has no attributes slot for view-specific responsive styles.
            Div({
                classes(WishlistItemViewStylesheet.screen)
            }) {
                DetailLayout(
                    gallery = {
                        Gallery(current)
                    },
                    body = {
                        H1 {
                            Text(current.title)
                        }
                        Div({
                            classes(WishlistItemViewStylesheet.priorityRow)
                        }) {
                            PriorityBadge(current.priority)
                        }

                        Actions(current)

                        if (current.description.isNotBlank()) {
                            DetailField(
                                WishlistStrings.descriptionLabel.translation(),
                                current.description,
                            )
                        }

                        DetailField(WishlistStrings.priceLabel.translation()) {
                            val priceText = formatItemPriceWithAmount(
                                current.approximatePrice,
                                current.priceUnits,
                                current.amount,
                                selectedCurrency,
                                rates,
                            )
                            // DetailField has no horizontal slot for the price and currency.
                            Div({
                                classes(WishlistItemViewStylesheet.priceRow)
                            }) {
                                PriceTag(priceText.ifEmpty {
                                    WishlistStrings.noPrice.translation()
                                })
                                if (currencyEnabled && currencies.isNotEmpty()) {
                                    CurrencySelector(
                                        currencies = currencies,
                                        selected = selectedCurrency,
                                        onCurrencySelected = viewModel::onCurrencySelected,
                                    )
                                }
                            }
                        }

                        DetailField(WishlistStrings.linksLabel.translation()) {
                            if (current.links.isEmpty()) {
                                Div({
                                    classes(CalmStudioStyleSheet.`val`)
                                }) {
                                    Text(WishlistStrings.noLinks.translation())
                                }
                            } else {
                                current.links.forEach { link ->
                                    LinkRow(
                                        text = link.displayText,
                                        href = link.url,
                                    )
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}
