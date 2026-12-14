package dev.inmo.wishlist.features.ui.auth.models

import kotlinx.serialization.Serializable

/** Logout progress and retry feedback until an observed sign-out or a new login or registration attempt. */
@Serializable
internal sealed interface LogoutAttempt {
    /** A request is still in progress. */
    @Serializable
    data object Pending : LogoutAttempt

    /** The request failed while the user was still signed in. */
    @Serializable
    data object Rejected : LogoutAttempt
}
