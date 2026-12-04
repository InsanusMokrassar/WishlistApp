package dev.inmo.wishlist.browser

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.FilePayload
import com.microsoft.playwright.options.ScreenshotAnimations
import com.microsoft.playwright.options.WaitForSelectorState
import com.microsoft.playwright.options.WaitUntilState
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.MethodOrderer
import org.junit.jupiter.api.Order
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestMethodOrder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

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
        assertTrue(page.getByRole(AriaRole.HEADING, Page.GetByRoleOptions().setName("My Wishlists").setExact(true)).isVisible)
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
        register(page)
        button(page, "New Wishlist").first().waitFor()
    }

    @Test @Order(3) fun responsiveShellKeepsNavigationAndScrolls() {
        val listTitle = "Weekend camping"
        lateinit var account: ResponsiveAccount
        withPage("responsive-shell", prepare = { page ->
            account = prepareResponsiveAccount(page, listTitle)
        }) { _, page, _ ->
            val requests = ActiveRequests(page)
            page.navigate(account.wishlistUrl, Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
            page.setViewportSize(760, 700)
            button(page, "More").waitFor()
            page.setViewportSize(761, 700)
            button(page, "More").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN))
            heading(page, listTitle).waitFor()

            val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "responsive-shell")
            Files.createDirectories(screenshots)
            for (width in listOf(320, 375, 1280)) {
                val compact = width <= 760
                page.setViewportSize(width, 700)
                page.navigate(account.wishlistUrl, Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                heading(page, listTitle).waitFor()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                heading(page, listTitle).waitFor()
                assertShellFits(page, width)
                assertEquals(compact, button(page, "More").isVisible)
                if (compact) {
                    for (label in listOf("Home", "Browse", "Saved")) {
                        assertTrue(button(page, label).isVisible, "$label at ${width}px")
                    }
                }
                capture(page, screenshots.resolve("wishlist-$width.png"))

                if (compact) {
                    button(page, "More").click()
                    assertThat(button(page, "More")).hasAttribute("aria-expanded", "true")
                    assertShellFits(page, width)
                    capture(page, screenshots.resolve("more-$width.png"))
                }
                button(page, "Settings").click()
                heading(page, "Edit profile").waitFor()
                assertShellFits(page, width)
                capture(page, screenshots.resolve("settings-$width.png"))
                page.setViewportSize(width, 500)
                assertTrue(page.locator(".content").evaluate(
                    "(pane) => { pane.scrollTop = pane.scrollHeight; return pane.scrollTop > 0; }"
                ) as Boolean, "Settings must scroll within the content pane at ${width}px")
                page.setViewportSize(width, 700)
                button(page, if (compact) "Home" else "My Lists").click()
                page.locator(".content .listcard").getByText(listTitle).waitFor()
                assertShellFits(page, width)

                requests.waitForIdle()
                page.navigate("${fixture.baseUrl}/user/${account.profileId}/edit",
                    Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                heading(page, "Edit profile").waitFor()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                heading(page, "Edit profile").waitFor()
                page.locator(".content").getByRole(AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Back").setExact(true)).click()
                heading(page, account.username).waitFor()
                page.locator(".content .pagehead img").waitFor()
                requests.waitForIdle()
            }
        }

    }

    private class ActiveRequests(private val page: Page) {
        private val pending = mutableSetOf<Request>()
        private var lastActivity = System.nanoTime()

        init {
            page.onRequest { request ->
                pending.add(request)
                lastActivity = System.nanoTime()
            }
            page.onRequestFinished(::complete)
            page.onRequestFailed(::complete)
        }

        private fun complete(request: Request) {
            pending.remove(request)
            lastActivity = System.nanoTime()
        }

        // SPA transitions launch background reads. Let them settle before unloading the document.
        fun waitForIdle() {
            page.waitForCondition({
                pending.isEmpty() && System.nanoTime() - lastActivity >= TimeUnit.MILLISECONDS.toNanos(500)
            })
        }
    }

    private data class ResponsiveAccount(val username: String, val profileId: Long, val wishlistUrl: String)

    private fun prepareResponsiveAccount(page: Page, listTitle: String): ResponsiveAccount {
        val username = register(page)
        button(page, "Settings").click()
        heading(page, "Edit profile").waitFor()
        val profileId = page.locator(".content .pagehead .subline").innerText().removePrefix("#").toLong()
        uploadAvatar(page)
        button(page, "My Lists").click()
        button(page, "New Wishlist").first().click()
        page.locator("#wl-title").fill(listTitle)
        button(page, "Save").click()
        page.locator(".content").getByText(listTitle, Locator.GetByTextOptions().setExact(true)).click()
        heading(page, listTitle).waitFor()
        page.waitForURL("**/wishlist/*")
        val wishlistUrl = page.url()
        page.navigate("about:blank")
        return ResponsiveAccount(username, profileId, wishlistUrl)
    }

    private fun uploadAvatar(page: Page) {
        val avatar = BufferedImage(40, 40, BufferedImage.TYPE_INT_RGB)
        val graphics = avatar.createGraphics()
        graphics.color = Color(90, 91, 214)
        graphics.fillRect(0, 0, avatar.width, avatar.height)
        graphics.color = Color.WHITE
        graphics.fillOval(11, 11, 18, 18)
        graphics.dispose()
        val image = ByteArrayOutputStream()
        ImageIO.write(avatar, "png", image)
        page.waitForFileChooser {
            button(page, "Upload photo").click()
        }.setFiles(FilePayload("avatar.png", "image/png", image.toByteArray()))
        page.locator(".content img[alt=Photo]").waitFor()
    }

    private fun capture(page: Page, path: Path) {
        page.screenshot(Page.ScreenshotOptions().setPath(path).setAnimations(ScreenshotAnimations.DISABLED))
    }

    private fun assertShellFits(page: Page, width: Int) {
        assertTrue(page.evaluate(
            """() => {
                const root = document.documentElement;
                const content = document.querySelector('.content');
                const sidebar = document.querySelector('.sidebar').getBoundingClientRect();
                const main = document.querySelector('.main').getBoundingClientRect();
                const compact = innerWidth <= 760;
                return root.scrollWidth === innerWidth && root.scrollHeight === innerHeight &&
                    content.scrollWidth === content.clientWidth &&
                    (compact
                        ? sidebar.top >= main.bottom - 1 && sidebar.bottom <= innerHeight
                        : sidebar.right <= main.left + 1 && sidebar.bottom <= innerHeight);
            }"""
        ) as Boolean, "Shell and content must fit at ${width}px")
    }

    private fun register(page: Page): String {
        val username = "browser_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        page.navigate(fixture.baseUrl)
        button(page, "Register").first().click()
        page.locator("#auth-username").fill(username)
        page.locator("#auth-password").fill("BrowserTest!42")
        button(page, "Create account").click()
        button(page, "Log out").first().waitFor()
        return username
    }

    private fun button(page: Page, name: String) =
        page.getByRole(AriaRole.BUTTON, Page.GetByRoleOptions().setName(name).setExact(true))

    private fun heading(page: Page, name: String) =
        page.locator(".content").getByRole(AriaRole.HEADING, Locator.GetByRoleOptions().setName(name).setExact(true))

    private fun withPage(
        testName: String,
        prepare: (Page) -> Unit = {},
        block: (BrowserContext, Page, BrowserErrorCollector) -> Unit,
    ) {
        val context = fixture.newContext()
        val page = context.newPage()
        val errors = BrowserErrorCollector(fixture.baseUrl)
        try {
            prepare(page)
            page.onRequest { request -> errors.recordRequest(BrowserRequestDetails(request.method(), request.url())) }
            page.onResponse { response -> errors.recordResponse(BrowserResponseDetails(response.request().method(), response.url(), response.status())) }
            page.onPageError { errors.recordPageError(it) }
            page.onConsoleMessage { message ->
                if (message.type() == "error") errors.recordConsoleError(message.text())
            }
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
