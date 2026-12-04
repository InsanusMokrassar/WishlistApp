package dev.inmo.wishlist.features.sample.server.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import dev.inmo.wishlist.features.sample.common.SampleConstants
import dev.inmo.wishlist.features.sample.server.SampleFeature

/**
 * Registers the authenticated sample text route.
 *
 * @param sampleFeature Service used to obtain the response text.
 */
class SampleRoutingsConfigurator(
    private val sampleFeature: SampleFeature
) : APIApplicationRoutingConfigurator.Element {
    /** Installs the route beneath the enclosing API prefix. */
    override fun Route.invoke() {
        authenticate {
            route(SampleConstants.prefixPathPart) {
                get(SampleConstants.getTextPathPart) {
                    call.respondText(sampleFeature.getSampleText())
                }
            }
        }
    }
}
