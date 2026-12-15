package dev.inmo.wishlist.features.ui.users.utils

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.activity.ComponentActivity
import dev.inmo.wishlist.features.common.client.utils.AndroidContentImagePicker
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Exercises independent shared picker registrations with synthetic activity results. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AndroidContentImagePickerTest {
    /** An unregistered picker has no host and cannot launch. */
    @Test
    fun unregisteredPickerReturnsNull() = runBlocking {
        assertNull(AndroidContentImagePicker("avatar_").pick())
    }

    /** Selection reaches only the initiating instance and cancellation resolves the other. */
    @Test
    fun resultsRemainIsolatedAndSelectedBytesAreCopied() = runBlocking {
        withTimeout(10_000) {
            val controller = Robolectric.buildActivity(ComponentActivity::class.java).create()
            val activity = controller.get()
            val avatar = AndroidContentImagePicker("avatar_")
            val wishlist = AndroidContentImagePicker("image_")
            avatar.register(activity)
            wishlist.register(activity)
            controller.start().resume()
            val source = File.createTempFile(
                "picker_fixture",
                ".png",
            )
            val bytes = byteArrayOf(
                1,
                2,
                3,
                4,
            )
            source.writeBytes(bytes)
            var copied: File? = null
            try {
                val avatarResult = async(start = CoroutineStart.UNDISPATCHED) { avatar.pick() }
                val avatarLaunch = shadowOf(activity).nextStartedActivityForResult
                val wishlistResult = async(start = CoroutineStart.UNDISPATCHED) { wishlist.pick() }
                val wishlistLaunch = shadowOf(activity).nextStartedActivityForResult
                activity.activityResultRegistry.dispatchResult(
                    avatarLaunch.requestCode,
                    Activity.RESULT_OK,
                    Intent().setData(Uri.fromFile(source)),
                )
                while (!avatarResult.isCompleted) {
                    shadowOf(Looper.getMainLooper()).idle()
                    delay(1L)
                }
                copied = assertNotNull(avatarResult.await())
                assertTrue(copied.name.startsWith("avatar_"))
                assertContentEquals(
                    bytes,
                    copied.readBytes(),
                )
                assertFalse(wishlistResult.isCompleted)
                activity.activityResultRegistry.dispatchResult(
                    wishlistLaunch.requestCode,
                    Activity.RESULT_CANCELED,
                    null,
                )
                assertNull(wishlistResult.await())
            } finally {
                copied?.delete()
                source.delete()
                controller.pause().stop().destroy()
            }
        }
    }

    /** A retired host releases both live and cancelled callers; old callbacks cannot consume a new request. */
    @Test
    fun permanentDestructionReleasesPendingRequests() = runBlocking {
        withTimeout(10_000) {
            for (cancelCaller in listOf(
                false,
                true,
            )) {
                val picker = AndroidContentImagePicker("retired_")
                val old = Robolectric.buildActivity(ComponentActivity::class.java).create()
                picker.register(old.get())
                old.start().resume()
                val first = async(start = CoroutineStart.UNDISPATCHED) {
                    picker.pick()
                }
                val oldLaunch = shadowOf(old.get()).nextStartedActivityForResult
                if (cancelCaller) first.cancel()
                old.pause().stop().destroy()
                if (!cancelCaller) assertNull(first.await())
                val fresh = Robolectric.buildActivity(ComponentActivity::class.java).create()
                picker.register(fresh.get())
                fresh.start().resume()
                try {
                    val second = async(start = CoroutineStart.UNDISPATCHED) {
                        picker.pick()
                    }
                    val newLaunch = shadowOf(fresh.get()).nextStartedActivityForResult
                    old.get().activityResultRegistry.dispatchResult(
                        oldLaunch.requestCode,
                        Activity.RESULT_CANCELED,
                        null,
                    )
                    assertFalse(second.isCompleted)
                    fresh.get().activityResultRegistry.dispatchResult(
                        newLaunch.requestCode,
                        Activity.RESULT_CANCELED,
                        null,
                    )
                    assertNull(second.await())
                } finally {
                    fresh.pause().stop().destroy()
                }
            }
        }
    }

}
