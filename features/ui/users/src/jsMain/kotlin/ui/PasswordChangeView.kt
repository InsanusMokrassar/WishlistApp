package dev.inmo.wishlist.features.ui.users.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.FormHint
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.onSubmit
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Form
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

private object PasswordChangeStyles : StyleSheet() {
    val card by style {
        property("max-width", "540px")
        property("padding", "14px")
        property("background", "var(--cs-surface)")
        property("border", "1px solid var(--cs-line-2)")
        property("border-radius", "var(--cs-radius-lg)")

        "h1" style { property("line-height", "1.2") }
        "button" style { property("min-height", "44px") }
        "input" style { property("min-height", "44px") }
    }

    val fields by style {
        property("display", "grid")
        property("gap", "14px")
        property("margin-top", "14px")

        "> div" style { property("margin-bottom", "0") }
    }

    val feedback by style {
        property("margin-top", "-10px")
    }

    val result by style {
        property("margin", "14px 0")
        property("padding", "10px 12px")
        property("border-radius", "var(--cs-radius)")
        property("background", "var(--cs-ok-soft)")
        property("color", "var(--cs-ink)")
    }

    val failure by style {
        property("background", "color-mix(in srgb, var(--cs-danger) 8%, var(--cs-surface))")
        property("color", "var(--cs-danger)")
    }
}

/**
 * JS Calm Studio screen for a pending or completed email-authorized password change.
 *
 * @param chain Navigation chain containing the password-change node.
 * @param config Pending or completed route configuration used to create the screen.
 */
class PasswordChangeView(
    /** Navigation chain containing the password-change node. */
    chain: NavigationChain<ViewConfig>,
    /** Pending or completed route configuration used to create the screen. */
    config: PasswordChangeViewConfig,
) : ComposeView<PasswordChangeViewConfig, ViewConfig, PasswordChangeViewModel>(config, chain), TopBarTitleProvider {
    /** ViewModel owning transient fields, HTTP completion, and submission state. */
    override val viewModel: PasswordChangeViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@PasswordChangeView)
    }

    /** Localized title shown by the shared top bar. */
    override val title: String
        @Composable get() = UsersListStrings.passwordChangeTitle.translation()

    /** Draws pending form or credential-free completed content for the active route. */
    @Composable
    public override fun onDraw() {
        super.onDraw()
        val password by viewModel.passwordState.collectAsState()
        val confirmation by viewModel.confirmationState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val canSubmit by viewModel.canSubmitState.collectAsState()
        val result by viewModel.resultState.collectAsState()
        val stopped by viewModel.submissionStoppedState.collectAsState()
        val mismatch by viewModel.passwordsMismatchState.collectAsState()
        val invalidPassword by viewModel.passwordInvalidState.collectAsState()

        val completed = viewModel.completedState

        Style(PasswordChangeStyles)
        ContentColumn {
            Div({ classes(PasswordChangeStyles.card) }) {
                PageHead(title)
                if (completed || stopped) {
                    val message = if (completed) {
                        UsersListStrings.passwordChanged.translation()
                    } else {
                        passwordChangeHint(result)
                    }
                    message?.let {
                        Div({
                            classes(PasswordChangeStyles.result)
                            if (!completed) classes(PasswordChangeStyles.failure)
                            attr("role", if (completed) "status" else "alert")
                        }) { Text(it) }
                    }
                    CalmButton(
                        text = UsersListStrings.continueButton.translation(),
                        onClick = viewModel::onContinue,
                        variant = CalmButtonVariant.Primary,
                        block = true,
                    )
                    return@Div
                }

                Form(attrs = {
                    classes(PasswordChangeStyles.fields)
                    onSubmit {
                        it.preventDefault()
                        viewModel.onSubmitPasswordChange()
                    }
                }) {
                    CalmTextField(
                        value = password,
                        onValueChange = viewModel::onPasswordChanged,
                        label = UsersListStrings.newPasswordLabel.translation(),
                        type = InputType.Password,
                        disabled = loading,
                        hint = UsersListStrings.passwordChangePolicy.translation(),
                        id = "password-change-password",
                    )
                    CalmTextField(
                        value = confirmation,
                        onValueChange = viewModel::onConfirmationChanged,
                        label = UsersListStrings.confirmPasswordLabel.translation(),
                        type = InputType.Password,
                        disabled = loading,
                        id = "password-change-confirmation",
                    )
                    val showMismatch = mismatch || result == PasswordChangeSubmissionState.Mismatch
                    val showInvalidPassword = invalidPassword || result == PasswordChangeSubmissionState.InvalidPassword
                    if (showMismatch || showInvalidPassword) {
                        Div({
                            classes(PasswordChangeStyles.feedback)
                            attr("role", "status")
                        }) {
                            if (showMismatch) FormHint(UsersListStrings.passwordMismatch.translation(), error = true)
                            if (showInvalidPassword) {
                                FormHint(UsersListStrings.passwordChangeInvalidPassword.translation(), error = true)
                            }
                        }
                    }
                    CalmButton(
                        text = UsersListStrings.changePasswordButton.translation(),
                        onClick = {},
                        variant = CalmButtonVariant.Primary,
                        block = true,
                        disabled = !canSubmit,
                        type = ButtonType.Submit,
                    )
                }
            }
        }
    }

    /** Maps submission state to translated feedback. */
    @Composable
    private fun passwordChangeHint(result: PasswordChangeSubmissionState?): String? = when (result) {
        PasswordChangeSubmissionState.Mismatch -> UsersListStrings.passwordMismatch.translation()
        PasswordChangeSubmissionState.InvalidPassword -> UsersListStrings.passwordChangeInvalidPassword.translation()
        PasswordChangeSubmissionState.InvalidApproval -> UsersListStrings.passwordChangeInvalidApproval.translation()
        PasswordChangeSubmissionState.Unconfirmed -> UsersListStrings.passwordChangeUnconfirmed.translation()
        null -> null
    }
}
