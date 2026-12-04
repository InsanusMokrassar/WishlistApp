package dev.inmo.wishlist.browser

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.WaitForSelectorState
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestMethodOrder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.util.UUID

/** Exercises the rendered Web application through the isolated Ktor server in managed Chromium. */
@TestMethodOrder(MethodOrderer.OrderAnnotation::class)
class ServedWebSmokeTest {
    companion object {
        private lateinit var fixture: BrowserFixture

        /** Starts Playwright once because the Gradle gate supplies one isolated server per suite. */
        @JvmStatic @BeforeAll fun setUp() { fixture = BrowserFixture() }

        /** Closes the managed browser after all independent-context tests finish. */
        @JvmStatic @AfterAll fun tearDown() { fixture.close() }
    }

    /** Verifies that Compose renders and checks the site-root and API route boundaries. */
    @Test @Order(1) fun rendersApplication() = withPage("renders-application") { context, page, errors ->
        page.navigate(fixture.baseUrl)
        page.locator(".app").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
        page.locator(".topbar").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
        assertTrue(page.getByRole(com.microsoft.playwright.options.AriaRole.HEADING, Page.GetByRoleOptions().setName("My Wishlists").setExact(true)).isVisible)
        assertEquals(0, errors.protectedOwnListRequests(), "Anonymous startup must not call GET /api/wishlist/getMy")

        val requests = context.request()
        val favicon = requests.get("${fixture.baseUrl}/favicon.ico")
        assertEquals(200, favicon.status())
        assertEquals("image/vnd.microsoft.icon", favicon.headers()["content-type"])
        assertEquals(404, requests.get("${fixture.baseUrl}/api/favicon.ico").status())

        val apiEcho = requests.get("${fixture.baseUrl}/api/echo/echo")
        assertEquals(200, apiEcho.status())
        assertEquals("Echo from server: it works!", apiEcho.text())
        val siteRootEcho = requests.get("${fixture.baseUrl}/echo/echo")
        assertEquals(200, siteRootEcho.status())
        assertTrue(siteRootEcho.headers()["content-type"]?.startsWith("text/html") == true)
    }

    /** Registers an isolated account and confirms the authenticated wishlist action is rendered. */
    @Test @Order(2) fun registersAndReachesAuthenticatedUi() = withPage("registers-and-reaches-authenticated-ui") { _, page, _ ->
        val username = "browser_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        page.navigate(fixture.baseUrl)
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON, Page.GetByRoleOptions().setName("Register").setExact(true)).first().click()
        page.locator("#auth-username").fill(username)
        page.locator("#auth-password").fill("BrowserTest!42")
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON, Page.GetByRoleOptions().setName("Create account").setExact(true)).click()
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON, Page.GetByRoleOptions().setName("Log out").setExact(true)).first().waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
        page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON, Page.GetByRoleOptions().setName("New Wishlist").setExact(true)).first().waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
    }

    private fun withPage(testName: String, block: (BrowserContext, Page, BrowserErrorCollector) -> Unit) {
        val context = fixture.newContext()
        val page = context.newPage()
        val errors = BrowserErrorCollector(fixture.baseUrl)
        page.onRequest { request -> errors.recordRequest(BrowserRequestDetails(request.method(), request.url())) }
        page.onResponse { response -> errors.recordResponse(BrowserResponseDetails(response.request().method(), response.url(), response.status())) }
        page.onPageError { errors.recordPageError(it) }
        page.onConsoleMessage { message ->
            if (message.type() == "error") errors.recordConsoleError(message.text())
        }
        try {
            block(context, page, errors)
            assertTrue(errors.unexpectedErrors().isEmpty(), "Unexpected browser errors: ${errors.unexpectedErrors()}")
            context.tracing().stop()
        } catch (failure: Throwable) {
            fixture.captureFailure(context, page, testName)
            throw failure
        } finally {
            context.close()
        }
    }

}
