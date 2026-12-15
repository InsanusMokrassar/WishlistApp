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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.io.IOException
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
        lateinit var registered: ActivityResultLauncher<String>
        registered = activity.registerForActivityResult(ActivityResultContracts.GetContent()) {
            uri ->
            if (launcher === registered) {
                val request = pending
                pending = null
                request?.complete(uri)
            }
        }
        launcher = registered
        activity.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    if (launcher === registered) {
                        launcher = null
                        if (!activity.isChangingConfigurations) {
                            val request = pending
                            pending = null
                            request?.complete(null)
                        }
                    }
                }
            }
        )
    }

    /**
     * Launches the system image picker and returns the chosen file copied to a temp location.
     *
     * @return The picked image as an [MPPFile], or `null` when cancelled, unregistered, or the content cannot be opened.
     */
    suspend fun pick(): MPPFile? = withContext(Dispatchers.Main.immediate) {
        val launcher = launcher ?: return@withContext null
        val context = appContext ?: return@withContext null
        // Keep the occupied slot until the native callback consumes it, even after cancellation.
        if (pending != null) return@withContext null
        val deferred = CompletableDeferred<Uri?>(currentCoroutineContext()[Job])
        pending = deferred
        try {
            launcher.launch("image/*")
        } catch (_: IllegalStateException) {
            pending = null
            deferred.cancel()
            return@withContext null
        } catch (_: android.content.ActivityNotFoundException) {
            pending = null
            deferred.cancel()
            return@withContext null
        }
        val uri = deferred.await() ?: return@withContext null
        var copy: File? = null
        try {
            withContext(Dispatchers.IO) {
                copy = copyToTempFile(
                    context,
                    uri
                )
            }
            copy
        } catch (exception: kotlinx.coroutines.CancellationException) {
            copy?.delete()
            throw exception
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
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
        val input = context.contentResolver.openInputStream(uri) ?: return null
        return input.use {
            val target = File.createTempFile(
                "${filePrefix}${uuid4()}",
                ".$extension",
                context.cacheDir,
            )
            try {
                target.outputStream().use {
                    output ->
                    input.copyTo(output)
                }
                target
            } catch (exception: Exception) {
                target.delete()
                throw exception
            }
        }
    }
}
