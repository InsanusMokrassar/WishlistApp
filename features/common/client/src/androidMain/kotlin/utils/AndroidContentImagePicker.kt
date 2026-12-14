package dev.inmo.wishlist.features.common.client.utils

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.benasher44.uuid.uuid4
import dev.inmo.micro_utils.common.MPPFile
import kotlinx.coroutines.CompletableDeferred
import java.io.File

/**
 * Bridges Android's GetContent launcher to a suspending image picker.
 * Each instance owns its launcher and pending result.
 *
 * @param filePrefix Prefix for temporary files copied from the selected content URI.
 */
class AndroidContentImagePicker(
    private val filePrefix: String,
) {
    /** Launcher registered with the current activity. */
    private var launcher: ActivityResultLauncher<String>? = null

    /** Application context used to copy the result without retaining an activity. */
    private var appContext: Context? = null

    /** Result awaited by this picker's most recent request. */
    private var pending: CompletableDeferred<Uri?>? = null

    /**
     * Registers the picker against [activity]. Must be invoked during the activity's `onCreate`,
     * before it reaches the STARTED state.
     *
     * @param activity Host activity that owns the result launcher.
     */
    fun register(activity: ComponentActivity) {
        appContext = activity.applicationContext
        launcher = activity.registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            pending?.complete(uri)
            pending = null
        }
    }

    /**
     * Launches the system image picker and returns the chosen file copied to a temp location.
     *
     * @return The picked image as an [MPPFile], or `null` when cancelled, unregistered, or the content cannot be opened.
     */
    suspend fun pick(): MPPFile? {
        val launcher = launcher ?: return null
        val context = appContext ?: return null
        val deferred = CompletableDeferred<Uri?>()
        pending = deferred
        launcher.launch("image/*")
        val uri = deferred.await() ?: return null
        return copyToTempFile(
            context,
            uri,
        )
    }

    /** Copies the content at [uri] into a temp file named with the matching image extension. */
    private fun copyToTempFile(
        context: Context,
        uri: Uri,
    ): File? {
        val mime = context.contentResolver.getType(uri)
        val extension = mime
            ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?: "img"
        val target = File.createTempFile(
            "${filePrefix}${uuid4()}",
            ".$extension",
        )
        target.deleteOnExit()
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        return target
    }
}
