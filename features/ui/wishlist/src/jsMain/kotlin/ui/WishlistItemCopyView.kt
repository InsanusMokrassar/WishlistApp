package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.ContentColumn
import dev.inmo.wishlist.features.common.client.ui.components.FormHint
import dev.inmo.wishlist.features.common.client.ui.components.ListCardsGrid
import dev.inmo.wishlist.features.common.client.ui.components.PageHead
import dev.inmo.wishlist.features.common.client.ui.components.Subline
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.css.Style
import org.jetbrains.compose.web.css.StyleSheet
import org.jetbrains.compose.web.css.media as cssMedia
import org.jetbrains.compose.web.css.mediaMaxWidth
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

private object CopyPickerStyles : StyleSheet() {
    val targets by style {
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            className(CalmStudioStyleSheet.listgrid) style {
                property("grid-template-columns", "minmax(0, 1fr)")
                property("gap", "10px")
            }
        }
    }

    val chevron by style {
        property("display", "none")
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self style {
                property("display", "block")
                property("color", "var(--cs-muted)")
                property("font-size", "20px")
            }
        }
    }

    val destination by style {
        property("display", "flex")
        property("flex-direction", "column")
        property("color", "inherit")
        property("font", "inherit")
        property("padding", "0")
        property("min-width", "0")
        property("text-align", "start")
        property("overflow-wrap", "anywhere")
        className(CalmStudioStyleSheet.c) style {
            property("font-size", "15.5px")
            property("font-weight", "800")
            property("letter-spacing", "-.01em")
            property("padding-bottom", "19px")
        }
        className(CalmStudioStyleSheet.cover) style {
            property("width", "100%")
        }
        cssMedia(mediaMaxWidth(CalmStudioStyleSheet.compactMaxWidth)) {
            self + className(CalmStudioStyleSheet.listcard) style {
                property("display", "grid")
                property("grid-template-columns", "32px minmax(0, 1fr) 12px")
                property("align-items", "center")
                property("gap", "12px")
                property("min-height", "56px")
                property("padding", "10px 12px")
                className(CalmStudioStyleSheet.cover) style {
                    property("height", "32px")
                    property("padding", "0")
                    property("border-radius", "7px")
                }
                className(CalmStudioStyleSheet.c) style {
                    property("padding", "0")
                }
            }
        }
    }
}

/** Web copy-target picker with compact rows and desktop cover tiles. */
class WishlistItemCopyView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistItemCopyViewConfig,
) : ComposeView<WishlistItemCopyViewConfig, ViewConfig, WishlistItemCopyViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistItemCopyViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistItemCopyView)
    }

    override val title: String
        @Composable get() = WishlistStrings.copyTargetTitle.translation()

    @Composable
    override fun onDraw() {
        super.onDraw()
        val targets by viewModel.targetsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val error by viewModel.errorState.collectAsState()

        Style(CopyPickerStyles)
        ContentColumn {
            PageHead(
                title = WishlistStrings.copyTargetTitle.translation(),
                subline = WishlistStrings.copySelectTargetPrompt.translation(),
                actions = { CreateWishlistButton(isOwner = true) { viewModel.onCreateWishlist() } },
            )

            if (error) {
                Div({ attr("role", "alert") }) {
                    FormHint(WishlistStrings.copyFailed.translation(), error = true)
                }
            }

            when {
                loading -> Div({ attr("role", "status") }) {
                    Subline(WishlistStrings.loading.translation())
                }
                targets.isEmpty() -> Div({ classes("empty") }) {
                    H3 { Text(WishlistStrings.copyNoTargets.translation()) }
                }
                else -> Div({ classes(CopyPickerStyles.targets) }) {
                    ListCardsGrid {
                        targets.forEach { wishlist ->
                            Button({
                                classes(CalmStudioStyleSheet.listcard, CopyPickerStyles.destination)
                                type(ButtonType.Button)
                                onClick { viewModel.onSelectTarget(wishlist.id) }
                            }) {
                                Span({
                                    classes(CalmStudioStyleSheet.cover, tintClass(wishlist.id.long))
                                    attr("aria-hidden", "true")
                                })
                                Span({ classes(CalmStudioStyleSheet.c) }) { Text(wishlist.title) }
                                Span({
                                    classes(CopyPickerStyles.chevron)
                                    attr("aria-hidden", "true")
                                }) { Text("›") }
                            }
                        }
                    }
                }
            }
        }
    }
}
