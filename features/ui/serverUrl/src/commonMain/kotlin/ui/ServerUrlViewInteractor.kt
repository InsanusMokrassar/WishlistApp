package dev.inmo.wishlist.features.ui.serverUrl.ui

import dev.inmo.navigation.core.NavigationNode
import dev.inmo.wishlist.features.common.client.models.ViewConfig

/**
 * Side-effecting capability for the server URL editor.
 *
 * Implementation lives in the top-level `client/` module — it decides how the
 * root chain advances after a successful save.
 */
interface ServerUrlViewInteractor {
    /** Dismisses only the reopened address editor without changing the saved address or stack below. */
    suspend fun onCancelled(node: NavigationNode<ServerUrlViewConfig, ViewConfig>)

    /**
     * Invoked when the user has saved a valid URL.
     *
     * @param node Navigation node hosting the server URL view.
     */
    suspend fun onSaved(node: NavigationNode<ServerUrlViewConfig, ViewConfig>)

    /** Retires the previous server's UI context after a confirmed address change. */
    suspend fun onAddressChanged(node: NavigationNode<ServerUrlViewConfig, ViewConfig>) {
        onSaved(node)
    }
}
