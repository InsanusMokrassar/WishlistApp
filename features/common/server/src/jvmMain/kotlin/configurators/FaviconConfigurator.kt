package dev.inmo.wishlist.features.common.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.KtorApplicationConfigurator
import io.ktor.http.ContentType
import io.ktor.server.application.Application
import io.ktor.server.http.content.LocalFileContent
import io.ktor.server.http.content.resolveResource
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import org.slf4j.LoggerFactory
import java.io.File

/** Serves a configured local ICO or the bundled resource at the site root. */
internal class FaviconConfigurator(
    private val faviconPath: String?,
) : KtorApplicationConfigurator {
    /** Selects the favicon file when the server starts and installs its fixed route. */
    override fun Application.configure() {
        val file = faviconPath?.let(::File)?.takeIf {
            it.isFile && it.canRead()
        }
        if (faviconPath != null && file == null) {
            LoggerFactory.getLogger(FaviconConfigurator::class.java)
                .warn("Using the bundled favicon because faviconPath is unavailable")
        }
        val contentType = ContentType.parse("image/vnd.microsoft.icon")
        routing {
            get("/favicon.ico") {
                val content = file?.let {
                    LocalFileContent(
                        it,
                        contentType,
                    )
                } ?: checkNotNull(
                    call.resolveResource(
                        "favicon.ico",
                        resourcePackage = "dev.inmo.wishlist",
                        mimeResolve = {
                            contentType
                        },
                    ),
                ) {
                    "Bundled favicon resource is missing"
                }
                call.respond(content)
            }
        }
    }
}
