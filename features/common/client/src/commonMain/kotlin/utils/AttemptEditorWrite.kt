package dev.inmo.wishlist.features.common.client.utils

import io.ktor.util.PlatformUtils
import kotlinx.coroutines.CancellationException

/**
 * Attempts an editor write while preserving cancellation and fatal errors.
 * Ktor wraps rejected browser fetch calls in a Kotlin [Error] with a cause. Kotlin errors
 * propagate outside the browser and when the error has no cause.
 *
 * @return The write outcome, or false for a recoverable failure.
 */
suspend fun attemptEditorWrite(write: suspend () -> Boolean): Boolean = try {
    write()
} catch (exception: CancellationException) {
    throw exception
} catch (failure: Throwable) {
    if (failure is Error && (!PlatformUtils.IS_BROWSER || failure.cause == null)) throw failure
    false
}
