package dev.inmo.wishlist.features.ui.users.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequestResult
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.email.common.models.EmailVerificationRequestResult
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import dev.inmo.wishlist.features.ui.users.utils.emailChangeDeadlineText
import dev.inmo.wishlist.features.ui.users.utils.pickImageFile
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the user profile edit screen. */
class UserEditView(
    chain: NavigationChain<ViewConfig>,
    config: UserEditViewConfig,
) : ComposeView<UserEditViewConfig, ViewConfig, UserEditViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserEditView)
    }

    override val title: String
        @Composable get() = UsersListStrings.editProfileTitle.translation(LocalResources.current)

    /** Draws the production editor, also used by the platform renderer test host. */
    @Composable
    public override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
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
        val canRenderOwnEmail =
            canManageOwnEmail &&
                currentConfig.userId == viewModel.userId &&
                this@UserEditView.config.userId == viewModel.userId

        if (showDiscard) {
            AlertDialog(
                onDismissRequest = { viewModel.onCancelBack() },
                title = { Text(UsersListStrings.confirmDiscardTitle.translation(resources)) },
                text = { Text(UsersListStrings.confirmDiscardMessage.translation(resources)) },
                confirmButton = {
                    Button(onClick = { viewModel.onConfirmBack() }) { Text(UsersListStrings.confirmButton.translation(resources)) }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onCancelBack() }) { Text(UsersListStrings.cancelButton.translation(resources)) }
                }
            )
        }
        if (showDelete) {
            AlertDialog(
                onDismissRequest = { viewModel.onCancelDelete() },
                title = { Text(UsersListStrings.confirmDeleteUserFinalTitle.translation(resources)) },
                text = { Text("${UsersListStrings.confirmDeleteUserMessageSecond.translation(resources)} $username") },
                confirmButton = {
                    Button(
                        onClick = { viewModel.onConfirmDelete() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) { Text(UsersListStrings.confirmDeleteButton.translation(resources)) }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onCancelDelete() }) { Text(UsersListStrings.cancelButton.translation(resources)) }
                }
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackButton(UsersListStrings.backButton.translation(resources)) { viewModel.onBack() }
            }

            SectionCard {
                OutlinedTextField(
                    value = "#${viewModel.userId.long}",
                    onValueChange = {
                    },
                    label = {
                        Text(UsersListStrings.userIdLabel.translation(resources))
                    },
                    singleLine = true,
                    enabled = false,
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    UsersListStrings.avatarLabel.translation(resources),
                    style = MaterialTheme.typography.titleSmall,
                )
                val avatarFileId = avatarId
                if (avatarFileId != null) {
                    RemoteImage(
                        key = avatarFileId.string,
                        loader = {
                            viewModel.loadImageBytes(avatarFileId)
                        },
                        contentDescription = UsersListStrings.avatarLabel.translation(resources),
                        modifier = Modifier.size(80.dp).clip(CircleShape)
                    )
                } else {
                    UserAvatarPlaceholder(
                        modifier = Modifier.size(80.dp).clip(CircleShape),
                        contentDescription = UsersListStrings.avatarPlaceholderAlt.translation(resources)
                    )
                }
                if (canUploadAvatar) {
                    OutlinedButton(
                        onClick = {
                            viewModel.onPickAvatar(::pickImageFile) {
                                it.delete()
                            }
                        },
                        enabled = !loading && !uploading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (uploading) UsersListStrings.uploadingPhoto.translation(resources)
                            else UsersListStrings.uploadPhotoButton.translation(resources)
                        )
                    }
                }
            }

            if (canRenderOwnEmail) {
                SectionCard {
                    when {
                        emailLoading -> Text(UsersListStrings.emailLoading.translation(resources))
                        ownEmailProfile == null -> {
                            Text(
                                if (emailLoadFailed) UsersListStrings.emailLoadFailed.translation(resources)
                                else UsersListStrings.emailLoading.translation(resources),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        else -> {
                            val currentEmail = ownEmailProfile?.email
                            val pendingEmail = ownEmailProfile?.pendingEmail
                            if (currentEmail == null) {
                                Text(UsersListStrings.emailMissing.translation(resources))
                            } else {
                                OutlinedTextField(
                                    value = currentEmail.string,
                                    onValueChange = {
                                    },
                                    label = {
                                        Text(UsersListStrings.savedEmailLabel.translation(resources))
                                    },
                                    singleLine = true,
                                    enabled = false,
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    if (ownEmailProfile?.emailApproved == true) {
                                        UsersListStrings.emailApproved.translation(resources)
                                    } else {
                                        UsersListStrings.emailPendingApproval.translation(resources)
                                    }
                                )
                            }
                            if (pendingEmail != null) {
                                OutlinedTextField(
                                    value = pendingEmail.string,
                                    onValueChange = {
                                    },
                                    label = {
                                        Text(UsersListStrings.pendingEmailLabel.translation(resources))
                                    },
                                    singleLine = true,
                                    enabled = false,
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(UsersListStrings.emailPendingApproval.translation(resources))
                                Text(UsersListStrings.emailReplacementNeedsVerification.translation(resources))
                            }
                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = {
                                    viewModel.onEmailChanged(it)
                                },
                                label = {
                                    Text(UsersListStrings.emailLabel.translation(resources))
                                },
                                singleLine = true,
                                enabled = canMutateOwnEmail,
                                isError = emailError == EmailEditorError.InvalidEmail ||
                                    emailError == EmailEditorError.SaveFailed,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (canSaveEmail) viewModel.onSaveEmail()
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    viewModel.onSaveEmail()
                                },
                                enabled = canSaveEmail,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (emailCapability == EmailCapabilityState.Enabled) {
                                        UsersListStrings.saveEmailAndVerifyButton.translation(resources)
                                    } else {
                                        UsersListStrings.saveEmailButton.translation(resources)
                                    }
                                )
                            }
                            if (
                                (pendingEmail != null || (currentEmail != null && !ownEmailProfile!!.emailApproved)) &&
                                emailCapability == EmailCapabilityState.Enabled
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.onResendEmailVerification()
                                    },
                                    enabled = canResendEmail,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(UsersListStrings.resendEmailVerificationButton.translation(resources))
                                }
                            }
                            if (currentEmail != null && ownEmailProfile?.emailApproved == true && emailCapability == EmailCapabilityState.Enabled) {
                                Button(
                                    onClick = {
                                        viewModel.onRequestPasswordChangeEmail()
                                    },
                                    enabled = canRequestPasswordChangeEmail,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(UsersListStrings.requestPasswordChangeButton.translation(resources))
                                }
                            }
                        }
                    }
                    when (emailError) {
                        EmailEditorError.InvalidEmail -> Text(
                            UsersListStrings.emailInvalid.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailEditorError.SaveFailed -> Text(
                            UsersListStrings.emailSaveFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailEditorError.EmailChanged -> Text(
                            UsersListStrings.emailVerificationChanged.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailEditorError.PasswordChangeRequestFailed -> Text(
                            UsersListStrings.passwordChangeEmailUnconfirmed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailEditorError.LoadFailed, null -> Unit
                    }
                    if (emailLoadFailed && ownEmailProfile != null) {
                        Text(
                            UsersListStrings.emailLoadFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    emailChangeRestriction?.let {
                        deadline ->
                        Text(
                            UsersListStrings.emailChangeCooldown.translation(resources)
                                .replace(
                                    "%s",
                                    emailChangeDeadlineText(deadline),
                                ),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    emailSaved?.let {
                        Text(UsersListStrings.emailSaved.translation(resources))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.onRefreshEmail()
                        },
                        enabled = !emailBusy && !emailLoading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(UsersListStrings.refreshEmailButton.translation(resources))
                    }
                    if (
                        emailVerificationResult == EmailVerificationRequestResult.Unavailable ||
                        (ownEmailProfile != null && emailCapability == EmailCapabilityState.Disabled)
                    ) {
                        Text(
                            UsersListStrings.emailVerificationUnavailable.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    when (emailVerificationResult) {
                        EmailVerificationRequestResult.Sent -> Text(UsersListStrings.emailVerificationSent.translation(resources))
                        EmailVerificationRequestResult.AlreadyApproved -> Text(
                            UsersListStrings.emailVerificationAlreadyApproved.translation(resources)
                        )
                        EmailVerificationRequestResult.Unavailable -> Unit
                        EmailVerificationRequestResult.NoEmail -> Text(
                            UsersListStrings.emailVerificationNoEmail.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailVerificationRequestResult.EmailChanged -> Text(
                            UsersListStrings.emailVerificationChanged.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        EmailVerificationRequestResult.DeliveryFailed -> Text(
                            UsersListStrings.emailVerificationDeliveryFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        null -> Unit
                    }
                    when (passwordChangeEmailResult) {
                        PasswordChangeEmailRequestResult.Sent -> Text(UsersListStrings.passwordChangeEmailSent.translation(resources))
                        PasswordChangeEmailRequestResult.Unavailable,
                        PasswordChangeEmailRequestResult.Ineligible -> Text(
                            UsersListStrings.passwordChangeEmailUnavailable.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        PasswordChangeEmailRequestResult.DeliveryFailed -> Text(
                            UsersListStrings.passwordChangeEmailDeliveryFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        null -> Unit
                    }
                }
            }
            if (emailOperationInterrupted && canRenderOwnEmail) {
                Text(
                    UsersListStrings.emailOperationInterrupted.translation(resources),
                    color = MaterialTheme.colorScheme.error,
                )
            }

            SectionCard {
                if (isRoot) {
                    OutlinedTextField(
                        value = username,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        onValueChange = {
                            viewModel.onUsernameChanged(it)
                        },
                        label = {
                            Text(UsersListStrings.usernameLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next,
                        ),
                        onValueChange = {
                            viewModel.onPasswordChanged(it)
                        },
                        label = {
                            Text(UsersListStrings.newPasswordLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (canSave && !loading) viewModel.onSave()
                            },
                        ),
                        onValueChange = {
                            viewModel.onConfirmPasswordChanged(it)
                        },
                        label = {
                            Text(UsersListStrings.confirmPasswordLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        isError = mismatch,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mismatch) {
                        Text(
                            UsersListStrings.passwordMismatch.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    when (profileSaveError) {
                        ProfileSaveError.UsernameSaveFailed -> Text(
                            UsersListStrings.profileUsernameSaveFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        ProfileSaveError.PasswordSaveFailed -> Text(
                            UsersListStrings.profilePasswordSaveFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                        null -> Unit
                    }
                    Button(
                        onClick = {
                            viewModel.onSave()
                        },
                        enabled = canSave,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UsersListStrings.saveButton.translation(resources))
                    }
                    Button(
                        onClick = {
                            viewModel.onDeleteRequest()
                        },
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(UsersListStrings.deleteButton.translation(resources))
                    }
                } else {
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                        },
                        label = {
                            Text(UsersListStrings.usernameLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = false,
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(UsersListStrings.noEditableFields.translation(resources))
                }
            }
        }
    }
}
