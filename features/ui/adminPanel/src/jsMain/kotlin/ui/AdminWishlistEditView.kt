package dev.inmo.wishlist.features.ui.adminPanel.ui

import dev.inmo.wishlist.features.common.client.CommonStrings
import dev.inmo.wishlist.features.common.client.ui.components.SaveFailureAlert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.admin.common.models.AdminUser
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmForm
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcon
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.FieldSet
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.users.common.models.UserId
import kotlinx.browser.document
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.B
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Small
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf
import org.w3c.dom.HTMLElement

/** Keeps the compact Save action in the scrolling pane, below any expanded owner rows. */
private object AdminWishlistEditViewStylesheet : StyleSheet() {
    /** Scoped overrides let the existing form grow into spare space in the shell. */
    val editor by style {
        className(CalmStudioStyleSheet.pagehead) style {
            property(
                "margin-bottom",
                "16px",
            )
            property(
                "align-items",
                "center",
            )
            property(
                "flex-wrap",
                "nowrap",
            )
        }
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "min-height",
                    "100%",
                )
                property(
                    "display",
                    "flex",
                )
                property(
                    "flex-direction",
                    "column",
                )
            }
            group(
                desc(
                    self,
                    className(CalmStudioStyleSheet.`content-inner`),
                ),
                desc(
                    self,
                    className(CalmStudioStyleSheet.form),
                ),
            ) style {
                property(
                    "width",
                    "100%",
                )
                property(
                    "flex",
                    "1",
                )
                property(
                    "display",
                    "flex",
                )
                property(
                    "flex-direction",
                    "column",
                )
            }
            desc(
                self,
                className(CalmStudioStyleSheet.formactions),
            ) style {
                property(
                    "margin-top",
                    "auto",
                )
            }
            group(
                desc(
                    self,
                    type("button"),
                ),
                desc(
                    self,
                    type("input"),
                ),
            ) style {
                property(
                    "min-height",
                    "44px",
                )
            }
        }
    }

    /** The trigger and choices share wrapping and a trailing icon slot. */
    val owner by style {
        property(
            "display",
            "flex",
        )
        property(
            "align-items",
            "center",
        )
        property(
            "justify-content",
            "space-between",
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
            "gap",
            "8px",
        )
        "small" style {
            property(
                "display",
                "block",
            )
            property(
                "color",
                "var(--cs-muted)",
            )
            property(
                "margin-top",
                "3px",
            )
        }
        className(CalmStudioStyleSheet.icon) style {
            property(
                "flex-shrink",
                "0",
            )
            property(
                "width",
                "18px",
            )
        }
    }

    /** Bound large directories so the remaining form stays reachable. */
    val choices by style {
        property(
            "max-height",
            "min(35vh, 280px)",
        )
        property(
            "overflow",
            "auto",
        )
        property(
            "margin-top",
            "8px",
        )
        property(
            "border",
            "1px solid var(--cs-line-2)",
        )
        property(
            "border-radius",
            "var(--cs-radius)",
        )
        property(
            "box-shadow",
            "var(--cs-shadow-sm)",
        )
        "button" style {
            property(
                "border-radius",
                "0",
            )
            property(
                "border",
                "none",
            )
        }
        "button[aria-pressed=true]" style {
            property(
                "background",
                "var(--cs-accent-soft)",
            )
            property(
                "color",
                "var(--cs-accent)",
            )
        }
        "button:focus-visible" style {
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
}

/**
 * Creates a wishlist for a selected owner or edits a title with its existing owner.
 *
 * @param chain Admin navigation stack.
 * @param config Identifies the wishlist or an optional preselected user for creation.
 */
class AdminWishlistEditView(
    chain: NavigationChain<ViewConfig>,
    config: AdminWishlistEditViewConfig,
) : ComposeView<AdminWishlistEditViewConfig, ViewConfig, AdminWishlistEditViewModel>(config, chain), TopBarTitleProvider {
    /** Koin binds the state of this draft to the current navigation node. */
    override val viewModel: AdminWishlistEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminWishlistEditView)
    }

    /** Shared page and breadcrumb title for the current operation. */
    override val title: String
        @Composable get() = if (viewModel.isCreating) AdminPanelStrings.newWishlistTitle.translation()
            else AdminPanelStrings.editWishlistTitle.translation()

    /** Observes the draft and forwards all changes and navigation to the editor model. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        Style(AdminWishlistEditViewStylesheet)
        val draft by viewModel.titleState.collectAsState()
        val users by viewModel.usersState.collectAsState()
        val selectedUserId by viewModel.selectedUserIdState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()

        if (showDialog) {
            DiscardModal(
                onCancel = viewModel::onCancelBack,
                onConfirm = viewModel::onConfirmBack,
            )
        }

        Div(
            {
                classes(AdminWishlistEditViewStylesheet.editor)
            }
        ) {
            ContentColumn {
                PageHead(
                    title = title,
                    actions = {
                        BackButton(
                            AdminPanelStrings.backButton.translation(),
                            viewModel::onBack,
                        )
                    },
                )

                CalmForm {
                    CalmTextField(
                        value = draft,
                        onValueChange = viewModel::onTitleChanged,
                        label = AdminPanelStrings.wishlistTitleLabel.translation(),
                        placeholder = AdminPanelStrings.wishlistTitleLabel.translation(),
                        disabled = loading,
                        id = "wl-title",
                    )
                    OwnerField(
                        users = users,
                        selectedId = selectedUserId,
                        loading = loading,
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
                            text = AdminPanelStrings.saveButton.translation(),
                            onClick = viewModel::onSave,
                            variant = CalmButtonVariant.Primary,
                            block = true,
                            disabled = loading || draft.isBlank() || selectedUserId == null,
                        )
                    }
                }
            }
        }
    }

    /** Only creation accepts an owner. The update endpoint always preserves ownership. */
    @Composable
    private fun OwnerField(
        users: List<AdminUser>,
        selectedId: UserId?,
        loading: Boolean,
    ) {
        val selected = users.firstOrNull {
            it.id == selectedId
        }
        var expanded by remember(loading) {
            mutableStateOf(false)
        }

        FieldSet(
            label = AdminPanelStrings.ownerLabel.translation(),
            forId = "wl-owner",
        ) {
            // CalmButton cannot expose disclosure state or a two-line name and ID.
            Button(
                {
                    id("wl-owner")
                    classes(
                        CalmStudioStyleSheet.input,
                        AdminWishlistEditViewStylesheet.owner,
                    )
                    if (loading || !viewModel.isCreating) disabled()
                    if (viewModel.isCreating) {
                        attr(
                            "aria-expanded",
                            expanded.toString(),
                        )
                        onClick {
                            expanded = !expanded
                        }
                    }
                },
            ) {
                OwnerLabel(
                    selected,
                    selectedId,
                )
                if (viewModel.isCreating) {
                    Span(
                        {
                            attr(
                                "aria-hidden",
                                "true",
                            )
                        },
                    ) {
                        Text(if (expanded) "⌃" else "⌄")
                    }
                }
            }

            if (expanded) {
                Div(
                    {
                        classes(AdminWishlistEditViewStylesheet.choices)
                    }
                ) {
                    (listOf<AdminUser?>(null) + users).forEach {
                        user ->
                        val checked = user?.id == selectedId
                        Button(
                            {
                                classes(
                                    CalmStudioStyleSheet.input,
                                    AdminWishlistEditViewStylesheet.owner,
                                )
                                attr(
                                    "aria-pressed",
                                    checked.toString(),
                                )
                                onClick {
                                    if (!checked) viewModel.onOwnerSelected(user?.id)
                                    expanded = false
                                    (document.getElementById("wl-owner") as? HTMLElement)?.focus()
                                }
                            }
                        ) {
                            OwnerLabel(
                                user,
                                user?.id,
                            )
                            if (checked) CalmIcon(CalmIcons.check)
                        }
                    }
                }
            }
        }
    }

    /** Keep the persisted identifier visible even when its user is missing from the directory. */
    @Composable
    private fun OwnerLabel(
        user: AdminUser?,
        id: UserId?,
    ) {
        if (id == null) {
            Text(AdminPanelStrings.selectOwner.translation())
        } else {
            Span {
                B {
                    Text(user?.username?.string.orEmpty())
                }
                Small {
                    Text("#${id.long}")
                }
            }
        }
    }
}
