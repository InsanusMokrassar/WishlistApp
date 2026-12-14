package dev.inmo.wishlist.features.ui.adminPanel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the admin panel dashboard screen. */
class AdminPanelView(
    chain: NavigationChain<ViewConfig>,
    config: AdminPanelViewConfig,
) : ComposeView<AdminPanelViewConfig, ViewConfig, AdminPanelViewModel>(
    config,
    chain,
), TopBarTitleProvider {
    /** Current administration destination for the phone header. */
    override val title: String
        @Composable get() = AdminPanelStrings.title.translation(LocalResources.current)

    override val viewModel: AdminPanelViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminPanelView)
    }

    /** Groups the navigation shortcuts, five latest accounts and available mail-test controls. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current

        var recipientInput by remember { mutableStateOf("") }
        val users by viewModel.usersState.collectAsState()
        val usersLoading by viewModel.usersLoadingState.collectAsState()
        val usersLoadFailed by viewModel.usersLoadFailedState.collectAsState()
        val emailFeatureEnabled by viewModel.emailFeatureEnabledState.collectAsState()
        val sendingTestEmail by viewModel.sendTestEmailInProgressState.collectAsState()
        val sendState by viewModel.sendTestEmailState.collectAsState()
        val emailValid = Email.parse(recipientInput).isSuccess

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.onOpenUsers() }) {
                    Text(AdminPanelStrings.usersSection.translation(resources))
                }
                Button(onClick = { viewModel.onOpenWishlists() }) {
                    Text(AdminPanelStrings.wishlistsSection.translation(resources))
                }
            }

            Text(
                AdminPanelStrings.recentUsersSection.translation(resources),
                style = MaterialTheme.typography.titleMedium,
            )
            when {
                usersLoading -> CircularProgressIndicator()
                usersLoadFailed -> {
                    Text(AdminPanelStrings.dashboardUsersLoadFailed.translation(resources))
                    Button(onClick = { viewModel.onRetryUsers() }) {
                        Text(AdminPanelStrings.retryButton.translation(resources))
                    }
                }
                users.isEmpty() -> Text(AdminPanelStrings.dashboardUsersEmpty.translation(resources))
                else -> users.sortedByDescending {
                    it.id.long
                }.take(5).forEach {
                    user ->
                    ListRow(
                        text = "${user.username.string}  #${user.id.long}",
                        onSelect = { viewModel.onUserSelected(user.id) },
                    )
                }
            }

            SectionCard {
                if (emailFeatureEnabled) {
                    Text(
                        AdminPanelStrings.sendTestEmailSection.translation(resources),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        AdminPanelStrings.sendTestEmailExplanation.translation(resources),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = recipientInput,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (emailValid && !sendingTestEmail) {
                                    Email.parse(recipientInput).onSuccess(viewModel::onSendTestEmail)
                                }
                            },
                        ),
                        onValueChange = {
                            recipientInput = it
                        },
                        label = {
                            Text(AdminPanelStrings.sendTestEmailRecipientLabel.translation(resources))
                        },
                        isError = recipientInput.isNotEmpty() && !emailValid,
                        enabled = !sendingTestEmail,
                    )
                    Button(
                        onClick = {
                            Email.parse(recipientInput).onSuccess {
                                viewModel.onSendTestEmail(it)
                            }
                        },
                        enabled = emailValid && !sendingTestEmail,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (sendingTestEmail) {
                                AdminPanelStrings.sendTestEmailSending.translation(resources)
                            } else {
                                AdminPanelStrings.sendTestEmailButton.translation(resources)
                            }
                        )
                    }
                    when (sendState) {
                        true -> Text(AdminPanelStrings.sendTestEmailSuccess.translation(resources))
                        false -> Text(AdminPanelStrings.sendTestEmailFailure.translation(resources))
                        null -> Unit
                    }
                } else {
                    Text(AdminPanelStrings.sendTestEmailUnavailable.translation(resources))
                }
            }
        }
    }
}
