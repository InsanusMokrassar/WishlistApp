package dev.inmo.wishlist.features.auth.client

import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Coordinates an Android server switch with credential-changing requests.
 *
 * @param storage The authoritative account storage for the selected server.
 */
class AuthServerSwitch(
    private val storage: AuthCredentialsStorage,
) {
    /** Serializes admission and credential commits without holding a lock across network calls. */
    private val lock = Mutex()

    /** Counts in-flight credential operations, including nested bearer refresh. */
    private var pending = 0

    /** Combined operation flag observed by the Android editor. */
    private val busy = MutableStateFlow(false)

    /** True while any credential operation or address switch owns the session. */
    val busyState: StateFlow<Boolean> = busy.asStateFlow()

    /** True between accepting an address switch and retiring the previous hierarchy. */
    private var switching = false

    /** Admits credential requests unless an address switch has already begun. */
    suspend fun <T> runAuth(operation: suspend () -> T): T? {
        lock.withLock {
            if (switching) return null
            pending++
            busy.value = true
        }
        try {
            return operation()
        } finally {
            withContext(NonCancellable) {
                lock.withLock {
                    pending--
                    busy.value = pending != 0
                }
            }
        }
    }

    /** Runs [change] only for a guest with no pending credential request. */
    suspend fun changeServer(change: suspend () -> Unit): Boolean {
        lock.withLock {
            if (switching || pending != 0 || storage.userAuthorised.value || storage.get() != null) {
                return false
            }
            switching = true
            busy.value = true
        }
        try {
            change()
            return true
        } finally {
            withContext(NonCancellable) {
                lock.withLock {
                    switching = false
                    busy.value = false
                }
            }
        }
    }

    /** Commits a login, registration or explicit logout result under the credential lock. */
    suspend fun saveCredentials(credentials: AuthCredentials?) {
        lock.withLock {
            storage.save(credentials)
        }
    }

    /** Checks delayed 401 responses against the credentials for the current session. */
    suspend fun isCurrent(refreshToken: RefreshToken): Boolean = lock.withLock {
        storage.get()?.refreshToken == refreshToken
    }

    /** Commits a refresh result only while the request still belongs to the current account. */
    suspend fun saveRefresh(
        refreshToken: RefreshToken,
        credentials: AuthCredentials?,
    ): Boolean = lock.withLock {
        if (storage.get()?.refreshToken != refreshToken) return false
        storage.save(credentials)
        true
    }
}
