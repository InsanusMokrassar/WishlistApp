package dev.inmo.wishlist.features.auth.common

import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks literal wire paths and the original public segment surface independently. */
class AuthConstantsTest {
    /** All nine paths and twelve legacy constants retain their wire values. */
    @Test
    fun pathsAndLegacySegmentsRemainStable() {
        assertEquals(
            listOf(
                "auth/login",
                "auth/refresh",
                "auth/logout",
                "auth/getMe",
                "auth/register",
                "auth/config",
                "auth/is_registration_available",
                "auth/requestPasswordChangeEmail",
                "auth/completePasswordChange",
            ),
            listOf(
                AuthConstants.loginPath,
                AuthConstants.refreshPath,
                AuthConstants.logoutPath,
                AuthConstants.getMePath,
                AuthConstants.registerPath,
                AuthConstants.configPath,
                AuthConstants.isRegistrationAvailablePath,
                AuthConstants.requestPasswordChangeEmailPath,
                AuthConstants.completePasswordChangePath,
            ),
        )
        assertEquals(
            listOf(
                "auth",
                "login",
                "refresh",
                "logout",
                "getMe",
                "register",
                "config",
                "is_registration_available",
                "requestPasswordChangeEmail",
                "completePasswordChange",
                "password-change",
                "password-changed",
            ),
            listOf(
                Constants.prefixPathPart,
                Constants.loginPathPart,
                Constants.refreshPathPart,
                Constants.logoutPathPart,
                Constants.getMePathPart,
                Constants.registerPathPart,
                Constants.configPathPart,
                Constants.isRegistrationAvailablePathPart,
                Constants.requestPasswordChangeEmailPathPart,
                Constants.completePasswordChangePathPart,
                Constants.passwordChangePagePathPart,
                Constants.passwordChangedPagePathPart,
            ),
        )
    }
}
