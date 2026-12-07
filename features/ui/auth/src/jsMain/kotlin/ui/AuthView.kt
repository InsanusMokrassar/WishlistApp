package dev.inmo.wishlist.features.ui.auth.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmModal
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.FormHint
import dev.inmo.wishlist.features.common.client.ui.components.ModalBody
import dev.inmo.wishlist.features.common.client.ui.components.ModalFooter
import dev.inmo.wishlist.features.common.client.ui.components.ModalHeader
import dev.inmo.wishlist.features.common.client.ui.components.ModalTabs
import dev.inmo.wishlist.features.ui.auth.AuthStrings
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.ElementBuilder
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.TagElement
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf
import org.w3c.dom.HTMLDialogElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/**
 * JS Compose-HTML auth widget for the Calm Studio top bar.
 *
 * - Authenticated: a ghost "Log out" button.
 * - Logged-out: a "Log in" trigger and, on desktop when enabled, a "Register" trigger.
 * - Expanded: a centered desktop dialog or compact bottom sheet with shared Calm Studio form components.
 */
class AuthView(
    chain: NavigationChain<ViewConfig>,
    config: AuthViewConfig,
) : ComposeView<AuthViewConfig, ViewConfig, AuthViewModel>(config, chain) {
    override val viewModel: AuthViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AuthView)
    }

    @Composable
    override fun onDraw() {
        super.onDraw()
        val loggedIn by viewModel.loggedInState.collectAsState()
        val expanded by viewModel.formExpandedState.collectAsState()
        val registerMode by viewModel.registerModeState.collectAsState()
        val registrationEnabled by viewModel.registrationEnabledState.collectAsState()
        val username by viewModel.usernameState.collectAsState()
        val password by viewModel.passwordState.collectAsState()
        val email by viewModel.emailState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val error by viewModel.errorState.collectAsState()
        val loginEnabled by viewModel.loginEnabledState.collectAsState()
        val pendingEmailVerification by viewModel.pendingEmailVerificationState.collectAsState()

        if (loggedIn) {
            CalmButton(
                text = AuthStrings.logoutButton.translation(),
                onClick = { viewModel.onLogout() },
                variant = CalmButtonVariant.Ghost,
                disabled = loading,
            )
            return
        }

        val breakpoint = remember {
            window.matchMedia("(max-width: ${CalmStudioStyleSheet.compactMaxWidth})")
        }
        var compact by remember {
            mutableStateOf(breakpoint.matches)
        }
        DisposableEffect(breakpoint) {
            val update: (Event) -> Unit = {
                compact = breakpoint.matches
            }
            breakpoint.addEventListener(
                "change",
                update,
            )
            onDispose {
                breakpoint.removeEventListener(
                    "change",
                    update,
                )
            }
        }

        CalmButton(
            text = AuthStrings.loginButton.translation(),
            onClick = { viewModel.onToggleForm() },
            variant = if (compact) CalmButtonVariant.Primary else CalmButtonVariant.Ghost,
        )
        if (registrationEnabled && !compact) {
            CalmButton(
                text = AuthStrings.registerButton.translation(),
                onClick = viewModel::onToggleRegisterForm,
                variant = CalmButtonVariant.Primary,
            )
        }

        PendingEmailVerificationDialog(
            visible = pendingEmailVerification,
            onDismiss = viewModel::onDismissPendingEmailVerification,
        )

        if (!expanded) return

        val title = if (registerMode) {
            AuthStrings.registerButton.translation()
        } else {
            AuthStrings.loginButton.translation()
        }

        AuthCredentialsDialog(
            title = title,
            onDismiss = {
                if (!loading) viewModel.onCancelForm()
            },
        ) {
            Form(attrs = {
                onSubmit {
                    it.preventDefault()
                    // Enter mirrors the submit button: ignore the submit when that button is disabled
                    // (request in flight or blank fields), so loginEnabled gates Enter and the click alike.
                    if (!loginEnabled) return@onSubmit
                    if (registerMode) viewModel.onRegister() else viewModel.onAuthorize()
                }
            }) {
                ModalBody {
                    if (registrationEnabled) {
                        ModalTabs(
                            tabs = listOf(false, true),
                            selected = registerMode,
                            label = { isRegister ->
                                if (isRegister) AuthStrings.registerButton.translation()
                                else AuthStrings.loginButton.translation()
                            },
                            onSelect = { isRegister ->
                                if (isRegister) viewModel.onToggleRegisterForm() else viewModel.onShowLoginForm()
                            },
                        )
                    }
                    CalmTextField(
                        value = username,
                        onValueChange = { viewModel.onUsernameChanged(it) },
                        label = AuthStrings.usernamePlaceholder.translation(),
                        placeholder = AuthStrings.usernamePlaceholder.translation(),
                        disabled = loading,
                        id = "auth-username",
                    )
                    CalmTextField(
                        value = password,
                        onValueChange = { viewModel.onPasswordChanged(it) },
                        label = AuthStrings.passwordPlaceholder.translation(),
                        placeholder = AuthStrings.passwordPlaceholder.translation(),
                        type = InputType.Password,
                        disabled = loading,
                        id = "auth-password",
                    )
                    if (registerMode) {
                        CalmTextField(
                            value = email,
                            onValueChange = { viewModel.onEmailChanged(it) },
                            label = AuthStrings.emailPlaceholder.translation(),
                            placeholder = AuthStrings.emailPlaceholder.translation(),
                            disabled = loading,
                            id = "auth-email",
                        )
                    }
                    if (error) {
                        FormHint(
                            text = if (registerMode) AuthStrings.errorRegisterFailed.translation()
                                else AuthStrings.errorLoginFailed.translation(),
                            error = true,
                        )
                    }
                }
                ModalFooter {
                    val cancel: @Composable () -> Unit = {
                        CalmButton(
                            text = AuthStrings.cancelButton.translation(),
                            onClick = viewModel::onCancelForm,
                            variant = CalmButtonVariant.Ghost,
                            disabled = loading,
                            block = compact,
                        )
                    }
                    if (!compact) cancel()
                    CalmButton(
                        text = if (registerMode) AuthStrings.submitRegisterButton.translation()
                            else AuthStrings.submitButton.translation(),
                        onClick = { },
                        variant = CalmButtonVariant.Primary,
                        disabled = !loginEnabled,
                        block = compact,
                        type = ButtonType.Submit,
                    )
                    if (compact) cancel()
                }
            }
        }
    }
}

/**
 * Opens credentials in the browser's modal layer and focuses the username field.
 * Escape and backdrop clicks ask [onDismiss] to close the form through its ViewModel.
 * Closing the dialog releases the modal layer and returns focus to the element that opened it.
 */
@Composable
private fun AuthCredentialsDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    TagElement(
        elementBuilder = ElementBuilder.createBuilder<HTMLDialogElement>("dialog"),
        applyAttrs = {
            classes(
                CalmStudioStyleSheet.modal,
                CalmStudioStyleSheet.authCredentialsDialog,
            )
            // Keep dialog attributes stable so Compose preserves the browser-managed open attribute.
            attr(
                "aria-labelledby",
                "auth-dialog-title",
            )
            onClick {
                if (it.target == it.currentTarget) onDismiss()
            }
            addEventListener("cancel") {
                it.preventDefault()
                onDismiss()
            }
            ref { dialog ->
                val opener = document.activeElement as? HTMLElement
                dialog.showModal()
                (dialog.querySelector("#auth-username") as? HTMLElement)?.focus()
                onDispose {
                    dialog.close()
                    if (opener?.isConnected == true) opener.focus()
                }
            }
        },
    ) {
        Div({
            id("auth-dialog-title")
        }) {
            ModalHeader(title)
        }
        content()
    }
}

/** Renders the standalone required-email confirmation with no authenticated-session implication. */
@Composable
internal fun PendingEmailVerificationDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    CalmModal(onDismiss = onDismiss) {
        ModalHeader(AuthStrings.pendingEmailVerificationTitle.translation())
        ModalBody {
            FormHint(
                text = AuthStrings.pendingEmailVerificationMessage.translation(),
                error = false,
            )
        }
        ModalFooter {
            CalmButton(
                text = AuthStrings.pendingEmailVerificationDismissButton.translation(),
                onClick = onDismiss,
                variant = CalmButtonVariant.Primary,
            )
        }
    }
}
