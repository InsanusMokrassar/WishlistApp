package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.kslog.common.KSLog
import dev.inmo.kslog.common.w
import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import io.ktor.http.ContentType
import io.ktor.server.http.content.staticFiles
import io.ktor.server.http.content.staticResources
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import java.io.File

/** Serves a configured local ICO or the bundled resource at the site root. */
internal class FaviconConfigurator(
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
        // Restrict the directory-based static extensions to one URL.
        route(Regex("""^favicon\.ico$""")) {
            if (file != null) {
                staticFiles("", file.absoluteFile.parentFile, index = file.name) {
                    contentType { iconType }
                }
            } else {
                staticResources("", "dev.inmo.wishlist", index = "favicon.ico") {
                    contentType { iconType }
                }
            }
        }
    }
}
