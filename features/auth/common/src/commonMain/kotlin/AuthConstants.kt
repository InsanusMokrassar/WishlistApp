package dev.inmo.wishlist.features.auth.common

/** Defines stable route segments shared by Auth clients and servers. */
object AuthConstants {
    /** Auth API route prefix. */
    const val prefixPathPart = "auth"
    /** Login endpoint segment. */
    const val loginPathPart = "login"
    /** Credential renewal endpoint segment. */
    const val refreshPathPart = "refresh"
    /** Logout endpoint segment. */
    const val logoutPathPart = "logout"
    /** Current user endpoint segment. */
    const val getMePathPart = "getMe"
    /** Registration endpoint segment. */
    const val registerPathPart = "register"
    /** Modern configuration endpoint segment. */
    const val configPathPart = "config"
    /** Legacy scalar registration availability endpoint segment. */
    const val isRegistrationAvailablePathPart = "is_registration_available"
    /** Auth route segment for requesting an email approval. */
    const val requestPasswordChangeEmailPathPart = "requestPasswordChangeEmail"
    /** Auth route segment for anonymous approval completion. */
    const val completePasswordChangePathPart = "completePasswordChange"
    /** Client route segment for an actionable pending approval. */
    const val passwordChangePagePathPart = "password-change"
    /** Client route segment for credential-free completion. */
    const val passwordChangedPagePathPart = "password-changed"
    /** API-relative path for login. */
    const val loginPath = "$prefixPathPart/$loginPathPart"
    /** API-relative path for refresh. */
    const val refreshPath = "$prefixPathPart/$refreshPathPart"
    /** API-relative path for logout. */
    const val logoutPath = "$prefixPathPart/$logoutPathPart"
    /** API-relative path for getMe. */
    const val getMePath = "$prefixPathPart/$getMePathPart"
    /** API-relative path for register. */
    const val registerPath = "$prefixPathPart/$registerPathPart"
    /** API-relative path for config. */
    const val configPath = "$prefixPathPart/$configPathPart"
    /** API-relative path for isRegistrationAvailable. */
    const val isRegistrationAvailablePath = "$prefixPathPart/$isRegistrationAvailablePathPart"
    /** API-relative path for requestPasswordChangeEmail. */
    const val requestPasswordChangeEmailPath = "$prefixPathPart/$requestPasswordChangeEmailPathPart"
    /** API-relative path for completePasswordChange. */
    const val completePasswordChangePath = "$prefixPathPart/$completePasswordChangePathPart"
}
