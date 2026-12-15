package dev.inmo.wishlist.client

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import dev.inmo.micro_utils.startup.launcher.Config
import dev.inmo.micro_utils.startup.launcher.StartLauncherPlugin
import dev.inmo.wishlist.features.common.client.ui.components.WishlistTheme
import dev.inmo.wishlist.features.ui.users.utils.AvatarImagePicker
import dev.inmo.wishlist.features.ui.wishlist.utils.AndroidImagePicker
import kotlinx.coroutines.Job
import kotlinx.serialization.json.JsonObject
import org.koin.core.context.GlobalContext

/** Registers the platform plugins and both image pickers before displaying the navigation host. */
class MainActivity : AppCompatActivity() {
    /** Observes the asynchronous drawing block and consumes system, cutout and keyboard insets once. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidImagePicker.register(this)
        AvatarImagePicker.register(this)
        // The process owns Koin. Only picker launchers belong to the recreated Activity.
        startClient()
        setContent {
            val draw by ClientPlugin.currentDrawingBlock.collectAsState()
            WishlistTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(Modifier.safeDrawingPadding()) {
                        draw()
                    }
                }
            }
        }
    }

    /** The main thread reserves startup before asynchronous Koin initialization can yield. */
    private fun startClient() {
        if (GlobalContext.getOrNull() == null && startupJob?.isCompleted != false) {
            startupJob = StartLauncherPlugin.startAsync(
                Config(
                    listOf(
                        ClientAndroidPlugin(application),
                        dev.inmo.wishlist.features.common.common.AndroidPlugin,
                        dev.inmo.wishlist.features.common.client.AndroidPlugin,
                        dev.inmo.wishlist.features.sample.client.AndroidPlugin,
                        dev.inmo.wishlist.features.users.client.AndroidPlugin,
                        dev.inmo.wishlist.features.auth.client.AndroidPlugin,
                        dev.inmo.wishlist.features.wishlist.client.AndroidPlugin,
                        dev.inmo.wishlist.features.files.client.AndroidPlugin,
                        dev.inmo.wishlist.features.admin.client.AndroidPlugin,
                        dev.inmo.wishlist.features.currency.client.AndroidPlugin,
                        dev.inmo.wishlist.features.booking.client.AndroidPlugin,
                        dev.inmo.wishlist.features.email.client.AndroidPlugin,
                        dev.inmo.wishlist.features.deeplinks.client.AndroidPlugin,
                        dev.inmo.wishlist.features.roles.client.AndroidPlugin,

                        dev.inmo.wishlist.features.ui.sample.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.auth.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.wishlist.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.adminPanel.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.scaffold.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.sidebar.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.users.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.topBar.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.serverUrl.AndroidPlugin,
                        dev.inmo.wishlist.features.ui.booking.AndroidPlugin,
                    )
                ),
                JsonObject(emptyMap()),
            ).second
        }
    }

    private companion object {
        /** Accessed by MainActivity on the Android main thread. */
        var startupJob: Job? = null
    }
}
