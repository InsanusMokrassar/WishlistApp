package dev.inmo.wishlist.features.ui.serverUrl.ui

import kotlinx.coroutines.flow.StateFlow

/** Optional host policy for a server address edit. */
interface ServerUrlEditPolicy {
    /** True when the current session permits editing the address. */
    val canEdit: StateFlow<Boolean>

    /** Validates the address and returns its normalized form for comparison. */
    fun normalize(address: String): String?

    /** Runs [save] only if the current session permits the write and its completion. */
    suspend fun save(save: suspend () -> Unit): Boolean
}
