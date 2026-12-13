package dev.inmo.wishlist.features.ui.adminPanel.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.Event
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Responsive action placement for the Web user editor. */
private object AdminUserEditorStyles : StyleSheet() {
    /** Keeps the confirmation above the editor and shell. */
    val dialog by style {
        property(
            "position",
            "fixed",
        )
        property(
            "inset",
            "0",
        )
        property(
            "z-index",
            "100",
        )
    }
    /** Reserves room for the footer above shell navigation and scrolls focused inputs clear. */
    val content by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "padding-bottom",
                    "calc(88px + env(safe-area-inset-bottom))",
                )
            }
            "input" style {
                property(
                    "scroll-margin-bottom",
                    "88px",
                )
            }
        }
    }
    /** Hides the desktop action copies at the compact breakpoint. */
    val desktopAction by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "none",
                )
            }
        }
    }
    /** Places compact actions above shell navigation; content clearance accommodates their height. */
    val mobileActions by style {
        property(
            "display",
            "none",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "display",
                    "flex",
                )
                property(
                    "position",
                    "fixed",
                )
                property(
                    "left",
                    "0",
                )
                property(
                    "right",
                    "0",
                )
                property(
                    "bottom",
                    "calc(57px + env(safe-area-inset-bottom))",
                )
                property(
                    "z-index",
                    "20",
                )
                property(
                    "gap",
                    "10px",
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
            }
            "button" style {
                property(
                    "min-height",
                    "44px",
                )
                property(
                    "justify-content",
                    "center",
                )
            }
            "button:first-child" style {
                property(
                    "width",
                    "35%",
                )
            }
            "button:last-child" style {
                property(
                    "flex",
                    "1",
                )
            }
        }
    }
}

/**
 * Admin user editor with desktop and compact action placements sharing state and callbacks.
 * Focused inputs scroll above the compact footer on focus or resize. The discard dialog makes the
 * editor inert, traps Tab and restores the invoking focus when cancelled.
 *
 * @param chain Navigation chain receiving editor transitions.
 * @param config Editor configuration selecting create or edit mode.
 */
class AdminUserEditView(
    chain: NavigationChain<ViewConfig>,
    config: AdminUserEditViewConfig,
) : ComposeView<AdminUserEditViewConfig, ViewConfig, AdminUserEditViewModel>(
    config,
    chain,
), TopBarTitleProvider {
    /** Supplies the existing editor state and navigation handlers. */
    override val viewModel: AdminUserEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminUserEditView)
    }

    /** Localized title for the selected editor mode. */
    override val title: String
        @Composable get() = if (viewModel.isCreating) AdminPanelStrings.newUserTitle.translation()
            else AdminPanelStrings.editUserTitle.translation()

    /** Renders fields, responsive actions and guarded discard confirmation. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val username by viewModel.usernameState.collectAsState()
        val password by viewModel.passwordState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()

        DisposableEffect(Unit) {
            val keepFocusedInputVisible: (Event) -> Unit = {
                val input = document.activeElement as? HTMLInputElement
                val editor = document.getElementById("admin-user-editor")
                val footer = document.getElementById("admin-user-actions")
                if (input != null && editor?.contains(input) == true && footer != null &&
                    footer.getBoundingClientRect().height > 0 &&
                    input.getBoundingClientRect().bottom > footer.getBoundingClientRect().top
                ) {
                    input.asDynamic().scrollIntoView(js("({block: 'end'})"))
                }
            }
            window.addEventListener(
                "resize",
                keepFocusedInputVisible,
            )
            document.addEventListener(
                "focusin",
                keepFocusedInputVisible,
            )
            onDispose {
                window.removeEventListener(
                    "resize",
                    keepFocusedInputVisible,
                )
                document.removeEventListener(
                    "focusin",
                    keepFocusedInputVisible,
                )
            }
        }
        var dialogWasShown by remember {
            mutableStateOf(false)
        }
        var previousFocus by remember {
            mutableStateOf<HTMLElement?>(null)
        }
        LaunchedEffect(showDialog) {
            when {
                showDialog -> {
                    dialogWasShown = true
                    (document.querySelector("#admin-user-discard button") as? HTMLElement)?.focus()
                }
                dialogWasShown -> {
                    previousFocus?.focus()
                    dialogWasShown = false
                }
            }
        }
        val discardTitle = AdminPanelStrings.confirmDiscardTitle.translation()
        if (showDialog) {
            Div(
                {
                    id("admin-user-discard")
                    classes(AdminUserEditorStyles.dialog)
                    attr(
                        "role",
                        "dialog",
                    )
                    attr(
                        "aria-modal",
                        "true",
                    )
                    attr(
                        "aria-label",
                        discardTitle,
                    )
                    onKeyDown {
                        event ->
                        if (event.key == "Tab") {
                            val buttons = document.querySelectorAll("#admin-user-discard button")
                            if (buttons.length > 0) {
                                val first = buttons.item(0) as? HTMLElement
                                val last = buttons.item(buttons.length - 1) as? HTMLElement
                                when {
                                    event.shiftKey && document.activeElement == first -> {
                                        event.preventDefault()
                                        last?.focus()
                                    }
                                    !event.shiftKey && document.activeElement == last -> {
                                        event.preventDefault()
                                        first?.focus()
                                    }
                                }
                            }
                        }
                    }
                },
            ) {
                DiscardModal(
                    onCancel = {
                        viewModel.onCancelBack()
                    },
                    onConfirm = {
                        viewModel.onConfirmBack()
                    },
                )
            }
        }

        val saveDisabled = loading || username.isBlank() || (viewModel.isCreating && password.isBlank())
        val back: @Composable () -> Unit = {
            BackButton(AdminPanelStrings.backButton.translation()) {
                previousFocus = document.activeElement as? HTMLElement
                viewModel.onBack()
            }
        }
        val save: @Composable () -> Unit = {
            CalmButton(
                text = AdminPanelStrings.saveButton.translation(),
                onClick = {
                    viewModel.onSave()
                },
                variant = CalmButtonVariant.Primary,
                disabled = saveDisabled,
            )
        }
        Style(AdminUserEditorStyles)
        ContentColumn {
            Div(
                {
                    id("admin-user-editor")
                    classes(AdminUserEditorStyles.content)
                    if (showDialog) {
                        attr(
                            "inert",
                            "",
                        )
                    }
                },
            ) {
                PageHead(
                    title = if (viewModel.isCreating) AdminPanelStrings.newUserTitle.translation()
                        else AdminPanelStrings.editUserTitle.translation(),
                    actions = {
                        Div(
                            {
                                classes(AdminUserEditorStyles.desktopAction)
                            },
                        ) {
                            back()
                        }
                    },
                )

                CalmForm {
                    CalmTextField(
                        value = username,
                        onValueChange = {
                            viewModel.onUsernameChanged(it)
                        },
                        label = AdminPanelStrings.usernameLabel.translation(),
                        placeholder = AdminPanelStrings.usernameLabel.translation(),
                        disabled = loading,
                        id = "user-username",
                    )
                    if (viewModel.isCreating) {
                        CalmTextField(
                            value = password,
                            onValueChange = {
                                viewModel.onPasswordChanged(it)
                            },
                            label = AdminPanelStrings.passwordLabel.translation(),
                            placeholder = AdminPanelStrings.passwordLabel.translation(),
                            type = InputType.Password,
                            disabled = loading,
                            id = "user-password",
                        )
                    }
                    Div(
                        {
                            classes(
                                CalmStudioStyleSheet.formactions,
                                AdminUserEditorStyles.desktopAction,
                            )
                        },
                    ) {
                        save()
                    }
                }
                Div(
                    {
                        id("admin-user-actions")
                        classes(AdminUserEditorStyles.mobileActions)
                    },
                ) {
                    back()
                    save()
                }
            }
        }
    }
}
