package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.kslog.common.KSLog
import dev.inmo.kslog.common.w
import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import io.ktor.http.ContentType
import io.ktor.server.http.content.LocalFileContent
import io.ktor.server.http.content.resolveResource
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import java.io.File

/** Serves a configured local ICO or the bundled resource at the site root. */
class FaviconConfigurator(
    private val faviconPath: String?,
) : ApplicationRoutingConfigurator.Element {
    override fun Route.invoke() {
        val file = faviconPath?.let(::File)?.takeIf {
            it.isFile && it.canRead()
        }
        if (faviconPath != null && file == null) {
            KSLog("FaviconConfigurator").w("Using the bundled favicon because faviconPath is unavailable")
        }
        val iconType = ContentType.parse("image/vnd.microsoft.icon")
        get("/favicon.ico") {
            val content = if (file != null) {
                LocalFileContent(file, iconType)
            } else {
                checkNotNull(
                    call.resolveResource(
                        "favicon.ico",
                        resourcePackage = "dev.inmo.wishlist",
                        mimeResolve = { iconType },
                    ),
                ) {
                    "Bundled favicon resource is missing"
                }
            }
            call.respond(content)
        }
    }
}
