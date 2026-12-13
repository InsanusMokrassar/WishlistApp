package dev.inmo.wishlist.features.ui.booking.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.EmptyState
import dev.inmo.wishlist.features.common.client.ui.components.ItemCard
import dev.inmo.wishlist.features.common.client.ui.components.ItemGrid
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.booking.BookingStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.booking.common.models.BookingFeatureItem
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Reflows the shared card body into the compact Reserved header and full-width detail rows. */
private object MyPresentsBooksViewStylesheet : StyleSheet() {
    /** Scope the grid overrides to the caller's reservations. */
    val reservations by style {
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            desc(
                self,
                className(CalmStudioStyleSheet.grid),
            ) style {
                property(
                    "margin-top",
                    "17px",
                )
                property(
                    "grid-template-columns",
                    "minmax(0, 1fr)",
                )
                property(
                    "gap",
                    "12px",
                )
            }

            desc(
                self,
                className(CalmStudioStyleSheet.card),
            ) style {
                property(
                    "display",
                    "grid",
                )
                property(
                    "grid-template-columns",
                    "repeat(2, minmax(0, 1fr))",
                )
                property(
                    "overflow-wrap",
                    "anywhere",
                )
                property(
                    "padding-bottom",
                    "14px",
                )
            }

            desc(
                self,
                className(CalmStudioStyleSheet.media),
            ) style {
                property(
                    "grid-area",
                    "1 / 1 / 2 / -1",
                )
                property(
                    "height",
                    "auto",
                )
                property(
                    "min-height",
                    "40px",
                )
                property(
                    "display",
                    "flex",
                )
                property(
                    "align-items",
                    "center",
                )
                property(
                    "padding",
                    "9px 50% 9px 13px",
                )
            }

            desc(
                self,
                className(CalmStudioStyleSheet.`reserved-flag`),
            ) style {
                property(
                    "position",
                    "static",
                )
                property(
                    "font-size",
                    "11px",
                )
                property(
                    "line-height",
                    "16px",
                )
            }

            // Let the price share the tinted first row while the title and description span both columns.
            desc(
                self,
                className(CalmStudioStyleSheet.c),
            ) style {
                property(
                    "display",
                    "contents",
                )
            }

            desc(
                self,
                className(CalmStudioStyleSheet.price),
            ) style {
                property(
                    "grid-area",
                    "1 / 2",
                )
                property(
                    "z-index",
                    "1",
                )
                property(
                    "margin",
                    "auto 13px auto 6px",
                )
                property(
                    "text-align",
                    "right",
                )
            }

            desc(
                self,
                "h3",
            ) style {
                property(
                    "grid-column",
                    "1 / -1",
                )
                property(
                    "margin",
                    "12px 14px 0",
                )
            }

            desc(
                self,
                className(CalmStudioStyleSheet.desc),
            ) style {
                property(
                    "grid-column",
                    "1 / -1",
                )
                property(
                    "display",
                    "block",
                )
                property(
                    "margin",
                    "5px 14px 0",
                )
            }
        }
    }
}

/**
 * JS Compose-HTML view for the Calm Studio "Reserved" section (scenario view B).
 *
 * Reached as a primary section from the sidebar (no back button), so it renders the standard
 * [ContentColumn] + [PageHead] shell over an [ItemGrid] of reserved-gift [ItemCard]s (each carrying the
 * green reserved flag). This is the caller's OWN reservation list, so it exposes no other user's
 * identity; a list owner never sees this screen and never learns who reserved their items (the server
 * only returns the caller's own bookings).
 */
class MyPresentsBooksView(
    chain: NavigationChain<ViewConfig>,
    config: MyPresentsBooksViewConfig,
) : ComposeView<MyPresentsBooksViewConfig, ViewConfig, MyPresentsBooksViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: MyPresentsBooksViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@MyPresentsBooksView)
    }

    override val title: String
        @Composable get() = BookingStrings.reservedTitle.translation()

    /**
     * Emits one [ItemCard] with an optional price. The compact stylesheet places the price
     * beside the flag while the desktop layout retains the body price.
     *
     * @param item Reserved item to render.
     */
    @Composable
    private fun ReservedCard(item: BookingFeatureItem) {
        val price = item.approximatePrice
        val priceText = if (price != null) {
            val units = item.priceUnits.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
            val base = "≈ $price$units"
            if (item.amount > 1u) "$base · ×${item.amount}" else base
        } else {
            null
        }
        ItemCard(
            title = item.title,
            tintClass = tintClass(item.id.long),
            description = item.description.takeIf { it.isNotBlank() },
            priceText = priceText,
            reservedFlag = BookingStrings.reservedFlag.translation(),
        )
    }

    /** Loading takes precedence over both the bookmark placeholder and the last fetched gifts. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val presents by viewModel.presentsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        Style(MyPresentsBooksViewStylesheet)
        ContentColumn {
            PageHead(
                title = BookingStrings.reservedTitle.translation(),
                subline = BookingStrings.reservedSubline.translation(),
            )

            when {
                loading -> Subline(BookingStrings.loading.translation())
                presents.isEmpty() -> EmptyState(
                    icon = CalmIcons.bookmark,
                    title = BookingStrings.reservedEmptyTitle.translation(),
                    text = BookingStrings.reservedEmptyBody.translation(),
                )
                // ItemGrid has no class parameter for scoping the compact card styles.
                else -> Div(
                    {
                        classes(MyPresentsBooksViewStylesheet.reservations)
                    }
                ) {
                    ItemGrid {
                        presents.forEach {
                            ReservedCard(it)
                        }
                    }
                }
            }
        }
    }
}
