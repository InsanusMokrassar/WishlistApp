package dev.inmo.wishlist.features.email.server.services

import dev.inmo.wishlist.features.email.common.EmailConstants
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.EmailProfile
import dev.inmo.wishlist.features.email.common.models.EmailVerificationRequestResult
import dev.inmo.wishlist.features.users.common.utils.verificationCandidate
import dev.inmo.wishlist.features.email.server.EmailFeature
import dev.inmo.wishlist.features.email.server.EmailsService
import dev.inmo.wishlist.features.auth.server.RegistrationEmailDeliveryHandle
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.models.UserId
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Server-side [EmailFeature] implementation that unifies SMTP delivery and user-email persistence.
 *
 * [emailsService] is always a real, non-null [EmailsService] — [dev.inmo.wishlist.features.email.server.Plugin]
 * only ever constructs this class when one is registered (SMTP configured). When no [EmailsService] is
 * registered (SMTP not configured), [DisabledEmailFeature] is substituted for the whole [EmailFeature]
 * binding instead. Because of that, [isFeatureEnabled] always returns `true`.
 *
 * - [sendTestEmail] verifies [callerId] may access the `email.sendTest` functionality (via
 *   [rolesFeature]) before delegating SMTP delivery via [emailsService].
 * - [setMyEmail] updates the caller's stored email address through [accountCoordinator], sharing one
 *   atomicity boundary with verification approval regardless of SMTP configuration.
 *
 * @param emailsService SMTP delivery service used for sends. Always non-null — see class doc.
 * @param accountCoordinator Shared coordinator used for email-address persistence and verification
 *   atomicity.
 * @param rolesFeature Functionality-availability check used to gate [sendTestEmail]; see
 *   `features/roles` (issue #68).
 * @param inviteSender Existing exact-recipient deeplink sender reused for owner verification; `null`
 *   only in narrowly constructed legacy/test graphs where verification delivery is unavailable.
 */
class EmailFeatureService(
    private val emailsService: EmailsService,
    private val accountCoordinator: EmailVerificationAccountCoordinator,
    private val rolesFeature: RolesFeature,
    private val inviteSender: EmailRegistrationInviteSender? = null,
) : EmailFeature {

    /**
     * Returns whether an SMTP delivery service is available.
     *
     * @return Always `true` — this class is only ever constructed with a real [emailsService]; see
     *   [DisabledEmailFeature] for the SMTP-disabled no-op path.
     */
    override suspend fun isFeatureEnabled(): Boolean = true

    /**
     * Reads the caller's users-feature-owned state through the shared coordinator.
     *
     * @param callerId Authenticated owner whose state is read.
     * @return Fresh email profile, or `null` when the owner no longer exists.
     */
    override suspend fun getMyEmail(callerId: UserId): EmailProfile? =
        accountCoordinator.getCurrentEmailProfile(callerId)

    /**
     * Sends a test email to [recipient] if [callerId] may access the `email.sendTest` functionality.
     *
     * @param callerId Caller checked against [rolesFeature].
     * @param recipient Target address for the test message.
     * @return `true` when delivery succeeded; `false` when the caller lacks privilege or SMTP
     *   delivery fails.
     */
    override suspend fun sendTestEmail(callerId: UserId, recipient: Email): Boolean {
        if (!rolesFeature.isFunctionalityAvailable(callerId, EmailConstants.sendTestFunctionalityId)) return false
        return emailsService.sendText(
            recipient = recipient,
            subject = "Test email from WishlistApp",
            text = "This is a test email sent from WishlistApp to verify SMTP configuration."
        )
    }

    /**
     * Updates or clears the stored email address for [callerId].
     *
     * Delegates to [EmailVerificationAccountCoordinator.updateStoredEmail] — identical to
     * [DisabledEmailFeature.setMyEmail].
     *
     * @param callerId User whose record is updated.
     * @param email New address to store, or `null` to clear the current address.
     * @return `true` when the update was persisted; `false` when the user was not found.
     * @throws dev.inmo.wishlist.features.users.common.repo.exceptions.DuplicateUserFieldException
     *   when [email] is already stored for a different user; propagates unchanged from
     *   [EmailVerificationAccountCoordinator.updateStoredEmail] — this method does not catch it.
     * @throws dev.inmo.wishlist.features.users.common.repo.exceptions.EmailChangeCooldownException
     *   when a replacement or clear is attempted before the persisted deadline.
     */
    override suspend fun setMyEmail(callerId: UserId, email: Email?): Boolean =
        accountCoordinator.updateStoredEmail(callerId, email)

    /**
     * Delivers a verification link only for the caller's exact verification candidate: pending
     * replacement first, otherwise an unapproved current address. An approved current address is
     * reported as [EmailVerificationRequestResult.AlreadyApproved] only when it equals the expected
     * address.
     *
     * Fresh profile reads precede delivery and follow accepted delivery. A failed read propagates
     * at either observation. After accepted delivery, a failed second read propagates before any
     * service cleanup of the delivered link. SMTP and deeplink work occur outside the coordinator
     * mutex.
     *
     * If the completed second observation rejects the address, non-cancellable compensation removes
     * only the link owned by this request before the classified result is returned. A compensation
     * failure propagates before that result. The newer address is left intact.
     *
     * @param callerId Authenticated owner whose address is considered.
     * @param expectedEmail Address the owner saw before submitting.
     * @return Delivery or current-address result.
     */
    override suspend fun requestMyEmailVerification(
        callerId: UserId,
        expectedEmail: Email,
    ): EmailVerificationRequestResult {
        val initial = accountCoordinator.getCurrentEmailProfile(callerId)
        verificationRejection(
            initial,
            expectedEmail,
        )?.let {
            return it
        }

        val sender = inviteSender ?: return EmailVerificationRequestResult.Unavailable
        val delivery = sender.sendVerificationEmailWithCompensation(
            callerId,
            expectedEmail,
        )
            ?: return EmailVerificationRequestResult.DeliveryFailed
        val current = accountCoordinator.getCurrentEmailProfile(callerId)
        val rejection = verificationRejection(
            current,
            expectedEmail,
        )
        if (rejection != null) {
            rollbackDelivery(delivery)
            return rejection
        }
        return EmailVerificationRequestResult.Sent
    }

    /** Returns an account-state rejection, or null when the exact candidate needs verification. */
    private fun verificationRejection(
        profile: EmailProfile?,
        expectedEmail: Email,
    ): EmailVerificationRequestResult? {
        profile ?: return EmailVerificationRequestResult.NoEmail
        val candidate = profile.verificationCandidate()
        if (candidate != null) {
            return if (candidate == expectedEmail) null else EmailVerificationRequestResult.EmailChanged
        }
        return when {
            profile.emailApproved && profile.pendingEmail == null && profile.email == expectedEmail ->
                EmailVerificationRequestResult.AlreadyApproved
            profile.emailApproved && profile.pendingEmail == null && profile.email != null ->
                EmailVerificationRequestResult.EmailChanged
            else -> EmailVerificationRequestResult.NoEmail
        }
    }

    /** Removes the one link owned by a stale request even if parent work was cancelled. */
    private suspend fun rollbackDelivery(delivery: RegistrationEmailDeliveryHandle) {
        withContext(NonCancellable) {
            delivery.rollback()
        }
    }
}
