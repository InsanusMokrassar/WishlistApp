package dev.inmo.wishlist.features.common.server.echo.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import dev.inmo.wishlist.features.common.common.echo.EchoConstants
import dev.inmo.wishlist.features.common.server.echo.EchoFeature

class EchoRoutingsConfigurator(
    private val echoFeature: EchoFeature
) : APIApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        route(EchoConstants.prefixPathPart) {
            get(EchoConstants.getEchoPathPart) {
                call.respondText(echoFeature.getEcho())
            }
        }
    }
}
