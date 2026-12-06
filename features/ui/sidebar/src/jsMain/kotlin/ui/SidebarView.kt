package dev.inmo.wishlist.features.ui.sidebar.ui

import dev.inmo.wishlist.features.common.client.ui.CalmStudioStyleSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import dev.inmo.wishlist.features.common.client.ui.components.tintClass
import dev.inmo.wishlist.features.ui.auth.ui.AuthViewConfig
import dev.inmo.wishlist.features.ui.sidebar.SidebarStrings
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.attributes.ButtonType
import org.jetbrains.compose.web.attributes.disabled
import org.jetbrains.compose.web.attributes.type
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Nav
import org.jetbrains.compose.web.dom.Small
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf
import org.w3c.dom.HTMLElement
import org.w3c.dom.Node
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/**
 * Web navigation for the scaffold's left slot. The same destination controls form a desktop
 * sidebar or a compact bottom bar with a More disclosure.
 */
class SidebarView(
    chain: NavigationChain<ViewConfig>,
    config: SidebarViewConfig,
) : ComposeView<SidebarViewConfig, ViewConfig, SidebarViewModel>(config, chain) {
    override val viewModel: SidebarViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@SidebarView)
    }

    /**
     * One primary navigation row.
     *
     * @param icon Inner SVG markup from [LucideIcons].
     * @param label Visible item label.
     * @param active Whether this item owns the current content; toggles the `on` highlight.
     * @param enabled Whether the row is interactive; `false` renders it `:disabled` (dimmed, non-clickable),
     * used to gate caller-only destinations behind authentication.
     * @param count Optional live badge value; rendered only when greater than zero.
     * @param compactLabel Label used in the bottom bar, when supplied.
     * @param onSelect Invoked when the row is clicked.
     */
    @Composable
    private fun NavItem(
        icon: String,
        label: String,
        active: Boolean,
        enabled: Boolean = true,
        count: Int = 0,
        compactLabel: String? = null,
        onSelect: () -> Unit,
    ) {
        Button(attrs = {
            type(ButtonType.Button)
            if (active) classes(CalmStudioStyleSheet.navitem, CalmStudioStyleSheet.on) else classes(CalmStudioStyleSheet.navitem)
            if (active) attr("aria-current", "page")
            if (!enabled) disabled()
            onClick { onSelect() }
        }) {
            LucideIcon(icon)
            if (compactLabel == null) {
                Text(label)
            } else {
                Span({ classes(CalmStudioStyleSheet.desktopNavLabel) }) { Text(label) }
                Span({ classes(CalmStudioStyleSheet.compactNavLabel) }) { Text(compactLabel) }
            }
            if (count > 0) {
                Span(attrs = { classes(CalmStudioStyleSheet.count) }) { Text(count.toString()) }
            }
        }
    }

    @Composable
    override fun onDraw() {
        super.onDraw()
        val currentUserId by viewModel.currentUserIdState.collectAsState()
        val isRoot by viewModel.isRootState.collectAsState()
        val userName by viewModel.userNameState.collectAsState()
        val myLists by viewModel.myListsState.collectAsState()
        val reservedCount by viewModel.reservedCountState.collectAsState()
        val activeSection by viewModel.activeSectionState.collectAsState()

        // Caller-only destinations (own lists, reserved gifts, account settings) are unavailable while
        // anonymous; render them disabled until signed in. Discover stays public.
        val signedIn = currentUserId != null
        var moreOpen by remember { mutableStateOf(false) }

        fun closeMore(restoreFocus: Boolean = false) {
            if (!moreOpen) return
            moreOpen = false
            if (restoreFocus) (document.getElementById("sidebar-more-toggle") as? HTMLElement)?.focus()
        }

        if (moreOpen) {
            DisposableEffect(Unit) {
                val compact = window.matchMedia("(max-width: ${CalmStudioStyleSheet.compactMaxWidth})")
                val onBreakpointChange: (Event) -> Unit = { closeMore() }
                val onKeyDown: (Event) -> Unit = { event ->
                    if (event is KeyboardEvent && event.key == "Escape" && !event.defaultPrevented) {
                        event.preventDefault()
                        closeMore(restoreFocus = true)
                    }
                }
                val onOutsideClick: (Event) -> Unit = { event ->
                    val sidebar = document.getElementById("sidebar-navigation")
                    val target = event.target as? Node
                    if (target != null && sidebar?.contains(target) == false) {
                        val panel = document.getElementById("sidebar-more")
                        closeMore(restoreFocus = panel?.contains(document.activeElement) == true)
                    }
                }
                compact.addEventListener("change", onBreakpointChange)
                document.addEventListener("keydown", onKeyDown)
                document.addEventListener("click", onOutsideClick)
                onDispose {
                    compact.removeEventListener("change", onBreakpointChange)
                    document.removeEventListener("keydown", onKeyDown)
                    document.removeEventListener("click", onOutsideClick)
                }
            }
        }

        Div(attrs = {
            id("sidebar-navigation")
            classes(CalmStudioStyleSheet.sidebar)
        }) {
            Div(attrs = { classes(CalmStudioStyleSheet.logo) }) {
                Span(attrs = { classes(CalmStudioStyleSheet.mk) }) { LucideIcon(LucideIcons.gift) }
                Text(SidebarStrings.brand.translation())
            }

            Nav(attrs = { classes(CalmStudioStyleSheet.navsec, CalmStudioStyleSheet.primaryNav) }) {
                NavItem(
                    icon = LucideIcons.home,
                    label = SidebarStrings.myLists.translation(),
                    active = activeSection == SidebarSection.MyLists,
                    enabled = signedIn,
                    compactLabel = SidebarStrings.home.translation(),
                ) {
                    closeMore()
                    viewModel.onSelectMyLists()
                }
                NavItem(
                    icon = LucideIcons.compass,
                    label = SidebarStrings.discover.translation(),
                    active = activeSection == SidebarSection.Discover,
                    compactLabel = SidebarStrings.browse.translation(),
                ) {
                    closeMore()
                    viewModel.onSelectDiscover()
                }
                NavItem(
                    icon = LucideIcons.bookmark,
                    label = SidebarStrings.reserved.translation(),
                    active = activeSection == SidebarSection.Reserved,
                    enabled = signedIn,
                    count = reservedCount,
                    compactLabel = SidebarStrings.saved.translation(),
                ) {
                    closeMore()
                    viewModel.onSelectReserved()
                }
                Button(attrs = {
                    id("sidebar-more-toggle")
                    type(ButtonType.Button)
                    classes(CalmStudioStyleSheet.navitem, CalmStudioStyleSheet.moreNav)
                    if (moreOpen || activeSection == SidebarSection.Settings || activeSection == SidebarSection.Admin) {
                        classes(CalmStudioStyleSheet.on)
                    }
                    attr("aria-expanded", moreOpen.toString())
                    attr("aria-controls", "sidebar-more")
                    onClick {
                        if (moreOpen) {
                            closeMore(restoreFocus = true)
                        } else {
                            (it.currentTarget as? HTMLElement)?.focus()
                            moreOpen = true
                        }
                    }
                }) {
                    LucideIcon(LucideIcons.more)
                    Text(SidebarStrings.more.translation())
                }
            }

            Div(attrs = {
                id("sidebar-more")
                classes(CalmStudioStyleSheet.secondaryNav)
                if (moreOpen) classes(CalmStudioStyleSheet.secondaryNavOpen)
            }) {
                Nav(attrs = { classes(CalmStudioStyleSheet.navsec) }) {
                    NavItem(
                        icon = LucideIcons.settings,
                        label = SidebarStrings.settings.translation(),
                        active = activeSection == SidebarSection.Settings,
                        enabled = signedIn
                    ) {
                        closeMore(restoreFocus = true)
                        viewModel.onSelectSettings()
                    }
                    if (isRoot) {
                        NavItem(
                            icon = LucideIcons.shield,
                            label = SidebarStrings.adminPanel.translation(),
                            active = activeSection == SidebarSection.Admin
                        ) {
                            closeMore(restoreFocus = true)
                            viewModel.onSelectAdminPanel()
                        }
                    }
                }

                if (currentUserId != null && myLists.isNotEmpty()) {
                    Nav(attrs = { classes(CalmStudioStyleSheet.navsec) }) {
                        Div(attrs = { classes(CalmStudioStyleSheet.navlabel) }) { Text(SidebarStrings.yourLists.translation()) }
                        myLists.forEach { wishlist ->
                            Button(attrs = {
                                type(ButtonType.Button)
                                classes(CalmStudioStyleSheet.navitem)
                                onClick {
                                    closeMore(restoreFocus = true)
                                    viewModel.onSelectWishlist(wishlist.id)
                                }
                            }) {
                                Span(attrs = { classes(CalmStudioStyleSheet.swatch, tintClass(wishlist.id.long)) })
                                Text(wishlist.title)
                            }
                        }
                        Button(attrs = {
                            type(ButtonType.Button)
                            classes(CalmStudioStyleSheet.navitem)
                            onClick {
                                closeMore(restoreFocus = true)
                                viewModel.onCreateList()
                            }
                        }) {
                            LucideIcon(LucideIcons.plus)
                            Text(SidebarStrings.newList.translation())
                        }
                    }
                }

                Div(attrs = { classes(CalmStudioStyleSheet.spacer) })

                val resolvedUserId = currentUserId
                if (resolvedUserId != null) {
                    Button(attrs = {
                        type(ButtonType.Button)
                        classes(CalmStudioStyleSheet.me)
                        onClick {
                            closeMore(restoreFocus = true)
                            viewModel.onOpenProfile()
                        }
                    }) {
                        Span(attrs = { classes(CalmStudioStyleSheet.av, tintClass(resolvedUserId.long)) })
                        Span(attrs = { classes(CalmStudioStyleSheet.nm) }) {
                            Text(userName ?: "")
                            Small { Text(SidebarStrings.viewProfile.translation()) }
                        }
                    }
                } else {
                    InjectNavigationChain<ViewConfig> { InjectNavigationNode(AuthViewConfig()) }
                }
            }
        }
    }
}
