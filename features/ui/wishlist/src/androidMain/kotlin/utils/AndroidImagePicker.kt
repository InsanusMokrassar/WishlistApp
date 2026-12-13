package dev.inmo.wishlist.features.ui.wishlist.utils

import androidx.activity.ComponentActivity
import dev.inmo.micro_utils.common.MPPFile
import dev.inmo.wishlist.features.common.client.utils.AndroidContentImagePicker

/** Owns the Android picker instance for the wishlist feature. */
object AndroidImagePicker {
    private val picker = AndroidContentImagePicker("image_")

    /**
     * Registers the result launcher before the host activity reaches STARTED.
     *
     * @param activity Activity that owns the launcher.
     */
    fun register(activity: ComponentActivity) = picker.register(activity)

    /**
     * Launches the picker and copies selected content to a temporary file.
     *
     * @return The copied file, or null on cancellation, missing content or absent registration.
     */
    suspend fun pick(): MPPFile? = picker.pick()
}

/**
 * Opens the image picker registered by the host activity.
 *
 * @return The copied image, or null on cancellation, missing content or absent registration.
 */
actual suspend fun pickImageFile(): MPPFile? = AndroidImagePicker.pick()
