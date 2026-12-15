package dev.inmo.wishlist.features.ui.wishlist.ui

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
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmForm
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ConfirmModal
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Compact sizing scoped to the wishlist editor's shared controls. */
private object WishlistEditViewStylesheet : StyleSheet() {
    /** Keeps compact field and action rules local to this editor. */
    val editor by style {
        val calm = CalmStudioStyleSheet
        cssMedia(mediaMaxWidth(calm.compactMaxWidth)) {
            className(calm.input) style {
                property(
                    "min-height",
                    "44px",
                )
                property(
                    "min-width",
                    "0",
                )
                property(
                    "flex",
                    "1 1 0",
                )
            }
            className(calm.select) style {
                property(
                    "min-width",
                    "0",
                )
                property(
                    "max-width",
                    "48%",
                )
                property(
                    "width",
                    "108px",
                )
                property(
                    "min-height",
                    "44px",
                )
            }
            className(calm.formactions) style {
                property(
                    "gap",
                    "4px",
                )
                className(calm.btn) style {
                    property(
                        "padding-inline",
                        "6px",
                    )
                    property(
                        "min-height",
                        "44px",
                    )
                    property(
                        "min-width",
                        "0",
                    )
                    property(
                        "white-space",
                        "normal",
                    )
                    property(
                        "overflow-wrap",
                        "anywhere",
                    )
                    property(
                        "justify-content",
                        "center",
                    )
                }
                className(calm.primary) style {
                    property(
                        "flex",
                        "1 1 0",
                    )
                }
            }
        }
    }
}

/** JS Compose-HTML view for the wishlist create/edit screen (Calm Studio form). */
class WishlistEditView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistEditViewConfig,
) : ComposeView<WishlistEditViewConfig, ViewConfig, WishlistEditViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistEditView)
    }

    override val title: String
        @Composable get() = if (viewModel.isCreating) WishlistStrings.createWishlistButton.translation()
            else WishlistStrings.editWishlistTitle.translation()

    /**
     * Renders the editor and its discard and delete dialogs. On compact screens the unit
     * controls share one row and Save fills the space beside the other actions.
     */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val title by viewModel.titleState.collectAsState()
        val defaultPriceUnits by viewModel.defaultPriceUnitsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()
        val showDeleteDialog by viewModel.showDeleteDialogState.collectAsState()

        Style(WishlistEditViewStylesheet)

        if (showDeleteDialog) {
            ConfirmModal(
                title = WishlistStrings.confirmDeleteWishlistTitle.translation(),
                body = WishlistStrings.confirmDeleteWishlistMessage.translation(),
                confirmLabel = WishlistStrings.confirmDeleteButton.translation(),
                cancelLabel = WishlistStrings.cancelButton.translation(),
                danger = true,
                onCancel = viewModel::onCancelDelete,
                onConfirm = viewModel::onConfirmDelete,
            )
        }
        if (showDialog) {
            ConfirmModal(
                title = WishlistStrings.confirmDiscardTitle.translation(),
                body = WishlistStrings.confirmDiscardMessage.translation(),
                confirmLabel = WishlistStrings.confirmButton.translation(),
                cancelLabel = WishlistStrings.cancelButton.translation(),
                danger = true,
                onCancel = viewModel::onCancelBack,
                onConfirm = viewModel::onConfirmBack,
            )
        }

        ContentColumn {
            PageHead(
                title = if (viewModel.isCreating) WishlistStrings.createWishlistButton.translation()
                    else WishlistStrings.editWishlistTitle.translation(),
            )

            // CalmForm has no class slot, so this wrapper scopes the compact rules to the editor.
            Div(
                {
                    classes(WishlistEditViewStylesheet.editor)
                }
            ) {
                CalmForm {
                    CalmTextField(
                        value = title,
                        onValueChange = viewModel::onTitleChanged,
                        label = WishlistStrings.titleLabel.translation(),
                        placeholder = WishlistStrings.titleLabel.translation(),
                        disabled = loading,
                        id = "wl-title",
                    )

                    PriceUnitsSelector(
                        label = WishlistStrings.defaultCurrencyLabel.translation(),
                        value = defaultPriceUnits,
                        enabled = !loading,
                        onValueChange = viewModel::onDefaultPriceUnitsChanged,
                        id = "wl-default-units"
                    )

                    if (saveFailed) {
                        SaveFailureAlert(CommonStrings.saveFailed.translation())
                    }

                    Div(
                        {
                            classes(CalmStudioStyleSheet.formactions)
                        }
                    ) {
                        CalmButton(
                            text = WishlistStrings.saveButton.translation(),
                            onClick = viewModel::onSave,
                            variant = CalmButtonVariant.Primary,
                            disabled = loading || title.isBlank(),
                        )
                        CalmButton(
                            text = WishlistStrings.cancelButton.translation(),
                            onClick = viewModel::onBack,
                            variant = CalmButtonVariant.Ghost,
                        )
                        if (viewModel.canDelete) {
                            CalmButton(
                                text = WishlistStrings.deleteButton.translation(),
                                onClick = viewModel::onDelete,
                                variant = CalmButtonVariant.Danger,
                                leadingIcon = CalmIcons.trash,
                                disabled = loading,
                            )
                        }
                    }
                }
            }
        }
    }
}
