package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import dev.inmo.wishlist.features.common.common.apiPathPart
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable

/** Mounts feature routes under the shared API prefix. */
@Serializable
class APIApplicationRoutingConfigurator(
    private val elements: List<@Contextual Element>
) : ApplicationRoutingConfigurator.Element {
    /** Registers routes relative to the shared API prefix. */
    fun interface Element {
        operator fun Route.invoke()
    }

    override fun Route.invoke() {
        route(apiPathPart) {
            elements.forEach { element ->
                with(element) { this@route.invoke() }
            }
            // Keep unmatched API paths inside the API subtree.
            route("{...}") {
                handle {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}
