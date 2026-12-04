package dev.inmo.wishlist.features.auth.server.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.parseAuthorizationHeader
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import dev.inmo.wishlist.features.auth.common.AuthConstants
import dev.inmo.wishlist.features.auth.common.models.LoginRequest
import dev.inmo.wishlist.features.auth.common.models.RefreshRequest
import dev.inmo.wishlist.features.auth.common.models.RegisterRequest
import dev.inmo.wishlist.features.auth.common.models.Token
import dev.inmo.wishlist.features.auth.server.ServerAuthFeature

class AuthRoutingsConfigurator(
    private val authFeature: ServerAuthFeature
) : APIApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        route(AuthConstants.prefixPathPart) {
            get(AuthConstants.configPathPart) {
                call.respond(authFeature.getConfig())
            }
            get(AuthConstants.isRegistrationAvailablePathPart) {
                call.respond(authFeature.isRegistrationAvailable())
            }
            post(AuthConstants.registerPathPart) {
                val request = call.receive<RegisterRequest>()
                val credentials = authFeature.register(request.username, request.password, request.email)
                if (credentials == null) {
                    call.respond(HttpStatusCode.BadRequest)
                } else {
                    call.respond(credentials)
                }
            }
            post(AuthConstants.loginPathPart) {
                val request = call.receive<LoginRequest>()
                val credentials = authFeature.login(request.username, request.password)
                if (credentials == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                } else {
                    call.respond(credentials)
                }
            }
            post(AuthConstants.refreshPathPart) {
                val request = call.receive<RefreshRequest>()
                val credentials = authFeature.refresh(request.refreshToken)
                if (credentials == null) {
                    call.respond(HttpStatusCode.Unauthorized)
                } else {
                    call.respond(credentials)
                }
            }
            authenticate {
                post(AuthConstants.logoutPathPart) {
                    val header = call.request.parseAuthorizationHeader() ?: run {
                        call.respond(HttpStatusCode.Unauthorized)
                        return@post
                    }

                    if (header.authScheme != "Bearer") {
                        call.respond(HttpStatusCode.Unauthorized)
                        return@post
                    }
                    authFeature.logout(Token(header.render().removePrefix(header.authScheme).trim()))
                    call.respond(HttpStatusCode.OK)
                }
                get(AuthConstants.getMePathPart) {
                    val header = call.request.parseAuthorizationHeader() ?: run {
                        call.respond(HttpStatusCode.Unauthorized)
                        return@get
                    }
                    if (header.authScheme != "Bearer") {
                        call.respond(HttpStatusCode.Unauthorized)
                        return@get
                    }
                    val token = Token(header.render().removePrefix(header.authScheme).trim())
                    val authFeatureUser = authFeature.getUser(token)
                    if (authFeatureUser == null) {
                        call.respond(HttpStatusCode.Unauthorized)
                    } else {
                        call.respond(authFeatureUser)
                    }
                }
            }
        }
    }
}
