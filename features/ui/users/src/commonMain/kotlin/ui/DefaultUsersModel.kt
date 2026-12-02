package dev.inmo.wishlist.features.ui.users.ui

import dev.inmo.micro_utils.common.MPPFile
import dev.inmo.wishlist.features.admin.client.AdminFeature
import dev.inmo.wishlist.features.admin.common.Constants as AdminConstants
import dev.inmo.wishlist.features.auth.client.AuthCredentialsStorage
import dev.inmo.wishlist.features.auth.client.PasswordChangeFeature
import dev.inmo.wishlist.features.auth.common.models.AuthFeatureUser
import dev.inmo.wishlist.features.auth.common.models.CompletePasswordChangeRequest
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequestResult
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeResult
import dev.inmo.wishlist.features.email.client.EmailFeature
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.EmailProfile
import dev.inmo.wishlist.features.email.common.models.EmailVerificationRequestResult
import dev.inmo.wishlist.features.files.client.FilesClientService
import dev.inmo.wishlist.features.files.common.FilesConstants
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.roles.client.RolesFeature
import dev.inmo.wishlist.features.roles.common.models.FunctionalityId
import dev.inmo.wishlist.features.users.client.UsersFeature
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.users.common.models.UsersFeatureUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * Default outside-world implementation shared by the users list, profile, and editor screens.
 *
 * @param feature Public users capability.
 * @param emailFeature Current-user email capability, including the owner-profile read.
 * @param passwordChangeFeature Email-authorized password-change capability.
 * @param meState Reactive auth record used only for caller identity and authorization state.
 * @param adminFeature Administrative user mutation capability.
 * @param filesService Avatar storage and download service.
 * @param scope Lifetime used for derived state flows.
 * @param credentialsStorage Persistent authentication state exposed to editor ViewModels.
 * @param rolesFeature Functionality-availability capability.
 */
class DefaultUsersModel(
    private val feature: UsersFeature,
    private val emailFeature: EmailFeature,
    private val passwordChangeFeature: PasswordChangeFeature,
    private val meState: StateFlow<AuthFeatureUser?>,
    private val adminFeature: AdminFeature,
    private val filesService: FilesClientService,
    private val scope: CoroutineScope,
    private val credentialsStorage: AuthCredentialsStorage,
    private val rolesFeature: RolesFeature,
) : UsersModel {
    /** Authentication state shared with user editor ViewModels. */
    override val userAuthorisedState = credentialsStorage.userAuthorised

    /** @return Every publicly visible user. */
    override suspend fun getAllUsers(): List<UsersFeatureUser> = feature.getAll()

    /** @return The first public user matching [id], or `null` when absent. */
    override suspend fun getUser(id: UserId): UsersFeatureUser? =
        feature.getAll().find { it.id == id }

    /** Caller id derived from the reactive private-user record. */
    override val currentUserIdFlow: StateFlow<UserId?> =
        meState.map { it?.id }.stateIn(scope, SharingStarted.Eagerly, meState.value?.id)

    /** Reactive permission to access the administrative panel. */
    override val isCurrentUserRootFlow: StateFlow<Boolean> =
        permissionState(AdminConstants.adminPanelFunctionalityId)

    /** Reactive permission to change another user's avatar. */
    override val canChangeAvatarForOthersFlow: StateFlow<Boolean> =
        permissionState(FilesConstants.avatarChangeForOthersFunctionalityId)

    /**
     * Eagerly derives an independent permission state, cancelling a superseded caller lookup.
     *
     * Anonymous callers resolve to false without a lookup; failures follow the injected scope.
     * @param functionalityId Permission to resolve for the current caller.
     * @return State initially false and updated with the latest caller's permission.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun permissionState(functionalityId: FunctionalityId): StateFlow<Boolean> =
        meState
            .mapLatest { me ->
                me != null && rolesFeature.isFunctionalityAvailable(functionalityId)
            }
            .stateIn(scope, SharingStarted.Eagerly, false)

    /**
     * Reads the complete owner profile from the email feature without using auth's user model.
     *
     * @return Fresh users-feature-owned state for authenticated caller, or `null` for a missing account.
     */
    override suspend fun getMyEmailProfile(): EmailProfile? = emailFeature.getMyEmail()

    /** @return `true` when SMTP-backed email operations are enabled. */
    override suspend fun isEmailFeatureEnabled(): Boolean = emailFeature.isFeatureEnabled()

    /** @return `true` when [email] is stored for the authenticated caller; may throw a typed cooldown exception. */
    override suspend fun setMyEmail(email: Email?): Boolean = emailFeature.setMyEmail(email)

    /** @return Verification-request result for the caller's [expectedEmail]. */
    override suspend fun requestMyEmailVerification(
        expectedEmail: Email,
    ): EmailVerificationRequestResult = emailFeature.requestMyEmailVerification(expectedEmail)

    override suspend fun requestPasswordChangeEmail(expectedEmail: Email): PasswordChangeEmailRequestResult? =
        passwordChangeFeature.requestPasswordChangeEmail(expectedEmail)

    override suspend fun completePasswordChange(request: CompletePasswordChangeRequest): PasswordChangeResult? =
        passwordChangeFeature.completePasswordChange(request)

    /** @return `true` when user [id] is renamed to [username]. */
    override suspend fun updateUsername(id: UserId, username: Username): Boolean =
        adminFeature.usersManagement.updateUsername(id, username)

    /** @return `true` when [password] replaces the password for user [id]. */
    override suspend fun setPassword(id: UserId, password: Password): Boolean =
        adminFeature.usersManagement.setPassword(id, password)

    /** @return `true` when user [id] is deleted. */
    override suspend fun deleteUser(id: UserId): Boolean =
        adminFeature.usersManagement.delete(id)

    /** @return Avatar identifier for [userId], or `null` when unset. */
    override suspend fun getAvatar(userId: UserId): FileId? =
        filesService.getAvatar(userId)

    /** @return Stored avatar identifier after uploading [file] for [userId], or `null` on failure. */
    override suspend fun uploadAvatar(userId: UserId, file: MPPFile): FileId? =
        filesService.uploadAvatar(userId, file)

    /** @return Download URL for file [id]. */
    override fun imageUrl(id: FileId): String = filesService.apiFileUrl(id)

    /** @return Downloaded bytes for file [id], or `null` on failure. */
    override suspend fun loadImageBytes(id: FileId): ByteArray? =
        filesService.downloadBytes(id)
}
