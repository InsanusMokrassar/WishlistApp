package dev.inmo.wishlist.features.ui.users.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.coroutines.compose.StyleSheetsAggregator
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmButtonVariant
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Responsive header and avatar styles for the public profile. */
object UserViewStylesheet : StyleSheet() {
    val header by style {
        property("flex-direction", "row-reverse")
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("flex-direction", "column")
                property("align-items", "stretch")
                property("gap", "22px")
            }
        }
    }

    val actions by style {
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("justify-content", "space-between")
                "button" style { property("min-height", "44px") }
            }
        }
    }

    val compactBack by style {
        property("display", "none")
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style { property("display", "block") }
        }
    }

    val profileHead by style {
        property("display", "flex")
        property("gap", "16px")
        property("align-items", "center")
        property("min-width", "0")
        "h1" style {
            property("min-width", "0")
            property("overflow-wrap", "anywhere")
        }
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("flex-direction", "column")
                property("gap", "12px")
                property("text-align", "center")
            }
            "h1" style { property("max-width", "100%") }
        }
    }

    val avatar by style {
        property("width", "60px")
        property("height", "60px")
        property("border-radius", "50%")
        property("display", "block")
        property("flex-shrink", "0")
        property("object-fit", "cover")
        media(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("width", "72px")
                property("height", "72px")
            }
        }
    }

    init { StyleSheetsAggregator.addStyleSheet(this) }
}

/** JS Compose HTML view for the public user profile. */
class UserView(
    chain: NavigationChain<ViewConfig>,
    config: UserViewConfig,
) : ComposeView<UserViewConfig, ViewConfig, UserViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserView)
    }

    override val title: String
        @Composable get() = UsersListStrings.profileTitle.translation()

    @Composable
    override fun onDraw() {
        super.onDraw()
        val user by viewModel.userState.collectAsState()
        val avatarId by viewModel.avatarIdState.collectAsState()
        val canEdit by viewModel.canEditState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        ContentColumn {
            when {
                loading -> Subline(UsersListStrings.loading.translation())
                else -> {
                    Div({ classes(CalmStudioStyleSheet.pagehead, UserViewStylesheet.header) }) {
                        Div({ classes(CalmStudioStyleSheet.acts, UserViewStylesheet.actions) }) {
                            Div({ classes(UserViewStylesheet.compactBack) }) {
                                CalmButton(
                                    text = UsersListStrings.backButton.translation(),
                                    onClick = { viewModel.onBack() },
                                    leadingIcon = CalmIcons.back,
                                )
                            }
                            if (canEdit) {
                                CalmButton(
                                    text = UsersListStrings.editButton.translation(),
                                    onClick = { viewModel.onEditUser() },
                                    variant = CalmButtonVariant.Primary,
                                    leadingIcon = CalmIcons.edit,
                                )
                            }
                        }
                        Div({ classes(UserViewStylesheet.profileHead) }) {
                            val id = avatarId
                            if (id == null) {
                                Span({ classes(UserViewStylesheet.avatar, tintClass(config.userId.long)) })
                            } else {
                                Img(src = viewModel.imageUrl(id), alt = "") { classes(UserViewStylesheet.avatar) }
                            }
                            H1 { Text(user?.username?.string ?: "#${config.userId.long}") }
                        }
                    }
                }
            }
        }
    }
}
