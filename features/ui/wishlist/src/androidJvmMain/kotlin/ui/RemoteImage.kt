package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.inmo.wishlist.features.common.client.ui.RemoteImage as SharedRemoteImage

/**
 * Renders bytes from [loader] with the platform decoder in a composition-scoped coroutine.
 * A changed [key] reloads the image; loading, missing bytes and decoding failure render nothing.
 *
 * @param key Identity that triggers a reload when changed.
 * @param loader Suspending provider of encoded image bytes.
 * @param contentDescription Accessibility description, or null for decorative images.
 * @param modifier Layout modifier applied to the image.
 */
@Composable
fun RemoteImage(
    key: String,
    loader: suspend () -> ByteArray?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) = SharedRemoteImage(
    key,
    loader,
    contentDescription,
    modifier,
)
