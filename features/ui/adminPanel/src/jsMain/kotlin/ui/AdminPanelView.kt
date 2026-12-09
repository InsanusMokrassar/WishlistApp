package dev.inmo.wishlist.features.ui.adminPanel.ui

import androidx.compose.runtime.Composable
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
import dev.inmo.wishlist.features.common.client.ui.components.CalmTextField
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.RowsList
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.ui.adminPanel.AdminPanelStrings
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Section
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

private object AdminDashboardStyles : StyleSheet() {
    val header by style {
        "button" style { property("min-height", "44px") }
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            val pageHeader = desc(self, className(CalmStudioStyleSheet.pagehead))
            desc(pageHeader, className(CalmStudioStyleSheet.acts)) style {
                property("display", "grid")
                property("grid-template-columns", "repeat(2, minmax(0, 1fr))")
                property("width", "100%")
                "button" style {
                    property("justify-content", "center")
                    property("white-space", "normal")
                }
            }
        }
    }

    val panel by style {
        property("margin-top", "14px")
        property("display", "grid")
        property("gap", "10px")
        property("padding", "12px")
        property("background", "var(--cs-surface)")
        property("border", "1px solid var(--cs-line)")
        property("border-radius", "var(--cs-radius-lg)")
        property("overflow-wrap", "anywhere")
        "h2" style {
            property("font-size", "16px")
            property("margin", "0")
        }
        "p" style { property("margin", "0") }
        "button" style { property("min-height", "44px") }
        "input" style { property("min-height", "44px") }
        className(CalmStudioStyleSheet.fieldset) style { property("margin", "0") }
    }

    val emailAction by style {
        property("display", "flex")
        property("gap", "10px")
        property("align-items", "center")
        "button" style { property("flex-shrink", "0") }
    }

    val user by style {
        property("display", "flex")
        property("align-items", "center")
        property("justify-content", "space-between")
        property("gap", "10px")
        property("border", "0")
        property("border-bottom", "1px solid var(--cs-line)")
        property("padding", "8px 12px")
        property("background", "var(--cs-surface)")
        property("color", "var(--cs-ink)")
        property("font", "inherit")
        property("text-align", "start")
        property("cursor", "pointer")
        property("outline-offset", "-2px")
        self + lastChild style { property("border-bottom", "0") }
        self + hover style { property("background", "var(--cs-surface-2)") }
    }

    val userId by style {
        property("flex-shrink", "0")
        property("font-size", "12px")
        property("color", "var(--cs-muted)")
    }
}

/** JS Compose-HTML view for the admin panel dashboard screen (Calm Studio). */
class AdminPanelView(
    chain: NavigationChain<ViewConfig>,
    config: AdminPanelViewConfig,
) : ComposeView<AdminPanelViewConfig, ViewConfig, AdminPanelViewModel>(config, chain) {
    override val viewModel: AdminPanelViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@AdminPanelView)
    }

    @Composable
    override fun onDraw() {
        super.onDraw()

        var recipientInput by remember { mutableStateOf("") }
        val users by viewModel.usersState.collectAsState()
        val usersLoading by viewModel.usersLoadingState.collectAsState()
        val usersLoadFailed by viewModel.usersLoadFailedState.collectAsState()
        val emailFeatureEnabled by viewModel.emailFeatureEnabledState.collectAsState()
        val sendingTestEmail by viewModel.sendTestEmailInProgressState.collectAsState()
        val sendState by viewModel.sendTestEmailState.collectAsState()

        val recipient = Email.parse(recipientInput)
        Style(AdminDashboardStyles)
        ContentColumn {
            Div({ classes(AdminDashboardStyles.header) }) {
                PageHead(
                    title = AdminPanelStrings.title.translation(),
                    actions = {
                        CalmButton(
                            text = AdminPanelStrings.usersSection.translation(),
                            onClick = { viewModel.onOpenUsers() },
                            variant = CalmButtonVariant.Primary,
                        )
                        CalmButton(
                            text = AdminPanelStrings.wishlistsSection.translation(),
                            onClick = { viewModel.onOpenWishlists() },
                        )
                    },
                )
            }

            Section({ classes(AdminDashboardStyles.panel) }) {
                H2 { Text(AdminPanelStrings.recentUsersSection.translation()) }
                when {
                    usersLoading -> Subline(AdminPanelStrings.loading.translation())
                    usersLoadFailed -> {
                        Subline(AdminPanelStrings.dashboardUsersLoadFailed.translation())
                        Div {
                            CalmButton(
                                text = AdminPanelStrings.retryButton.translation(),
                                onClick = { viewModel.onRetryUsers() },
                            )
                        }
                    }
                    users.isEmpty() -> Subline(AdminPanelStrings.dashboardUsersEmpty.translation())
                    else -> RowsList {
                        users.sortedByDescending { it.id.long }.take(5).forEach { user ->
                            Button({
                                type(ButtonType.Button)
                                classes(AdminDashboardStyles.user)
                                onClick { viewModel.onUserSelected(user.id) }
                            }) {
                                Span { Text(user.username.string) }
                                Span({ classes(AdminDashboardStyles.userId) }) { Text("#${user.id.long}") }
                            }
                        }
                    }
                }
            }

            Section({ classes(AdminDashboardStyles.panel) }) {
                H2 { Text(AdminPanelStrings.sendTestEmailSection.translation()) }
                if (emailFeatureEnabled) {
                    val feedback = when {
                        sendingTestEmail -> AdminPanelStrings.sendTestEmailSending.translation()
                        recipientInput.isNotEmpty() && recipient.isFailure ->
                            AdminPanelStrings.sendTestEmailInvalid.translation()
                        sendState == true -> AdminPanelStrings.sendTestEmailSuccess.translation()
                        sendState == false -> AdminPanelStrings.sendTestEmailFailure.translation()
                        else -> null
                    }
                    Subline(AdminPanelStrings.sendTestEmailExplanation.translation())
                    CalmTextField(
                        value = recipientInput,
                        onValueChange = { recipientInput = it },
                        label = AdminPanelStrings.sendTestEmailRecipientLabel.translation(),
                        id = "admin-smtp-recipient",
                        type = InputType.Email,
                        disabled = sendingTestEmail,
                    )
                    Div({ classes(AdminDashboardStyles.emailAction) }) {
                        CalmButton(
                            text = if (sendingTestEmail) {
                                AdminPanelStrings.sendTestEmailSending.translation()
                            } else {
                                AdminPanelStrings.sendTestEmailButton.translation()
                            },
                            onClick = {
                                recipient.onSuccess { viewModel.onSendTestEmail(it) }
                            },
                            disabled = recipient.isFailure || sendingTestEmail,
                        )
                        Div({ attr("role", "status") }) {
                            feedback?.let { Subline(it) }
                        }
                    }
                } else {
                    Subline(AdminPanelStrings.sendTestEmailUnavailable.translation())
                }
            }
        }
    }
}
