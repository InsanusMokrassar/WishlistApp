package dev.inmo.wishlist.client

import dev.inmo.wishlist.features.auth.client.AuthServerSwitch
import dev.inmo.wishlist.features.ui.auth.ui.AuthModel
import dev.inmo.wishlist.features.ui.serverUrl.ui.ServerUrlEditPolicy
import io.ktor.http.URLBuilder
import io.ktor.http.URLProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Android permits address editing after explicit logout and completed credential operations.
 *
 * @param auth Exposes the active credentials state.
 * @param serverSwitch Makes the session check and address change mutually exclusive with authorization.
 * @param scope The client process scope for observing authorization.
 */
internal class AndroidServerUrlEditPolicy(
    auth: AuthModel,
    private val serverSwitch: AuthServerSwitch,
    scope: CoroutineScope,
) : ServerUrlEditPolicy {
    /** Drives the readonly editor during a session or while authorization is unresolved. */
    override val canEdit = combine(
        auth.userAuthorisedState,
        serverSwitch.busyState,
    ) {
        signedIn, busy ->
        !signedIn && !busy
    }.stateIn(
        scope,
        SharingStarted.Eagerly,
        false,
    )

    /** Accepts HTTP(S) base URLs and recognizes equivalent spelling of the effective base. */
    override fun normalize(address: String): String? = runCatching {
        require(
            address.none {
                it.isWhitespace()
            }
        )
        val builder = URLBuilder(
            if ("://" in address) address else "http://$address",
        )
        require(builder.protocol == URLProtocol.HTTP || builder.protocol == URLProtocol.HTTPS)
        require(builder.host.isNotBlank() && builder.encodedUser == null && builder.encodedPassword == null)
        builder.host = builder.host.lowercase()
        builder.encodedPathSegments = builder.encodedPathSegments.dropLastWhile {
            it.isEmpty()
        }
        builder.buildString()
    }.getOrNull()

    /** Rechecks session ownership at the write boundary. */
    override suspend fun save(save: suspend () -> Unit): Boolean = serverSwitch.changeServer(save)
}
