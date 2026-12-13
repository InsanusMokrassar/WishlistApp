package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcon
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.EmptyState
import dev.inmo.wishlist.features.common.client.ui.components.ListCardsGrid
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Responsive presentation for the wishlist index and its native row buttons. */
private object WishlistIndexStyles : StyleSheet() {
    /** Keeps header focus visible and compact actions large enough for touch. */
    val header by style {
        className(CalmStudioStyleSheet.acts) style {
            "button:focus-visible" style {
                property(
                    "outline",
                    "2px solid var(--cs-accent)",
                )
                property(
                    "outline-offset",
                    "2px",
                )
            }
        }
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "margin-bottom",
                    "12px",
                )
            }
            className(CalmStudioStyleSheet.acts) style {
                "button" style {
                    property(
                        "min-height",
                        "44px",
                    )
                }
            }
        }
    }

    /** Groups compact rows inside a bordered surface. */
    val grid by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            className(CalmStudioStyleSheet.listgrid) style {
                property(
                    "display",
                    "block",
                )
                property(
                    "border",
                    "1px solid var(--cs-line)",
                )
                property(
                    "border-radius",
                    "12px",
                )
                property(
                    "overflow",
                    "hidden",
                )
                property(
                    "background",
                    "var(--cs-surface)",
                )
            }
        }
    }

    /** Hides duplicate creation controls at compact widths. */
    val desktopOnly by style {
        property(
            "display",
            "contents",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "none",
                )
            }
        }
    }

    /** Preserves the tile appearance and gives keyboard focus a visible outline. */
    val createTile by style {
        property(
            "font-family",
            "inherit",
        )
        self + focus style {
            property(
                "outline",
                "2px solid var(--cs-accent)",
            )
            property(
                "outline-offset",
                "-2px",
            )
        }
    }

    /** Styles the shared native button as a desktop card or compact row. */
    val row by style {
        property(
            "display",
            "flex",
        )
        property(
            "flex-direction",
            "column",
        )
        property(
            "padding",
            "0",
        )
        property(
            "min-width",
            "0",
        )
        property(
            "color",
            "inherit",
        )
        property(
            "font",
            "inherit",
        )
        property(
            "text-align",
            "start",
        )
        property(
            "overflow-wrap",
            "anywhere",
        )
        property(
            "font-weight",
            "800",
        )
        self + focus style {
            property(
                "outline",
                "2px solid var(--cs-accent)",
            )
            property(
                "outline-offset",
                "-2px",
            )
        }
        className(CalmStudioStyleSheet.cover) style {
            property(
                "width",
                "100%",
            )
        }
        className(CalmStudioStyleSheet.c) style {
            property(
                "font-size",
                "15.5px",
            )
            property(
                "letter-spacing",
                "-.01em",
            )
            property(
                "padding-bottom",
                "19px",
            )
        }
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self + className(CalmStudioStyleSheet.listcard) style {
                property(
                    "display",
                    "grid",
                )
                property(
                    "grid-template-columns",
                    "36px minmax(0, 1fr) 12px",
                )
                property(
                    "align-items",
                    "center",
                )
                property(
                    "gap",
                    "12px",
                )
                property(
                    "width",
                    "100%",
                )
                property(
                    "min-height",
                    "60px",
                )
                property(
                    "padding",
                    "10px 14px",
                )
                property(
                    "border",
                    "0",
                )
                property(
                    "border-bottom",
                    "1px solid var(--cs-line)",
                )
                property(
                    "border-radius",
                    "0",
                )
                property(
                    "background",
                    "transparent",
                )
                property(
                    "box-shadow",
                    "none",
                )
                property(
                    "transform",
                    "none",
                )
                className(CalmStudioStyleSheet.cover) style {
                    property(
                        "height",
                        "36px",
                    )
                    property(
                        "padding",
                        "0",
                    )
                    property(
                        "border-radius",
                        "8px",
                    )
                    property(
                        "align-items",
                        "center",
                    )
                    property(
                        "justify-content",
                        "center",
                    )
                    property(
                        "color",
                        "var(--cs-accent)",
                    )
                    "svg" style {
                        property(
                            "width",
                            "20px",
                        )
                        property(
                            "height",
                            "20px",
                        )
                    }
                }
                className(CalmStudioStyleSheet.c) style {
                    property(
                        "padding",
                        "0",
                    )
                }
            }
        }
    }

    /** Shows the gift icon in compact rows. */
    val icon by style {
        property(
            "display",
            "none",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "block",
                )
            }
        }
    }

    /** Shows the compact row navigation indicator. */
    val chevron by style {
        property(
            "display",
            "none",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "block",
                )
                property(
                    "color",
                    "var(--cs-muted)",
                )
                property(
                    "font-size",
                    "20px",
                )
            }
        }
    }
}

/**
 * JS Compose-HTML view for the wishlists list screen (Calm Studio "My Lists" / a user's profile).
 *
 * Uses native buttons as compact rows or desktop cards, with an [EmptyState]
 * when there are no lists.
 * Owners get a primary "New Wishlist" action; visitors get the "All items" and "Profile" affordances.
 */
class WishlistsListView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistsListViewConfig,
) : ComposeView<WishlistsListViewConfig, ViewConfig, WishlistsListViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistsListViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistsListView)
    }

    override val title: String
        @Composable get() {
            val userName by viewModel.userNameState.collectAsState()
            return userName?.let {
                WishlistStrings.userWishlistsTitleFormat.translation().replace("{name}", it)
            } ?: WishlistStrings.wishlistsTitle.translation()
        }

    @Composable
    override fun onDraw() {
        super.onDraw()
        val wishlists by viewModel.wishlistsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val profileUserId by viewModel.profileUserIdState.collectAsState()
        val isOwner by viewModel.isOwnerState.collectAsState()

        Style(WishlistIndexStyles)
        ContentColumn {
            Div(
                {
                    classes(WishlistIndexStyles.header)
                },
            ) {
                PageHead(
                    title = title,
                    actions = {
                        CreateWishlistButton(isOwner) {
                            viewModel.onCreateWishlist()
                        }
                        if (viewModel.targetUserId != null) {
                            CalmButton(
                                text = WishlistStrings.allItemsButton.translation(),
                                onClick = {
                                    viewModel.onShowUserWishlists()
                                },
                            )
                        }
                        if (profileUserId != null) {
                            CalmButton(
                                text = WishlistStrings.profileButton.translation(),
                                onClick = {
                                    viewModel.onShowProfile()
                                },
                            )
                        }
                    },
                )
            }

            when {
                loading -> Subline(WishlistStrings.loading.translation())
                wishlists.isEmpty() -> EmptyState(
                    icon = CalmIcons.gift,
                    title = WishlistStrings.emptyWishlists.translation(),
                    action = {
                        Div(
                            {
                                classes(WishlistIndexStyles.desktopOnly)
                            },
                        ) {
                            CreateWishlistButton(isOwner) {
                                viewModel.onCreateWishlist()
                            }
                        }
                    },
                )
                else -> Div(
                    {
                        classes(WishlistIndexStyles.grid)
                    },
                ) {
                    ListCardsGrid {
                        wishlists.forEach { wishlist ->
                            // Shared ListCard cannot provide native keyboard behavior and compact row layout.
                            Button(
                                {
                                    classes(
                                        CalmStudioStyleSheet.listcard,
                                        WishlistIndexStyles.row,
                                    )
                                    type(ButtonType.Button)
                                    onClick {
                                        viewModel.onWishlistSelected(wishlist.id)
                                    }
                                },
                            ) {
                                Span(
                                    {
                                        classes(
                                            CalmStudioStyleSheet.cover,
                                            tintClass(wishlist.id.long),
                                        )
                                        attr(
                                            "aria-hidden",
                                            "true",
                                        )
                                    },
                                ) {
                                    Span(
                                        {
                                            classes(WishlistIndexStyles.icon)
                                        },
                                    ) {
                                        CalmIcon(CalmIcons.gift)
                                    }
                                }
                                Span(
                                    {
                                        classes(CalmStudioStyleSheet.c)
                                    },
                                ) {
                                    Text(wishlist.title)
                                }
                                Span(
                                    {
                                        classes(WishlistIndexStyles.chevron)
                                        attr(
                                            "aria-hidden",
                                            "true",
                                        )
                                    },
                                ) {
                                    Text("›")
                                }
                            }
                        }
                        if (isOwner) {
                            Div(
                                {
                                    classes(WishlistIndexStyles.desktopOnly)
                                },
                            ) {
                                // NewListCard cannot provide native keyboard behavior.
                                Button(
                                    {
                                        classes(
                                            CalmStudioStyleSheet.listcard,
                                            CalmStudioStyleSheet.new,
                                            WishlistIndexStyles.createTile,
                                        )
                                        type(ButtonType.Button)
                                        onClick {
                                            viewModel.onCreateWishlist()
                                        }
                                    },
                                ) {
                                    CalmIcon(CalmIcons.plus)
                                    Text(WishlistStrings.createWishlistButton.translation())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
