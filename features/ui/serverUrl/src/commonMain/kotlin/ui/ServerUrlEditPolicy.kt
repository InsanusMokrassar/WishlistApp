package dev.inmo.wishlist.features.ui.serverUrl.ui

import kotlinx.coroutines.flow.StateFlow

/** Optional host policy for a server address edit. */
interface ServerUrlEditPolicy {
    /** True when the current session permits editing the address. */
    val canEdit: StateFlow<Boolean>

    /** Validates the address and returns its normalized form for comparison and persistence after a successful changed-address save. */
    fun normalize(address: String): String?

    /** Returns the effective address used by an already stored value. */
    fun normalizeStored(address: String): String? = normalize(address)

    /** Runs [save] only if the current session permits the write and its completion. */
    suspend fun save(save: suspend () -> Unit): Boolean
}
