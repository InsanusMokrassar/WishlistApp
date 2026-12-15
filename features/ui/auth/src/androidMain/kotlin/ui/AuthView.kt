package dev.inmo.wishlist.features.ui.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.auth.AuthStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Lets the host place account actions beside its title while leaving feedback below the row. */
val LocalAuthHeader = compositionLocalOf<@Composable (@Composable () -> Unit) -> Unit> {
    {
        actions ->
        actions()
    }
}

/** Android account controls with inline logout feedback and modal credentials forms. */
class AuthView(
    chain: NavigationChain<ViewConfig>,
    config: AuthViewConfig,
) : ComposeView<AuthViewConfig, ViewConfig, AuthViewModel>(config, chain) {
    override val viewModel: AuthViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AuthView)
    }

    /** Keeps feedback outside the account row and uses one guarded action for IME and dialog submit. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val loggedIn by viewModel.loggedInState.collectAsState()
        val expanded by viewModel.formExpandedState.collectAsState()
        val registerMode by viewModel.registerModeState.collectAsState()
        val registrationEnabled by viewModel.registrationEnabledState.collectAsState()
        val username by viewModel.usernameState.collectAsState()
        val password by viewModel.passwordState.collectAsState()
        val email by viewModel.emailState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val logoutFailed by viewModel.logoutFailed.collectAsState()
        val error by viewModel.errorState.collectAsState()
        val loginEnabled by viewModel.loginEnabledState.collectAsState()
        val pendingEmailVerification by viewModel.pendingEmailVerificationState.collectAsState()

        val header = LocalAuthHeader.current
        header {
            if (loggedIn) {
                TextButton(
                    onClick = viewModel::onLogout,
                    enabled = !loading
                ) {
                    Text(AuthStrings.logoutButton.translation(resources))
                }
            } else {
                FlowRow(
                    modifier = Modifier.widthIn(max = 202.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = viewModel::onShowLoginForm,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text(AuthStrings.loginButton.translation(resources))
                    }
                    if (registrationEnabled) {
                        Button(
                            onClick = viewModel::onToggleRegisterForm,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(AuthStrings.registerButton.translation(resources))
                        }
                    }
                }
            }
        }

        if (loggedIn) {
            if (logoutFailed) {
                Text(
                    AuthStrings.errorLogoutFailed.translation(resources),
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(
                            horizontal = 16.dp,
                            vertical = 12.dp,
                        )
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            return
        }

        PendingEmailVerificationDialog(
            visible = pendingEmailVerification,
            onDismiss = viewModel::onDismissPendingEmailVerification,
        )

        if (!expanded) return

        val submit = {
            if (viewModel.loginEnabledState.value && !viewModel.loadingState.value) {
                if (registerMode) viewModel.onRegister() else viewModel.onAuthorize()
            }
        }
        Dialog(
            onDismissRequest = {
                if (!loading) viewModel.onCancelForm()
            },
        ) {
            Surface(shape = MaterialTheme.shapes.large) {
                Column(
                    modifier = Modifier.imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (registerMode) AuthStrings.registerButton.translation(resources)
                        else AuthStrings.title.translation(resources),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { viewModel.onUsernameChanged(it) },
                        label = {
                            Text(AuthStrings.usernamePlaceholder.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (registerMode) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { viewModel.onEmailChanged(it) },
                            label = {
                                Text(AuthStrings.emailPlaceholder.translation(resources))
                            },
                            singleLine = true,
                            enabled = !loading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = password,
                        onValueChange = { viewModel.onPasswordChanged(it) },
                        label = {
                            Text(AuthStrings.passwordPlaceholder.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                submit()
                            },
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error) {
                        Text(
                            if (registerMode) AuthStrings.errorRegisterFailed.translation(resources)
                            else AuthStrings.errorLoginFailed.translation(resources),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Button(
                        onClick = submit,
                        enabled = loginEnabled && !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (registerMode) AuthStrings.submitRegisterButton.translation(resources)
                            else AuthStrings.loginButton.translation(resources)
                        )
                    }
                    TextButton(
                        onClick = viewModel::onCancelForm,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(AuthStrings.cancelButton.translation(resources))
                    }
                }
            }
        }
    }
}

/** Renders the standalone required-email confirmation on Android. */
@Composable
internal fun PendingEmailVerificationDialog(visible: Boolean, onDismiss: () -> Unit) {
    if (!visible) return
    val resources = LocalResources.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(
                modifier = Modifier.imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(AuthStrings.pendingEmailVerificationTitle.translation(resources))
                Text(AuthStrings.pendingEmailVerificationMessage.translation(resources))
                Button(onClick = onDismiss) {
                    Text(AuthStrings.pendingEmailVerificationDismissButton.translation(resources))
                }
            }
        }
    }
}
