package dev.inmo.wishlist.features.ui.wishlist.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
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
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonSize
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.ItemGrid
import dev.inmo.wishlist.features.common.client.ui.components.ModalHeader
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.RowsList
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.currency.common.models.CurrencyCode
import dev.inmo.wishlist.features.currency.common.models.CurrencyRates
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.wishlist.common.models.WishlistsFeatureItem
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.ElementBuilder
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.TagElement
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement

/** Layout for the wishlist overview at desktop and phone widths. */
object UserWishlistsViewStylesheet : StyleSheet() {
    val overview by style {}
    val controls by style {}
    val desktopProfile by style {}
    val optionsToggle by style {}
    val desktopOptions by style {}
    val optionsDialog by style {
        property("width", "min(420px, calc(100% - 32px))")
        property("max-height", "calc(100dvh - 32px)")
        property("border", "0")
        property("padding", "0")
        property("color", "inherit")
        property("overflow-y", "auto")
        property("overscroll-behavior", "contain")
    }
    val sectionTitle by style { property("display", "none") }
    val desktopOpen by style { property("display", "inline-flex") }

    /** Flex header row above each grouped section: title on the left, actions on the right. */
    val sectionHead by style {
        property("display", "flex")
        property("align-items", "center")
        property("justify-content", "space-between")
        property("gap", "12px")
        property("margin", "26px 0 12px")
        property("padding-bottom", "8px")
        property("border-bottom", "1px solid var(--cs-line, #ECECEF)")
    }

    init {
        val calm = CalmStudioStyleSheet
        val controlGrid = ".$controls"
        val header = "$controlGrid .${calm.pagehead}"
        val toolbar = "$controlGrid .${calm.toolbar}"
        val selectorCaption = "$toolbar .wishlist-selector-caption"
        selectorCaption style {
            property("display", "grid")
            property("gap", "4px")
            property("min-width", "0")
            property("font-size", "13px")
        }
        "$header h1, .$overview h3" style { property("overflow-wrap", "anywhere") }

        val toggle = "$controlGrid .$optionsToggle"
        val actions = "$header .${calm.acts}"
        val dialogToolbar = ".$optionsDialog .${calm.toolbar}"
        val displaySwitch = "$dialogToolbar .${calm.seg}"
        toggle style { property("display", "none") }
        ".$optionsDialog::backdrop" style {
            property("background", "rgba(24,24,27,.4)")
            property("backdrop-filter", "blur(3px)")
        }
        dialogToolbar style {
            property("display", "block")
            property("margin", "0")
        }
        "$dialogToolbar > .right" style {
            property("display", "grid")
            property("gap", "8px")
        }
        "$dialogToolbar .${calm.select}, $displaySwitch button, .$optionsDialog .${calm.mfoot} button" style {
            property("min-width", "0")
            property("min-height", "44px")
        }
        "$displaySwitch button" style { property("flex", "1 1 0") }

        media(mediaMaxWidth(calm.compactMaxWidth)) {
            "$header > :first-child, $actions" style { property("width", "100%") }
            "$controlGrid .$desktopProfile, $controlGrid .$desktopOptions" style { property("display", "none") }
            "$actions > .${calm.btn}" style {
                property("flex", "1 1 0")
                property("justify-content", "center")
                property("min-width", "0")
                property("min-height", "44px")
                property("text-align", "center")
                property("white-space", "normal")
            }
            toggle style { property("display", "inline-flex") }
            ".$sectionHead h3" style { property("margin", "0") }
            ".$sectionHead h3 > span, .$desktopOpen" style { property("display", "none") }
            ".$sectionTitle" style {
                property("display", "block")
                property("font", "inherit")
                property("border", "0")
                property("background", "none")
                property("color", "var(--cs-accent)")
                property("padding", "8px 0")
                property("min-height", "44px")
                property("text-align", "start")
                property("overflow-wrap", "anywhere")
                property("cursor", "pointer")
            }
            ".$sectionHead .${calm.btn}" style {
                property("white-space", "nowrap")
                property("min-height", "44px")
                property("background", "var(--cs-surface)")
                property("color", "var(--cs-accent)")
                property("border-color", "var(--cs-line-2)")
            }
            ".$overview .${calm.grid}" style {
                property("grid-template-columns", "repeat(auto-fill, minmax(min(220px, 100%), 1fr))")
            }
            ".$overview .${calm.row}" style { property("gap", "8px") }
        }
    }
}

/**
 * JS Compose-HTML list of every item across a user's wishlists (Calm Studio all-items view).
 *
 * Composed from the shared Calm Studio components ([ContentColumn] + [PageHead] shell, [ItemGrid] /
 * [RowsList] containers), with either grouped sections (each under its own [UserWishlistsViewStylesheet.sectionHead] header) for the
 * `Grouped` sort or a single flat grid / rows. Reuses [WishlistItemCard] and [WishlistItemRow].
 */
class UserWishlistsView(
    chain: NavigationChain<ViewConfig>,
    config: UserWishlistsViewConfig,
) : ComposeView<UserWishlistsViewConfig, ViewConfig, UserWishlistsViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserWishlistsViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserWishlistsView)
    }

    override val title: String
        @Composable get() {
            val userName by viewModel.userNameState.collectAsState()
            return userName?.let {
                WishlistStrings.userWishesTitleFormat.translation().replace("{name}", it)
            } ?: WishlistStrings.allItemsTitle.translation()
        }

    @Composable
    override fun onDraw() {
        super.onDraw()
        Style(UserWishlistsViewStylesheet)
        val sections by viewModel.sectionsState.collectAsState()
        val userName by viewModel.userNameState.collectAsState()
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

        var optionsOpen by remember { mutableStateOf(false) }
        val showOptions = !loading && sections.isNotEmpty()
        val optionsTitle = WishlistStrings.displayOptions.translation()
        val selectors: @Composable () -> Unit = {
            WishlistSelectorsRow(
                sortMode = sortMode,
                onSortModeSelected = viewModel::onSortModeSelected,
                costSortAvailable = costSortAvailable,
                showSortSelector = sortSelectorVisible,
                isCurrenciesFeatureEnabled = currencyEnabled,
                currencies = currencies,
                selectedCurrency = selectedCurrency,
                onCurrencySelected = viewModel::onCurrencySelected,
                viewMode = viewMode,
                onViewModeSelected = viewModel::onViewModeSelected,
                showCaptions = true,
            )
        }

        ContentColumn {
            Div({ classes(UserWishlistsViewStylesheet.overview) }) {
                Div({ classes(UserWishlistsViewStylesheet.controls) }) {
                    PageHead(
                        title = userName?.let { WishlistStrings.userWishesTitleFormat.translation().replace("{name}", it) }
                            ?: WishlistStrings.allItemsTitle.translation(),
                        actions = {
                            CreateWishlistButton(isOwner) { viewModel.onCreateWishlist() }
                            if (showOptions) {
                                Button({
                                    type(ButtonType.Button)
                                    classes(CalmStudioStyleSheet.btn, UserWishlistsViewStylesheet.optionsToggle)
                                    attr("aria-haspopup", "dialog")
                                    onClick { optionsOpen = true }
                                }) { Text(optionsTitle) }
                            }
                            Div({ classes(UserWishlistsViewStylesheet.desktopProfile) }) {
                                CalmButton(
                                    text = WishlistStrings.profileButton.translation(),
                                    onClick = { viewModel.onOpenProfile() },
                                )
                            }
                        },
                    )
                    if (showOptions) {
                        Div({ classes(UserWishlistsViewStylesheet.desktopOptions) }) { selectors() }
                        if (optionsOpen) {
                            DisplayOptionsDialog(optionsTitle, onDismiss = { optionsOpen = false }, content = selectors)
                        }
                    }
                }

                when {
                    loading -> Subline(WishlistStrings.loading.translation())
                    sections.isEmpty() -> Div({ classes("empty") }) {
                        H3 { Text(WishlistStrings.emptyItems.translation()) }
                    }
                    sortMode == WishlistSortMode.None -> {
                        sections.forEach { section ->
                            Div({ classes(UserWishlistsViewStylesheet.sectionHead) }) {
                                H3 {
                                    Span { Text(section.wishlist.title) }
                                    Button({
                                        type(ButtonType.Button)
                                        classes(UserWishlistsViewStylesheet.sectionTitle)
                                        onClick { viewModel.onWishlistSelected(section.wishlist) }
                                    }) { Text(section.wishlist.title) }
                                }
                                Div({ classes(CalmStudioStyleSheet.hstack) }) {
                                    if (isOwner) {
                                        CalmButton(
                                            text = WishlistStrings.addItemButton.translation(),
                                            onClick = { viewModel.onCreateItem(section.wishlist) },
                                            variant = CalmButtonVariant.Primary,
                                            size = CalmButtonSize.Small,
                                        )
                                    }
                                    Div({ classes(UserWishlistsViewStylesheet.desktopOpen) }) {
                                        CalmButton(
                                            text = WishlistStrings.openWishlistButton.translation(),
                                            onClick = { viewModel.onWishlistSelected(section.wishlist) },
                                            size = CalmButtonSize.Small,
                                        )
                                    }
                                }
                            }
                            when {
                                section.items.isEmpty() -> Subline(WishlistStrings.emptyItems.translation())
                                viewMode == WishlistViewMode.Grid -> ItemsGrid(section.items.map { it to null })
                                else -> ItemRows(section.items.map { it to null }, selectedCurrency, rates)
                            }
                        }
                    }
                    viewMode == WishlistViewMode.Grid -> ItemsGrid(sortedItems.map { it.item to it.wishlistTitle })
                    else -> ItemRows(sortedItems.map { it.item to it.wishlistTitle }, selectedCurrency, rates)
                }
            }
        }
    }

    @Composable
    private fun DisplayOptionsDialog(
        title: String,
        onDismiss: () -> Unit,
        content: @Composable () -> Unit,
    ) {
        TagElement(
            elementBuilder = ElementBuilder.createBuilder<HTMLDialogElement>("dialog"),
            applyAttrs = {
                classes(CalmStudioStyleSheet.modal, UserWishlistsViewStylesheet.optionsDialog)
                attr("aria-labelledby", "wishlist-display-options-title")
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
            Div({ id("wishlist-display-options-title") }) { ModalHeader(title) }
            Div({ classes(CalmStudioStyleSheet.mbody) }) { content() }
            Div({ classes(CalmStudioStyleSheet.mfoot) }) {
                CalmButton(text = WishlistStrings.closeDisplayOptions.translation(), onClick = onDismiss)
            }
        }
    }

    /**
     * Renders an [ItemGrid] of item cards.
     *
     * @param entries Items paired with the originating wishlist title (used as the card's secondary
     * line when sorting across lists); `null` shows the item alone.
     */
    @Composable
    private fun ItemsGrid(entries: List<Pair<WishlistsFeatureItem, String?>>) {
        ItemGrid {
            entries.forEach { (item, wishlistTitle) ->
                WishlistItemCard(
                    item = item,
                    wishlistTitle = wishlistTitle,
                    imageUrl = viewModel::imageUrl,
                    onSelect = { viewModel.onItemSelected(item) }
                )
            }
        }
    }

    /**
     * Renders a [RowsList] of items.
     *
     * @param entries Items paired with the originating wishlist title (appended after the title when
     * sorting across lists); `null` shows the item alone.
     * @param selectedCurrency Shared conversion target, or `null` for original prices.
     * @param rates Latest rates snapshot used to convert prices, or `null` when unavailable.
     */
    @Composable
    private fun ItemRows(
        entries: List<Pair<WishlistsFeatureItem, String?>>,
        selectedCurrency: CurrencyCode?,
        rates: CurrencyRates?,
    ) {
        RowsList {
            entries.forEach { (item, wishlistTitle) ->
                WishlistItemRow(
                    item = item,
                    secondaryTitle = wishlistTitle,
                    selectedCurrency = selectedCurrency,
                    rates = rates,
                    imageUrl = viewModel::imageUrl,
                    onSelect = { viewModel.onItemSelected(item) }
                )
            }
        }
    }
}
