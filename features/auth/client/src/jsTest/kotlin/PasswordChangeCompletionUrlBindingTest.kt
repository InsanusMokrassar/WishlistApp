package dev.inmo.wishlist.features.auth.client

import dev.inmo.wishlist.features.auth.client.utils.PasswordChangeCompletionUrl
import kotlinx.browser.window
import kotlinx.serialization.json.JsonObject
import org.koin.core.KoinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

/** Exercises the production Auth browser URL binding in the browser and Node test runners. */
class PasswordChangeCompletionUrlBindingTest {
    /** Resolves the completion URL with the browser's origin or a temporary Node origin. */
    @Test
    fun productionBindingUsesServingOriginAndMountedCompletionPath() {
        val global = js("globalThis")
        if (global.window != null) {
            assertBoundCompletionUrl(window.location.origin)
            return
        }

        val nodeOrigin = "https://serving.example:9443"
        val objectApi = js("Object")
        val reflectApi = js("Reflect")
        val originalWindow = objectApi.getOwnPropertyDescriptor(
            global,
            "window",
        )
        val nodeWindow = js("({ location: {} })")
        nodeWindow.location.origin = nodeOrigin
        val windowDescriptor = js("({ configurable: true })")
        windowDescriptor.value = nodeWindow
        objectApi.defineProperty(
            global,
            "window",
            windowDescriptor,
        )

        try {
            assertBoundCompletionUrl(nodeOrigin)
        } finally {
            if (originalWindow == null) {
                reflectApi.deleteProperty(
                    global,
                    "window",
                )
            } else {
                objectApi.defineProperty(
                    global,
                    "window",
                    originalWindow,
                )
            }
        }
    }

    /**
     * Checks the binding in an isolated Koin application without running startup or resolving transport.
     *
     * @param expectedOrigin Expected serving origin for this test runner.
     */
    private fun assertBoundCompletionUrl(expectedOrigin: String) {
        val application = KoinApplication.init()
        try {
            val authModule = module {
                with(JSPlugin) {
                    setupDI(JsonObject(emptyMap()))
                }
            }
            application.modules(authModule)
            val completionUrl = application.koin.get<PasswordChangeCompletionUrl>()
            assertEquals(
                "$expectedOrigin/api/auth/completePasswordChange",
                completionUrl.string,
            )
        } finally {
            application.close()
        }
    }
}
