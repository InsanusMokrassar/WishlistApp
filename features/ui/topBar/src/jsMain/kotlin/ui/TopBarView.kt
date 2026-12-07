package dev.inmo.wishlist.features.ui.topBar.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.compose.InjectNavigationChain
import dev.inmo.navigation.compose.InjectNavigationNode
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import dev.inmo.wishlist.features.common.client.ui.components.Breadcrumb
import dev.inmo.wishlist.features.common.client.ui.components.CrumbItem
import dev.inmo.wishlist.features.ui.auth.ui.AuthViewConfig
import dev.inmo.wishlist.features.ui.topBar.TopBarStrings
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.InputType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.placeholder
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.B
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Input
import org.jetbrains.compose.web.dom.Label
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * JS Compose-HTML view for the Calm Studio top bar (the scaffold's top slot).
 *
 * Renders the global search field (people / lists / items) and the auth action (the embedded
 * `features/ui/auth` widget — Log in / Log out). Below the bar it keeps a slim breadcrumb fed by the
 * main chain's [TopBarTitleProvider]s so users still see their depth in the content. Class names
 * match the Calm Studio shell CSS (`.topbar`, `.search`, `.kbd`, `.crumb`).
 */
class TopBarView(
    chain: NavigationChain<ViewConfig>,
    config: TopBarViewConfig,
) : ComposeView<TopBarViewConfig, ViewConfig, TopBarViewModel>(config, chain) {
    override val viewModel: TopBarViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@TopBarView)
    }

    /** Lucide "search" glyph, injected as raw SVG (Compose-HTML has no SVG DOM builder). */
    @Composable
    private fun SearchIcon() {
        Span(attrs = {
            ref { element ->
                element.innerHTML =
                    """<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3-3"/></svg>"""
                onDispose { }
            }
        })
    }

    @Composable
    override fun onDraw() {
        super.onDraw()
        val titleProviders by viewModel.titleProviders.collectAsState()
        val searchQuery by viewModel.searchQueryState.collectAsState()

        Div {
            Div({ classes(CalmStudioStyleSheet.topbar) }) {
                Label(attrs = { classes(CalmStudioStyleSheet.search); attr("disabled", ""); attr("title", TopBarStrings.searchComingSoonTooltip.translation()) }) {
                    SearchIcon()
                    Input(type = InputType.Text) {
                        value(searchQuery)
                        placeholder(TopBarStrings.searchPlaceholder.translation())
                        onInput { viewModel.onSearchQueryChanged(it.value) }
                        disabled()
                    }
                    Span({ classes(CalmStudioStyleSheet.kbd) }) { Text("⌘K") }
                }
                Div({ classes(CalmStudioStyleSheet.sp) })
                Div({ classes(CalmStudioStyleSheet.hstack) }) {
                    InjectNavigationChain<ViewConfig> { InjectNavigationNode(AuthViewConfig()) }
                }
            }
            Breadcrumbs(titleProviders)
        }
    }

    /**
     * Renders nonblank titles in stack order, retaining each ancestor provider for navigation.
     * The last visible title is the current, non-clickable breadcrumb.
     *
     * @param providers Title providers observed from the main navigation chain.
     */
    @Composable
    private fun Breadcrumbs(providers: List<TopBarTitleProvider>) {
        val crumbs = providers.map { provider ->
            provider to provider.title
        }.filter { (_, title) ->
            title.isNotBlank()
        }
        if (crumbs.isNotEmpty()) {
            Div({
                classes(CalmStudioStyleSheet.crumbbar)
            }) {
                val ancestors = crumbs.dropLast(1).map { (provider, title) ->
                    CrumbItem(
                        label = title,
                        onClick = {
                            viewModel.onCrumbSelected(provider)
                        },
                    )
                }
                val current = crumbs.last().second
                Div({
                    classes(CalmStudioStyleSheet.desktopCrumbs)
                }) {
                    Breadcrumb(
                        items = ancestors,
                        current = current,
                    )
                }
                var expanded by remember(providers) {
                    mutableStateOf(false)
                }
                CompactBreadcrumb(
                    ancestors = ancestors,
                    current = current,
                    expanded = expanded,
                ) {
                    expanded = it
                }
            }
        }
    }

    /**
     * Shows the current title on one line and makes all titled ancestors available on demand.
     * Selecting an ancestor closes the disclosure and runs that ancestor's navigation callback.
     * Native buttons support the disclosure's ARIA state and the panel's wrapping labels.
     *
     * @param ancestors Parent destinations in stack order, from outermost to nearest.
     * @param current Full title of the current destination.
     * @param expanded Whether the parent actions are visible.
     * @param onExpandedChange Updates the disclosure when the user toggles it or selects a parent.
     */
    @Composable
    private fun CompactBreadcrumb(
        ancestors: List<CrumbItem>,
        current: String,
        expanded: Boolean,
        onExpandedChange: (Boolean) -> Unit,
    ) {
        Div({
            classes(CalmStudioStyleSheet.compactCrumbs)
        }) {
            if (ancestors.isNotEmpty()) {
                val parentPages = TopBarStrings.parentPages.translation()
                Button({
                    classes(
                        CalmStudioStyleSheet.btn,
                        CalmStudioStyleSheet.crumbDisclosure,
                    )
                    type(ButtonType.Button)
                    attr(
                        "aria-label",
                        parentPages,
                    )
                    attr(
                        "aria-expanded",
                        expanded.toString(),
                    )
                    onClick {
                        onExpandedChange(!expanded)
                    }
                }) {
                    Text("⋯")
                }
                Span({
                    attr(
                        "aria-hidden",
                        "true",
                    )
                }) {
                    Text("›")
                }
                if (expanded) {
                    Div({
                        classes(CalmStudioStyleSheet.crumbParents)
                    }) {
                        ancestors.forEach { ancestor ->
                            Button({
                                type(ButtonType.Button)
                                onClick {
                                    onExpandedChange(false)
                                    ancestor.onClick?.invoke()
                                }
                            }) {
                                Text(ancestor.label)
                            }
                        }
                    }
                }
            }
            B({
                attr(
                    "aria-current",
                    "page",
                )
                attr(
                    "title",
                    current,
                )
            }) {
                Text(current)
            }
        }
    }
}
