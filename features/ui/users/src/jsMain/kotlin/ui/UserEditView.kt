package dev.inmo.wishlist.features.ui.users.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import dev.inmo.micro_utils.coroutines.compose.StyleSheetsAggregator
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ConfirmModal
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.FieldSet
import dev.inmo.wishlist.features.common.client.ui.components.FormHint
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.email.common.models.EmailVerificationRequestResult
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequestResult
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import dev.inmo.wishlist.features.ui.users.utils.emailChangeDeadlineText
import dev.inmo.wishlist.features.ui.users.utils.pickImageFile
import kotlinx.coroutines.launch
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Styles the avatar, responsive panels and action controls for [UserEditView], including narrow shell adjustments.
 * Self-registers into the [StyleSheetsAggregator].
 */
object UserEditViewStylesheet : StyleSheet() {
    /** Spacing under the avatar preview, above the change-photo button. */
    val avatarWrap by style {
        property(
            "margin-bottom",
            "8px",
        )
    }

    /** Square 72px avatar preview image (cropped to cover). */
    val avatarImg by style {
        property(
            "width",
            "72px",
        )
        property(
            "height",
            "72px",
        )
        property(
            "object-fit",
            "cover",
        )
        property(
            "border-radius",
            "12px",
        )
        property(
            "display",
            "block",
        )
    }

    /** Responsive editor columns, with panels in their keyboard and reading order. */
    val layout by style {
        property(
            "display",
            "grid",
        )
        property(
            "grid-template-columns",
            "minmax(0, 2fr) minmax(0, 3fr)",
        )
        property(
            "gap",
            "20px",
        )
        property(
            "align-items",
            "start",
        )
        cssMedia(mediaMaxWidth(760.px)) {
            self style {
                property(
                    "grid-template-columns",
                    "minmax(0, 1fr)",
                )
            }
        }
    }

    /** Left column holds the profile and password panels. */
    val leftColumn by style {
        property(
            "display",
            "grid",
        )
        property(
            "gap",
            "20px",
        )
        property(
            "min-width",
            "0",
        )
    }

    /** A self-contained settings panel. */
    val panel by style {
        property(
            "background",
            "var(--cs-surface)",
        )
        property(
            "border",
            "1px solid var(--cs-line)",
        )
        property(
            "border-radius",
            "16px",
        )
        property(
            "padding",
            "24px",
        )
        property(
            "min-width",
            "0",
        )
        property(
            "display",
            "grid",
        )
        property(
            "gap",
            "16px",
        )
        className(CalmStudioStyleSheet.btn) style {
            property(
                "white-space",
                "normal",
            )
            property(
                "max-width",
                "100%",
            )
        }
    }

    /** Panel heading with restrained spacing. */
    val heading by style {
        property(
            "margin",
            "0",
        )
        property(
            "font-size",
            "18px",
        )
    }

    /** Wrapping action row maintains separation at narrow widths. */
    val actions by style {
        property(
            "display",
            "flex",
        )
        property(
            "flex-wrap",
            "wrap",
        )
        property(
            "gap",
            "10px",
        )
    }

    /** Space between verification controls and the editable address. */
    val verificationActions by style {
        property(
            "margin-bottom",
            "18px",
        )
    }

    /** Accent outline applied to the shared neutral button in this editor only. */
    val accentAction by style {
        className(CalmStudioStyleSheet.btn) style {
            property(
                "border-color",
                "var(--cs-accent)",
            )
            property(
                "color",
                "var(--cs-accent)",
            )
        }
    }

    init {
        // Only the shell containing this editor stacks its navigation on narrow screens.
        cssMedia(mediaMaxWidth(760.px)) {
            val editorShell = ".${CalmStudioStyleSheet.app}:has(.$layout)"

            editorShell style {
                property(
                    "flex-direction",
                    "column",
                )
            }
            "$editorShell .${CalmStudioStyleSheet.sidebar}" style {
                property(
                    "width",
                    "100%",
                )
                property(
                    "max-height",
                    "30vh",
                )
                property(
                    "overflow-y",
                    "auto",
                )
                property(
                    "border-right",
                    "0",
                )
                property(
                    "border-bottom",
                    "1px solid var(--cs-line)",
                )
            }
            "$editorShell .${CalmStudioStyleSheet.main}" style {
                property(
                    "min-height",
                    "0",
                )
            }
            "$editorShell .${CalmStudioStyleSheet.content}" style {
                property(
                    "padding",
                    "16px 12px 32px",
                )
            }
            className(panel) style {
                property(
                    "padding",
                    "16px",
                )
            }
        }
        StyleSheetsAggregator.addStyleSheet(this)
    }
}

/** JS Compose-HTML view for the profile / account settings screen (Calm Studio form). */
class UserEditView(
    chain: NavigationChain<ViewConfig>,
    config: UserEditViewConfig,
) : ComposeView<UserEditViewConfig, ViewConfig, UserEditViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserEditView)
    }

    override val title: String
        @Composable get() = UsersListStrings.editProfileTitle.translation()

    /** Renders profile controls and owner-only email and password sections. Both the collected and
     * immediate navigation targets must still match the bound user before private content is emitted.
     */
    @Composable
    public override fun onDraw() {
        super.onDraw()
        val isRoot by viewModel.isRootState.collectAsState()
        val username by viewModel.usernameState.collectAsState()
        val password by viewModel.passwordState.collectAsState()
        val confirmPassword by viewModel.confirmPasswordState.collectAsState()
        val avatarId by viewModel.avatarIdState.collectAsState()
        val uploading by viewModel.uploadingAvatarState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val mismatch by viewModel.passwordMismatchState.collectAsState()
        val canSave by viewModel.canSaveState.collectAsState()
        val canUploadAvatar by viewModel.canUploadAvatarState.collectAsState()
        val currentConfig by this@UserEditView.configState.collectAsState()
        val canManageOwnEmail by viewModel.canManageOwnEmailState.collectAsState()
        val canMutateOwnEmail by viewModel.canMutateOwnEmailState.collectAsState()
        val canSaveEmail by viewModel.canSaveEmailState.collectAsState()
        val canResendEmail by viewModel.canResendEmailVerificationState.collectAsState()
        val canRequestPasswordChangeEmail by viewModel.canRequestPasswordChangeEmailState.collectAsState()
        val emailCapability by viewModel.emailCapabilityState.collectAsState()
        val ownEmailProfile by viewModel.ownEmailProfileState.collectAsState()
        val emailInput by viewModel.emailInputState.collectAsState()
        val emailLoading by viewModel.emailLoadingState.collectAsState()
        val emailBusy by viewModel.emailBusyState.collectAsState()
        val emailError by viewModel.emailErrorState.collectAsState()
        val emailLoadFailed by viewModel.emailLoadFailedState.collectAsState()
        val emailVerificationResult by viewModel.emailVerificationResultState.collectAsState()
        val passwordChangeEmailResult by viewModel.passwordChangeEmailResultState.collectAsState()
        val emailSaved by viewModel.emailSavedState.collectAsState()
        val emailOperationInterrupted by viewModel.emailOperationInterruptedState.collectAsState()
        val emailChangeRestriction by viewModel.emailChangeRestrictionState.collectAsState()
        val profileSaveError by viewModel.profileSaveErrorState.collectAsState()
        val showDiscard by viewModel.showConfirmDialogState.collectAsState()
        val showDelete by viewModel.showDeleteDialogState.collectAsState()
        val scope = rememberCoroutineScope()
        val canRenderOwnEmail =
            canManageOwnEmail &&
                currentConfig.userId == viewModel.userId &&
                this@UserEditView.config.userId == viewModel.userId

        if (showDiscard) {
            ConfirmModal(
                title = UsersListStrings.confirmDiscardTitle.translation(),
                body = UsersListStrings.confirmDiscardMessage.translation(),
                confirmLabel = UsersListStrings.confirmButton.translation(),
                cancelLabel = UsersListStrings.cancelButton.translation(),
                danger = true,
                onCancel = { viewModel.onCancelBack() },
                onConfirm = { viewModel.onConfirmBack() },
            )
        }
        if (showDelete) {
            ConfirmModal(
                title = UsersListStrings.confirmDeleteUserFinalTitle.translation(),
                body = "${UsersListStrings.confirmDeleteUserMessageSecond.translation()} $username",
                confirmLabel = UsersListStrings.confirmDeleteButton.translation(),
                cancelLabel = UsersListStrings.cancelButton.translation(),
                danger = true,
                onCancel = { viewModel.onCancelDelete() },
                onConfirm = { viewModel.onConfirmDelete() },
            )
        }

        ContentColumn {
            PageHead(
                title = UsersListStrings.editProfileTitle.translation(),
                subline = "#${viewModel.userId.long}",
            )

            Div(
                {
                    classes(UserEditViewStylesheet.layout)
                },
            ) {
                Div(
                    {
                        classes(UserEditViewStylesheet.leftColumn)
                    },
                ) {
                    Div(
                        {
                            classes(UserEditViewStylesheet.panel)
                        },
                    ) {
                        H2(
                            {
                                classes(UserEditViewStylesheet.heading)
                            },
                        ) {
                            Text(UsersListStrings.profileSectionLabel.translation())
                        }
                        // Avatar section — image shown to all; uploader gated by the avatar-change functionality.
                        FieldSet(label = UsersListStrings.avatarLabel.translation()) {
                            Div(
                                {
                                    classes(UserEditViewStylesheet.avatarWrap)
                                },
                            ) {
                                val id = avatarId
                                if (id != null) {
                                    Img(
                                        src = viewModel.imageUrl(id),
                                        alt = UsersListStrings.avatarLabel.translation(),
                                    ) {
                                        classes(UserEditViewStylesheet.avatarImg)
                                    }
                                } else {
                                    UserAvatarPlaceholder(
                                        sizePx = 72,
                                        circle = false,
                                        alt = UsersListStrings.avatarPlaceholderAlt.translation()
                                    )
                                }
                            }
                            if (canUploadAvatar) {
                                CalmButton(
                                    text = if (uploading) UsersListStrings.uploadingPhoto.translation()
                                        else UsersListStrings.uploadPhotoButton.translation(),
                                    onClick = {
                                        scope.launch {
                                            pickImageFile()?.let {
                                                viewModel.onAvatarPicked(it)
                                            }
                                        }
                                    },
                                    disabled = loading || uploading,
                                )
                            }
                        }

                        if (isRoot) {
                            CalmTextField(
                                value = username,
                                onValueChange = {
                                    viewModel.onUsernameChanged(it)
                                },
                                label = UsersListStrings.usernameLabel.translation(),
                                placeholder = UsersListStrings.usernameLabel.translation(),
                                disabled = loading,
                                id = "settings-username",
                            )
                            CalmTextField(
                                value = password,
                                onValueChange = {
                                    viewModel.onPasswordChanged(it)
                                },
                                label = UsersListStrings.newPasswordLabel.translation(),
                                placeholder = UsersListStrings.newPasswordLabel.translation(),
                                type = InputType.Password,
                                disabled = loading,
                                id = "settings-password",
                            )
                            FieldSet(
                                label = UsersListStrings.confirmPasswordLabel.translation(),
                                forId = "settings-confirm-password",
                            ) {
                                Input(InputType.Password) {
                                    id("settings-confirm-password")
                                    classes(CalmStudioStyleSheet.input)
                                    value(confirmPassword)
                                    onInput {
                                        viewModel.onConfirmPasswordChanged(it.value)
                                    }
                                    if (loading) disabled()
                                }
                                if (mismatch) {
                                    FormHint(
                                        UsersListStrings.passwordMismatch.translation(),
                                        error = true,
                                    )
                                }
                            }
                            when (profileSaveError) {
                                ProfileSaveError.UsernameSaveFailed -> FormHint(
                                    UsersListStrings.profileUsernameSaveFailed.translation(),
                                    error = true,
                                )
                                ProfileSaveError.PasswordSaveFailed -> FormHint(
                                    UsersListStrings.profilePasswordSaveFailed.translation(),
                                    error = true,
                                )
                                null -> Unit
                            }
                        } else {
                            FieldSet(
                                label = UsersListStrings.usernameLabel.translation(),
                                forId = "settings-username",
                            ) {
                                Input(InputType.Text) {
                                    id("settings-username")
                                    classes(CalmStudioStyleSheet.input)
                                    value(username)
                                    attr(
                                        "readonly",
                                        "true",
                                    )
                                    disabled()
                                }
                            }
                            FormHint(UsersListStrings.noEditableFields.translation())

                        }
                    }
                    if (
                        canRenderOwnEmail &&
                        ((!emailLoading && ownEmailProfile?.email != null && ownEmailProfile?.emailApproved == true &&
                            emailCapability == EmailCapabilityState.Enabled) ||
                            emailError == EmailEditorError.PasswordChangeRequestFailed || passwordChangeEmailResult != null)
                    ) {
                        Div(
                            {
                                classes(UserEditViewStylesheet.panel)
                            },
                        ) {
                            H2(
                                {
                                    classes(UserEditViewStylesheet.heading)
                                },
                            ) {
                                Text(UsersListStrings.passwordSectionLabel.translation())
                            }
                            if (!emailLoading && ownEmailProfile?.email != null && ownEmailProfile?.emailApproved == true && emailCapability == EmailCapabilityState.Enabled) {
                                Div(
                                    {
                                        classes(UserEditViewStylesheet.actions)
                                    },
                                ) {
                                    CalmButton(
                                        text = UsersListStrings.requestPasswordChangeButton.translation(),
                                        onClick = {
                                            viewModel.onRequestPasswordChangeEmail()
                                        },
                                        variant = CalmButtonVariant.Default,
                                        disabled = !canRequestPasswordChangeEmail,
                                    )
                                }
                            }
                            if (emailError == EmailEditorError.PasswordChangeRequestFailed) {
                                FormHint(
                                    UsersListStrings.passwordChangeEmailUnconfirmed.translation(),
                                    error = true,
                                )
                            }
                            when (passwordChangeEmailResult) {
                                PasswordChangeEmailRequestResult.Sent -> FormHint(UsersListStrings.passwordChangeEmailSent.translation())
                                PasswordChangeEmailRequestResult.Unavailable,
                                PasswordChangeEmailRequestResult.Ineligible -> FormHint(
                                    UsersListStrings.passwordChangeEmailUnavailable.translation(),
                                    error = true,
                                )
                                PasswordChangeEmailRequestResult.DeliveryFailed -> FormHint(
                                    UsersListStrings.passwordChangeEmailDeliveryFailed.translation(),
                                    error = true,
                                )
                                null -> Unit
                            }
                        }
                    }
                }
                if (canRenderOwnEmail) {
                    Div(
                        {
                            classes(UserEditViewStylesheet.panel)
                        },
                    ) {
                        H2(
                            {
                                classes(UserEditViewStylesheet.heading)
                            },
                        ) {
                            Text(UsersListStrings.emailSectionLabel.translation())
                        }
                        FieldSet {
                            when {
                                emailLoading -> FormHint(UsersListStrings.emailLoading.translation())
                                ownEmailProfile == null -> {
                                    FormHint(
                                        if (emailLoadFailed) UsersListStrings.emailLoadFailed.translation()
                                        else UsersListStrings.emailLoading.translation(),
                                        error = true,
                                    )
                                }
                                else -> {
                                    val currentEmail = ownEmailProfile?.email
                                    val pendingEmail = ownEmailProfile?.pendingEmail
                                    if (currentEmail == null) {
                                        FormHint(UsersListStrings.emailMissing.translation())
                                    } else {
                                        CalmTextField(
                                            value = currentEmail.string,
                                            onValueChange = {
                                            },
                                            label = UsersListStrings.savedEmailLabel.translation(),
                                            type = InputType.Email,
                                            disabled = true,
                                            hint = if (ownEmailProfile?.emailApproved == true) {
                                                UsersListStrings.emailApproved.translation()
                                            } else {
                                                UsersListStrings.emailPendingApproval.translation()
                                            },
                                            id = "settings-email-saved",
                                        )
                                    }
                                    if (pendingEmail != null) {
                                        CalmTextField(
                                            value = pendingEmail.string,
                                            onValueChange = {
                                            },
                                            label = UsersListStrings.pendingEmailLabel.translation(),
                                            type = InputType.Email,
                                            disabled = true,
                                            hint = UsersListStrings.emailPendingApproval.translation(),
                                            id = "settings-email-pending",
                                        )
                                        FormHint(UsersListStrings.emailReplacementNeedsVerification.translation())
                                    }
                                }
                            }
                            Div(
                                {
                                    classes(
                                        UserEditViewStylesheet.actions,
                                        UserEditViewStylesheet.verificationActions,
                                    )
                                },
                            ) {
                                val currentEmail = ownEmailProfile?.email
                                val pendingEmail = ownEmailProfile?.pendingEmail
                                if (
                                    !emailLoading && ownEmailProfile != null &&
                                    (pendingEmail != null || (currentEmail != null && !ownEmailProfile!!.emailApproved)) &&
                                    emailCapability == EmailCapabilityState.Enabled
                                ) {
                                    Div(
                                        {
                                            classes(UserEditViewStylesheet.accentAction)
                                        },
                                    ) {
                                        CalmButton(
                                            text = UsersListStrings.resendEmailVerificationButton.translation(),
                                            onClick = {
                                                viewModel.onResendEmailVerification()
                                            },
                                            disabled = !canResendEmail,
                                        )
                                    }
                                }
                                CalmButton(
                                    text = UsersListStrings.refreshEmailButton.translation(),
                                    onClick = {
                                        viewModel.onRefreshEmail()
                                    },
                                    disabled = emailBusy || emailLoading,
                                )
                            }
                            if (!emailLoading && ownEmailProfile != null) {
                                CalmTextField(
                                    value = emailInput,
                                    onValueChange = { viewModel.onEmailChanged(it) },
                                    label = UsersListStrings.emailLabel.translation(),
                                    type = InputType.Email,
                                    disabled = !canMutateOwnEmail,
                                    id = "settings-email",
                                )
                                Div(
                                    {
                                        classes(UserEditViewStylesheet.actions)
                                    },
                                ) {
                                    CalmButton(
                                        text = if (emailCapability == EmailCapabilityState.Enabled) {
                                            UsersListStrings.saveEmailAndVerifyButton.translation()
                                        } else {
                                            UsersListStrings.saveEmailButton.translation()
                                        },
                                        onClick = {
                                            viewModel.onSaveEmail()
                                        },
                                        variant = CalmButtonVariant.Primary,
                                        disabled = !canSaveEmail,
                                    )
                                }
                            }
                            when (emailError) {
                                EmailEditorError.InvalidEmail -> FormHint(
                                    UsersListStrings.emailInvalid.translation(),
                                    error = true,
                                )
                                EmailEditorError.SaveFailed -> FormHint(
                                    UsersListStrings.emailSaveFailed.translation(),
                                    error = true,
                                )
                                EmailEditorError.EmailChanged -> FormHint(
                                    UsersListStrings.emailVerificationChanged.translation(),
                                    error = true,
                                )
                                EmailEditorError.PasswordChangeRequestFailed -> Unit
                                EmailEditorError.LoadFailed, null -> Unit
                            }
                            if (emailLoadFailed && ownEmailProfile != null) {
                                FormHint(
                                    UsersListStrings.emailLoadFailed.translation(),
                                    error = true,
                                )
                            }
                            emailChangeRestriction?.let {
                                deadline ->
                                FormHint(
                                    UsersListStrings.emailChangeCooldown.translation()
                                        .replace(
                                            "%s",
                                            emailChangeDeadlineText(deadline),
                                        ),
                                    error = true,
                                )
                            }
                            emailSaved?.let {
                                FormHint(UsersListStrings.emailSaved.translation())
                            }
                            if (
                                emailVerificationResult == EmailVerificationRequestResult.Unavailable ||
                                (ownEmailProfile != null && emailCapability == EmailCapabilityState.Disabled)
                            ) {
                                FormHint(
                                    UsersListStrings.emailVerificationUnavailable.translation(),
                                    error = true,
                                )
                            }
                            when (emailVerificationResult) {
                                EmailVerificationRequestResult.Sent -> FormHint(
                                    UsersListStrings.emailVerificationSent.translation()
                                )
                                EmailVerificationRequestResult.AlreadyApproved -> FormHint(
                                    UsersListStrings.emailVerificationAlreadyApproved.translation()
                                )
                                EmailVerificationRequestResult.Unavailable -> Unit
                                EmailVerificationRequestResult.NoEmail -> FormHint(
                                    UsersListStrings.emailVerificationNoEmail.translation(),
                                    error = true,
                                )
                                EmailVerificationRequestResult.EmailChanged -> FormHint(
                                    UsersListStrings.emailVerificationChanged.translation(),
                                    error = true,
                                )
                                EmailVerificationRequestResult.DeliveryFailed -> FormHint(
                                    UsersListStrings.emailVerificationDeliveryFailed.translation(),
                                    error = true,
                                )
                                null -> Unit
                            }

                        }
                        if (emailOperationInterrupted) {
                            FormHint(
                                UsersListStrings.emailOperationInterrupted.translation(),
                                error = true,
                            )
                        }

                    }
                }
            }
            Div(
                {
                    classes(UserEditViewStylesheet.actions)
                },
            ) {
                if (isRoot) {
                    CalmButton(
                        text = UsersListStrings.saveButton.translation(),
                        onClick = {
                            viewModel.onSave()
                        },
                        variant = CalmButtonVariant.Primary,
                        disabled = !canSave,
                    )
                }
                CalmButton(
                    text = UsersListStrings.backButton.translation(),
                    onClick = {
                        viewModel.onBack()
                    },
                    variant = CalmButtonVariant.Ghost,
                )
                if (isRoot) {
                    CalmButton(
                        text = UsersListStrings.deleteButton.translation(),
                        onClick = {
                            viewModel.onDeleteRequest()
                        },
                        variant = CalmButtonVariant.Danger,
                        disabled = loading,
                    )
                }
            }
        }
    }
}
