package dev.inmo.wishlist.features.files.server

import dev.inmo.micro_utils.koin.singleWithRandomQualifier
import dev.inmo.micro_utils.ktor.server.TemporalFilesRoutingConfigurator
import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.micro_utils.startup.plugin.StartPlugin
import dev.inmo.wishlist.features.files.common.FilesConstants
import dev.inmo.wishlist.features.files.server.configurators.FilesRoutingsConfigurator
import dev.inmo.wishlist.features.files.server.services.FilesService
import dev.inmo.wishlist.features.files.server.services.TimedTemporalFilesUtilizer
import dev.inmo.wishlist.features.roles.common.FeatureRolesRegistry
import dev.inmo.wishlist.features.roles.common.models.SuperAdminRole
import dev.inmo.wishlist.features.roles.common.utils.singleRequirement
import dev.inmo.wishlist.features.roles.server.RolesFeature
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.core.module.Module

/**
 * Platform-agnostic startup plugin for the files server module.
 *
 * Registers in Koin:
 * - the shared MicroUtils [TemporalFilesRoutingConfigurator] singleton, used by [FilesService]
 *   to consume pending temp files and by an [APIApplicationRoutingConfigurator.Element] to install
 *   `POST /api/temp_upload`
 * - [FilesService] — promotes temporal uploads into permanent storage
 * - [FilesRoutingsConfigurator] as [APIApplicationRoutingConfigurator.Element] — `/files` routes
 *
 * The binary [dev.inmo.wishlist.features.files.common.repo.FilesRepo] and
 * [dev.inmo.wishlist.features.files.common.repo.FilesMetaInfoRepo] bindings are added by [JVMPlugin].
 */
object Plugin : StartPlugin {
    /** Lifetime of an unfinalized temporal upload before it is purged from disk: one hour. */
    private const val temporalFileTtlMillis = 60L * 60L * 1000L

    override fun Module.setupDI(config: JsonObject) {
        single {
            TemporalFilesRoutingConfigurator(
                temporalFilesUtilizer = TimedTemporalFilesUtilizer(
                    scope = get(),
                    ttlMillis = temporalFileTtlMillis
                )
            )
        }
        singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element> {
            val temporalFiles = get<TemporalFilesRoutingConfigurator>()
            APIApplicationRoutingConfigurator.Element {
                with(temporalFiles) { invoke() }
            }
        }

        single<FilesFeature> {
            FilesService(
                get(),
                get(),
                get(),
                get()
            )
        }
        singleRequirement {
            FeatureRolesRegistry.Requirement(
                FilesConstants.avatarChangeForOthersFunctionalityId,
                SuperAdminRole
            )
        }
        singleWithRandomQualifier<APIApplicationRoutingConfigurator.Element> {
            FilesRoutingsConfigurator(get(), get<RolesFeature>())
        }
    }

    override suspend fun startPlugin(koin: Koin) {
        super.startPlugin(koin)
    }
}
