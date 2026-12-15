package dev.inmo.wishlist.client

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.extensions.findInSubTree
import dev.inmo.wishlist.features.auth.client.AuthCredentialsStorage
import dev.inmo.wishlist.features.auth.client.ServerUrlStorage
import dev.inmo.wishlist.features.auth.common.models.AuthCredentials
import dev.inmo.wishlist.features.auth.common.models.RefreshToken
import dev.inmo.wishlist.features.auth.common.models.Token
import dev.inmo.wishlist.features.common.client.CommonStrings
import dev.inmo.wishlist.features.common.client.models.MainNavigationChainId
import dev.inmo.wishlist.features.common.client.models.TopNavigationChainId
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.auth.AuthStrings
import dev.inmo.wishlist.features.ui.serverUrl.ServerUrlStrings
import dev.inmo.wishlist.features.ui.sidebar.SidebarStrings
import dev.inmo.wishlist.features.ui.topBar.TopBarStrings
import dev.inmo.wishlist.features.ui.users.utils.AvatarImagePicker
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.ui.wishlist.ui.UserWishlistsViewConfig
import dev.inmo.wishlist.features.ui.wishlist.utils.AndroidImagePicker
import dev.inmo.wishlist.features.users.common.models.UserId
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/** Checks the production Android launcher with a fresh Activity and the original process graph. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityRecreationTest {
    /** The controller owns all Activity instances while the rule synchronizes Compose. */
    @get:Rule
    val compose = createEmptyComposeRule()

    /** A draft survives first-run recreation. Recreating a deeper route keeps all three slots. */
    @Test
    fun retainsDraftAndCurrentScreen() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            controller.recreate()
            val bareAddress = "127.0.0.1:1/service"
            val address = "https://127.0.0.1:1/service"
            awaitText(ServerUrlStrings.title.translation())
            compose.onNode(hasSetTextAction()).performTextInput(bareAddress)
            val root = GlobalContext.get().get<NavigationChain<ViewConfig>>()
            val storage = GlobalContext.get().get<ServerUrlStorage>()
            val editor = root.stackFlow.value.last()
            controller.recreate()
            awaitText(bareAddress)
            assertNull(
                runBlocking {
                    storage.getServerUrl()
                },
            )
            assertSame(
                editor,
                root.stackFlow.value.last(),
            )

            compose.onNodeWithText(ServerUrlStrings.saveButton.translation()).performClick()
            awaitText(SidebarStrings.browse.translation())
            awaitText(AuthStrings.loginButton.translation())
            val main = checkNotNull(root.findInSubTree(MainNavigationChainId))
            val top = checkNotNull(root.findInSubTree(TopNavigationChainId))
            val scaffold = root.stackFlow.value.single()
            val account = top.stackFlow.value.single().subchainsFlow.value.single()
            val details = checkNotNull(main.push(UserWishlistsViewConfig(UserId(1L))))
            awaitDetails()
            controller.recreate()
            awaitDetails()

            compose.onNodeWithText(SidebarStrings.more.translation()).performClick()
            awaitText(TopBarStrings.changeServerUrlButton.translation())
            compose.onNodeWithText(TopBarStrings.changeServerUrlButton.translation()).performClick()
            awaitText(address)
            compose.onNode(hasSetTextAction()).performTextInput("/discard-me")
            compose.onNodeWithText(CommonStrings.cancel.translation()).performClick()
            awaitDetails()
            assertEquals(
                address,
                runBlocking {
                    storage.getServerUrl()
                },
            )
            assertSame(
                scaffold,
                root.stackFlow.value.single(),
            )
            assertEquals(
                3,
                scaffold.subchainsFlow.value.size,
            )
            assertSame(
                details,
                root.findInSubTree(MainNavigationChainId)?.stackFlow?.value?.last(),
            )
            assertSame(
                account,
                top.stackFlow.value.single().subchainsFlow.value.single(),
            )

            openServer()
            awaitText(address)
            compose.onNodeWithText(ServerUrlStrings.saveButton.translation()).performClick()
            awaitDetails()
            assertSame(
                scaffold,
                root.stackFlow.value.single()
            )

            val credentials = GlobalContext.get().get<AuthCredentialsStorage>()
            runBlocking {
                credentials.save(
                    AuthCredentials(
                        Token("fixture"),
                        RefreshToken("fixture")
                    )
                )
            }
            awaitText(AuthStrings.logoutButton.translation())
            openServer()
            awaitText(ServerUrlStrings.signOutToEdit.translation())
            compose.onNodeWithText(ServerUrlStrings.saveButton.translation()).assertDoesNotExist()
            controller.recreate()
            awaitText(ServerUrlStrings.signOutToEdit.translation())
            assertEquals(
                address,
                runBlocking {
                    storage.getServerUrl()
                }
            )
            compose.onNodeWithText(CommonStrings.cancel.translation()).performClick()
            awaitText(AuthStrings.logoutButton.translation())
            runBlocking {
                credentials.save(null)
            }
            awaitText(AuthStrings.loginButton.translation())

            openServer()
            awaitText(address)
            compose.onNode(hasSetTextAction()).performTextReplacement(address + "/new")
            compose.onNodeWithText(ServerUrlStrings.saveButton.translation()).performClick()
            awaitText(SidebarStrings.browse.translation())
            assertEquals(
                address + "/new",
                runBlocking {
                    storage.getServerUrl()
                }
            )
            check(root.stackFlow.value.single() !== scaffold)

            runBlocking {
                withTimeout(10_000L) {
                    val avatar = async(start = CoroutineStart.UNDISPATCHED) {
                        AvatarImagePicker.pick()
                    }
                    val avatarRequest = shadowOf(controller.get()).nextStartedActivityForResult
                    val item = async(start = CoroutineStart.UNDISPATCHED) {
                        AndroidImagePicker.pick()
                    }
                    val itemRequest = shadowOf(controller.get()).nextStartedActivityForResult
                    assertNull(AndroidImagePicker.pick())
                    controller.recreate()
                    val source = File.createTempFile(
                        "picker-fixture",
                        ".png",
                        controller.get().cacheDir
                    )
                    try {
                        source.writeText("synthetic")
                        controller.get().activityResultRegistry.dispatchResult(
                            avatarRequest.requestCode,
                            Activity.RESULT_OK,
                            Intent().setData(Uri.fromFile(source)),
                        )
                        while (!avatar.isCompleted) {
                            shadowOf(Looper.getMainLooper()).idle()
                            delay(1L)
                        }
                        val copied = checkNotNull(avatar.await())
                        try {
                            assertEquals(
                                "synthetic",
                                copied.readText()
                            )
                        } finally {
                            copied.delete()
                        }
                    } finally {
                        source.delete()
                    }
                    item.cancel()
                    assertNull(AndroidImagePicker.pick())
                    controller.get().activityResultRegistry.dispatchResult(
                        itemRequest.requestCode,
                        Activity.RESULT_CANCELED,
                        null,
                    )
                    val next = async(start = CoroutineStart.UNDISPATCHED) {
                        AndroidImagePicker.pick()
                    }
                    val nextRequest = shadowOf(controller.get()).nextStartedActivityForResult
                    controller.get().activityResultRegistry.dispatchResult(
                        nextRequest.requestCode,
                        Activity.RESULT_CANCELED,
                        null,
                    )
                    assertNull(next.await())
                }
            }
        } finally {
            controller.pause().stop().destroy()
            stopKoin()
        }
    }

    /** Opens the registered Android server editor through the More sheet. */
    private fun openServer() {
        compose.onNodeWithText(SidebarStrings.more.translation()).performClick()
        awaitText(TopBarStrings.changeServerUrlButton.translation())
        compose.onNodeWithText(TopBarStrings.changeServerUrlButton.translation()).performClick()
    }

    /** Checks the visible body, header and account actions after each host transition. */
    private fun awaitDetails() {
        awaitText(WishlistStrings.profileButton.translation())
        awaitText(WishlistStrings.allItemsTitle.translation())
        awaitText(SidebarStrings.browse.translation())
        awaitText(AuthStrings.loginButton.translation())
    }

    /** Waits for device-side startup and the asynchronous navigation queue. */
    private fun awaitText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000L) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().size == 1
        }
    }
}
