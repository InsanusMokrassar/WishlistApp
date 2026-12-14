package dev.inmo.wishlist.features.ui.sidebar.ui

import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.extensions.changesInSubTreeFlow
import dev.inmo.navigation.core.extensions.findInSubTree
import dev.inmo.navigation.core.extensions.rootChain
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.wishlist.features.common.client.models.MainNavigationChainId
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUserEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminUsersListViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistItemEditViewConfig
import dev.inmo.wishlist.features.ui.adminPanel.ui.AdminWishlistsListViewConfig
import dev.inmo.wishlist.features.ui.auth.ui.AuthModel
import dev.inmo.wishlist.features.ui.users.ui.UserEditViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistItemEditViewConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn

/**
 * Drives Android navigation from the main stack without requesting Web-only sidebar data.
 *
 * @param node Stable navigation slot.
 * @param model Current account and administrator capability.
 * @param auth Live authorization guard, independent of an in-flight identity lookup.
 * @param interactor Shared section selection bindings.
 * @param navigation Native editor pushes.
 */
class PhoneNavigationViewModel(
    private val node: NavigationNode<SidebarViewConfig, ViewConfig>,
    private val model: SidebarModel,
    private val auth: AuthModel,
    private val interactor: SidebarViewInteractor,
    private val navigation: AndroidNavigation,
) : ViewModel<ViewConfig>(node) {
    /** Resolved account identity, absent during anonymous browsing. */
    val caller = combine(
        model.currentUserIdFlow,
        auth.userAuthorisedState,
    ) {
        id, signedIn ->
        if (signedIn) id else null
    }.stateIn(
        scope,
        SharingStarted.Eagerly,
        null,
    )

    /** Server-backed administration capability. */
    val admin = model.isCurrentUserRootFlow

    /** Active section, or null while an editor must handle its own Back action. */
    private val _section = MutableStateFlow<SidebarSection?>(SidebarSection.Discover)

    /** Section selected by the current stack. */
    val section = _section.asStateFlow()

    /** Only top-level sections and the admin indexes need a fallback Back destination. */
    private val _backDestination = MutableStateFlow<SidebarSection?>(null)

    /** Nested details and editors keep their own contextual Back handlers. */
    val backDestination = _backDestination.asStateFlow()

    init {
        val root = node.chain.rootChain()
        merge(
            flowOf(Unit),
            root.changesInSubTreeFlow().map {
                Unit
            },
        ).subscribeLoggingDropExceptions(scope) {
            val configs = root.findInSubTree(MainNavigationChainId)?.stackFlow?.value.orEmpty().map {
                it.config
            }
            val current = phoneSection(configs)
            _section.value = current
            _backDestination.value = phoneBackDestination(
                configs,
                current,
            )
        }

        caller.drop(1).subscribeLoggingDropExceptions(scope) {
            user ->
            if (user == null) interactor.onSelectDiscover(node)
        }
    }

    /** Checks the current account at dispatch, including when the menu was opened before logout. */
    fun select(destination: SidebarSection) {
        scope.launchLoggingDropExceptions {
            if (_section.value == null) return@launchLoggingDropExceptions
            val user = if (auth.userAuthorisedState.value) model.currentUserIdFlow.value else null
            when (destination) {
                SidebarSection.Discover -> interactor.onSelectDiscover(node)
                SidebarSection.MyLists -> if (user != null) interactor.onSelectMyLists(node)
                SidebarSection.Reserved -> if (user != null) interactor.onSelectReserved(node)
                SidebarSection.Admin -> if (user != null && admin.value) interactor.onSelectAdminPanel(node)
                SidebarSection.Settings -> if (user != null) navigation.settings(user)
                SidebarSection.None -> Unit
            }
        }
    }

    /** Server selection remains available without an account. */
    fun openServer() {
        scope.launchLoggingDropExceptions {
            navigation.server()
        }
    }
}

/** Editors must process discard confirmation before section navigation becomes available again. */
internal fun phoneSection(configs: List<ViewConfig>): SidebarSection? = when (configs.lastOrNull()) {
    is UserEditViewConfig, is WishlistEditViewConfig, is WishlistItemEditViewConfig,
    is AdminUserEditViewConfig, is AdminWishlistEditViewConfig, is AdminWishlistItemEditViewConfig -> null
    else -> resolveActiveSectionForStack(configs)
}

/** Gives admin indexes a parent and lets nested detail and editor nodes own system Back. */
internal fun phoneBackDestination(
    configs: List<ViewConfig>,
    current: SidebarSection?,
): SidebarSection? = when {
    configs.lastOrNull() is AdminUsersListViewConfig ||
        configs.lastOrNull() is AdminWishlistsListViewConfig -> SidebarSection.Admin
    configs.size == 1 && current != SidebarSection.Discover &&
        current != null && current != SidebarSection.None -> SidebarSection.Discover
    else -> null
}
