package dev.inmo.wishlist.features.ui.sidebar.ui

import dev.inmo.wishlist.features.users.common.models.UserId

/** Android-specific pushes preserve the previous screen while a settings editor is open. */
interface AndroidNavigation {
    /** Pushes the profile editor for the signed-in caller. */
    suspend fun settings(userId: UserId)

    /** Opens the same address editor as first-run setup. */
    suspend fun server()
}
