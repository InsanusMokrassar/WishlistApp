package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator

/** Marks routing elements installed at the site root. */
internal fun interface SiteRootRoutingElement : ApplicationRoutingConfigurator.Element
