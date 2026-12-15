package dev.inmo.wishlist.features.ui.adminPanel.ui

import dev.inmo.wishlist.features.common.client.CommonStrings
import dev.inmo.wishlist.features.common.client.ui.components.SaveFailureAlert
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmForm
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextArea
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.FormRow
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Keeps compact fields scrollable independently of actions and the shell navigation. */
private object AdminWishlistItemEditViewStylesheet : StyleSheet() {
    /** Center the fields and actions together on desktop and dock the actions in compact mode. */
    val editor by style {
        property(
            "max-width",
            "var(--cs-content-max)",
        )
        property(
            "margin",
            "0 auto",
        )

        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                // Extend into the compact content pane's side and bottom padding.
                property(
                    "margin",
                    "0 -12px -32px",
                )
                property(
                    "height",
                    "calc(100% + 32px)",
                )
                property(
                    "display",
                    "grid",
                )
                property(
                    "grid-template-rows",
                    "minmax(0, 1fr) auto",
                )
            }
            desc(
                self,
                className(CalmStudioStyleSheet.`content-inner`),
            ) style {
                property(
                    "overflow",
                    "auto",
                )
                property(
                    "margin",
                    "0",
                )
                property(
                    "padding",
                    "0 12px",
                )
                property(
                    "scroll-padding",
                    "6px",
                )
            }
            desc(
                self,
                className(CalmStudioStyleSheet.pagehead),
            ) style {
                property(
                    "margin-bottom",
                    "14px",
                )
            }
            desc(
                self,
                className(CalmStudioStyleSheet.fieldset),
            ) style {
                property(
                    "margin-bottom",
                    "12px",
                )
                "input" style {
                    property(
                        "min-height",
                        "44px",
                    )
                    property(
                        "min-width",
                        "0",
                    )
                }
                "textarea" style {
                    property(
                        "min-height",
                        "108px",
                    )
                }
            }
            desc(
                self,
                className(CalmStudioStyleSheet.`form-row`),
            ) style {
                property(
                    "display",
                    "block",
                )
                className(CalmStudioStyleSheet.fieldset) style {
                    property(
                        "display",
                        "grid",
                    )
                    property(
                        "grid-template-columns",
                        "42% minmax(0, 1fr)",
                    )
                    property(
                        "gap",
                        "12px",
                    )
                    property(
                        "align-items",
                        "center",
                    )
                    "label" style {
                        property(
                            "margin",
                            "0",
                        )
                        property(
                            "overflow-wrap",
                            "anywhere",
                        )
                    }
                }
            }
            desc(
                self,
                className(CalmStudioStyleSheet.formactions),
            ) style {
                property(
                    "margin",
                    "0",
                )
                property(
                    "padding",
                    "12px",
                )
                property(
                    "background",
                    "var(--cs-surface)",
                )
                property(
                    "border-top",
                    "1px solid var(--cs-line)",
                )
                "button" style {
                    property(
                        "min-height",
                        "44px",
                    )
                }
                className(CalmStudioStyleSheet.primary) style {
                    property(
                        "flex",
                        "1",
                    )
                    property(
                        "justify-content",
                        "center",
                    )
                }
            }
        }
    }
}

/**
 * Shares one draft and one pair of actions across compact and desktop layouts.
 *
 * @param chain Navigation chain hosting the admin editor.
 * @param config Identifies the parent wishlist and the optional item to edit.
 */
class AdminWishlistItemEditView(
    chain: NavigationChain<ViewConfig>,
    config: AdminWishlistItemEditViewConfig,
) : ComposeView<AdminWishlistItemEditViewConfig, ViewConfig, AdminWishlistItemEditViewModel>(
    config,
    chain,
), TopBarTitleProvider {
    /** Owns loading, draft changes and discard confirmation. */
    override val viewModel: AdminWishlistItemEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminWishlistItemEditView)
    }

    /** Translated create or edit heading used by the shell and form. */
    override val title: String
        @Composable get() = if (viewModel.isCreating) {
            AdminPanelStrings.newItemTitle.translation()
        } else {
            AdminPanelStrings.editItemTitle.translation()
        }

    /** Renders fields in keyboard order and keeps the discard modal above the dock. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val itemTitle by viewModel.titleState.collectAsState()
        val price by viewModel.priceState.collectAsState()
        val priceUnits by viewModel.priceUnitsState.collectAsState()
        val description by viewModel.descriptionState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()

        Style(AdminWishlistItemEditViewStylesheet)
        if (showDialog) {
            DiscardModal(
                onCancel = {
                    viewModel.onCancelBack()
                },
                onConfirm = {
                    viewModel.onConfirmBack()
                },
            )
        }

        // ContentColumn cannot host a sibling dock or take a view-specific layout class.
        Div(
            {
                classes(AdminWishlistItemEditViewStylesheet.editor)
            },
        ) {
            ContentColumn {
                PageHead(title)

                CalmForm {
                    CalmTextField(
                        value = itemTitle,
                        onValueChange = {
                            viewModel.onTitleChanged(it)
                        },
                        label = AdminPanelStrings.itemTitleLabel.translation(),
                        placeholder = AdminPanelStrings.itemTitleLabel.translation(),
                        disabled = loading,
                        id = "item-title",
                    )
                    CalmTextArea(
                        value = description,
                        onValueChange = {
                            viewModel.onDescriptionChanged(it)
                        },
                        label = AdminPanelStrings.itemDescriptionLabel.translation(),
                        placeholder = AdminPanelStrings.itemDescriptionLabel.translation(),
                        disabled = loading,
                        id = "item-description",
                    )
                    FormRow {
                        CalmTextField(
                            value = price,
                            onValueChange = {
                                viewModel.onPriceChanged(it)
                            },
                            label = AdminPanelStrings.itemPriceLabel.translation(),
                            placeholder = "0.00",
                            disabled = loading,
                            id = "item-price",
                        )
                        CalmTextField(
                            value = priceUnits,
                            onValueChange = {
                                viewModel.onPriceUnitsChanged(it)
                            },
                            label = AdminPanelStrings.itemPriceUnitsLabel.translation(),
                            placeholder = "$, €, ...",
                            disabled = loading,
                            id = "item-units",
                        )
                    }
                    if (saveFailed) {
                        SaveFailureAlert(CommonStrings.saveFailed.translation())
                    }
                }
            }

            // Calm Studio exposes the action row as a layout utility.
            Div(
                {
                    classes(CalmStudioStyleSheet.formactions)
                },
            ) {
                BackButton(AdminPanelStrings.backButton.translation()) {
                    viewModel.onBack()
                }
                CalmButton(
                    text = AdminPanelStrings.saveButton.translation(),
                    onClick = {
                        viewModel.onSave()
                    },
                    variant = CalmButtonVariant.Primary,
                    disabled = loading || itemTitle.isBlank(),
                )
            }
        }
    }
}
