package dev.inmo.wishlist.features.ui.wishlist.ui

import dev.inmo.navigation.core.NavigationNode
import dev.inmo.wishlist.features.common.client.models.ViewConfig

/**
 * Interactor for [WishlistEditViewModel].
 *
 * Exposes navigation side-effects that [WishlistEditViewModel] delegates to the surrounding
 * application layer. The implementation is registered in `client/ClientPlugin`.
 */
interface WishlistEditViewInteractor {
    /**
     * Called when the user leaves the create form or deletion was rejected. Pops
     * the current node off the chain, returning to wherever the user came from.
     *
     * @param node Current navigation node.
     */
    suspend fun onNavigateBack(node: NavigationNode<WishlistEditViewConfig, ViewConfig>)

    /**
     * Handles successful deletion only when [node] is the active editor for an existing ID.
     * Removes a matching detail immediately below the editor before it can resume, leaving
     * other history intact. Pops the editor only if it is still active after removal.
     *
     * @param node Editor that requested deletion.
     */
    suspend fun onDeleted(node: NavigationNode<WishlistEditViewConfig, ViewConfig>)

    /**
     * Returns to the edited wishlist's detail on Back or logout. Pops the editor to resume
     * a matching detail immediately below it. Otherwise returns to a matching detail earlier
     * in the chain or replaces the editor with [WishlistViewConfig] if none exists.
     *
     * @param node Active editor. A create form without a wishlist ID simply pops.
     */
    suspend fun onNavigateBackToParent(node: NavigationNode<WishlistEditViewConfig, ViewConfig>)

    /**
     * Called after the wishlist has been successfully saved (created or updated).
     *
     * @param node Current navigation node.
     */
    suspend fun onSaved(node: NavigationNode<WishlistEditViewConfig, ViewConfig>)
}
