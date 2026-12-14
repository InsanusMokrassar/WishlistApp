package dev.inmo.wishlist.features.ui.wishlist.utils

import dev.inmo.micro_utils.common.MPPFile
import dev.inmo.wishlist.features.common.client.utils.pickPlatformImageFile

/** Opens the shared platform picker and returns its selected image, if available. */
actual suspend fun pickImageFile(): MPPFile? = pickPlatformImageFile()
