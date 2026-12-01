package dev.inmo.wishlist.features.auth.client

import dev.inmo.wishlist.features.auth.client.utils.PasswordChangeCompletionUrl
import dev.inmo.wishlist.features.auth.client.utils.skipDefaultServerUrl
import dev.inmo.wishlist.features.auth.common.AuthConstants
import dev.inmo.wishlist.features.auth.common.models.CompletePasswordChangeRequest
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequest
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequestResult
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeResult
import dev.inmo.wishlist.features.email.common.models.Email
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

/**
 * Transport-only realization of [PasswordChangeFeature].
 *
 * Completion is explicitly isolated from bearer refresh and credential storage; a browser value,
 * when installed by JS startup, pins only this request to the origin serving the approval page.
 *
 * @param client Shared configured HTTP client.
 * @param completionUrl Optional JS-owned trusted absolute completion URL.
 */
class KtorPasswordChangeFeature(
    private val client: HttpClient,
    private val completionUrl: PasswordChangeCompletionUrl? = null,
) : PasswordChangeFeature {
    /**
     * Posts the owner's exact approved address and decodes a typed issuance outcome.
     *
     * @param expectedEmail Approved owner email submitted for issuance.
     * @return The typed issuance outcome, or `null` when the request or decoding fails.
     * @throws CancellationException if the request coroutine was cancelled.
     */
    override suspend fun requestPasswordChangeEmail(expectedEmail: Email): PasswordChangeEmailRequestResult? =
        decodeSuccessful<PasswordChangeEmailRequestResult> {
            client.post(AuthConstants.requestPasswordChangeEmailPath) {
                contentType(ContentType.Application.Json)
                setBody(PasswordChangeEmailRequest(expectedEmail))
            }
        }

    /**
     * Posts the exact approval-bound request without bearer refresh or automatic retry.
     *
     * Uses the trusted browser destination when supplied and the configured server otherwise.
     *
     * @param request Approval-bound user and password payload.
     * @return The typed completion outcome, or `null` when the request or decoding fails.
     * @throws CancellationException if the request coroutine was cancelled.
     */
    override suspend fun completePasswordChange(request: CompletePasswordChangeRequest): PasswordChangeResult? =
        decodeSuccessful<PasswordChangeResult> {
            client.post(completionUrl?.string ?: AuthConstants.completePasswordChangePath) {
                attributes.put(AuthCircuitBreaker, Unit)
                contentType(ContentType.Application.Json)
                if (completionUrl != null) {
                    attributes.put(skipDefaultServerUrl, Unit)
                }
                setBody(request)
            }
        }

    /** Decodes only successful typed responses while preserving coroutine cancellation. */
    private suspend inline fun <reified T> decodeSuccessful(request: () -> io.ktor.client.statement.HttpResponse): T? =
        try {
            val response = request()
            if (!response.status.isSuccess()) return null
            response.body<T>()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            null
        }
}
