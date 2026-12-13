package dev.inmo.wishlist.features.ui.adminPanel.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonSize
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.RowsList
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** View-local arrangement: shared rows do not expose a compact stacked layout. */
private object AdminWishlistViewStylesheet : StyleSheet() {
    /** Stacks row controls and preserves accessible touch targets on compact screens. */
    val detail by style {
        val calm = CalmStudioStyleSheet
        val row = desc(
            self,
            className(calm.row),
        )
        desc(
            row,
            className(calm.rmain),
        ) style {
            property(
                "overflow-wrap",
                "anywhere",
            )
        }
        cssMedia(mediaMaxWidth(calm.compactMaxWidth)) {
            row style {
                property(
                    "align-items",
                    "stretch",
                )
                property(
                    "flex-direction",
                    "column",
                )
                property(
                    "gap",
                    "10px",
                )
            }
            desc(
                row,
                className(calm.hstack),
            ) style {
                property(
                    "justify-content",
                    "flex-end",
                )
                property(
                    "flex-wrap",
                    "wrap",
                )
                "button" style {
                    property(
                        "min-height",
                        "42px",
                    )
                }
                className(calm.pill) style {
                    property(
                        "margin-right",
                        "auto",
                    )
                }
            }
            desc(
                self,
                className(calm.acts),
            ) style {
                property(
                    "width",
                    "100%",
                )
                property(
                    "justify-content",
                    "space-between",
                )
                "button" style {
                    property(
                        "min-height",
                        "44px",
                    )
                }
            }
            desc(
                self,
                className(calm.sectionhead),
            ) style {
                "button" style {
                    property(
                        "min-height",
                        "44px",
                    )
                }
            }
        }
    }
    /** Centers the empty-list message within the shared rows container. */
    val emptyItemsPanel by style {
        property(
            "padding",
            "24px",
        )
        property(
            "text-align",
            "center",
        )
    }
}

/** JS Compose-HTML view for the admin wishlist detail screen (Calm Studio). Shows items inline. */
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

    /** Renders wishlist actions and switches between loading, empty and populated item states. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val wishlist by viewModel.wishlistState.collectAsState()
        val items by viewModel.itemsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        Style(AdminWishlistViewStylesheet)
        Div(
            {
                classes(AdminWishlistViewStylesheet.detail)
            },
        ) {
            ContentColumn {
                PageHead(
                    title = wishlist?.title ?: "#${config.wishlistId.long}",
                    subline = wishlist?.let {
                        "user #${it.userId.long}"
                    },
                    actions = {
                        BackButton(AdminPanelStrings.backButton.translation()) {
                            viewModel.onBack()
                        }
                        CalmButton(
                            text = AdminPanelStrings.editWishlistTitle.translation(),
                            onClick = {
                                viewModel.onEditWishlist()
                            },
                            variant = CalmButtonVariant.Primary,
                        )
                    },
                )

                if (loading) {
                    Subline(AdminPanelStrings.loading.translation())
                } else {
                    Div(
                        {
                            classes(CalmStudioStyleSheet.sectionhead)
                        },
                    ) {
                        H2 {
                            Text(AdminPanelStrings.itemsSection.translation())
                        }
                        CalmButton(
                            text = AdminPanelStrings.addItemButton.translation(),
                            onClick = {
                                viewModel.onAddItem()
                            },
                        )
                    }
                    if (items.isEmpty()) {
                        RowsList {
                            Div(
                                {
                                    classes(AdminWishlistViewStylesheet.emptyItemsPanel)
                                },
                            ) {
                                Subline(AdminPanelStrings.emptyItems.translation())
                            }
                        }
                    } else {
                        RowsList {
                            items.forEach { item ->
                                ListRow(
                                    trailing = {
                                        Div(
                                            {
                                                classes(CalmStudioStyleSheet.hstack)
                                            },
                                        ) {
                                            if (item.approximatePrice != null) {
                                                Span(
                                                    {
                                                        classes(CalmStudioStyleSheet.pill)
                                                    },
                                                ) {
                                                    Text("${item.approximatePrice} ${item.priceUnits}".trim())
                                                }
                                            }
                                            CalmButton(
                                                text = AdminPanelStrings.editButton.translation(),
                                                onClick = {
                                                    viewModel.onEditItem(item.id)
                                                },
                                                size = CalmButtonSize.Small,
                                            )
                                            CalmButton(
                                                text = AdminPanelStrings.deleteButton.translation(),
                                                onClick = {
                                                    viewModel.onDeleteItem(item.id)
                                                },
                                                variant = CalmButtonVariant.Danger,
                                                size = CalmButtonSize.Small,
                                            )
                                        }
                                    }
                                ) {
                                    H3 {
                                        Text(item.title)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
