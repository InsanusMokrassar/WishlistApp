package dev.inmo.wishlist.features.email.server.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.wishlist.features.auth.server.utils.getCallerUserIdOrAnswerUnauthorized
import dev.inmo.wishlist.features.email.common.EmailConstants
import dev.inmo.wishlist.features.email.server.EmailFeature
import dev.inmo.wishlist.features.email.common.models.SetEmailRequest
import dev.inmo.wishlist.features.email.common.models.TestEmailRequest
import dev.inmo.wishlist.features.email.common.models.EmailVerificationRequest
import dev.inmo.wishlist.features.users.common.repo.exceptions.DuplicateUserFieldException
import dev.inmo.wishlist.features.users.common.repo.exceptions.EmailChangeCooldownException
import dev.inmo.wishlist.features.email.common.models.EmailChangeCooldown
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

/**
 * Ktor routing configurator for the email feature.
 *
 * Registers five endpoints under the `/email` path prefix (auto-prefixed to `/api/email` by the
 * server's `APIApplicationRoutingConfigurator`):
 *
 * - `GET  /email/enabled`   — public; returns whether SMTP delivery is configured.
 * - `POST /email/sendTest`  — bearer; the caller identity is passed to [feature] which enforces
 *   root-only access.
 * - `GET  /email/myEmail`   — bearer (self-service); returns only the bearer owner's fresh
 *   users-feature owner profile, `404` when that account disappeared, and never accepts a target id.
 * - `PUT  /email/myEmail`   — bearer (self-service); the caller identity is passed to [feature]
 *   which persists the address, responding `409 Conflict` when the address is already stored for
 *   a different user
 *   (see [dev.inmo.wishlist.features.users.common.repo.exceptions.DuplicateUserFieldException]).
 *
 * The public `enabled` probe lives outside the `authenticate { }` block so callers without a
 * token can still check availability. Authorization and persistence logic reside entirely in
 * [feature] — this configurator only extracts the caller identity and delegates.
 *
 * @param feature Server-side [EmailFeature] implementation that enforces access rules and
 *   handles email-address persistence.
 */
class EmailRoutingsConfigurator(
    private val feature: EmailFeature
) : APIApplicationRoutingConfigurator.Element {

    override fun Route.invoke() {
        route(EmailConstants.prefixPathPart) {
            get(EmailConstants.enabledPathPart) {
                call.respond(feature.isFeatureEnabled())
            }
        }

        authenticate {
            route(EmailConstants.prefixPathPart) {
                post(EmailConstants.sendTestPathPart) {
                    val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@post
                    val request = call.receive<TestEmailRequest>()
                    val sent = feature.sendTestEmail(callerId, request.recipient)
                    when {
                        sent -> call.respond(HttpStatusCode.OK)
                        else -> call.respond(HttpStatusCode.InternalServerError)
                    }
                }

                get(EmailConstants.myEmailPathPart) {
                    val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@get
                    val profile = feature.getMyEmail(callerId)
                    if (profile == null) {
                        call.respond(HttpStatusCode.NotFound)
                        return@get
                    }
                    call.respond(profile)
                }

                put(EmailConstants.myEmailPathPart) {
                    val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@put
                    val request = call.receive<SetEmailRequest>()
                    val updated = try {
                        feature.setMyEmail(callerId, request.email)
                    } catch (e: EmailChangeCooldownException) {
                        call.respond(HttpStatusCode.TooManyRequests, EmailChangeCooldown(e.emailChangeAllowedAt))
                        return@put
                    } catch (e: DuplicateUserFieldException) {
                        call.respond(HttpStatusCode.Conflict)
                        return@put
                    }
                    when {
                        updated -> call.respond(HttpStatusCode.OK)
                        else -> call.respond(HttpStatusCode.InternalServerError)
                    }
                }

                post(EmailConstants.requestMyEmailVerificationPathPart) {
                    val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return@post
                    val request = call.receive<EmailVerificationRequest>()
                    call.respond(feature.requestMyEmailVerification(callerId, request.expectedEmail))
                }
            }
        }
    }
}
