package dev.inmo.wishlist.features.ui.users.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.CalmButton
import dev.inmo.wishlist.features.common.client.ui.components.CalmIcons
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.EmptyState
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import org.jetbrains.compose.web.ExperimentalComposeWebSvgApi
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.CSSMediaQuery
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Img
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.svg.Path
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Discover layout overrides for the shared Calm Studio grid and person tiles. */
private object UsersListViewStylesheet : StyleSheet() {
    private val loadingRotation by keyframes {
        to { property("transform", "rotate(360deg)") }
    }

    val loadingStatus by style {
        cssMedia(CSSMediaQuery.Raw("(prefers-reduced-motion: no-preference)")) {
            desc(self, "svg") style {
                property("animation", "${loadingRotation.name} 1s linear infinite")
            }
        }
    }

    /** Single-column grid within the compact shell. */
    val directory by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self + className(CalmStudioStyleSheet.people) style {
                property(
                    "grid-template-columns",
                    "minmax(0, 1fr)",
                )
                property(
                    "gap",
                    "8px",
                )
            }
        }
    }

    /** Complete accessible name, visually truncated to one line in compact rows. */
    val name by style {
        property(
            "display",
            "block",
        )
        property(
            "font-size",
            "15px",
        )
        property(
            "font-weight",
            "800",
        )
        property(
            "margin",
            "0 0 2px",
        )
        property(
            "overflow-wrap",
            "anywhere",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property(
                    "min-width",
                    "0",
                )
                property(
                    "margin",
                    "0",
                )
                property(
                    "overflow",
                    "hidden",
                )
                property(
                    "text-overflow",
                    "ellipsis",
                )
                property(
                    "white-space",
                    "nowrap",
                )
            }
        }
    }

    /** Native button styled as a desktop person tile or a compact directory row. */
    val entry by style {
        property(
            "color",
            "inherit",
        )
        property(
            "font",
            "inherit",
        )
        property(
            "min-width",
            "0",
        )
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self + className(CalmStudioStyleSheet.person) style {
                property(
                    "display",
                    "flex",
                )
                property(
                    "align-items",
                    "center",
                )
                property(
                    "gap",
                    "12px",
                )
                property(
                    "padding",
                    "12px",
                )
                property(
                    "text-align",
                    "start",
                )
                className(CalmStudioStyleSheet.av) style {
                    property(
                        "width",
                        "38px",
                    )
                    property(
                        "height",
                        "38px",
                    )
                    property(
                        "flex-shrink",
                        "0",
                    )
                    property(
                        "margin",
                        "0",
                    )
                }
            }
        }
    }
}

/** Discover directory with compact rows on mobile and a grid of tiles on desktop. */
class UsersListView(
    chain: NavigationChain<ViewConfig>,
    config: UsersListViewConfig,
) : ComposeView<UsersListViewConfig, ViewConfig, UsersListViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UsersListViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UsersListView)
    }

    override val title: String
        @Composable get() = UsersListStrings.title.translation()

    @OptIn(ExperimentalComposeWebSvgApi::class)
    @Composable
    override fun onDraw() {
        super.onDraw()
        val users by viewModel.usersState.collectAsState()
        val avatars by viewModel.avatarsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val failed by viewModel.failedState.collectAsState()
        val currentUserId by viewModel.currentUserIdState.collectAsState()

        Style(UsersListViewStylesheet)
        ContentColumn {
            PageHead(
                title = UsersListStrings.title.translation(),
                actions = {
                    if (currentUserId != null) {
                        CalmButton(
                            text = UsersListStrings.myProfileButton.translation(),
                            onClick = { viewModel.onMyProfile() },
                        )
                    }
                },
            )

            when {
                loading -> Div({
                    attr("role", "status")
                    classes(UsersListViewStylesheet.loadingStatus)
                }) {
                    EmptyState(
                        icon = { Path("M12 2a10 10 0 1 1-10 10") },
                        title = UsersListStrings.loading.translation(),
                    )
                }
                failed -> Div {
                    EmptyState(
                        icon = CalmIcons.compass,
                        title = UsersListStrings.loadFailed.translation(),
                    )
                    CalmButton(
                        text = UsersListStrings.retry.translation(),
                        onClick = viewModel::retry,
                    )
                }
                users.isEmpty() -> EmptyState(
                    icon = CalmIcons.compass,
                    title = UsersListStrings.empty.translation(),
                )
                else -> Div({
                    classes(
                        CalmStudioStyleSheet.people,
                        UsersListViewStylesheet.directory,
                    )
                }) {
                    users.forEach { user ->
                        Button({
                            type(ButtonType.Button)
                            classes(
                                CalmStudioStyleSheet.person,
                                UsersListViewStylesheet.entry,
                            )
                            onClick { viewModel.onUserSelected(user.id) }
                        }) {
                            val avatarId = avatars[user.id]
                            if (avatarId == null) {
                                Span({
                                    classes(
                                        CalmStudioStyleSheet.av,
                                        tintClass(user.id.long),
                                    )
                                })
                            } else {
                                Img(
                                    src = viewModel.imageUrl(avatarId),
                                    alt = "",
                                ) {
                                    classes(CalmStudioStyleSheet.av)
                                }
                            }
                            Span({ classes(UsersListViewStylesheet.name) }) { Text(user.username.string) }
                        }
                    }
                }
            }
        }
    }
}
