@file:OptIn(org.jetbrains.compose.web.ExperimentalComposeWebSvgApi::class)

package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.inmo.micro_utils.coroutines.compose.StyleSheetsAggregator
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcon
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.EmptyState
import dev.inmo.wishlist.features.common.client.ui.components.ItemGrid
import dev.inmo.wishlist.features.common.client.ui.components.ModalBody
import dev.inmo.wishlist.features.common.client.ui.components.ModalFooter
import dev.inmo.wishlist.features.common.client.ui.components.ModalHeader
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.RowsList
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.Toaster
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.ui.wishlist.labelResource
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.ElementBuilder
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.TagElement
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.svg.Path
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

private object WishlistDetailStyles : StyleSheet() {
    val wishlistDesktopControls by style {
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style { property("display", "none") }
        }
    }

    val wishlistMobileToolbar by style {
        property("display", "none")
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("display", "flex")
                property("align-items", "center")
                property("gap", "8px")
                property("margin", "12px 0 16px")
                property("justify-content", "flex-end")
            }
            "button" style {
                property("min-height", "44px")
                property("white-space", "normal")
            }
            ".primary" style {
                property("margin-inline-end", "auto")
                property("min-width", "0")
            }
            ".seg, .iconbtn" style { property("flex-shrink", "0") }
            ".seg button, .iconbtn" style {
                property("width", "44px")
                property("padding", "0")
            }
            ".seg" style { property("padding", "0") }
            ".seg svg" style { property("width", "17px"); property("height", "17px") }
            ".seg button.on" style {
                property("background", "var(--cs-accent-soft)")
                property("color", "var(--cs-accent)")
            }
        }
    }

    val wishlistDetailContent by style {
        property("overflow-wrap", "anywhere")
        ".pagehead h1" style { property("min-width", "0") }
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            ".grid" style {
                property("grid-template-columns", "repeat(2, minmax(0, 1fr))")
                property("gap", "10px")
            }
            ".card .media" style { property("height", "92px") }
            ".card .c" style { property("padding", "10px") }
            ".card h3" style {
                property("display", "-webkit-box")
                property("-webkit-line-clamp", "3")
                property("-webkit-box-orient", "vertical")
                property("overflow", "hidden")
            }
            ".row" style {
                property("gap", "10px")
                property("padding", "10px")
            }
            ".row .titlepill" style {
                property("align-items", "flex-start")
                property("flex-direction", "column")
                property("gap", "4px")
            }
            ".row .rprice" style {
                property("max-width", "35%")
                property("text-align", "end")
            }
        }
    }

    val wishlistOptionsBody by style {
        property("display", "grid")
        property("gap", "12px")
        "label" style {
            property("display", "grid")
            property("gap", "4px")
            property("min-width", "0")
        }
        "select" style { property("width", "100%") }
    }

    init { StyleSheetsAggregator.addStyleSheet(this) }
}

/** Web wishlist detail with compact controls and a two-column mobile grid. */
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

    /** Copies the current page URL to the clipboard, the web client's "Share" behavior. */
    private fun shareLink() {
        runCatching { window.navigator.asDynamic().clipboard?.writeText(window.location.href) }
        Toaster.show(WishlistStrings.shareLinkCopiedToast.translation())
    }

    @Composable
    override fun onDraw() {
        super.onDraw()
        val wishlist by viewModel.wishlistState.collectAsState()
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

        var optionsOpen by remember { mutableStateOf(false) }
        val primaryAction: @Composable () -> Unit = {
            when {
                isOwner -> CalmButton(
                    text = WishlistStrings.addItemButton.translation(),
                    onClick = { viewModel.onAddItem() },
                    variant = CalmButtonVariant.Primary,
                    leadingIcon = CalmIcons.plus,
                )
                canCopy -> CalmButton(
                    text = WishlistStrings.copyWishlistButton.translation(),
                    onClick = { viewModel.onCopyWishlist() },
                    variant = CalmButtonVariant.Primary,
                    disabled = copyRequested,
                )
            }
        }
        val secondaryActions: @Composable () -> Unit = {
            CalmButton(
                text = WishlistStrings.shareButton.translation(),
                onClick = {
                    optionsOpen = false
                    shareLink()
                },
                leadingIcon = CalmIcons.share,
            )
            if (isOwner) {
                CalmButton(
                    text = WishlistStrings.editButton.translation(),
                    onClick = {
                        optionsOpen = false
                        viewModel.onEditWishlist()
                    },
                    leadingIcon = CalmIcons.edit,
                )
            }
        }
        val hasItems = !loading && items.isNotEmpty()

        ContentColumn {
            Div({ classes(WishlistDetailStyles.wishlistDetailContent) }) {
                PageHead(title = wishlist?.title ?: "", actions = {
                    Div({ classes(WishlistDetailStyles.wishlistDesktopControls) }) {
                        Div({ classes(CalmStudioStyleSheet.acts) }) {
                            secondaryActions()
                            primaryAction()
                        }
                    }
                })
                Div({ classes(WishlistDetailStyles.wishlistMobileToolbar) }) {
                    primaryAction()
                    if (hasItems) {
                        Div({ classes(CalmStudioStyleSheet.seg) }) {
                            listOf(WishlistViewMode.Grid, WishlistViewMode.List).forEach { mode ->
                                val label = mode.labelResource().translation()
                                Button({
                                    type(ButtonType.Button)
                                    attr("aria-label", label)
                                    attr("title", label)
                                    attr("aria-pressed", (mode == viewMode).toString())
                                    if (mode == viewMode) classes(CalmStudioStyleSheet.on)
                                    onClick { viewModel.onViewModeSelected(mode) }
                                }) {
                                    CalmIcon(inner = {
                                        if (mode == WishlistViewMode.Grid) {
                                            Path("M4 4h16v16H4zM12 4v16M4 12h16")
                                        } else {
                                            Path("M4 6h16M4 12h16M4 18h16")
                                        }
                                    })
                                }
                            }
                        }
                    }
                    Button({
                        type(ButtonType.Button)
                        classes(CalmStudioStyleSheet.iconbtn)
                        attr("aria-label", WishlistStrings.optionsButton.translation())
                        attr("aria-haspopup", "dialog")
                        onClick { optionsOpen = true }
                    }) {
                        CalmIcon(inner = { Path("M5 12h.01M12 12h.01M19 12h.01") })
                    }
                }
                if (optionsOpen) {
                    WishlistOptionsDialog(onDismiss = { optionsOpen = false }) {
                        secondaryActions()
                        if (hasItems && sortSelectorVisible) {
                            Label {
                                Text(WishlistStrings.sortLabel.translation())
                                WishlistSortSelector(
                                    selected = sortMode,
                                    onSortModeSelected = viewModel::onSortModeSelected,
                                    noneLabel = WishlistStrings.sortDefault,
                                    availableModes = sortModesFor(costSortAvailable),
                                )
                            }
                        }
                        if (hasItems && currencyEnabled && currencies.isNotEmpty()) {
                            Label {
                                Text(WishlistStrings.currencyLabel.translation())
                                CurrencySelector(currencies, selectedCurrency, viewModel::onCurrencySelected)
                            }
                        }
                    }
                }

                // Async copy result surfaces as a toast (queued / failed), keyed on the view-model state.
                LaunchedEffect(copyRequested) {
                    if (copyRequested) Toaster.show(WishlistStrings.copyQueued.translation())
                }
                LaunchedEffect(copyFailed) {
                    if (copyFailed) Toaster.show(WishlistStrings.copyFailed.translation())
                }

                when {
                    loading -> Subline(WishlistStrings.loading.translation())
                    items.isEmpty() -> EmptyState(
                        icon = CalmIcons.gift,
                        title = WishlistStrings.emptyItems.translation(),
                        action = {
                            if (isOwner) {
                                Div({ classes(WishlistDetailStyles.wishlistDesktopControls) }) {
                                    primaryAction()
                                }
                            }
                        },
                    )
                    else -> {
                        Div({ classes(WishlistDetailStyles.wishlistDesktopControls) }) {
                            WishlistSelectorsRow(
                                sortMode = sortMode,
                                onSortModeSelected = viewModel::onSortModeSelected,
                                costSortAvailable = costSortAvailable,
                                showSortSelector = sortSelectorVisible,
                                noneLabel = WishlistStrings.sortDefault,
                                isCurrenciesFeatureEnabled = currencyEnabled,
                                currencies = currencies,
                                selectedCurrency = selectedCurrency,
                                onCurrencySelected = viewModel::onCurrencySelected,
                                viewMode = viewMode,
                                onViewModeSelected = viewModel::onViewModeSelected
                            )
                        }
                        if (viewMode == WishlistViewMode.Grid) {
                            ItemGrid {
                                sortedItems.forEach { item ->
                                    WishlistItemCard(
                                        item = item,
                                        wishlistTitle = null,
                                        imageUrl = viewModel::imageUrl,
                                        onSelect = { viewModel.onViewItem(item.id) }
                                    )
                                }
                            }
                        } else {
                            RowsList {
                                sortedItems.forEach { item ->
                                    WishlistItemRow(
                                        item = item,
                                        secondaryTitle = null,
                                        selectedCurrency = selectedCurrency,
                                        rates = rates,
                                        imageUrl = viewModel::imageUrl,
                                        onSelect = { viewModel.onViewItem(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistOptionsDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    TagElement(
        elementBuilder = ElementBuilder.createBuilder<HTMLDialogElement>("dialog"),
        applyAttrs = {
            classes(CalmStudioStyleSheet.modal, CalmStudioStyleSheet.authCredentialsDialog)
            attr("aria-labelledby", "wishlist-options-title")
            onClick { if (it.target == it.currentTarget) onDismiss() }
            addEventListener("cancel") {
                it.preventDefault()
                onDismiss()
            }
            ref { dialog ->
                val opener = document.activeElement as? HTMLElement
                dialog.showModal()
                onDispose {
                    dialog.close()
                    if (opener?.isConnected == true) opener.focus()
                }
            }
        },
    ) {
        Div({ id("wishlist-options-title") }) {
            ModalHeader(WishlistStrings.optionsButton.translation())
        }
        ModalBody {
            Div({ classes(WishlistDetailStyles.wishlistOptionsBody) }) { content() }
        }
        ModalFooter {
            CalmButton(text = WishlistStrings.closeOptionsButton.translation(), onClick = onDismiss)
        }
    }
}
