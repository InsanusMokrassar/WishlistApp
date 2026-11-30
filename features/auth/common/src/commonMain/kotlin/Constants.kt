package dev.inmo.wishlist.features.auth.common

/** Compatibility surface for existing callers of Auth route and page segments. */
object Constants {
    /** Preserves the original prefix segment. */
    const val prefixPathPart = AuthConstants.prefixPathPart
    /** Preserves the original login segment. */
    const val loginPathPart = AuthConstants.loginPathPart
    /** Preserves the original refresh segment. */
    const val refreshPathPart = AuthConstants.refreshPathPart
    /** Preserves the original logout segment. */
    const val logoutPathPart = AuthConstants.logoutPathPart
    /** Preserves the original getMe segment. */
    const val getMePathPart = AuthConstants.getMePathPart
    /** Preserves the original register segment. */
    const val registerPathPart = AuthConstants.registerPathPart
    /** Preserves the original config segment. */
    const val configPathPart = AuthConstants.configPathPart
    /** Preserves the original isRegistrationAvailable segment. */
    const val isRegistrationAvailablePathPart = AuthConstants.isRegistrationAvailablePathPart
    /** Preserves the original requestPasswordChangeEmail segment. */
    const val requestPasswordChangeEmailPathPart = AuthConstants.requestPasswordChangeEmailPathPart
    /** Preserves the original completePasswordChange segment. */
    const val completePasswordChangePathPart = AuthConstants.completePasswordChangePathPart
    /** Preserves the original passwordChangePage segment. */
    const val passwordChangePagePathPart = AuthConstants.passwordChangePagePathPart
    /** Preserves the original passwordChangedPage segment. */
    const val passwordChangedPagePathPart = AuthConstants.passwordChangedPagePathPart
}
