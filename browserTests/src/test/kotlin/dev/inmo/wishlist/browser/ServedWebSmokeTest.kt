package dev.inmo.wishlist.browser

import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Request
import com.microsoft.playwright.Route
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.AriaRole
import com.microsoft.playwright.options.FilePayload
import com.microsoft.playwright.options.ReducedMotion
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
        val activeRequests = ActiveRequests(page)
        page.navigate(fixture.baseUrl)
        page.locator(".app").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
        page.locator(".topbar").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(15_000.0))
        assertThat(heading(page, "Users")).isVisible()
        assertThat(heading(page, "My Wishlists")).hasCount(0)
        activeRequests.waitForIdle()
        page.reload()
        assertThat(heading(page, "Users")).isVisible()
        assertThat(page.locator(".content .person").first()).isVisible()
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "guest-landing")
        Files.createDirectories(screenshots)
        capture(page, screenshots.resolve("desktop.png"))

        for (width in listOf(320, 375)) {
            page.setViewportSize(width, 700)
            if (width == 375) {
                capture(page, screenshots.resolve("mobile.png"))
            }
            button(page, "More").click()
            assertThat(button(page, "Settings")).isDisabled()
            assertThat(button(page, "Home")).isDisabled()
            assertThat(button(page, "Saved")).isDisabled()
            assertThat(button(page, "Browse")).isEnabled()
            val panel = page.locator("#sidebar-more")
            assertThat(panel.getByRole(AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Log in").setExact(true))).isVisible()
            assertThat(panel.getByRole(AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Admin Panel").setExact(true))).hasCount(0)
            page.keyboard().press("Escape")
            assertThat(button(page, "More")).isFocused()

            val topBar = page.locator(".topbar")
            assertThat(topBar.locator("input")).isDisabled()
            assertShellFits(page, width)
        }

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
        val requests = ActiveRequests(page)
        register(page)
        assertThat(button(page, "My Lists")).isEnabled()
        requests.waitForIdle()
        page.reload()
        assertThat(heading(page, "My Wishlists")).isVisible()
        button(page, "New Wishlist").first().waitFor()
    }

    /** Enters Reserved through signed-in navigation and checks both outcomes of a delayed read. */
    @Test
    fun reservedCards() {
        val screenshots = Files.createDirectories(
            Path.of(
                System.getProperty("browser.artifactsDir"),
                "reserved",
            )
        )
        val token = "Stoneware".repeat(10)
        fun gifts(longText: String? = null) = """
            [
              {"id":8,"wishlistId":1,"title":"Handmade stoneware espresso cups with matching saucers",
               "description":"Speckled oat glaze, 90 ml. Choose the low, wide handles so the cups fit under the machine.",
               "approximatePrice":{"integerPart":28,"decimalPart":0,"negative":false},"priceUnits":"USD",
               "amount":2,"priority":50,"links":[],"imageIds":[]},
              {"id":6,"wishlistId":1,"title":"Pocket field notebook","description":"Dot grid, forest green cover.",
               "approximatePrice":null,"priceUnits":"USD","amount":2,"priority":50,"links":[],"imageIds":[]},
              {"id":7,"wishlistId":1,"title":"Noise-cancelling headphones",
               "description":"Midnight blue, with the travel case and a detachable cable.",
               "approximatePrice":{"integerPart":249,"decimalPart":0,"negative":false},"priceUnits":"USD",
               "amount":1,"priority":50,"links":[],"imageIds":[]},
              {"id":4,"wishlistId":1,"title":"${longText ?: "Linen tea towels"}","description":"${longText.orEmpty()}",
               "approximatePrice":{"integerPart":16,"decimalPart":0,"negative":false},"priceUnits":"USD",
               "amount":3,"priority":50,"links":[],"imageIds":[]}
            ]
        """.trimIndent()

        val widths = listOf(
            320,
            375,
            1280,
        )
        for (width in widths) {
            withPage("reserved-$width") { _, page, _ ->
                val requests = ActiveRequests(page)
                register(page)
                requests.waitForIdle()
                page.setViewportSize(
                    width,
                    800,
                )
                val compact = width <= 760
                val saved = page.getByRole(
                    AriaRole.BUTTON,
                    Page.GetByRoleOptions().setName(if (compact) "Saved" else "Reserved"),
                )
                val content = page.locator(".content")
                val loading = content.getByText("Loading...")
                val cards = content.locator(".grid .card")
                val pending = mutableListOf<Route>()
                var response: String? = null
                var reads = 0
                val endpoint = "**/api/wishlistItemBooking/myPresentsBooks"
                page.route(endpoint) { route ->
                    reads++
                    val body = response
                    if (body == null) {
                        pending.add(route)
                    } else {
                        route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(body))
                    }
                }

                fun snapshot(state: String) {
                    assertShellFits(
                        page,
                        width,
                    )
                    capture(
                        page,
                        screenshots.resolve("$state-$width.png"),
                    )
                }

                saved.click()
                assertThat(
                    heading(
                        page,
                        "Reserved",
                    )
                ).isVisible()
                assertThat(content.getByText("Only you can see these.")).isVisible()
                assertThat(loading).isVisible()
                assertThat(cards).hasCount(0)
                assertThat(content.locator(".empty")).hasCount(0)
                snapshot("loading")

                // Release both the list and the sidebar count, regardless of request order.
                response = "[]"
                pending.forEach {
                    it.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("[]"))
                }
                assertThat(content.getByText("No reservations yet")).isVisible()
                assertThat(content.locator(".empty svg")).isVisible()
                assertThat(loading).hasCount(0)
                assertThat(cards).hasCount(0)
                snapshot("empty")

                val home = button(
                    page,
                    if (compact) "Home" else "My Lists",
                )
                home.click()
                assertThat(content.getByText("No reservations yet")).hasCount(0)
                requests.waitForIdle()
                response = gifts()
                saved.click()
                assertThat(cards).hasCount(4)
                requests.waitForIdle()
                assertThat(cards.locator(".reserved-flag")).hasCount(4)
                assertThat(cards.locator(".price")).hasCount(3)
                assertThat(cards.first().locator(".price")).hasText("≈ 28 USD · ×2")
                assertThat(cards.nth(1).locator(".price")).hasCount(0)
                assertThat(cards.nth(2).locator(".price")).hasText("≈ 249 USD")
                assertThat(cards.last().locator(".price")).hasText("≈ 16 USD · ×3")
                assertThat(cards.last().locator(".desc")).hasCount(0)
                assertThat(loading).hasCount(0)
                snapshot("populated")

                if (compact) {
                    assertCompactReservations(cards)
                    home.click()
                    assertThat(cards).hasCount(0)
                    response = gifts(token)
                    saved.click()
                    assertThat(cards).hasCount(4)
                    assertThat(cards.last().locator("h3")).hasText(token)
                    content.evaluate("container => container.scrollTop = container.scrollHeight")
                    assertCompactReservations(cards)
                    val last = cards.last().boundingBox()
                    assertTrue(last.y + last.height <= page.locator(".sidebar").boundingBox().y + 1)
                    snapshot("wrapped")
                } else {
                    assertTrue(cards.nth(1).boundingBox().x > cards.first().boundingBox().x)
                    val media = cards.first().locator(".media").boundingBox()
                    assertTrue(cards.first().locator(".price").boundingBox().y >= media.y + media.height)
                    val beforeResize = reads
                    page.setViewportSize(
                        760,
                        800,
                    )
                    requests.waitForIdle()
                    assertCompactReservations(cards)
                    assertEquals(
                        beforeResize,
                        reads,
                    )
                }
                page.unroute(endpoint)
            }
        }
    }

    /** Checks each visible field for clipping and ensures prices share the flag row without overlap. */
    private fun assertCompactReservations(cards: Locator) {
        assertTrue(
            cards.evaluateAll(
                """cards => cards.length === 4 && cards.every(card => {
                    const bounds = selector => card.querySelector(selector)?.getBoundingClientRect();
                    const flag = bounds('.reserved-flag');
                    const price = bounds('.price');
                    const band = bounds('.media');
                    return card.offsetWidth === cards[0].offsetWidth &&
                        card.getBoundingClientRect().left === cards[0].getBoundingClientRect().left &&
                        bounds('h3').top >= band.bottom && band.height >= 40 &&
                        (!price || (price.left >= flag.right && price.top >= band.top && price.bottom <= band.bottom)) &&
                        [...card.querySelectorAll('h3,.desc,.price,.reserved-flag')].every(field =>
                            field.scrollWidth <= field.clientWidth && field.scrollHeight <= field.clientHeight);
                })"""
            ) as Boolean,
            "Reserved cards must wrap in one column with prices inside their headers",
        )
    }

    /** Covers compact Discover states and the desktop tile layout through their normal entry points. */
    @Test
    fun responsiveUserDirectory() {
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "users-directory",
        )
        Files.createDirectories(screenshots)
        for (width in listOf(320, 375)) {
            withPage("users-directory-states-$width") { _, page, _ ->
                page.setViewportSize(
                    width,
                    800,
                )
                val pending = mutableListOf<Route>()
                var showEmpty = false
                page.route("**/api/users/getAll") { route ->
                    if (showEmpty) {
                        route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("[]"))
                    } else {
                        pending.add(route)
                    }
                }
                page.navigate(fixture.baseUrl)
                button(page, "Browse").click()
                val status = page.getByRole(AriaRole.STATUS).filter(Locator.FilterOptions().setHasText("Loading users…"))
                val loadingTitle = status.getByRole(AriaRole.HEADING)
                val indicator = status.locator("svg")
                assertThat(loadingTitle).isVisible()
                assertThat(indicator).isVisible()
                assertThat(indicator).hasCSS("animation-duration", "1s")
                page.emulateMedia(Page.EmulateMediaOptions().setReducedMotion(ReducedMotion.REDUCE))
                assertThat(indicator).hasCSS("animation-name", "none")
                val loadingBounds = loadingTitle.boundingBox()
                assertThat(button(page, "My profile")).hasCount(0)
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("loading-$width.png"),
                )

                showEmpty = true
                pending.forEach { route ->
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("[]"))
                }
                val emptyTitle = heading(page, "No registered users")
                assertThat(emptyTitle).isVisible()
                assertThat(status).hasCount(0)
                val emptyBounds = emptyTitle.boundingBox()
                assertEquals(loadingBounds.x + loadingBounds.width / 2, emptyBounds.x + emptyBounds.width / 2, 0.5)
                assertEquals(loadingBounds.y, emptyBounds.y, 0.5)
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("empty-$width.png"),
                )
            }
        }

        val longName = "Alexandria Catherine Montgomery Wells"
        val ownName = "RiverJulesEvergreenNorthStarFielding"
        var otherId = 0L
        var ownId = 0L
        withPage(
            "users-directory-navigation",
            hasTouch = true,
            prepare = { page ->
                register(
                    page,
                    longName,
                )
                otherId = uploadDirectoryAvatar(page)
                button(page, "Log out").first().click()
                register(
                    page,
                    ownName,
                )
                ownId = uploadDirectoryAvatar(page)
                button(page, "My Lists").click()

                // Limit this fixture to its two accounts. Other smoke tests can leave accounts without avatars.
                page.route("**/api/users/getAll") { route ->
                    route.fulfill(
                        Route.FulfillOptions().setContentType("application/json").setBody(
                            """[{"id":$otherId,"username":"$longName"},{"id":$ownId,"username":"$ownName"}]"""
                        )
                    )
                }
            },
        ) { _, page, _ ->
            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(
                    width,
                    800,
                )
                val discover = button(page, if (width <= 760) "Browse" else "Discover")
                discover.click()
                val person = button(page, longName)
                assertThat(person.locator("img")).isVisible()
                assertThat(button(page, ownName)).isVisible()
                assertThat(button(page, "My profile")).isInViewport()
                assertShellFits(
                    page,
                    width,
                )
                val directory = page.locator(".content .people")
                val columnCount = directory.evaluate(
                    "grid => getComputedStyle(grid).gridTemplateColumns.split(' ').length"
                ) as Number
                if (width <= 760) {
                    assertEquals(1, columnCount.toInt())
                    for (name in listOf(longName, ownName)) {
                        assertTrue(button(page, name).locator("span").last().evaluate(
                            """name => {
                                const css = getComputedStyle(name);
                                return css.whiteSpace === 'nowrap' && css.textOverflow === 'ellipsis' &&
                                    name.scrollWidth > name.clientWidth;
                            }"""
                        ) as Boolean, "Long directory name must truncate at ${width}px")
                    }
                    assertTrue(person.evaluate(
                        """row => {
                            const avatar = row.querySelector('img').getBoundingClientRect();
                            const name = row.querySelector('span').getBoundingClientRect();
                            return avatar.width === 38 && avatar.right < name.left;
                        }"""
                    ) as Boolean)
                } else {
                    assertTrue(columnCount.toInt() > 1)
                    assertTrue(person.evaluate(
                        "tile => tile.querySelector('img').getBoundingClientRect().bottom <= " +
                            "tile.querySelector('span').getBoundingClientRect().top"
                    ) as Boolean)
                }
                capture(
                    page,
                    screenshots.resolve("populated-$width.png"),
                )

                if (width <= 760) person.tap() else person.press("Enter")
                page.waitForURL("${fixture.baseUrl}/user/$otherId/wishlists")
                discover.click()
                button(page, "My profile").click()
                page.waitForURL("${fixture.baseUrl}/user/$ownId")
                assertThat(heading(page, ownName)).isVisible()
            }
        }
    }

    /** Checks the profile layout and action permissions across compact and desktop widths. */
    @Test
    fun responsiveUserProfile() {
        val ownerName = "AlexandriaWinterbourneEvergreenNorthStarFielding"
        val visitorName = "Morgan Lee-Winterbourne"
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "user-profile")
        Files.createDirectories(screenshots)
        fun serveEmptyAvatar(page: Page, userId: Long) {
            // A nullable avatar response exercises the placeholder without a browser-level HTTP error.
            page.route("**/api/files/avatar/$userId") { route ->
                if (route.request().method() == "GET") {
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("null"))
                } else {
                    route.resume()
                }
            }
        }

        var ownerId = 0L
        var visitorId = 0L
        withPage("user-profile-owner", hasTouch = true, prepare = { page ->
            register(page, visitorName)
            button(page, "Settings").click()
            heading(page, "Edit profile").waitFor()
            visitorId = page.locator(".content .pagehead .subline").innerText().removePrefix("#").toLong()
            button(page, "Log out").first().click()
            register(page, ownerName)
            ownerId = uploadDirectoryAvatar(page)
            serveEmptyAvatar(page, visitorId)
            page.route("**/api/users/getAll") { route ->
                route.fulfill(
                    Route.FulfillOptions().setContentType("application/json").setBody(
                        """[{"id":$visitorId,"username":"$visitorName"},{"id":$ownerId,"username":"$ownerName"}]"""
                    )
                )
            }
        }) { _, page, _ ->
            val requests = ActiveRequests(page)
            val header = page.locator(".content .pagehead")
            val back = header.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Back").setExact(true))
            val edit = button(page, "Edit")
            val avatar = header.locator("img")
            val name = heading(page, ownerName)
            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(width, 800)
                val discover = button(page, if (width <= 760) "Browse" else "Discover")
                discover.click()
                button(page, "My profile").click()
                page.waitForURL("${fixture.baseUrl}/user/$ownerId")
                assertThat(name).isVisible()
                page.waitForFunction("() => document.querySelector('.content .pagehead img')?.naturalWidth > 0")
                assertThat(avatar).hasCSS("object-fit", "cover")
                assertThat(avatar).hasCSS("border-radius", "50%")
                assertThat(edit).isInViewport()
                assertShellFits(page, width)
                val avatarBox = avatar.boundingBox()
                val nameBox = name.boundingBox()
                if (width <= 760) {
                    assertThat(back).isInViewport()
                    assertEquals(72.0, avatarBox.width)
                    assertTrue(back.boundingBox().height >= 44 && edit.boundingBox().height >= 44)
                    assertTrue(edit.boundingBox().y + edit.boundingBox().height <= avatarBox.y)
                    assertTrue(avatarBox.y + avatarBox.height <= nameBox.y)
                    assertTrue(kotlin.math.abs(avatarBox.x + avatarBox.width / 2 - nameBox.x - nameBox.width / 2) < 1)
                    assertTrue(name.evaluate("name => name.scrollWidth === name.clientWidth") as Boolean)
                } else {
                    assertThat(back).isHidden()
                    assertEquals(60.0, avatarBox.width)
                    assertTrue(avatarBox.x + avatarBox.width <= nameBox.x)
                }
                capture(page, screenshots.resolve("owner-$width.png"))
                if (width <= 760) edit.tap() else edit.press("Enter")
                page.waitForURL("${fixture.baseUrl}/user/$ownerId/edit")
                heading(page, "Edit profile").waitFor()
                requests.waitForIdle()
                assertThat(page.locator("#settings-username")).isDisabled()
                assertThat(page.locator("#settings-password")).hasCount(0)
                assertThat(button(page, "Upload photo")).isEnabled()
                assertThat(button(page, "Save")).hasCount(0)
                assertThat(button(page, "Delete")).hasCount(0)
                assertThat(heading(page, "Email")).isVisible()
                button(page, "Back").click()
                assertThat(name).isVisible()
                if (width <= 760) {
                    back.tap()
                    assertThat(heading(page, "$ownerName's wishes")).isVisible()
                    discover.click()
                    button(page, "My profile").click()
                    assertThat(name).isVisible()
                }

                discover.click()
                button(page, visitorName).click()
                assertThat(heading(page, "$visitorName's wishes")).isVisible()
                val visitorProfileUrl = "${fixture.baseUrl}/user/$visitorId"
                if (width <= 760) {
                    requests.waitForIdle()
                    page.navigate(visitorProfileUrl)
                } else {
                    button(page, "Profile").click()
                }
                page.waitForURL(visitorProfileUrl)
                assertThat(heading(page, visitorName)).isVisible()
                assertThat(edit).hasCount(0)
                val placeholder = header.locator("span").last()
                assertThat(placeholder).hasCSS("border-radius", "50%")
                assertThat(placeholder).hasCSS("width", if (width <= 760) "72px" else "60px")
                assertShellFits(page, width)
                capture(page, screenshots.resolve("visitor-$width.png"))
                if (width <= 760) {
                    back.tap()
                } else {
                    page.locator(".desktopCrumbs .crumb > a").last().click()
                }
                assertThat(heading(page, "$visitorName's wishes")).isVisible()
            }
        }
        withPage("user-profile-superadmin", prepare = { page ->
            loginAsRoot(page)
            button(page, "Admin Panel").waitFor()
            serveEmptyAvatar(page, visitorId)
        }) { _, page, _ ->
            val requests = ActiveRequests(page)
            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(width, 800)
                page.navigate("${fixture.baseUrl}/user/$visitorId")
                assertThat(heading(page, visitorName)).isVisible()
                button(page, "Edit").click()
                page.waitForURL("${fixture.baseUrl}/user/$visitorId/edit")
                heading(page, "Edit profile").waitFor()
                requests.waitForIdle()
                assertThat(page.locator("#settings-username")).isEditable()
                assertThat(page.locator("#settings-password")).isEditable()
                assertThat(heading(page, "Email")).hasCount(0)
                assertThat(button(page, "Email me a password-change link")).hasCount(0)
                assertThat(button(page, "Delete")).isEnabled()
            }
            val updatedName = "Morgan Lee-Winterbourne Updated"
            page.locator("#settings-username").fill(updatedName)
            button(page, "Save").click()
            assertThat(heading(page, updatedName)).isVisible()
        }
    }

    @Test
    fun responsiveProfileEditor() = withPage("profile-editor") { _, page, _ ->
        loginAsRoot(page)
        button(page, "Settings").click()
        heading(page, "Edit profile").waitFor()
        val ownerId = page.locator(".content .pagehead .subline").innerText().removePrefix("#").toLong()
        button(page, "My Lists").click()

        // Supply the approved and pending addresses without enabling real mail delivery.
        page.route("**/api/email/enabled") { route ->
            route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("true"))
        }
        page.route("**/api/email/myEmail") { route ->
            route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(
                """{"userId":$ownerId,"email":"jamie@example.test","emailApproved":true,"pendingEmail":"jamie.new@example.test"}"""
            ))
        }
        page.route("**/api/auth/requestPasswordChangeEmail") { route ->
            route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("\"Sent\""))
        }

        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "profile-editor")
        Files.createDirectories(screenshots)
        val content = page.locator(".content")
        val settings = button(page, "Settings")
        val footerBack = button(page, "Back")
        val draft = page.locator("#settings-email")
        val username = page.locator("#settings-username")
        val profileCard = heading(page, "Profile").locator("..")
        val emailCard = heading(page, "Email").locator("..")
        val newWishlist = content.getByRole(
            AriaRole.BUTTON,
            Locator.GetByRoleOptions().setName("New Wishlist").setExact(true),
        ).first()

        for ((width, height) in listOf(320 to 800, 375 to 812, 1280 to 800)) {
            val compact = width <= 760
            page.setViewportSize(width, height)
            assertThat(newWishlist).isVisible()
            val wishlistLayout = content.locator(".content-inner").evaluate(
                "element => [getComputedStyle(element).padding, getComputedStyle(element).display, element.clientWidth]"
            )
            val more = button(page, "More")
            if (compact) more.click()
            settings.click()
            assertThat(username).isEditable()
            assertThat(button(page, "Email me a password-change link")).isEnabled()
            assertThat(button(page, "Resend verification")).isEnabled()
            assertThat(button(page, "Refresh email status")).isEnabled()
            assertThat(page.locator("#settings-email-saved")).hasValue("jamie@example.test")
            assertThat(page.locator("#settings-email-pending")).hasValue("jamie.new@example.test")
            assertThat(profileCard).hasCSS("padding", if (compact) "16px" else "24px")
            assertThat(profileCard).hasCSS("border-radius", "16px")
            val profile = profileCard.boundingBox()
            val email = emailCard.boundingBox()
            if (compact) {
                assertEquals(profile.x, email.x, 1.0)
                assertEquals(profile.width, email.width, 1.0)
                assertTrue(email.y >= profile.y + profile.height)
            } else {
                assertTrue(email.x >= profile.x + profile.width)
                assertEquals(profile.y, email.y, 1.0)
            }
            assertShellFits(page, width)
            capture(page, screenshots.resolve("editor-$width.png"))

            button(page, "Email me a password-change link").click()
            assertThat(page.getByText("Password-change email sent.")).isVisible()
            page.waitForResponse("**/api/email/myEmail") {
                button(page, "Refresh email status").click()
            }
            draft.fill("jamie.next@example.test")
            assertThat(button(page, "Save and send verification")).isEnabled()
            username.fill("Jamie")
            assertThat(button(page, "Save")).isEnabled()
            footerBack.scrollIntoViewIfNeeded()
            if (compact) {
                assertThat(footerBack.locator("..")).hasCSS("margin-top", "20px")
                assertThat(more).isInViewport()
                assertTrue(content.evaluate("element => element.scrollTop > 0") as Boolean)
                capture(page, screenshots.resolve("footer-$width.png"))
            }
            assertThat(button(page, "Save")).isInViewport()
            assertThat(button(page, "Delete")).isInViewport()
            footerBack.click()
            assertThat(page.getByText("Discard changes?")).isVisible()
            button(page, "Cancel").click()
            assertThat(draft).hasValue("jamie.next@example.test")
            assertThat(username).hasValue("Jamie")
            val myLists = button(page, if (compact) "Home" else "My Lists")
            myLists.click()
            assertThat(myLists).hasAttribute("aria-current", "page")
            assertThat(newWishlist).isVisible()
            assertThat(profileCard).hasCount(0)
            assertEquals(wishlistLayout, content.locator(".content-inner").evaluate(
                "element => [getComputedStyle(element).padding, getComputedStyle(element).display, element.clientWidth]"
            ))
            assertShellFits(page, width)
        }

        page.setViewportSize(375, 812)
        page.navigate("${fixture.baseUrl}/user/$ownerId")
        heading(page, "root").waitFor()
        button(page, "Edit").click()
        username.fill("Jamie")
        footerBack.click()
        assertThat(page.getByText("Discard changes?")).isVisible()
        button(page, "Confirm").click()
        assertThat(heading(page, "root")).isVisible()
    }

    /** Uploads an avatar for the signed-in directory fixture account and returns its profile ID. */
    private fun uploadDirectoryAvatar(page: Page): Long {
        button(page, "Settings").click()
        heading(page, "Edit profile").waitFor()
        val profileId = page.locator(".content .pagehead .subline").innerText().removePrefix("#").toLong()
        uploadAvatar(page)
        return profileId
    }

    /** Covers the compact auth sheet, including validation and keyboard use at short heights. */
    @Test
    fun compactAuthentication() {
        for (width in listOf(320, 375)) {
            withPage(
                "compact-auth-$width",
                hasTouch = true,
            ) { _, page, _ ->
                page.setViewportSize(
                    width,
                    700,
                )
                page.navigate(fixture.baseUrl)
                val topBar = page.locator(".topbar")
                val trigger = topBar.getByText("Log in")
                val dialog = page.getByRole(AriaRole.DIALOG)
                val username = dialog.locator("#auth-username")
                val password = dialog.locator("#auth-password")
                val email = dialog.locator("#auth-email")
                val cancel = dialog.getByText("Cancel")
                val submit = dialog.getByText("Submit")
                val registerTab = dialog.getByText(
                    "Register",
                    Locator.GetByTextOptions().setExact(true),
                )
                val createAccount = dialog.getByText("Create account")

                assertThat(trigger).isInViewport()
                assertThat(topBar.getByText("Register")).isHidden()
                trigger.focus()
                page.keyboard().press("Enter")
                assertThat(registerTab).isVisible()
                assertThat(username).isFocused()
                assertEquals(
                    700.0,
                    dialog.boundingBox().y + dialog.boundingBox().height,
                    1.0,
                )
                assertEquals(
                    width.toDouble(),
                    dialog.boundingBox().width,
                    1.0,
                )
                assertThat(submit).isDisabled()
                assertTrue(submit.boundingBox().y < cancel.boundingBox().y)
                assertEquals(
                    submit.boundingBox().width,
                    cancel.boundingBox().width,
                    1.0,
                )
                val screenshots = Path.of(
                    System.getProperty("browser.artifactsDir"),
                    "auth",
                )
                Files.createDirectories(screenshots)
                capture(
                    page,
                    screenshots.resolve("sign-in-$width.png"),
                )

                page.keyboard().press("Tab")
                assertThat(password).isFocused()
                page.keyboard().press("Escape")
                assertThat(dialog).isHidden()
                assertThat(trigger).isFocused()
                trigger.tap()
                assertThat(dialog).isVisible()
                page.touchscreen().tap(
                    width / 2.0,
                    20.0,
                )
                assertThat(dialog).isHidden()
                trigger.tap()
                cancel.tap()
                assertThat(dialog).isHidden()

                trigger.tap()
                registerTab.tap()
                val account = "sheet_${UUID.randomUUID().toString().take(8)}"
                username.fill(account)
                password.fill("BrowserTest!42")
                email.fill("invalid-email")
                assertThat(createAccount).isDisabled()
                email.press("Enter")
                assertThat(dialog).isVisible()
                capture(
                    page,
                    screenshots.resolve("registration-validation-$width.png"),
                )

                page.setViewportSize(
                    width,
                    350,
                )
                email.fill("$account@example.test")
                email.scrollIntoViewIfNeeded()
                assertThat(email).isInViewport()
                cancel.scrollIntoViewIfNeeded()
                assertThat(cancel).isInViewport()
                createAccount.scrollIntoViewIfNeeded()
                assertThat(createAccount).isInViewport()
                assertThat(createAccount).isEnabled()
                email.press("Enter")
                val logOut = topBar.getByText("Log out")
                assertThat(logOut).isVisible()
                assertThat(dialog).isHidden()
                logOut.click()
                assertThat(topBar.getByText("Register")).isHidden()

                trigger.click()
                username.fill(account)
                password.fill("BrowserTest!42")
                assertThat(submit).isEnabled()
                password.press("Enter")
                assertThat(logOut).isVisible()
                assertThat(dialog).isHidden()
                logOut.click()
                assertThat(trigger).isVisible()
            }
        }
    }

    /** Checks the desktop triggers, centered dialog, sign-in and sign-out against the live fixture. */
    @Test
    fun desktopAuthentication() = withPage("desktop-auth") { _, page, _ ->
        val account = register(page)
        val topBar = page.locator(".topbar")
        val logOut = topBar.getByText("Log out")
        logOut.click()
        val register = topBar.getByText(
            "Register",
            Locator.GetByTextOptions().setExact(true),
        )
        assertThat(register).isVisible()
        topBar.getByText("Log in").click()
        val dialog = page.getByRole(AriaRole.DIALOG)
        val bounds = dialog.boundingBox()
        assertEquals(
            page.viewportSize().height / 2.0,
            bounds.y + bounds.height / 2,
            1.0,
        )
        dialog.locator("#auth-username").fill(account)
        dialog.locator("#auth-password").fill("BrowserTest!42")
        dialog.getByText("Submit").click()
        assertThat(logOut).isVisible()
        logOut.click()
        assertThat(register).isVisible()
    }

    @Test @Order(3) fun responsiveShellKeepsNavigationAndScrolls() {
        val listTitle = "Weekend camping"
        lateinit var account: ResponsiveAccount
        withPage("responsive-shell", hasTouch = true, prepare = { page ->
            account = prepareResponsiveAccount(page, listTitle)
        }) { _, page, _ ->
            val requests = ActiveRequests(page)
            page.navigate(account.wishlistUrl, Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
            page.setViewportSize(760, 700)
            button(page, "More").waitFor()
            page.setViewportSize(761, 700)
            button(page, "More").waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN))
            heading(page, listTitle).waitFor()
            requests.waitForIdle()

            val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "responsive-shell")
            Files.createDirectories(screenshots)
            for (width in listOf(320, 375, 1280)) {
                val compact = width <= 760
                page.setViewportSize(width, 700)
                page.navigate(account.wishlistUrl, Page.NavigateOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                heading(page, listTitle).waitFor()
                requests.waitForIdle()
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
                    val more = button(page, "More")
                    more.focus()
                    page.keyboard().press("Enter")
                    assertThat(more).hasAttribute("aria-expanded", "true")
                    page.keyboard().press("Tab")
                    assertThat(button(page, "Settings")).isFocused()
                    page.keyboard().press("Escape")
                    assertThat(more).isFocused()
                    assertThat(button(page, "Settings")).isHidden()
                    more.tap()
                    more.tap()
                    assertThat(more).hasAttribute("aria-expanded", "false")
                    more.tap()
                    for (label in listOf("Home", "Browse", "Saved")) {
                        assertThat(button(page, label)).isInViewport()
                    }
                    assertThat(button(page, listTitle)).isVisible()
                    assertThat(button(page, "New list")).isVisible()
                    assertThat(page.locator("#sidebar-more .me")).isVisible()
                    assertThat(page.locator("#sidebar-more .navitem").getByText("Admin Panel")).hasCount(0)
                    heading(page, listTitle).tap()
                    assertThat(more).hasAttribute("aria-expanded", "false")
                    more.tap()
                    assertShellFits(page, width)
                    button(page, "Settings").tap()
                    assertThat(more).isFocused()
                    assertThat(more).hasAttribute("aria-expanded", "false")
                } else {
                    assertThat(button(page, "Admin Panel")).hasCount(0)
                    button(page, "Settings").click()
                    assertThat(button(page, "Settings")).hasAttribute("aria-current", "page")
                }
                heading(page, "Edit profile").waitFor()
                assertThat(page.locator(".crumbbar .crumb > a")).hasCount(0)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("settings-$width.png"))
                if (compact) {
                    button(page, "More").tap()
                    assertThat(button(page, "Settings")).hasAttribute("aria-current", "page")
                    capture(page, screenshots.resolve("more-$width.png"))
                    page.setViewportSize(761, 700)
                    assertThat(button(page, "More")).isHidden()
                    page.setViewportSize(width, 700)
                    assertThat(button(page, "More")).hasAttribute("aria-expanded", "false")
                }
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
                requests.waitForIdle()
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

    @Test @Order(4) fun rootSeesAdminControlAcrossWidths() = withPage(
        "root-navigation",
        trace = false,
        prepare = { page ->
            val requests = ActiveRequests(page)
            loginAsRoot(page)
            button(page, "Admin Panel").waitFor()
            button(page, "Settings").click()
            heading(page, "Edit profile").waitFor()
            uploadAvatar(page)
            requests.waitForIdle()
        }
    ) { _, page, _ ->
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "root-navigation")
        Files.createDirectories(screenshots)
        assertThat(button(page, "Admin Panel")).isEnabled()
        for (width in listOf(320, 375)) {
            page.setViewportSize(width, 700)
            button(page, "More").click()
            assertThat(button(page, "Admin Panel")).isInViewport()
            assertThat(button(page, "Admin Panel")).isEnabled()
            assertThat(button(page, "Settings")).isInViewport()
            assertThat(button(page, "Settings")).hasAttribute("aria-current", "page")
            capture(page, screenshots.resolve("root-more-$width.png"))
            button(page, "More").click()
        }
        page.setViewportSize(1280, 700)
        assertThat(button(page, "Admin Panel")).isEnabled()
    }

    /**
     * Enters user details through All Users and checks compact actions at 320 and 375 pixels
     * and the populated desktop layout at 1280 pixels.
     */
    @Test fun adminUserDetailUsesCompactRows() {
        val owner = "AlexandriaMontgomeryDelaCruz"
        val wishlist = "BackcountryEquipmentAndWinterCampingChecklist"
        withPage("admin-user-detail", prepare = { page ->
            val requests = ActiveRequests(page)
            register(page, owner)
            button(page, "Log out").first().click()
            button(page, "Log in").first().click()
            page.locator("#auth-username").fill("root")
            page.locator("#auth-password").fill(fixture.rootPassword())
            button(page, "Submit").click()
            button(page, "Admin Panel").waitFor()
            requests.waitForIdle()
        }) { _, page, _ ->
            val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "admin-user-detail")
            Files.createDirectories(screenshots)
            val content = page.locator(".content")
            val back = content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Back").setExact(true))
            val userRow = content.locator(".row").filter(Locator.FilterOptions().setHasText(owner))
            val wishlistRow = content.locator(".row").filter(Locator.FilterOptions().setHasText(wishlist))
            button(page, "Admin Panel").click()
            content.getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Users").setExact(true),
            ).click()
            assertThat(
                heading(
                    page,
                    "All Users",
                ),
            ).isVisible()
            val preselectedId = userRow.locator(".pill").innerText()
            userRow.click()
            assertThat(
                heading(
                    page,
                    owner,
                ),
            ).isVisible()
            for (width in listOf(320, 375)) {
                page.setViewportSize(width, 800)
                assertThat(content.getByText("No wishlists.", Locator.GetByTextOptions().setExact(true))).isVisible()
                val edit = button(page, "Edit")
                val add = button(page, "Add Wishlist")
                val usernameBox = heading(page, owner).boundingBox()
                val sectionBox = heading(page, "Wishlists").boundingBox()
                val addBox = add.boundingBox()
                assertTrue(back.boundingBox().y < usernameBox.y)
                assertTrue(edit.boundingBox().y < usernameBox.y)
                assertTrue(addBox.x > sectionBox.x && addBox.y < sectionBox.y + sectionBox.height)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("empty-$width.png"))

                edit.click()
                assertThat(heading(page, "Edit User")).isVisible()
                back.click()
                add.click()
                assertThat(heading(page, "New Wishlist")).isVisible()
                val ownerField = page.locator("#wl-owner")
                assertThat(ownerField).containsText(owner)
                assertThat(ownerField.locator("small")).hasText(preselectedId)
                if (width == 375) {
                    page.locator("#wl-title").fill(wishlist)
                    button(page, "Save").click()
                } else {
                    back.click()
                }
            }
            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(width, 800)
                assertThat(wishlistRow).isVisible()
                assertShellFits(page, width)
                if (width == 1280) {
                    assertTrue(button(page, "Edit").boundingBox().x > heading(page, owner).boundingBox().x)
                } else {
                    val label = wishlistRow.getByText(wishlist, Locator.GetByTextOptions().setExact(true))
                    val id = wishlistRow.locator(".pill")
                    assertTrue(label.boundingBox().x + label.boundingBox().width <= id.boundingBox().x)
                }
                capture(page, screenshots.resolve("populated-$width.png"))
                wishlistRow.click()
                assertThat(heading(page, wishlist)).isVisible()
                back.click()
                assertThat(heading(page, owner)).isVisible()
                back.click()
                assertThat(
                    heading(
                        page,
                        "All Users",
                    ),
                ).isVisible()
                userRow.click()
                assertThat(
                    heading(
                        page,
                        owner,
                    ),
                ).isVisible()
            }
        }
    }

    /** Checks admin saves and discard on another user's list, including reopened prices at numeric limits. */
    @Test
    fun responsiveAdminWishlistItemEditor() {
        val wishlist = "Trail equipment"
        withPage(
            "admin-item-editor",
            trace = false,
            prepare = {
                page ->
                val requests = ActiveRequests(page)
                register(page)
                button(
                    page,
                    "My Lists",
                ).click()
                button(
                    page,
                    "New Wishlist",
                ).first().click()
                page.locator("#wl-title").fill(wishlist)
                page.locator("#wl-default-units").fill("USD")
                button(
                    page,
                    "Save",
                ).click()
                page.locator(".content .listcard").getByText(wishlist).waitFor()
                button(
                    page,
                    "Log out",
                ).first().click()
                button(
                    page,
                    "Log in",
                ).first().waitFor()
                requests.waitForIdle()
                loginAsRoot(page)
                button(
                    page,
                    "Admin Panel",
                ).waitFor()
                requests.waitForIdle()
            },
        ) {
            _, page, _ ->
            val screenshots = Files.createDirectories(
                Path.of(
                    System.getProperty("browser.artifactsDir"),
                    "admin-item-editor",
                ),
            )
            val content = page.locator(".content")
            fun action(name: String) = content.getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName(name).setExact(true),
            )

            button(
                page,
                "Admin Panel",
            ).click()
            action("Wishlists").click()
            content.locator(".adminWishlistRow").filter(
                Locator.FilterOptions().setHasText(wishlist),
            ).click()
            val add = action("Add Item")
            add.waitFor()

            val title = page.locator("#item-title")
            val description = page.locator("#item-description")
            val price = page.locator("#item-price")
            val units = page.locator("#item-units")
            val back = action("Back")
            val save = action("Save")
            val fields = listOf(
                title,
                description,
                price,
                units,
            )
            val camera = "Trail camera with solar panel"
            val details = "Forest green, with a 128 GB card and a spare strap. Please check that the kit includes a tree mount."
            val writes = mutableListOf<Route>()
            page.route("**/api/admin/wishlistItems/**") {
                route ->
                if (route.request().method() == "GET") route.resume() else writes.add(route)
            }

            fun enterCamera() {
                title.fill(camera)
                description.fill(details)
                price.fill("1249.95")
                units.fill("CAD")
            }

            fun snapshot(name: String) {
                assertShellFits(
                    page,
                    page.viewportSize().width,
                )
                capture(
                    page,
                    screenshots.resolve("$name.png"),
                )
            }

            fun saveItem(
                path: String,
                keyboard: Boolean = false,
            ): String {
                if (keyboard) save.press("Enter") else save.click()
                page.waitForCondition(
                    {
                        writes.isNotEmpty()
                    },
                )
                val write = writes.single()
                val request = write.request()
                assertEquals(
                    "${fixture.baseUrl}/api/admin/wishlistItems/$path",
                    request.url(),
                )
                assertEquals(
                    if (path == "create") "POST" else "PUT",
                    request.method(),
                )
                for (control in fields + save) assertThat(control).isDisabled()
                write.resume()
                add.waitFor()
                val response = checkNotNull(request.response())
                assertTrue(response.ok())
                assertEquals(
                    1,
                    writes.size,
                )
                writes.clear()
                return page.evaluate(
                    "body => String(JSON.parse(body).id)",
                    response.text(),
                ) as String
            }

            fun reopen(
                name: String,
                notes: String,
                amount: String,
                currency: String,
            ) {
                content.locator(".row").filter(
                    Locator.FilterOptions().setHasText(name),
                ).getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Edit").setExact(true),
                ).click()
                assertThat(
                    heading(
                        page,
                        "Edit Item",
                    ),
                ).isVisible()
                assertThat(title).hasValue(name)
                assertThat(description).hasValue(notes)
                assertThat(price).hasValue(amount)
                assertThat(units).hasValue(currency)
                assertThat(save).isEnabled()
            }

            fun checkDiscard(width: Int) {
                back.click()
                assertThat(content.getByText("Unsaved changes will be lost.")).isVisible()
                snapshot("discard-$width-${page.viewportSize().height}")
                action("Cancel").click()
                assertThat(title).hasValue(camera)
                assertThat(description).hasValue(details)
                assertThat(price).hasValue("1249.95")
                assertThat(units).hasValue("CAD")
                back.click()
                action("Confirm").click()
                add.waitFor()
                assertTrue(writes.isEmpty())
            }

            for (width in listOf(
                320,
                375,
                1280,
            )) {
                page.setViewportSize(
                    width,
                    800,
                )
                add.click()
                assertThat(
                    heading(
                        page,
                        "New Item",
                    ),
                ).isVisible()
                assertThat(save).isDisabled()
                snapshot("create-$width")
                title.fill("   ")
                assertThat(save).isDisabled()
                enterCamera()
                checkDiscard(width)

                add.click()
                assertThat(title).hasValue("")
                enterCamera()
                save.click()
                page.waitForCondition {
                    writes.isNotEmpty()
                }
                writes.single().fulfill(Route.FulfillOptions().setStatus(300))
                writes.clear()
                assertThat(page.getByRole(AriaRole.ALERT)).containsText("Could not save. Please try again.")
                assertThat(page.getByRole(AriaRole.ALERT)).isInViewport()
                assertThat(title).hasValue(camera)
                assertThat(save).isEnabled()
                snapshot("save-failed-$width")
                val id = saveItem("create")
                reopen(
                    camera,
                    details,
                    "1249.95",
                    "CAD",
                )
                price.focus()
                snapshot("edit-$width")

                val updated = "Tripod $width"
                if (width <= 375) {
                    page.setViewportSize(
                        width,
                        400,
                    )
                    assertAdminItemDock(page)
                    snapshot("short-$width")
                }
                title.fill(updated)
                description.fill("Foldable")
                price.fill("32.75")
                units.fill("USD")
                failEditOnce(
                    page,
                    "/api/admin/wishlistItems/update/$id",
                    title,
                    updated,
                    save,
                )
                assertTrue(writes.isEmpty())
                assertEquals(
                    id,
                    saveItem(
                        "update/$id",
                        keyboard = true,
                    ),
                )
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                fun reopenTripod(expectedPrice: String = "32.75") = reopen(
                    updated,
                    "Foldable",
                    expectedPrice,
                    "USD",
                )

                reopenTripod()
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                enterCamera()
                if (width == 1280) {
                    for (resized in listOf(
                        760,
                        761,
                        1600,
                        width,
                    )) {
                        page.setViewportSize(
                            resized,
                            800,
                        )
                        assertThat(title).hasValue(camera)
                        assertThat(price).hasValue("1249.95")
                        assertThat(back).hasCount(1)
                        assertThat(save).hasCount(1)
                        if (resized == 760) {
                            assertAdminItemDock(page)
                        } else {
                            assertEquals(
                                title.boundingBox().x,
                                back.boundingBox().x,
                            )
                            assertEquals(
                                price.boundingBox().y,
                                units.boundingBox().y,
                            )
                        }
                        snapshot("resize-$resized")
                    }
                }
                checkDiscard(width)
                reopenTripod()
                if (width == 320) {
                    for ((input, expected) in listOf(
                        "0." + "0".repeat(63) + "1" to "0",
                        "2147483648" to "2147483647",
                    )) {
                        price.fill(input)
                        assertEquals(
                            id,
                            saveItem("update/$id"),
                        )
                        reopenTripod(expected)
                    }
                }
                back.click()
                add.waitFor()
                assertTrue(writes.isEmpty())
            }
        }
    }

    /** Checks keyboard order and ensures the final field can scroll fully above the compact actions. */
    private fun assertAdminItemDock(page: Page) {
        val controls = page.locator(".content .formactions button")
        assertThat(controls).hasCount(2)
        val dockTop = controls.first().boundingBox().y
        page.locator("#item-title").focus()
        for (control in listOf(
            page.locator("#item-description"),
            page.locator("#item-price"),
            page.locator("#item-units"),
            controls.first(),
            controls.last(),
        )) {
            page.keyboard().press("Tab")
            assertThat(control).isFocused()
        }
        assertEquals(
            dockTop,
            controls.first().boundingBox().y,
        )
        assertTrue(
            page.evaluate(
                """() => {
                    const box = selector => document.querySelector(selector).getBoundingClientRect();
                    const price = box('#item-price');
                    const units = box('#item-units');
                    const actions = box('.content .formactions');
                    return price.bottom < units.top && units.top >= box('.content').top &&
                        units.bottom <= actions.top && actions.bottom <= box('.sidebar').top &&
                        actions.left >= 0 && actions.right <= innerWidth;
                }""",
            ) as Boolean,
        )
    }

    /** Exercises responsive admin navigation, wishlist states, selection, and creation. */
    @Test @Order(6)
    fun responsiveAdminDashboard() {
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "admin-dashboard")
        Files.createDirectories(screenshots)
        var recentUsername = ""
        withPage("admin-dashboard-regular-user") { _, page, _ ->
            recentUsername = register(page)
            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(width, 800)
                if (width < 1280) button(page, "More").click()
                assertThat(button(page, "Admin Panel")).hasCount(0)
                if (width < 1280) button(page, "More").click()
            }
        }

        for (width in listOf(320, 375, 1280)) {
            val compact = width < 1280
            withPage("admin-dashboard-$width", trace = false, prepare = { page ->
                val requests = ActiveRequests(page)
                loginAsRoot(page)
                button(page, "Admin Panel").waitFor()
                requests.waitForIdle()
            }) { _, page, errors ->
                val requests = ActiveRequests(page)
                fun assertRequestsSettled(stage: String) {
                    requests.waitForIdle()
                    assertTrue(errors.unexpectedErrors().isEmpty(), "$width px $stage: ${errors.unexpectedErrors()}")
                }
                val pendingUsers = mutableListOf<Route>()
                val pendingEmail = mutableListOf<Route>()
                var holdUsers = compact
                page.route("**/api/admin/users/getAll") { route ->
                    if (holdUsers) pendingUsers.add(route) else route.resume()
                }
                if (compact) {
                    page.route("**/api/email/enabled") {
                        it.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("true"))
                    }
                    page.route("**/api/email/sendTest") { pendingEmail.add(it) }
                }
                page.setViewportSize(width, 800)
                fun openAdminDashboard() {
                    if (compact) button(page, "More").click()
                    button(page, "Admin Panel").click()
                }
                openAdminDashboard()
                val recentHeading = page.getByRole(
                    AriaRole.HEADING,
                    Page.GetByRoleOptions().setName("Recent users").setExact(true),
                )
                val recent = page.locator("section").filter(Locator.FilterOptions().setHas(recentHeading))
                val recentUser = recent.getByRole(AriaRole.BUTTON).filter(
                    Locator.FilterOptions().setHasText(recentUsername),
                )
                if (compact) {
                    page.waitForCondition { pendingUsers.isNotEmpty() }
                    assertThat(recent.getByText("Loading...")).isVisible()
                    capture(page, screenshots.resolve("loading-$width.png"))
                    holdUsers = false
                    pendingUsers.forEach {
                        it.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("{}"))
                    }
                    assertThat(recent.getByText("Could not load registered users.")).isVisible()
                    capture(page, screenshots.resolve("retry-$width.png"))
                    button(page, "Retry").click()
                }
                assertThat(recentUser).isVisible()
                assertRequestsSettled("dashboard loaded")
                assertTrue(recent.getByRole(AriaRole.BUTTON).count() <= 5)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("dashboard-$width.png"))

                val dashboard = page.locator(".content")
                fun dashboardButton(name: String) =
                    dashboard.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true))

                val users = dashboardButton("Users")
                val wishlists = dashboardButton("Wishlists")
                if (compact) {
                    val usersBounds = users.boundingBox()
                    val wishlistsBounds = wishlists.boundingBox()
                    assertEquals(usersBounds.y, wishlistsBounds.y, 1.0)
                    assertEquals(usersBounds.width, wishlistsBounds.width, 1.0)
                    assertTrue(usersBounds.height >= 44 && wishlistsBounds.height >= 44)
                }
                users.click()
                assertThat(heading(page, "All Users")).isVisible()
                assertRequestsSettled("users management")
                openAdminDashboard()
                assertThat(recentUser).isVisible()
                assertRequestsSettled("returned from users management")
                val pendingWishlists = mutableListOf<Route>()
                var holdWishlists = true
                page.route("**/api/admin/wishlists/getAll") {
                    route ->
                    if (holdWishlists) pendingWishlists.add(route) else route.resume()
                }
                wishlists.click()
                assertThat(
                    heading(
                        page,
                        "All Wishlists",
                    ),
                ).isVisible()
                page.waitForCondition {
                    pendingWishlists.isNotEmpty()
                }
                assertThat(page.getByText("Loading...")).isVisible()
                capture(
                    page,
                    screenshots.resolve("wishlists-loading-$width.png"),
                )
                holdWishlists = false
                pendingWishlists.forEach {
                    it.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("[]"))
                }
                assertThat(page.getByText("No wishlists found.")).isVisible()
                capture(
                    page,
                    screenshots.resolve("wishlists-empty-$width.png"),
                )
                page.unroute("**/api/admin/wishlists/getAll")
                button(
                    page,
                    "Add Wishlist",
                ).click()
                assertThat(
                    heading(
                        page,
                        "New Wishlist",
                    ),
                ).isVisible()
                button(
                    page,
                    "Back",
                ).click()
                assertThat(
                    heading(
                        page,
                        "All Wishlists",
                    ),
                ).isVisible()

                fun createWishlist(
                    title: String,
                    ownerIndex: Int,
                ): String {
                    button(
                        page,
                        "Add Wishlist",
                    ).click()
                    assertThat(
                        heading(
                            page,
                            "New Wishlist",
                        ),
                    ).isVisible()
                    page.locator("#wl-owner").click()
                    val owner = ownerChoices(page).nth(ownerIndex)
                    val ownerId = owner.locator("small").innerText().removePrefix("#")
                    owner.click()
                    assertThat(page.locator("#wl-owner small")).hasText("#$ownerId")
                    val titleField = page.locator("#wl-title")
                    titleField.fill(title)
                    assertThat(titleField).hasValue(title)
                    val save = button(
                        page,
                        "Save",
                    )
                    assertThat(save).isEnabled()
                    save.click()
                    assertThat(
                        heading(
                            page,
                            "All Wishlists",
                        ),
                    ).isVisible()
                    val created = page.locator(".adminWishlistRow").filter(Locator.FilterOptions().setHasText(title))
                    assertThat(created).isVisible()
                    assertThat(created).containsText("user #$ownerId")
                    return ownerId
                }

                val wishlistTitle = "SummerRoadTripEssentials2027LongWishlist$width"
                val multiwordTitle = "Books puzzles and art supplies for the after school club $width"
                val ownerId = createWishlist(
                    wishlistTitle,
                    1,
                )
                val otherOwnerId = createWishlist(
                    multiwordTitle,
                    2,
                )
                assertTrue(ownerId != otherOwnerId)
                val row = page.locator(".adminWishlistRow").filter(Locator.FilterOptions().setHasText(wishlistTitle))
                val multiwordRow = page.locator(".adminWishlistRow").filter(Locator.FilterOptions().setHasText(multiwordTitle))

                if (compact) {
                    val titleBounds = heading(
                        page,
                        "All Wishlists",
                    ).boundingBox()
                    val actionBounds = button(
                        page,
                        "Add Wishlist",
                    ).boundingBox()
                    assertTrue(titleBounds.x + titleBounds.width <= actionBounds.x)
                    assertTrue(actionBounds.height >= 44)
                }

                for (wishlistRow in listOf(
                        row,
                        multiwordRow,
                    )) {
                    val rowBounds = wishlistRow.boundingBox()
                    val textBounds = wishlistRow.locator(".rmain").boundingBox()
                    val pillBounds = wishlistRow.locator(".pill").boundingBox()
                    assertTrue(rowBounds.height >= 52)
                    assertTrue(textBounds.x + textBounds.width <= pillBounds.x)
                    assertTrue(pillBounds.x + pillBounds.width <= rowBounds.x + rowBounds.width)
                    assertEquals(
                        true,
                        wishlistRow.locator(".rmain").evaluate("element => element.scrollWidth <= element.clientWidth"),
                    )
                }

                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("wishlists-populated-$width.png"),
                )
                row.scrollIntoViewIfNeeded()
                val bounds = row.boundingBox()
                page.mouse().move(
                    bounds.x + bounds.width / 2,
                    bounds.y + bounds.height / 2,
                )
                page.mouse().down()
                capture(
                    page,
                    screenshots.resolve("wishlists-pressed-$width.png"),
                )
                page.mouse().up()
                assertThat(
                    heading(
                        page,
                        wishlistTitle,
                    ),
                ).isVisible()
                button(
                    page,
                    "Back",
                ).click()
                assertThat(row).isVisible()
                assertRequestsSettled("returned from wishlist detail")
                val addWishlist = dashboardButton("Add Wishlist")
                addWishlist.focus()
                assertThat(addWishlist).isFocused()
                page.keyboard().press("Tab")
                assertThat(page.locator(".adminWishlistRow").first()).isFocused()
                multiwordRow.focus()
                assertThat(multiwordRow).isFocused()
                multiwordRow.press("Enter")
                assertThat(
                    heading(
                        page,
                        multiwordTitle,
                    ),
                ).isVisible()
                button(
                    page,
                    "Back",
                ).click()
                assertThat(multiwordRow).isVisible()
                assertRequestsSettled("wishlist management")
                openAdminDashboard()
                assertThat(recentUser).isVisible()
                assertRequestsSettled("returned from wishlist management")
                recentUser.press("Enter")
                assertThat(heading(page, recentUsername)).isVisible()
                assertRequestsSettled("user detail")
                dashboardButton("Back").click()
                assertThat(recentUser).isVisible()
                assertRequestsSettled("returned from user detail")

                val recipient = page.getByLabel("SMTP test recipient")
                if (compact) {
                    assertThat(button(page, "Send")).isDisabled()
                    recipient.fill("invalid")
                    assertThat(page.getByText("Invalid email address.")).isVisible()
                    assertThat(button(page, "Send")).isDisabled()
                    recipient.fill("dashboard@example.test")
                    button(page, "Send").click()
                    assertThat(button(page, "Sending...")).isDisabled()
                    assertThat(recipient).isDisabled()
                    page.waitForCondition { pendingEmail.isNotEmpty() }
                    pendingEmail.removeAt(0).fulfill(Route.FulfillOptions().setStatus(204))
                    assertThat(page.getByText("Test email sent.")).isVisible()
                    assertShellFits(page, width)
                    capture(page, screenshots.resolve("email-sent-$width.png"))
                    button(page, "Send").click()
                    page.waitForCondition { pendingEmail.isNotEmpty() }
                    pendingEmail.removeAt(0).fulfill(Route.FulfillOptions().setStatus(304))
                    assertThat(page.getByText("Failed to send test email.")).isVisible()
                    assertThat(button(page, "Send")).isEnabled()
                } else {
                    assertThat(page.getByText("SMTP email delivery is not configured.")).isVisible()
                    assertThat(recipient).hasCount(0)
                }
            }
        }
    }

    @Test
    fun responsiveAdminUsersList() {
        val longUsername = "AlexandriaChristopherMontgomeryLongUsernameForTesting"
        val user = """{"id":9876,"username":"$longUsername","email":null}"""
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "admin-users")
        Files.createDirectories(screenshots)
        for (width in listOf(320, 375, 1280)) {
            withPage("admin-users-$width", prepare = { page ->
                val requests = ActiveRequests(page)
                loginAsRoot(page)
                button(page, "Admin Panel").waitFor()
                requests.waitForIdle()
            }) { _, page, _ ->
                val requests = ActiveRequests(page)
                page.setViewportSize(width, 800)
                if (width < 760) button(page, "More").click()
                button(page, "Admin Panel").click()
                heading(page, "Admin Panel").waitFor()
                requests.waitForIdle()
                val pending = mutableListOf<Route>()
                var usersBody: String? = null
                page.route("**/api/admin/users/getAll") { route ->
                    val body = usersBody
                    if (body == null) {
                        pending.add(route)
                    } else {
                        route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(body))
                    }
                }
                page.route("**/api/admin/users/getById/9876") { route ->
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(user))
                }
                val content = page.locator(".content")
                content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Users").setExact(true)).click()
                assertThat(heading(page, "All Users")).isVisible()
                val addUser = button(page, "Add User")
                assertThat(content.getByText("Loading...", Locator.GetByTextOptions().setExact(true))).isVisible()
                assertThat(addUser).isInViewport()
                if (width < 760) capture(page, screenshots.resolve("loading-$width.png"))

                usersBody = "[]"
                pending.forEach { route ->
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("[]"))
                }
                assertThat(content.getByText("No users found.")).isVisible()
                assertThat(addUser).isInViewport()
                if (width < 760) capture(page, screenshots.resolve("empty-$width.png"))

                addUser.click()
                assertThat(heading(page, "New User")).isVisible()
                usersBody = """[$user,{"id":9877,"username":"Morgan","email":null}]"""
                content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Back").setExact(true)).click()
                val name = content.getByText(longUsername, Locator.GetByTextOptions().setExact(true))
                val badge = content.getByText("#9876", Locator.GetByTextOptions().setExact(true))
                val shortBadge = content.getByText("#9877", Locator.GetByTextOptions().setExact(true))
                assertThat(name).isVisible()
                if (width < 760) {
                    assertTrue(name.evaluate("(element) => element.getClientRects().length > 1") as Boolean)
                }
                assertThat(badge).isInViewport()
                assertThat(shortBadge).isInViewport()
                val badgeBounds = badge.boundingBox()
                val shortBadgeBounds = shortBadge.boundingBox()
                assertEquals(shortBadgeBounds.x + shortBadgeBounds.width, badgeBounds.x + badgeBounds.width, 0.5)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("users-$width.png"))
                name.click()
                assertThat(heading(page, longUsername)).isVisible()
            }
        }
    }

    /** Exercises admin wishlist detail actions against isolated synthetic records at each supported width. */
    @Test
    fun responsiveAdminWishlistDetail() {
        val title = "Camping equipment"
        val longItem = "An exceptionally long waterproof backpack for extended mountain camping trips"
        val wishlist = """{"id":5101,"userId":6101,"title":"$title","defaultPriceUnits":"USD"}"""
        val first = """{"id":7101,"wishlistId":5101,"title":"$longItem","amount":1,"approximatePrice":{"integerPart":49,"decimalPart":5,"negative":false},"priceUnits":"USD","links":[],"description":"","priority":50,"imageIds":[]}"""
        val sibling = """{"id":7102,"wishlistId":5101,"title":"Sleeping bag","amount":1,"approximatePrice":null,"priceUnits":"","links":[],"description":"","priority":0,"imageIds":[]}"""
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "admin-wishlist-detail",
        )
        Files.createDirectories(screenshots)
        for (width in listOf(
            320,
            375,
            1280,
        )) {
            withPage(
                "admin-wishlist-detail-$width",
                prepare = { page ->
                    val requests = ActiveRequests(page)
                    page.navigate(fixture.baseUrl)
                    button(
                        page,
                        "Log in",
                    ).first().click()
                    page.locator("#auth-username").fill("root")
                    page.locator("#auth-password").fill(fixture.rootPassword())
                    button(
                        page,
                        "Submit",
                    ).click()
                    button(
                        page,
                        "Admin Panel",
                    ).waitFor()
                    requests.waitForIdle()
                },
            ) { _, page, _ ->
                page.setViewportSize(
                    width,
                    800,
                )
                var items = "[]"
                val deletedIds = mutableListOf<String>()
                val listIds = mutableListOf<String>()
                val pendingLists = mutableListOf<Route>()
                val pendingDeletes = mutableListOf<Route>()
                var holdInitialList = width < 760
                var createdBody = ""
                var wishlistBody = wishlist
                var wishlistUpdateId = ""
                var wishlistUpdateBody = ""
                var itemUpdateId = ""
                var itemUpdateBody = ""
                fun json(
                    route: Route,
                    body: String,
                ) {
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(body))
                }
                page.route("**/api/admin/wishlists/getAll") { route ->
                    json(
                        route,
                        "[$wishlistBody]",
                    )
                }
                page.route("**/api/admin/wishlists/getById/5101") { route ->
                    json(
                        route,
                        wishlistBody,
                    )
                }
                page.route("**/api/admin/wishlists/getByUserId/6101") { route ->
                    json(
                        route,
                        "[$wishlistBody]",
                    )
                }
                page.route("**/api/admin/users/getAll") { route ->
                    json(
                        route,
                        """[{"id":6101,"username":"Synthetic owner","email":null}]""",
                    )
                }
                page.route("**/api/admin/users/getById/6101") { route ->
                    json(
                        route,
                        """{"id":6101,"username":"Synthetic owner","email":null}""",
                    )
                }
                page.route("**/api/admin/wishlistItems/getByWishlistId/5101") { route ->
                    listIds.add(route.request().url().substringAfterLast("/"))
                    if (holdInitialList) {
                        pendingLists.add(route)
                    } else {
                        json(
                            route,
                            items,
                        )
                    }
                }
                page.route("**/api/admin/wishlists/update/*") { route ->
                    wishlistUpdateId = route.request().url().substringAfterLast("/")
                    wishlistUpdateBody = route.request().postData()
                    wishlistBody = wishlist.replace(
                        title,
                        "Updated camping equipment",
                    )
                    route.fulfill(Route.FulfillOptions().setStatus(200))
                }
                page.route("**/api/admin/wishlistItems/update/*") { route ->
                    itemUpdateId = route.request().url().substringAfterLast("/")
                    itemUpdateBody = route.request().postData()
                    val updatedItem = first.replace(
                        longItem,
                        "Updated backpack",
                    )
                    items = "[$updatedItem,$sibling]"
                    route.fulfill(Route.FulfillOptions().setStatus(200))
                }
                page.route("**/api/admin/wishlistItems/delete/*") { route ->
                    deletedIds.add(route.request().url().substringAfterLast("/"))
                    if (deletedIds.size == 1) {
                        pendingDeletes.add(route)
                    } else {
                        items = "[$sibling]"
                        route.fulfill(Route.FulfillOptions().setStatus(200))
                    }
                }
                page.route("**/api/admin/wishlistItems/create") { route ->
                    createdBody = route.request().postData()
                    items = "[$first]"
                    json(
                        route,
                        first,
                    )
                }
                if (width < 760) button(
                    page,
                    "More",
                ).click()
                button(
                    page,
                    "Admin Panel",
                ).click()
                heading(
                    page,
                    "Admin Panel",
                ).waitFor()
                val content = page.locator(".content")
                fun contentButton(name: String) =
                    content.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName(name).setExact(true),
                    )
                if (width == 375) {
                    content.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Users").setExact(true),
                    ).click()
                    heading(
                        page,
                        "All Users",
                    ).waitFor()
                    content.getByText(
                        "Synthetic owner",
                        Locator.GetByTextOptions().setExact(true),
                    ).click()
                    heading(
                        page,
                        "Synthetic owner",
                    ).waitFor()
                } else {
                    content.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Wishlists").setExact(true),
                    ).click()
                    heading(
                        page,
                        "All Wishlists",
                    ).waitFor()
                }
                content.getByText(
                    title,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                heading(
                    page,
                    title,
                ).waitFor()
                if (width < 760) {
                    page.waitForCondition {
                        pendingLists.isNotEmpty()
                    }
                    assertThat(content.getByText("Loading...")).isVisible()
                    assertThat(content.getByText("No items.")).hasCount(0)
                    assertThat(contentButton("Add Item")).hasCount(0)
                    assertThat(contentButton("Delete")).hasCount(0)
                    capture(
                        page,
                        screenshots.resolve("loading-$width.png"),
                    )
                    holdInitialList = false
                    while (pendingLists.isNotEmpty()) {
                        json(
                            pendingLists.removeAt(0),
                            items,
                        )
                    }
                    assertThat(content.getByText("Loading...")).hasCount(0)
                }
                assertThat(content.getByText("No items.")).isVisible()
                assertThat(content.getByText("user #6101")).isVisible()
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("empty-$width.png"),
                )

                button(
                    page,
                    "Add Item",
                ).click()
                assertThat(
                    heading(
                        page,
                        "New Item",
                    ),
                ).isVisible()
                assertThat(page.locator("#item-title")).hasValue("")
                page.locator("#item-title").fill(longItem)
                contentButton("Save").click()
                assertThat(
                    content.getByText(
                        longItem,
                        Locator.GetByTextOptions().setExact(true),
                    ),
                ).isVisible()
                assertTrue(
                    createdBody.contains("\"wishlistId\":5101"),
                    "New item must target the current wishlist",
                )

                items = "[$first,$sibling]"
                contentButton("Back").click()
                heading(
                    page,
                    if (width == 375) "Synthetic owner" else "All Wishlists",
                ).waitFor()
                content.getByText(
                    title,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                val firstRow = content.locator(".row").filter(Locator.FilterOptions().setHasText(longItem))
                val siblingRow = content.locator(".row").filter(Locator.FilterOptions().setHasText("Sleeping bag"))
                assertThat(firstRow).isVisible()
                assertThat(siblingRow).isVisible()
                assertThat(firstRow.getByText("49.5 USD")).isVisible()
                assertThat(
                    firstRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Edit").setExact(true),
                    ),
                ).isVisible()
                assertThat(
                    firstRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Delete").setExact(true),
                    ),
                ).isVisible()
                if (width < 760) {
                    val itemTitle = firstRow.locator("h3")
                    val edit = firstRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Edit").setExact(true),
                    )
                    val delete = firstRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Delete").setExact(true),
                    )
                    assertTrue(
                        itemTitle.boundingBox().let {
                            it.y + it.height
                        } <= edit.boundingBox().y,
                    )
                    assertTrue(
                        itemTitle.evaluate("""el => {
                        const range = document.createRange();
                        range.selectNodeContents(el);
                        return range.getClientRects().length > 1;
                    }""") as Boolean,
                    )
                    assertTrue(
                        firstRow.evaluate("""row => [row, ...row.querySelectorAll("*")].every(
                        el => el.scrollWidth <= el.clientWidth + 1
                    )""") as Boolean,
                    )
                    edit.focus()
                    assertThat(edit).isFocused()
                    page.keyboard().press("Tab")
                    assertThat(delete).isFocused()
                }
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("populated-$width.png"),
                )

                content.locator(".pagehead").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Edit Wishlist").setExact(true),
                ).click()
                assertThat(
                    heading(
                        page,
                        "Edit Wishlist",
                    ),
                ).isVisible()
                assertThat(page.locator("#wl-title")).hasValue(title)
                page.locator("#wl-title").fill("Updated camping equipment")
                contentButton("Save").click()
                assertThat(
                    heading(
                        page,
                        "Updated camping equipment",
                    ),
                ).isVisible()
                assertEquals(
                    "5101",
                    wishlistUpdateId,
                )
                assertTrue(wishlistUpdateBody.contains("\"title\":\"Updated camping equipment\""))
                assertThat(firstRow).isVisible()
                firstRow.getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Edit").setExact(true),
                ).click()
                assertThat(
                    heading(
                        page,
                        "Edit Item",
                    ),
                ).isVisible()
                assertThat(page.locator("#item-title")).hasValue(longItem)
                page.locator("#item-title").fill("Updated backpack")
                contentButton("Save").click()
                val updatedRow = content.locator(".row").filter(Locator.FilterOptions().setHasText("Updated backpack"))
                assertThat(updatedRow).isVisible()
                assertEquals(
                    "7101",
                    itemUpdateId,
                )
                assertTrue(itemUpdateBody.contains("\"title\":\"Updated backpack\""))
                assertTrue(itemUpdateBody.contains("\"wishlistId\":5101"))
                val listsBeforeDelete = listIds.size
                updatedRow.getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Delete").setExact(true),
                ).click()
                page.waitForCondition {
                    pendingDeletes.isNotEmpty()
                }
                assertThat(content.getByText("Loading...")).isVisible()
                assertThat(contentButton("Add Item")).hasCount(0)
                assertThat(contentButton("Delete")).hasCount(0)
                assertThat(content.getByText("No items.")).hasCount(0)
                if (width < 760) {
                    capture(
                        page,
                        screenshots.resolve("delete-loading-$width.png"),
                    )
                }
                pendingDeletes.removeAt(0).fulfill(Route.FulfillOptions().setStatus(300))
                page.waitForCondition {
                    listIds.size > listsBeforeDelete
                }
                assertThat(content.getByText("Loading...")).hasCount(0)
                assertThat(updatedRow).isVisible()
                assertThat(siblingRow).isVisible()
                assertThat(
                    updatedRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Edit").setExact(true),
                    ),
                ).isVisible()
                assertThat(
                    updatedRow.getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName("Delete").setExact(true),
                    ),
                ).isVisible()
                assertEquals(
                    "5101",
                    listIds.last(),
                )
                val listsBeforeRetry = listIds.size
                updatedRow.getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Delete").setExact(true),
                ).click()
                page.waitForCondition {
                    listIds.size > listsBeforeRetry
                }
                assertThat(updatedRow).hasCount(0)
                assertThat(siblingRow).isVisible()
                assertEquals(
                    listOf(
                        "7101",
                        "7101",
                    ),
                    deletedIds,
                )
                assertEquals(
                    "5101",
                    listIds.last(),
                )
                contentButton("Back").click()
                assertThat(
                    heading(
                        page,
                        if (width == 375) "Synthetic owner" else "All Wishlists",
                    ),
                ).isVisible()
            }
        }
    }

    /** Finds an exactly named button in the editor journey. */
    private fun Page.editorButton(name: String) = button(
        this,
        name,
    )

    /** Finds an exactly named heading in the editor journey. */
    private fun Page.editorHeading(name: String) = heading(
        this,
        name,
    )

    /** Covers the real admin user mutations and responsive action placement with disposable users. */
    @Test
    fun responsiveAdminUserEditor() {
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "admin-user-editor",
        )
        Files.createDirectories(screenshots)
        for (width in listOf(
            320,
            375,
            1280,
        )) {
            withPage(
                "admin-user-editor-$width",
                trace = false,
                prepare = {
                    page ->
                    page.navigate(fixture.baseUrl)
                    page.editorButton("Log in").first().click()
                    page.locator("#auth-username").fill("root")
                    page.locator("#auth-password").fill(fixture.rootPassword())
                    page.editorButton("Submit").click()
                    page.editorButton("Admin Panel").waitFor()
                },
            ) {
                _, page, _ ->
                val name = "editor_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val renamed = "${name}_edited"
                page.setViewportSize(
                    width,
                    800,
                )
                if (width <= 760) {
                    page.editorButton("More").click()
                }
                page.editorButton("Admin Panel").click()
                page.editorHeading("Admin Panel").waitFor()
                page.locator(".content").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Users").setExact(true),
                ).click()
                page.editorButton("Add User").click()
                val username = page.locator("#user-username")
                val password = page.locator("#user-password")
                val save = page.locator(".content button:visible:text-is(\"Save\")")
                val back = page.locator(".content button:visible:text-is(\"Back\")")
                assertThat(save).isDisabled()
                assertEquals(
                    "password",
                    password.getAttribute("type"),
                )
                username.fill(name)
                password.fill("SyntheticBrowser!42")
                assertThat(save).isEnabled()
                capture(
                    page,
                    screenshots.resolve("create-$width.png"),
                )
                if (width <= 760) {
                    username.focus()
                    page.keyboard().press("Tab")
                    assertThat(password).isFocused()
                    page.keyboard().press("Tab")
                    assertThat(back).isFocused()
                    page.keyboard().press("Tab")
                    assertThat(save).isFocused()
                }
                if (width <= 760) {
                    assertTrue(save.evaluate("(button) => getComputedStyle(button.parentElement).position === 'fixed' && Math.abs(button.parentElement.getBoundingClientRect().bottom - document.querySelector('.sidebar').getBoundingClientRect().top) < 2") as Boolean)
                    assertEquals(
                        0.35,
                        back.boundingBox().width / (width - 24.0 - 10.0),
                        0.02,
                    )
                    assertThat(page.editorButton("More")).isInViewport()
                    assertTrue(page.editorButton("More").evaluate("(button) => { const r = button.getBoundingClientRect(); return button.contains(document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2)); }") as Boolean)
                } else {
                    assertThat(page.locator("#admin-user-actions")).isHidden()
                    assertThat(page.locator(".pagehead button:visible:text-is(\"Back\")")).isVisible()
                    assertThat(page.locator(".formactions button:visible:text-is(\"Save\")")).isVisible()
                }
                back.click()
                assertThat(page.getByRole(
                    AriaRole.DIALOG,
                    Page.GetByRoleOptions().setName("Discard changes?"),
                )).isVisible()
                assertThat(page.editorButton("Cancel")).isFocused()
                page.keyboard().press("Shift+Tab")
                assertThat(page.editorButton("Confirm")).isFocused()
                page.keyboard().press("Tab")
                assertThat(page.editorButton("Cancel")).isFocused()
                capture(
                    page,
                    screenshots.resolve("confirmation-$width.png"),
                )
                page.editorButton("Cancel").click()
                assertThat(back).isFocused()
                assertThat(username).hasValue(name)
                back.click()
                page.editorButton("Confirm").click()
                assertThat(page.editorHeading("All Users")).isVisible()
                page.editorButton("Add User").click()
                username.fill(name)
                password.fill("SyntheticBrowser!42")
                if (width <= 760) {
                    page.setViewportSize(
                        width,
                        400,
                    )
                    password.focus()
                    assertThat(password).isInViewport()
                    assertThat(save).isInViewport()
                    page.waitForFunction("""() => {
                        const input = document.querySelector('#user-password');
                        const footer = document.querySelector('#admin-user-actions');
                        return input.getBoundingClientRect().bottom <= footer.getBoundingClientRect().top;
                    }""")
                    capture(
                        page,
                        screenshots.resolve("short-$width.png"),
                    )
                    page.setViewportSize(
                        width,
                        800,
                    )
                }
                save.click()
                assertThat(page.editorHeading("All Users")).isVisible()
                page.locator(".content").getByText(
                    name,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                assertThat(page.editorHeading(name)).isVisible()
                page.editorButton("Edit").click()
                assertThat(username).hasValue(name)
                assertThat(password).hasCount(0)
                username.fill(renamed)
                capture(
                    page,
                    screenshots.resolve("edit-$width.png"),
                )
                back.click()
                page.editorButton("Cancel").click()
                assertThat(username).hasValue(renamed)
                save.click()
                assertThat(page.editorHeading(renamed)).isVisible()
                page.editorButton("Edit").click()
                assertThat(username).hasValue(renamed)
                username.fill("${renamed}_discard")
                back.click()
                page.editorButton("Confirm").click()
                assertThat(page.editorHeading(renamed)).isVisible()
            }
        }
    }

    /** Checks pending, failed and retried mutations and adjacent navigation with disposable users. */
    @Test
    fun responsiveAdminUserEditorPendingAndRetry() {
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "admin-user-editor",
        )
        Files.createDirectories(screenshots)
        for (width in listOf(
            320,
            375,
            1280,
        )) {
            fixture.newContext(
                hasTouch = true,
                trace = false,
            ).use {
                    context ->
                val page = context.newPage()

                page.navigate(fixture.baseUrl)
                page.editorButton("Log in").first().click()
                page.locator("#auth-username").fill("root")
                page.locator("#auth-password").fill(fixture.rootPassword())
                page.editorButton("Submit").click()
                page.editorButton("Admin Panel").waitFor()
                page.setViewportSize(
                    width,
                    800,
                )
                if (width <= 760) {
                    page.editorButton("More").click()
                }
                page.editorButton("Admin Panel").click()
                page.locator(".content").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Users").setExact(true),
                ).click()
                val creates = mutableListOf<Route>()
                val updates = mutableListOf<Route>()
                page.route("**/api/admin/users/create") {
                    route ->
                    creates.add(route)
                }
                page.route("**/api/admin/users/setUsername/*") {
                    route ->
                    updates.add(route)
                }
                val username = page.locator("#user-username")
                val password = page.locator("#user-password")
                val save = page.locator(".content button:visible:text-is(\"Save\")")
                val back = page.locator(".content button:visible:text-is(\"Back\")")
                page.editorButton("Add User").click()
                back.click()
                assertThat(page.editorHeading("All Users")).isVisible()
                assertEquals(
                    0,
                    creates.size,
                )
                page.editorButton("Add User").click()
                val name = "retry_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val renamed = "${name}_edited"
                username.fill(name)
                password.fill("SyntheticBrowser!42")
                if (width <= 760) {
                    username.focus()
                    page.setViewportSize(
                        1000,
                        800,
                    )
                    assertThat(username).isFocused()
                    assertThat(username).hasValue(name)
                    assertEquals(
                        1,
                        save.count(),
                    )
                    assertEquals(
                        1,
                        back.count(),
                    )
                    page.setViewportSize(
                        width,
                        800,
                    )
                    assertThat(username).isFocused()
                    assertEquals(
                        1,
                        save.count(),
                    )
                    assertEquals(
                        1,
                        back.count(),
                    )
                    for (field in listOf(
                        username,
                        password,
                    )) {
                        field.focus()
                        page.setViewportSize(
                            width,
                            400,
                        )
                        assertThat(field).isFocused()
                        assertThat(field).isInViewport()
                        assertThat(save).isInViewport()
                        page.waitForFunction("""() => {
                            const input = document.activeElement.getBoundingClientRect();
                            const footer = document.querySelector('#admin-user-actions').getBoundingClientRect();
                            return input.bottom <= footer.top;
                        }""")
                        page.setViewportSize(
                            width,
                            800,
                        )
                        assertThat(field).isFocused()
                    }
                    page.evaluate("document.body.style.zoom = '1.25'")
                    password.focus()
                    assertThat(password).isFocused()
                    assertThat(password).isInViewport()
                    assertThat(save).isInViewport()
                    page.waitForFunction("""() => {
                        const input = document.activeElement.getBoundingClientRect();
                        const footer = document.querySelector('#admin-user-actions').getBoundingClientRect();
                        return input.bottom <= footer.top;
                    }""")
                    page.keyboard().press("Tab")
                    assertThat(back).isFocused()
                    page.keyboard().press("Tab")
                    assertThat(save).isFocused()
                    capture(
                        page,
                        screenshots.resolve("zoom-$width.png"),
                    )
                    page.evaluate("document.body.style.zoom = ''")
                }
                back.click()
                val dialog = page.getByRole(AriaRole.DIALOG)
                assertThat(dialog).isVisible()
                assertThat(page.locator("#admin-user-editor")).hasAttribute(
                    "inert",
                    "",
                )
                val bounds = save.boundingBox()
                page.mouse().click(
                    bounds.x + bounds.width / 2,
                    bounds.y + bounds.height / 2,
                )
                assertEquals(
                    0,
                    creates.size,
                )
                assertThat(dialog).hasCount(0)
                assertThat(back).isFocused()
                save.click()
                page.waitForCondition {
                    creates.isNotEmpty()
                }
                assertThat(save).isDisabled()
                assertThat(username).isDisabled()
                assertThat(password).isDisabled()
                save.evaluate("element => element.click()")
                assertEquals(
                    1,
                    creates.size,
                )
                creates.single().fulfill(Route.FulfillOptions().setStatus(409))
                assertThat(save).isEnabled()
                assertThat(username).hasValue(name)
                save.click()
                page.waitForCondition {
                    creates.size == 2
                }
                creates.last().resume()
                assertThat(page.editorHeading("All Users")).isVisible()
                page.locator(".content").getByText(
                    name,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                page.editorButton("Edit").click()
                assertThat(username).hasValue(name)
                username.fill(renamed)
                save.click()
                page.waitForCondition {
                    updates.isNotEmpty()
                }
                assertThat(save).isDisabled()
                assertThat(username).isDisabled()
                save.evaluate("element => element.click()")
                assertEquals(
                    1,
                    updates.size,
                )
                updates.single().fulfill(Route.FulfillOptions().setStatus(409))
                assertThat(save).isEnabled()
                assertThat(username).hasValue(renamed)
                save.click()
                page.waitForCondition {
                    updates.size == 2
                }
                updates.last().resume()
                assertThat(page.editorHeading(renamed)).isVisible()
                page.editorButton("Edit").click()
                assertThat(username).hasValue(renamed)
                username.fill("unsaved")
                page.editorButton("Log out").click()
                page.editorButton("Log in").first().waitFor()
                assertThat(username).hasCount(0)
                assertThat(dialog).hasCount(0)
                assertEquals(
                    2,
                    creates.size,
                )
                assertEquals(
                    2,
                    updates.size,
                )
            }
        }
    }

    /** Exercises a four-level trail before other tests add accounts to the shared directory. */
    @Test @Order(0) fun compactBreadcrumbsReachEveryParent() {
        val listTitle = "Outdoor equipment for long-distance camping and hiking trips"
        val itemTitle = "All-weather backpack with removable daypack and padded shoulder straps"
        fixture.newContext(trace = false).use { context ->
            val page = context.newPage()
            loginAsRoot(page)
            button(page, "Settings").click()
            uploadAvatar(page)
        }
        val owner = fixture.newContext(trace = false).use { context ->
            val page = context.newPage()
            val requests = ActiveRequests(page)
            val username = register(page)
            button(page, "Settings").click()
            uploadAvatar(page)
            button(page, "My Lists").click()
            button(page, "New Wishlist").first().click()
            page.locator("#wl-title").fill(listTitle)
            page.locator("#wl-default-units").fill("USD")
            button(page, "Save").click()
            page.locator(".content .listcard").getByText(listTitle).click()
            button(page, "Add Item").first().click()
            page.locator("#item-title").waitFor()
            requests.waitForIdle()
            assertThat(page.locator("#item-units")).hasValue("USD")
            page.locator("#item-title").fill(itemTitle)
            button(page, "Save").click()
            page.locator(".content").getByText(itemTitle).waitFor()
            username
        }

        withPage(
            "compact-breadcrumbs",
            prepare = { page ->
                register(page)
                button(page, "Settings").click()
                uploadAvatar(page)
            },
        ) { _, page, _ ->
            val ownerTitle = "$owner's wishes"
            val parentLabels = arrayOf(
                "Users",
                ownerTitle,
                listTitle,
            )
            val topBar = page.locator(".topbar")
            val screenshots = Path.of(
                System.getProperty("browser.artifactsDir"),
                "compact-breadcrumbs",
            )
            Files.createDirectories(screenshots)

            val ownerCard = page.locator(".content .person").getByText(owner)
            val openWishlist = button(page, listTitle)
                .or(button(page, "Open"))
                .filter(Locator.FilterOptions().setVisible(true))
            val itemCard = page.locator(".content").getByText(
                itemTitle,
                Locator.GetByTextOptions().setExact(true),
            )
            val disclosure = button(page, "Parent pages")
            val parents = page.locator(".crumbParents button")

            fun openItem() {
                itemCard.click()
                heading(page, itemTitle).waitFor()
            }

            fun openItemFromDirectory() {
                ownerCard.click()
                assertThat(button(page, "New Wishlist")).isHidden()
                assertThat(button(page, "Add Item")).isHidden()
                openWishlist.click()
                openItem()
            }

            for (width in listOf(320, 375)) {
                page.setViewportSize(
                    width,
                    700,
                )
                assertThat(topBar.locator("input")).isDisabled()
                assertThat(topBar.getByText("Log out")).isInViewport()
                button(page, "Browse").click()
                openItemFromDirectory()
                val current = page.locator(".compactCrumbs [aria-current=page]")
                assertThat(current).hasText(itemTitle)
                assertTrue(current.evaluate("(label) => label.scrollWidth > label.clientWidth") as Boolean)
                assertShellFits(page, width)
                capture(
                    page,
                    screenshots.resolve("collapsed-$width.png"),
                )

                disclosure.press("Enter")
                assertThat(disclosure).hasAttribute("aria-expanded", "true")
                assertThat(parents).hasText(parentLabels)
                for (index in parentLabels.indices) assertThat(parents.nth(index)).isInViewport()
                assertShellFits(page, width)
                capture(
                    page,
                    screenshots.resolve("parents-$width.png"),
                )
                parents.nth(2).click()
                heading(page, listTitle).waitFor()
                assertThat(disclosure).hasAttribute("aria-expanded", "false")
                openItem()
                disclosure.click()
                parents.nth(1).click()
                heading(page, ownerTitle).waitFor()
                openWishlist.click()
                openItem()
                disclosure.click()
                parents.first().click()
                heading(page, "Users").waitFor()
            }

            page.setViewportSize(
                1280,
                700,
            )
            openItemFromDirectory()
            assertThat(disclosure).isHidden()
            val desktop = page.locator(".desktopCrumbs .crumb > a")
            assertThat(desktop).hasText(parentLabels)
            capture(
                page,
                screenshots.resolve("desktop-1280.png"),
            )
            desktop.nth(2).click()
            heading(page, listTitle).waitFor()
        }
    }

    @Test
    fun responsiveUserWishlistsOverview() = withPage("user-wishlists-overview", hasTouch = true) { _, page, _ ->
        val requests = ActiveRequests(page)
        val wishlistTitle = "Weekend pottery and printmaking supplies for the studio"
        val itemTitle = "WatercolorPaperSamplerWithTexturedFinishesAndLargeSheets"
        page.route("**/api/currency/**") { route ->
            val options = Route.FulfillOptions().setContentType("application/json")
            when (route.request().url().substringAfterLast('/')) {
                "enabled" -> route.fulfill(options.setBody("true"))
                "currencies" -> route.fulfill(options.setBody("""[{"code":"EUR","name":"Euro"}]"""))
                "rates" -> route.fulfill(options.setStatus(204))
                else -> route.resume()
            }
        }
        val account = prepareResponsiveAccount(page, wishlistTitle)
        page.navigate(account.wishlistUrl)
        for (title in listOf(itemTitle, "Stoneware glaze set")) {
            button(page, "Add Item").first().click()
            val titleInput = page.locator("#item-title")
            titleInput.waitFor()
            requests.waitForIdle()
            titleInput.fill(title)
            assertThat(titleInput).hasValue(title)
            button(page, "Save").click()
            page.locator(".content").getByText(title).waitFor()
        }

        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "user-wishlists-overview")
        Files.createDirectories(screenshots)
        val overviewUrl = "${fixture.baseUrl}/user/${account.profileId}/wishlists"
        val content = page.locator(".content")
        val sort = content.getByRole(AriaRole.COMBOBOX, Locator.GetByRoleOptions().setName("Sort"))
        val currency = content.getByRole(AriaRole.COMBOBOX, Locator.GetByRoleOptions().setName("Currency"))
        val newWishlist = content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("New Wishlist"))
        val profile = content.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Profile").setExact(true))
        val displayOptions = button(page, "Display options")
        val dialog = page.getByRole(AriaRole.DIALOG, Page.GetByRoleOptions().setName("Display options"))
        val closeOptions = dialog.getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName("Close"))
        fun openOverview() {
            requests.waitForIdle()
            page.navigate(overviewUrl)
        }

        for (width in listOf(320, 375, 1280)) {
            page.setViewportSize(width, 760)
            openOverview()
            val open = if (width <= 760) {
                button(page, wishlistTitle)
            } else {
                heading(page, wishlistTitle).locator("xpath=..").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Open").setExact(true),
                )
            }
            open.waitFor()
            if (width <= 760) {
                assertThat(profile).isHidden()
                val newBox = newWishlist.boundingBox()
                val optionsBox = displayOptions.boundingBox()
                assertTrue(optionsBox.x >= newBox.x + newBox.width)
                assertEquals(newBox.y, optionsBox.y, 1.0)
                assertEquals(newBox.width, optionsBox.width, 1.0)
                assertEquals(newBox.height, optionsBox.height, 1.0)
                val titleBox = open.boundingBox()
                val addBox = open.locator("xpath=../..").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Add Item").setExact(true),
                ).boundingBox()
                assertEquals(titleBox.y + titleBox.height / 2, addBox.y + addBox.height / 2, 1.0)
            } else {
                assertThat(profile).isVisible()
            }
            assertThat(sort).isHidden()
            assertThat(currency).isHidden()
            assertThat(button(page, "List")).isHidden()
            assertThat(dialog).isHidden()
            assertThat(displayOptions).hasAttribute("aria-haspopup", "dialog")
            displayOptions.press("Enter")
            assertThat(dialog).isVisible()
            assertThat(page.locator("dialog:modal")).isVisible()
            page.keyboard().press("Escape")
            assertThat(dialog).isHidden()
            assertThat(displayOptions).isFocused()
            displayOptions.click()
            capture(page, screenshots.resolve("overview-options-$width.png"))
            for ((selector, caption) in listOf(sort to "Sort", currency to "Currency")) {
                val label = selector.locator("xpath=parent::label").getByText(
                    caption,
                    Locator.GetByTextOptions().setExact(true),
                )
                assertThat(label).isVisible()
                val labelBox = label.boundingBox()
                assertTrue(labelBox.y + labelBox.height <= selector.boundingBox().y)
            }
            assertShellFits(page, width)
            button(page, "List").click()
            assertThat(button(page, "List")).hasAttribute("aria-pressed", "true")
            closeOptions.click()
            assertThat(dialog).isHidden()
            assertThat(displayOptions).isFocused()
            assertThat(sort).isHidden()
            assertShellFits(page, width)
            capture(page, screenshots.resolve("overview-list-$width.png"))

            displayOptions.click()
            assertThat(button(page, "List")).hasAttribute("aria-pressed", "true")
            sort.selectOption("Title")
            assertThat(open).isHidden()
            assertThat(content.getByText("$itemTitle ($wishlistTitle)")).isVisible()
            sort.selectOption("Priority")
            sort.selectOption("Cost")
            sort.selectOption("None")
            currency.selectOption("EUR")
            assertThat(currency).hasValue("EUR")
            currency.selectOption("")
            button(page, "Grid").click()
            assertThat(button(page, "Grid")).hasAttribute("aria-pressed", "true")
            assertShellFits(page, width)
            page.mouse().click(2.0, 2.0)
            assertThat(dialog).isHidden()
            assertThat(open).isVisible()
            capture(page, screenshots.resolve("overview-grid-$width.png"))

            open.click()
            page.waitForURL(account.wishlistUrl)
            openOverview()
            if (width == 1280) {
                profile.click()
                page.waitForURL("${fixture.baseUrl}/user/${account.profileId}")
                continue
            }
            open.locator("xpath=../..").getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Add Item").setExact(true),
            ).click()
            assertThat(page.locator("#item-title")).isVisible()
            openOverview()
            newWishlist.click()
            assertThat(page.locator("#wl-title")).isVisible()
            if (width == 320) {
                page.locator("#wl-title").fill("Books for the train")
                button(page, "Save").click()
                assertThat(page.locator("#wl-title")).isHidden()
            }
        }

        withPage("user-wishlists-visitor", hasTouch = true) { _, visitor, _ ->
            val visitorRequests = ActiveRequests(visitor)
            register(visitor)
            val item = visitor.locator(".content").getByText(itemTitle, Locator.GetByTextOptions().setExact(true))
            for (width in listOf(320, 375)) {
                visitor.setViewportSize(width, 760)
                visitorRequests.waitForIdle()
                visitor.navigate(overviewUrl)
                item.click()
                heading(visitor, itemTitle).waitFor()
                visitorRequests.waitForIdle()
            }
        }
    }

    /** Exercises reservation and copy from the same public item across phone and desktop sizes. */
    @Test
    fun responsiveItemCopyPicker() {
        val sourceList = "Synthetic ceramics"
        val sourceItem = "Handmade ceramic pour-over coffee set"
        lateinit var owner: ResponsiveAccount
        withPage(
            "reservation-owner",
            prepare = {
                owner = prepareResponsiveAccount(
                    it,
                    sourceList,
                    defaultCurrency = "USD",
                )
            },
        ) {
            _, page, _ ->
            page.navigate(owner.wishlistUrl)
            button(
                page,
                "Add Item",
            ).first().click()
            assertThat(page.locator("#item-units")).hasValue("USD")
            page.locator("#item-title").fill(sourceItem)
            page.locator("#item-desc").fill("Speckled ivory with a matching dripper and a 600 ml carafe.")
            page.locator("#item-price").fill("68")
            page.locator(".priopts").getByText("High").click()
            button(
                page,
                "Save",
            ).click()
            page.locator(".content").getByText(sourceItem).click()
            heading(
                page,
                sourceItem,
            ).waitFor()
            button(
                page,
                "Edit",
            ).waitFor()
            assertBookingHidden(page)
            withPage("reservation-guest") {
                _, guest, _ ->
                guest.navigate(page.url())
                heading(
                    guest,
                    sourceItem,
                ).waitFor()
                assertBookingHidden(guest)
            }
        }
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "item-copy")
        Files.createDirectories(screenshots)

        for (width in listOf(320, 375, 1280)) {
            val compact = width < 760
            val spacedName = "Birthday ideas for friends and family across three generations"
            val unbrokenName = "WinterCampingEquipmentAndColdWeatherClothingChecklist"
            val destination = if (width == 375) unbrokenName else spacedName
            val booker = "booker_" + UUID.randomUUID().toString().take(8)
            withPage(
                "item-copy-$width",
                hasTouch = compact,
                prepare = {
                    register(
                        it,
                        booker,
                    )
                },
            ) {
                _, page, _ ->
                page.setViewportSize(width, 800)
                button(page, if (compact) "Browse" else "Discover").click()
                page.locator(".content .person").getByText(owner.username).click()
                button(page, if (compact) sourceList else "Open").click()
                page.locator(".content").getByText(sourceItem).click()
                assertThat(heading(page, sourceItem)).isVisible()
                checkReservation(
                    page,
                    width,
                    booker,
                )

                val pending = mutableListOf<Route>()
                val getTargets = "**/api/wishlist/getMy"
                page.route(getTargets) { pending.add(it) }
                button(page, "Copy to my wishlist").click()
                assertThat(page.locator(".content [role=status]")).hasText("Loading...")
                val create = button(page, "New Wishlist")
                assertThat(create).isVisible()
                assertShellFits(page, width)
                capture(page, screenshots.resolve("loading-$width.png"))

                pending.forEach { it.resume() }
                page.unroute(getTargets)
                assertThat(heading(page, "You have no wishlists yet. Create one first.")).isVisible()
                capture(page, screenshots.resolve("empty-$width.png"))

                fun destinationButton(title: String) = page.locator(".content")
                    .getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(title).setExact(true))

                for (title in listOf(spacedName, unbrokenName)) {
                    create.click()
                    page.locator("#wl-title").fill(title)
                    button(page, "Save").click()
                    val entry = destinationButton(title)
                    assertThat(entry).isVisible()
                    assertThat(entry).hasCSS("display", if (compact) "grid" else "flex")
                    assertThat(entry.locator(".cover")).hasCSS("height", if (compact) "32px" else "96px")
                    assertTrue(entry.locator(".c").evaluate("(name) => name.scrollWidth <= name.clientWidth") as Boolean)
                }
                val target = destinationButton(destination)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("destination-$width.png"))

                val copy = "**/api/wishlistItem/copy"
                page.route(copy) { it.fulfill(Route.FulfillOptions().setStatus(300)) }
                if (compact) target.tap() else target.press("Enter")
                val alert = page.locator(".content [role=alert]")
                assertThat(alert).hasText("Copy failed. Please try again.")
                assertThat(target).isEnabled()
                capture(page, screenshots.resolve("error-$width.png"))

                page.unroute(copy)
                target.click()
                assertThat(heading(page, sourceItem)).isVisible()
                button(page, if (compact) "Home" else "My Lists").click()
                page.locator(".content .listcard").getByText(destination).click()
                assertThat(page.locator(".content").getByText(sourceItem)).isVisible()
            }
        }
    }

    /** Checks DOM absence after the owner or guest item view has finished loading. */
    private fun assertBookingHidden(page: Page) {
        ActiveRequests(page).waitForIdle()
        for (width in listOf(
            320,
            375,
            1280,
        )) {
            page.setViewportSize(
                width,
                800,
            )
            assertThat(page.locator(".detail .actbar .pill")).hasCount(0)
            assertThat(
                button(
                    page,
                    "Reserve this gift",
                ),
            ).hasCount(0)
            assertThat(
                button(
                    page,
                    "Cancel reservation",
                ),
            ).hasCount(0)
            assertThat(
                button(
                    page,
                    "Copy to my wishlist",
                ),
            ).hasCount(0)
        }
    }

    /** Checks the booking controls on the same public detail that hosts the Copy action. */
    private fun checkReservation(
        page: Page,
        width: Int,
        booker: String,
    ) {
        val requests = ActiveRequests(page)
        page.waitForURL("**/wishlist/*/item/*")
        val itemUrl = page.url()
        val itemId = itemUrl.substringAfterLast('/')
        val row = page.locator(".detail .actbar").last()
        val reserve = button(
            page,
            "Reserve this gift",
        )
        val cancel = button(
            page,
            "Cancel reservation",
        )
        val mutations = mutableListOf<String>()
        page.onRequest {
            request ->
            if (request.method() == "POST" && "/wishlistItemBooking/" in request.url()) {
                mutations.add(request.url().substringAfter("/wishlistItemBooking/"))
            }
        }

        /** Activates the focused action and holds its request until the button is disabled. */
        fun activate(
            action: Locator,
            operation: String,
        ) {
            val endpoint = "**/api/wishlistItemBooking/$operation/$itemId"
            val pending = mutableListOf<Route>()
            page.route(endpoint) {
                pending.add(it)
            }

            button(
                page,
                "Copy to my wishlist",
            ).focus()
            page.keyboard().press("Tab")
            assertThat(action).isFocused()
            assertTrue(action.evaluate("button => button.matches(':focus-visible')") as Boolean)
            if (width < 760) {
                assertTrue(action.boundingBox().height >= 44)
                action.tap()
            } else {
                page.keyboard().press("Enter")
            }
            page.waitForCondition(
                {
                    pending.isNotEmpty()
                },
            )
            assertThat(action).isDisabled()
            pending.single().resume()
            page.unroute(endpoint)
        }

        assertThat(reserve).isEnabled()
        assertThat(reserve.locator("xpath=..")).hasText("Reserve this gift")
        captureReservation(
            page,
            width,
            "free",
        )

        activate(
            reserve,
            "book",
        )
        assertThat(cancel).isEnabled()

        requests.waitForIdle()
        page.reload()
        assertThat(cancel).isEnabled()
        val status = row.locator(".pill")
        assertThat(status).hasText("Reserved by you")
        captureReservation(
            page,
            width,
            "mine",
        )

        val bounds = row.boundingBox()
        val label = status.boundingBox()
        val action = cancel.boundingBox()
        assertTrue(label.x + label.width < action.x)
        assertEquals(
            label.y + label.height / 2,
            action.y + action.height / 2,
            2.0,
        )
        if (width < 760) {
            assertEquals(
                bounds.x + bounds.width,
                action.x + action.width,
                2.0,
            )
        }

        withPage(
            "reservation-visitor-$width",
            prepare = {
                val visitorRequests = ActiveRequests(it)
                register(it)
                visitorRequests.waitForIdle()
            },
        ) {
            _, visitor, _ ->
            visitor.setViewportSize(
                width,
                800,
            )
            visitor.navigate(itemUrl)
            val other = visitor.locator(".detail .actbar").last()
            assertThat(other.locator(".pill")).hasText("Reserved by someone")
            assertThat(button(visitor, "Reserve this gift")).hasCount(0)
            assertThat(button(visitor, "Cancel reservation")).hasCount(0)
            assertTrue(booker !in other.innerHTML())
            captureReservation(
                visitor,
                width,
                "other",
            )
        }

        activate(
            cancel,
            "cancel",
        )
        assertThat(reserve).isEnabled()

        requests.waitForIdle()
        assertEquals(
            listOf(
                "book/$itemId",
                "cancel/$itemId",
            ),
            mutations,
        )
        page.reload()
        assertThat(reserve).isEnabled()
    }

    /** Frames the title and adjacent fields after the font and state have settled. */
    private fun captureReservation(
        page: Page,
        width: Int,
        state: String,
    ) {
        val directory = Path.of(
            System.getProperty("browser.artifactsDir"),
            "reservation",
        )
        Files.createDirectories(directory)
        page.evaluate("() => document.fonts.ready.then(() => document.querySelector('.detail h1').scrollIntoView())")
        assertShellFits(
            page,
            width,
        )
        assertThat(
            button(
                page,
                "Copy to my wishlist",
            ),
        ).isVisible()
        assertThat(
            button(
                page,
                "Edit",
            ),
        ).hasCount(0)
        assertTrue(
            page.locator(".detail .actbar").last().evaluate(
                """row => {
                const bounds = row.getBoundingClientRect();
                return row.previousElementSibling.getBoundingClientRect().bottom <= bounds.top &&
                    bounds.bottom <= row.nextElementSibling.getBoundingClientRect().top &&
                    [...row.querySelectorAll('button,.pill')].every(control => {
                        const box = control.getBoundingClientRect();
                        return box.left >= bounds.left && box.right <= bounds.right &&
                            control.scrollWidth <= control.clientWidth;
                    });
            }"""
            ) as Boolean,
        )
        capture(
            page,
            directory.resolve("$state-$width.png"),
        )
    }

    /** Exercises the owner index through real creation and selection at compact and desktop widths. */
    @Test
    fun responsiveWishlistIndex() {
        val titles = listOf(
            "Our first apartment — kitchen, lighting and plants",
            "TravelMug<gift>AndAnExtraLongUnbrokenWishlistTitleForNarrowScreens",
            "Birthday ideas",
            "Books for the cabin",
            "Weekend hikes",
        )
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "wishlist-index",
        )
        Files.createDirectories(screenshots)
        val username = "Maya Bennett"
        var ownerId = 0L
        withPage(
            "wishlist-index",
            hasTouch = true,
            prepare = { page ->
                register(
                    page,
                    username,
                )
                ownerId = uploadDirectoryAvatar(page)
                button(
                    page,
                    "My Lists",
                ).click()
            },
        ) { _, page, _ ->
            fun indexButton(name: String) = page.locator(".content").getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName(name).setExact(true),
            )
            val create = page.locator(".content .pagehead").getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("New Wishlist").setExact(true),
            )
            val tile = page.locator(".content button.listcard.new")
            for (width in listOf(
                    320,
                    375,
                )) {
                page.setViewportSize(
                    width,
                    800,
                )
                button(
                    page,
                    "Home",
                ).click()
                assertThat(
                    heading(
                        page,
                        "$username's Wishlists",
                    ),
                ).isVisible()
                assertThat(
                    heading(
                        page,
                        "No wishlists yet",
                    ),
                ).isVisible()
                assertThat(create).hasCount(1)
                capture(
                    page,
                    screenshots.resolve("empty-$width.png"),
                )
                create.click()
                assertThat(
                    heading(
                        page,
                        "New Wishlist",
                    ),
                ).isVisible()
                button(
                    page,
                    "Cancel",
                ).click()
            }
            for (title in titles) {
                create.click()
                page.locator("#wl-title").fill(title)
                button(
                    page,
                    "Save",
                ).click()
                assertThat(indexButton(title)).isVisible()
            }
            // Traverse the visible header actions and wishlist buttons in fixture order.
            fun checkTraversal() {
                val rows = page.locator(".content button.listcard:not(.new)")
                assertThat(rows).hasCount(titles.size)
                assertEquals(
                    titles,
                    rows.locator(".c").allTextContents(),
                )
                val controls = listOf(
                    "New Wishlist",
                    "Profile",
                ) + titles
                indexButton("Profile").focus()
                page.keyboard().press("Shift+Tab")
                for ((index, name) in controls.withIndex()) {
                    val control = if (name == "New Wishlist") create else indexButton(name)
                    assertThat(control).isFocused()
                    assertThat(control).isVisible()
                    assertThat(control).hasCSS(
                        "outline-style",
                        "solid",
                    )
                    assertThat(control).hasCSS(
                        "outline-width",
                        "2px",
                    )
                    if (index < controls.lastIndex) {
                        page.keyboard().press("Tab")
                    }
                }
            }
            for (width in listOf(
                    320,
                    375,
                    1280,
                )) {
                page.setViewportSize(
                    width,
                    800,
                )
                assertThat(
                    heading(
                        page,
                        "$username's Wishlists",
                    ),
                ).isVisible()
                checkTraversal()
                create.focus()
                page.keyboard().press("Enter")
                assertThat(
                    heading(
                        page,
                        "New Wishlist",
                    ),
                ).isVisible()
                button(
                    page,
                    "Cancel",
                ).click()
                indexButton(titles[0]).focus()
                page.keyboard().press("Space")
                assertThat(
                    heading(
                        page,
                        titles[0],
                    ),
                ).isVisible()
                if (width <= 760) {
                    page.locator(".crumbDisclosure").click()
                    page.locator(".crumbParents button").last().click()
                } else {
                    page.locator(".desktopCrumbs .crumb > a").last().click()
                }
                assertThat(
                    heading(
                        page,
                        "$username's Wishlists",
                    ),
                ).isVisible()
                assertThat(page.locator(".content button.listcard:not(.new)")).hasCount(titles.size)
                val longRow = indexButton(titles[1])
                assertThat(longRow).isVisible()
                assertThat(longRow.locator(".c")).hasText(titles[1])
                assertThat(longRow).hasCSS(
                    "display",
                    if (width <= 760) "grid" else "flex",
                )
                val gift = longRow.locator(".cover svg")
                if (width <= 760) {
                    assertThat(gift).isVisible()
                    assertTrue(gift.boundingBox().width >= 20.0)
                    assertTrue(create.boundingBox().height >= 44.0)
                } else {
                    assertThat(gift).isHidden()
                }
                assertTrue(longRow.evaluate("row => row.scrollWidth <= row.clientWidth") as Boolean)
                if (width <= 760) {
                    assertThat(create).hasCount(1)
                }
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("populated-$width.png"),
                )
                create.click()
                assertThat(
                    heading(
                        page,
                        "New Wishlist",
                    ),
                ).isVisible()
                button(
                    page,
                    "Cancel",
                ).click()
                indexButton("Profile").click()
                page.waitForURL("${fixture.baseUrl}/user/$ownerId")
                assertThat(
                    heading(
                        page,
                        username,
                    ),
                ).isVisible()
                button(
                    page,
                    if (width <= 760) "Home" else "My Lists",
                ).click()
                for ((index, title) in titles.take(2).withIndex()) {
                    val row = indexButton(title)
                    assertThat(row).isVisible()
                    if (width <= 760 && index == 0) {
                        row.tap()
                    } else {
                        row.focus()
                        assertThat(row).isFocused()
                        row.press("Enter")
                    }
                    assertThat(
                        heading(
                            page,
                            title,
                        ),
                    ).isVisible()
                    button(
                        page,
                        if (width <= 760) "Home" else "My Lists",
                    ).click()
                }
            }
            for (width in listOf(
                    760,
                    761,
                )) {
                page.setViewportSize(
                    width,
                    800,
                )
                assertThat(indexButton(titles[0])).hasCSS(
                    "display",
                    if (width == 760) "grid" else "flex",
                )
                if (width == 760) {
                    assertThat(tile).isHidden()
                } else {
                    assertThat(tile).isVisible()
                    tile.click()
                    assertThat(
                        heading(
                            page,
                            "New Wishlist",
                        ),
                    ).isVisible()
                    button(
                        page,
                        "Cancel",
                    ).click()
                }
            }
            for (width in listOf(
                    761,
                    1280,
                )) {
                page.setViewportSize(
                    width,
                    800,
                )
                for (key in listOf(
                        "Enter",
                        "Space",
                    )) {
                    indexButton(titles.last()).focus()
                    page.keyboard().press("Tab")
                    assertThat(tile).isFocused()
                    assertThat(tile).hasAccessibleName("New Wishlist")
                    assertThat(tile).hasCSS(
                        "outline-style",
                        "solid",
                    )
                    assertThat(tile).hasCSS(
                        "outline-width",
                        "2px",
                    )
                    page.keyboard().press(key)
                    assertThat(
                        heading(
                            page,
                            "New Wishlist",
                        ),
                    ).isVisible()
                    button(
                        page,
                        "Cancel",
                    ).click()
                }
                capture(
                    page,
                    screenshots.resolve("tile-$width.png"),
                )
            }
            for (width in listOf(
                    320,
                    375,
                    760,
                )) {
                page.setViewportSize(
                    1280,
                    800,
                )
                page.setViewportSize(
                    width,
                    800,
                )
                assertThat(tile).isHidden()
                indexButton(titles.last()).focus()
                page.keyboard().press("Tab")
                assertTrue(tile.evaluate("tile => document.activeElement !== tile") as Boolean)
            }
        }
    }

    /** Exercises the wishlist editor's compact controls and persisted confirmation paths. */
    @Test
    fun responsiveWishlistEditor() {
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "wishlist-editor",
        )
        Files.createDirectories(screenshots)

        for (width in listOf(
            320,
            375,
            1280,
        )) {
            val compact = width <= 760
            withPage(
                "wishlist-editor-$width",
                hasTouch = compact,
                prepare = {
                    register(it)
                },
            ) {
                _, page, _ ->
                page.setViewportSize(
                    width,
                    800,
                )

                val original = "Editor list $width"
                val updated = "Updated editor list $width"
                val title = page.locator("#wl-title")
                val units = page.locator("#wl-default-units")

                /** Finds a visible action by its exact accessible name. */
                fun action(name: String) = button(
                    page,
                    name,
                )

                /** Matches the page title independently of breadcrumbs. */
                fun screenTitle(name: String) = heading(
                    page,
                    name,
                )

                /** Saves one state in the current browser run. */
                fun snapshot(name: String) = capture(
                    page,
                    screenshots.resolve(name),
                )

                /** Opens the owner editor through the controls available at this width. */
                fun edit() {
                    if (compact) action("Options").click()
                    action("Edit").click()
                    assertThat(screenTitle("Edit Wishlist")).isVisible()
                }

                /** Distinguishes dialog actions from identically named form actions. */
                fun modalButton(name: String) = page.locator(".modal")
                    .getByRole(
                        AriaRole.BUTTON,
                        Locator.GetByRoleOptions().setName(name).setExact(true),
                    )

                /** Checks both horizontal control groups against the viewport. */
                fun checkLayout() {
                    assertShellFits(
                        page,
                        width,
                    )
                    val fits = page.evaluate(
                        """() => {
                        const title = document.querySelector('#wl-title').getBoundingClientRect();
                        const input = document.querySelector('#wl-default-units').getBoundingClientRect();
                        const select = document.querySelector('#wl-default-units + select').getBoundingClientRect();
                        const actions = [...document.querySelectorAll('.formactions button')].map(x => x.getBoundingClientRect());
                        return actions.length >= 2 && title.right <= innerWidth && input.right <= select.left && select.right <= innerWidth &&
                            Math.abs(input.top - select.top) < 10 && actions.every(x => x.right <= innerWidth &&
                            Math.abs(x.top - actions[0].top) < 2);
                    }"""
                    ) as Boolean
                    assertTrue(
                        fits,
                        "Editor controls must fit inline at ${width}px",
                    )
                }

                action(if (compact) "Home" else "My Lists").click()
                action("New Wishlist").first().click()
                action("Cancel").click()
                assertThat(screenTitle("No wishlists yet")).isVisible()
                action("New Wishlist").first().click()

                assertThat(action("Save")).isDisabled()
                assertThat(action("Delete")).hasCount(0)
                val preset = page.locator("#wl-default-units + select")
                preset.selectOption("$")
                assertThat(units).hasValue("$")
                checkLayout()
                snapshot("create-$width.png")

                title.focus()
                assertThat(title).isFocused()
                page.keyboard().press("Tab")
                assertThat(units).isFocused()
                page.keyboard().press("Tab")
                assertThat(preset).isFocused()
                assertThat(preset).hasAccessibleName("Default currency")

                title.fill("Discarded draft")
                action("Cancel").click()
                modalButton("Cancel").click()
                assertThat(page.locator(".modal")).isHidden()
                assertThat(title).hasValue("Discarded draft")
                action("Cancel").click()
                modalButton("Discard").click()
                assertThat(screenTitle("No wishlists yet")).isVisible()
                assertThat(page.locator(".content").getByText("Discarded draft")).hasCount(0)

                action("New Wishlist").first().click()
                title.fill(original)
                preset.selectOption("$")
                assertThat(units).hasValue("$")
                val refusedCreate = "**/api/wishlist/create"
                page.route(refusedCreate) {
                    route ->
                    route.fulfill(Route.FulfillOptions().setStatus(300))
                }
                action("Save").click()
                assertThat(page.getByRole(AriaRole.ALERT)).containsText("Could not save. Please try again.")
                assertThat(page.getByRole(AriaRole.ALERT)).isInViewport()
                assertThat(title).hasValue(original)
                assertThat(action("Save")).isEnabled()
                snapshot("save-failed-$width.png")
                page.unroute(refusedCreate)
                action("Save").click()
                page.locator(".content").getByText(
                    original,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                assertThat(screenTitle(original)).isVisible()

                edit()
                assertThat(title).hasValue(original)
                assertThat(units).hasValue("$")

                title.fill(updated)
                units.fill("custom currency units")
                checkLayout()
                snapshot("edit-$width.png")

                preset.focus()
                for (name in listOf(
                    "Save",
                    "Cancel",
                    "Delete",
                )) {
                    page.keyboard().press("Tab")
                    assertThat(action(name)).isFocused()
                }

                action("Cancel").click()
                assertThat(page.locator(".modal").getByText("Discard changes?")).isVisible()
                snapshot("discard-$width.png")
                modalButton("Cancel").focus()
                page.keyboard().press("Tab")
                assertThat(modalButton("Discard")).isFocused()
                modalButton("Cancel").press("Enter")
                assertThat(page.locator(".modal")).isHidden()
                assertThat(title).hasValue(updated)
                action("Cancel").click()
                modalButton("Discard").click()
                assertThat(screenTitle(original)).isVisible()

                edit()
                assertThat(title).hasValue(original)
                assertThat(units).hasValue("$")

                title.fill(updated)
                units.fill("custom currency units")
                failEditOnce(
                    page,
                    "/api/wishlist/update/",
                    title,
                    updated,
                    action("Save"),
                )
                action("Save").press("Enter")
                assertThat(screenTitle(updated)).isVisible()
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)

                edit()
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                assertThat(title).hasValue(updated)
                assertThat(units).hasValue("custom currency units")

                action("Delete").click()
                assertThat(page.locator(".modal").getByText("Delete wishlist?")).isVisible()
                snapshot("delete-$width.png")
                modalButton("Cancel").focus()
                page.keyboard().press("Tab")
                assertThat(modalButton("Delete")).isFocused()
                modalButton("Cancel").press("Enter")
                assertThat(page.locator(".modal")).isHidden()
                assertThat(title).hasValue(updated)

                // Exercise a non-success result without deleting the fixture.
                val deleteRoute = "**/api/wishlist/delete/*"
                page.route(deleteRoute) {
                    it.fulfill(Route.FulfillOptions().setStatus(300))
                }
                action("Delete").click()
                modalButton("Delete").click()
                assertThat(screenTitle(updated)).isVisible()

                page.unroute(deleteRoute)

                edit()
                assertThat(title).hasValue(updated)
                action("Delete").click()
                modalButton("Delete").click()
                assertThat(screenTitle("No wishlists yet")).isVisible()
                assertThat(
                    page.locator(".content").getByText(
                        updated,
                        Locator.GetByTextOptions().setExact(true),
                    )
                ).hasCount(0)
            }
        }
    }

    /** Exercises the same continuous item editor through create, update and guarded actions. */
    @Test
    fun continuousItemEditor() {
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "item-editor",
        )
        Files.createDirectories(screenshots)
        for (width in listOf(
            320,
            375,
            1280,
        )) {
            val item = "Canvas weekender $width"
            lateinit var account: ResponsiveAccount
            withPage(
                "item-editor-$width",
                hasTouch = width <= 760,
                prepare = {
                    account = prepareResponsiveAccount(
                        it,
                        "Editor list $width",
                    )
                },
            ) {
                _, page, _ ->
                page.setViewportSize(
                    width,
                    700,
                )
                fun captureState(state: String) {
                    capture(
                        page,
                        screenshots.resolve("$state-$width.png"),
                    )
                }

                val requests = ActiveRequests(page)
                page.navigate(account.wishlistUrl)
                page.itemEditorButton("Add Item").first().click()
                page.itemEditorButton("Cancel").click()
                assertThat(heading(
                    page,
                    "Editor list $width",
                )).isVisible()
                page.itemEditorButton("Add Item").first().click()
                assertThat(page.itemEditorButton("Delete")).hasCount(0)
                assertThat(page.itemEditorButton("Save")).isDisabled()
                page.locator("#item-title").fill(item)
                page.locator("#item-title").press("Tab")
                assertThat(page.locator("#item-desc")).isFocused()
                page.locator("#item-desc").fill("Carry-on with a padded strap")
                page.locator("#item-price").fill("0.123456789012345")
                assertThat(page.locator(".content")).containsText("Price to save")
                page.locator("#item-price").fill("129.95")
                page.locator("#item-amount").fill("1")
                val presets = page.getByRole(
                    AriaRole.COMBOBOX,
                    Page.GetByRoleOptions().setName("Currency presets"),
                )
                presets.selectOption("$")
                assertThat(page.locator("#item-units")).hasValue("$")
                page.locator("#item-units").fill("USD")
                page.itemEditorButton("High").click()
                assertThat(page.itemEditorButton("High")).hasAttribute(
                    "aria-pressed",
                    "true",
                )
                page.itemEditorButton("Custom").press("Space")
                page.getByLabel("Weight").fill("85")
                val url = "https://carry.example/collections/travel/weekender-olive-42l"
                val link = page.getByLabel("https://...")
                link.fill(url)
                page.itemEditorButton("Add link").click()
                link.fill(url)
                page.itemEditorButton("Add link").click()
                assertThat(page.itemEditorButton("Save")).isDisabled()
                assertThat(page.getByText("Remove duplicate links to save")).isVisible()
                captureState("duplicate")
                page.itemEditorButton("Remove link: $url").last().click()
                assertThat(page.itemEditorButton("Save")).isEnabled()
                page.getByLabel("Title (optional)").fill("Canvas Co.")
                link.fill("https://carry.example/olive")
                page.itemEditorButton("Add link").click()
                repeat(2) {
                    index ->
                    val image = editorImage(index)
                    val pending = mutableListOf<Route>()
                    if (index == 0) {
                        page.route("**/api/files/finalize") {
                            route -> pending.add(route)
                        }
                    }
                    page.waitForFileChooser {
                        page.itemEditorButton("Add image").click()
                    }
                        .setFiles(FilePayload(
                            "image$index.png",
                            "image/png",
                            image,
                        ))
                    if (index == 0) {
                        page.waitForCondition {
                            pending.isNotEmpty()
                        }
                        assertThat(page.itemEditorButton("Uploading image...")).isDisabled()
                        assertThat(page.itemEditorButton("Save")).isDisabled()
                        captureState("uploading")
                        assertEquals(
                            1,
                            pending.size,
                        )
                        pending.single().resume()
                        page.unroute("**/api/files/finalize")
                    }
                    assertThat(page.itemEditorButton("Remove image ${index + 1}")).isVisible()
                }
                assertShellFits(
                    page,
                    width,
                )
                assertEquals(
                    1,
                    (page.evaluate("window.devicePixelRatio") as Number).toInt(),
                )
                assertEquals(
                    false,
                    page.evaluate("async () => { await document.fonts.ready; return Array.from(document.fonts).some(face => face.family.includes('Manrope') && face.status === 'loaded'); }"),
                )
                checkEditorKeyboard(
                    page,
                    url,
                )
                captureState("create")
                val refusedCreate = "**/api/wishlistItem/create"
                page.route(refusedCreate) {
                    route ->
                    route.fulfill(Route.FulfillOptions().setStatus(300))
                }
                page.itemEditorButton("Save").click()
                assertThat(page.getByRole(AriaRole.ALERT)).containsText("Could not save. Please try again.")
                assertThat(page.getByRole(AriaRole.ALERT)).isInViewport()
                assertThat(page.locator("#item-title")).hasValue(item)
                assertThat(page.itemEditorButton("Save")).isEnabled()
                captureState("save-failed")
                page.unroute(refusedCreate)
                page.itemEditorButton("Save").click()
                page.locator(".content").getByText(
                    item,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                assertThat(heading(
                    page,
                    item,
                )).isVisible()
                if (width == 320) {
                    lateinit var visitorRequests: ActiveRequests
                    withPage(
                        "item-editor-visitor",
                        prepare = {
                            visitorRequests = ActiveRequests(it)
                            register(it)
                        },
                    ) {
                        _, visitor, _ ->
                        visitor.setViewportSize(
                            width,
                            700,
                        )
                        visitorRequests.waitForIdle()
                        visitor.navigate(account.wishlistUrl)
                        visitor.locator(".content").getByText(item).click()
                        assertThat(button(
                            visitor,
                            "Copy to my wishlist",
                        )).isVisible()
                        assertThat(button(
                            visitor,
                            "Reserve this gift",
                        )).isVisible()
                        assertThat(button(
                            visitor,
                            "Edit",
                        )).hasCount(0)
                    }
                }
                page.itemEditorButton("Edit").click()
                assertThat(page.locator("#item-title")).hasValue(item)
                requests.waitForIdle()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                assertThat(page.locator("#item-amount")).hasValue("1")
                assertThat(page.locator("#item-price")).hasValue("129.95")
                assertThat(page.locator("#item-units")).hasValue("USD")
                assertThat(page.getByLabel("Weight")).hasValue("85")
                assertThat(page.itemEditorButton("Remove link: Canvas Co.")).isVisible()
                assertThat(page.itemEditorButton("Remove image 2")).isVisible()
                checkEditorKeyboard(
                    page,
                    url,
                )
                page.locator("#item-title").scrollIntoViewIfNeeded()
                captureState("edit")
                page.locator("#item-weight").scrollIntoViewIfNeeded()
                captureState("priority")
                page.itemEditorButton("Save").scrollIntoViewIfNeeded()
                captureState("attachments")
                page.itemEditorButton("Remove image 2").click()
                page.itemEditorButton("Remove link: $url").click()
                page.locator("#item-desc").fill("Updated description")
                page.locator("#item-price").fill("1." + "0".repeat(64))
                page.locator("#item-amount").fill("2")
                val editedItem = "$item updated"
                page.locator("#item-title").fill(editedItem)
                failEditOnce(
                    page,
                    "/api/wishlistItem/update/",
                    page.locator("#item-title"),
                    editedItem,
                    page.itemEditorButton("Save"),
                )
                page.itemEditorButton("Save").press("Enter")
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                assertThat(page.locator(".content")).containsText("1 USDx2 (2 USD)")
                requests.waitForIdle()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                assertThat(page.locator(".content")).containsText("1 USDx2 (2 USD)")
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                assertThat(page.locator(".content")).containsText("1 USDx2 (2 USD)")
                requests.waitForIdle()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                assertThat(page.locator(".content")).containsText("1 USDx2 (2 USD)")
                page.locator(".content").getByText(
                    editedItem,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                page.itemEditorButton("Edit").click()
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                assertThat(page.locator("#item-desc")).hasValue("Updated description")
                assertThat(page.itemEditorButton("Remove image 2")).hasCount(0)
                assertThat(page.itemEditorButton("Remove link: $url")).hasCount(0)
                page.locator("#item-price").fill("100000.00000000000001")
                assertThat(page.locator(".content")).containsText("Price to save: 100000")
                page.locator("#item-price").scrollIntoViewIfNeeded()
                captureState("price-preview")
                page.itemEditorButton("Save").click()
                assertThat(page.locator(".content")).containsText("100000 USDx2 (200000 USD)")
                requests.waitForIdle()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                assertThat(page.locator(".content")).containsText("100000 USDx2 (200000 USD)")
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                assertThat(page.locator(".content")).containsText("100000 USDx2 (200000 USD)")
                requests.waitForIdle()
                page.reload(Page.ReloadOptions().setWaitUntil(WaitUntilState.NETWORKIDLE))
                assertThat(page.locator(".content")).containsText("100000 USDx2 (200000 USD)")
                page.locator(".content").getByText(
                    editedItem,
                    Locator.GetByTextOptions().setExact(true),
                ).click()
                page.itemEditorButton("Edit").click()
                assertThat(page.locator("#item-price")).hasValue("100000")
                page.setViewportSize(
                    width,
                    360,
                )
                page.locator("#item-title").fill("Unsaved title")
                page.itemEditorButton("Cancel").click()
                assertThat(page.getByText("Discard changes?")).isVisible()
                val cancel = page.locator(".modal").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Cancel").setExact(true),
                )
                assertThat(cancel).isFocused()
                page.keyboard().press("Tab")
                assertThat(page.itemEditorButton("Discard")).isFocused()
                page.keyboard().press("Tab")
                assertThat(cancel).isFocused()
                assertThat(page.itemEditorButton("Discard")).isInViewport()
                captureState("discard")
                cancel.click()
                assertThat(cancel).isHidden()
                assertThat(page.itemEditorButton("Cancel")).isFocused()
                assertThat(page.locator("#item-title")).hasValue("Unsaved title")
                page.itemEditorButton("Cancel").click()
                page.itemEditorButton("Discard").click()
                assertThat(heading(
                    page,
                    editedItem,
                )).isVisible()
                page.itemEditorButton("Edit").click()
                page.itemEditorButton("Delete").click()
                assertThat(cancel).isInViewport()
                assertThat(cancel).isFocused()
                page.keyboard().press("Tab")
                assertThat(page.locator(".modal").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Delete").setExact(true),
                )).isFocused()
                page.keyboard().press("Tab")
                assertThat(cancel).isFocused()
                captureState("delete")
                cancel.click()
                assertThat(cancel).isHidden()
                assertThat(page.locator("#item-title")).hasValue(editedItem)
                page.itemEditorButton("Delete").click()
                page.locator(".modal").getByRole(
                    AriaRole.BUTTON,
                    Locator.GetByRoleOptions().setName("Delete").setExact(true),
                ).click()
                assertThat(heading(
                    page,
                    "No items yet",
                )).isVisible()
                assertThat(page.locator(".content").getByText(
                    editedItem,
                    Locator.GetByTextOptions().setExact(true),
                )).hasCount(0)
                page.itemEditorButton("Add Item").first().click()
                assertThat(page.locator("#item-title")).isVisible()
                requests.waitForIdle()
                page.locator(".topbar").getByText("Log out").click()
                assertThat(page.locator("#item-title")).hasCount(0)
            }
        }
    }

    /** Matches the complete accessible name, including the attachment being removed. */
    private fun Page.itemEditorButton(name: String) = button(
        this,
        name,
    )

    /** Checks sequential focus through the populated editor in visual order. */
    private fun checkEditorKeyboard(
        page: Page,
        url: String,
    ) {
        val controls = listOf(
            page.locator("#item-title"),
            page.locator("#item-desc"),
            page.locator("#item-price"),
            page.locator("#item-amount"),
            page.locator("#item-units"),
            page.getByRole(
                AriaRole.COMBOBOX,
                Page.GetByRoleOptions().setName("Currency presets"),
            ),
            page.itemEditorButton("Low"),
            page.itemEditorButton("Medium"),
            page.itemEditorButton("High"),
            page.itemEditorButton("Custom"),
            page.getByLabel("Weight"),
            page.itemEditorButton("Remove link: $url"),
            page.itemEditorButton("Remove link: Canvas Co."),
            page.getByLabel("Title (optional)"),
            page.getByLabel("https://..."),
            page.itemEditorButton("Remove image 1"),
            page.itemEditorButton("Remove image 2"),
            page.itemEditorButton("Add image"),
            page.itemEditorButton("Save"),
            page.itemEditorButton("Cancel"),
        )
        val delete = page.itemEditorButton("Delete")
        val sequence = if (delete.isVisible) controls + delete else controls
        assertThat(page.itemEditorButton("Add link")).isDisabled()
        controls.first().focus()
        sequence.forEachIndexed {
            index, control ->
            if (index > 0) page.keyboard().press("Tab")
            assertThat(control).isFocused()
            assertEquals(
                true,
                control.evaluate("element => element.matches(':focus-visible')"),
            )
        }
    }

    /** Distinct synthetic product thumbnails make removal and ordering observable. */
    private fun editorImage(index: Int): ByteArray {
        val image = BufferedImage(
            96,
            96,
            BufferedImage.TYPE_INT_RGB,
        )
        val graphics = image.createGraphics()
        graphics.color = Color(
            238,
            230,
            219,
        )
        graphics.fillRect(
            0,
            0,
            96,
            96,
        )
        graphics.color = Color(
            101,
            67,
            42,
        )
        graphics.stroke = java.awt.BasicStroke(5f)
        graphics.drawRoundRect(
            32,
            14,
            32,
            48,
            24,
            24,
        )
        graphics.color = if (index == 0) Color(
            105,
            112,
            73,
        ) else Color(
            71,
            91,
            111,
        )
        graphics.fillRoundRect(
            8,
            34,
            80,
            50,
            18,
            18,
        )
        graphics.color = Color(
            161,
            108,
            71,
        )
        graphics.fillRect(
            28,
            34,
            7,
            50,
        )
        graphics.fillRect(
            61,
            34,
            7,
            50,
        )
        graphics.dispose()
        return ByteArrayOutputStream().also {
            ImageIO.write(
                image,
                "png",
                it,
            )
        }.toByteArray()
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

    /** Deterministic conversion rates for wishlist and item detail. */
    private fun serveDetailCurrencies(page: Page) {
        val currency = "${fixture.baseUrl}/api/currency"
        for ((path, body) in mapOf(
            "enabled" to "true",
            "currencies" to """[{"code":"EUR","name":"Euro"},{"code":"USD","name":"US Dollar"}]""",
            "rates" to """{"base":"USD","rates":{"USD":1,"EUR":0.5},"fetchedAtMillis":1700000000000}""",
        )) {
            page.route("$currency/$path") { route ->
                route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody(body))
            }
        }
    }

    /** Upload distinct, synthetic views through the same picker as an owner. */
    private fun uploadLampPhotos(
        page: Page,
        count: Int,
    ) {
        val scales = listOf(
            0.8,
            1.0,
            1.7,
            1.4,
            0.7,
            1.2,
        )
        scales.take(count).forEachIndexed { index, scale ->
            val image = BufferedImage(
                400,
                400,
                BufferedImage.TYPE_INT_RGB,
            )
            val graphics = image.createGraphics()
            graphics.color = Color(0xEBD6BC)
            graphics.fillRect(
                0,
                0,
                400,
                400,
            )
            graphics.translate(
                200.0,
                200.0,
            )
            graphics.scale(
                scale,
                scale,
            )
            graphics.color = Color(0xAA4522)
            graphics.fillRect(
                -28,
                -10,
                56,
                150,
            )
            graphics.fillOval(
                -76,
                120,
                152,
                36,
            )
            graphics.color = Color(0xEC6D32)
            graphics.fillArc(
                -136,
                -144,
                272,
                288,
                0,
                180,
            )
            graphics.dispose()
            val bytes = ByteArrayOutputStream()
            ImageIO.write(
                image,
                "png",
                bytes,
            )
            page.waitForFileChooser {
                button(
                    page,
                    "Add image",
                ).click()
            }.setFiles(
                FilePayload(
                    "lamp-$index.png",
                    "image/png",
                    bytes.toByteArray(),
                )
            )
            assertThat(page.locator(".content .form img")).hasCount(index + 1)
        }
    }

    /** Exercise the real item editor, public reads and inline booking across viewport changes. */
    @Test
    fun responsiveItemDetail() {
        val screenshots = Files.createDirectories(
            Path.of(
                System.getProperty("browser.artifactsDir"),
                "item-detail",
            )
        )
        val title = "Terracotta mushroom table lamp"
        val description = "For the little reading nook by the window. I’d love the warm terracotta finish " +
            "with a dimmer and a soft glow for evenings. Please check the base is under 18 cm wide " +
            "so it fits on the narrow shelf."
        val guide = "Clay Studio · Size and finish guide"
        val guideUrl = "https://shop.example/guide"
        val rawUrl = "https://shop.example/lighting/table-lamps/terracotta-mushroom-lamp?finish=burnt-orange&size=small"
        val widths = listOf(
            320,
            375,
            1280,
        )
        lateinit var owner: ResponsiveAccount
        lateinit var itemUrl: String

        fun trackBookingReads(page: Page): List<Request> {
            val reads = mutableListOf<Request>()
            page.onRequest { request ->
                if (request.url().startsWith("${fixture.baseUrl}/api/wishlistItemBooking/state/")) {
                    reads.add(request)
                }
            }
            return reads
        }

        fun checkLayout(
            page: Page,
            width: Int,
            state: String,
        ) {
            val detail = page.locator(".detail")
            assertThat(detail.locator("h1")).hasText(title)
            assertThat(detail.locator(".val")).hasText(description)
            assertThat(detail.locator(".pill").first()).hasText("High")
            val links = detail.locator("a")
            assertThat(links).hasCount(2)
            assertThat(links.first()).hasText(guide)
            assertThat(links.last()).hasText(rawUrl)
            assertThat(links.first()).hasAttribute(
                "href",
                guideUrl,
            )
            assertThat(links.last()).hasAttribute(
                "href",
                rawUrl,
            )
            assertShellFits(
                page,
                width,
            )
            assertTrue(
                detail.evaluate(
                    """d => {
                        const box = e => e.getBoundingClientRect();
                        const photo = box(d.querySelector('img.main-img'));
                        const title = box(d.querySelector('h1'));
                        const row = [...d.querySelectorAll('.gallery button')].map(box);
                        const actions = [...d.querySelectorAll('.actbar button')].map(box);
                        const directActions = [...d.querySelectorAll('.actbar > button')].map(box);
                        return Math.abs(photo.width - photo.height) < 1 && row.length === 5 &&
                            row.every(b => b.top === row[0].top && b.width >= 44 && b.right <= photo.right + 1) &&
                            (innerWidth > 760 ? title.left > photo.right :
                                Math.abs(photo.left - 16) <= 1 && Math.abs(photo.right - innerWidth + 16) <= 1 &&
                                title.top > row[0].bottom && actions.every(b => b.height >= 44) &&
                                directActions.every(b => b.width === title.width));
                    }"""
                ) as Boolean,
                "$state geometry at $width",
            )
            page.evaluate("document.fonts.ready.then(() => document.querySelector('.content').scrollTop = 0)")
            capture(
                page,
                screenshots.resolve("$state-$width.png"),
            )
        }

        fun checkPhoto(
            page: Page,
            number: Int,
            count: Int = 5,
        ) {
            val gallery = page.locator(".gallery")
            val option = gallery.locator("button[aria-pressed=true]")
            assertThat(option).hasAttribute(
                "aria-label",
                "Images $number / $count",
            )
            assertThat(option).hasCSS(
                "outline-style",
                "solid",
            )
            assertThat(gallery.locator("span")).hasText("$number / $count")
            assertThat(gallery.locator(".main-img")).hasAttribute(
                "src",
                option.locator("img").getAttribute("src"),
            )
            assertEquals(
                itemUrl,
                page.url(),
            )
        }

        withPage(
            "item-detail-owner",
            hasTouch = true,
        ) { _, page, _ ->
            val reads = trackBookingReads(page)
            val requests = ActiveRequests(page)
            serveDetailCurrencies(page)
            owner = prepareResponsiveAccount(
                page,
                "Reading nook",
                "USD",
            )
            page.navigate(owner.wishlistUrl)
            button(
                page,
                "Add Item",
            ).first().click()
            assertThat(page.locator("#item-units")).hasValue("USD")
            page.locator("#item-title").fill(title)
            page.locator("#item-desc").fill(description)
            page.locator("#item-price").fill("89")
            page.locator(".priopts").getByText("High").click()
            page.getByPlaceholder("Title (optional)").fill(guide)
            for (url in listOf(
                guideUrl,
                rawUrl,
            )) {
                page.getByPlaceholder("https://...").fill(url)
                button(
                    page,
                    "Add link",
                ).click()
            }
            uploadLampPhotos(
                page,
                6,
            )
            button(
                page,
                "Save",
            ).click()
            val lamp = page.locator(".content .card").getByText(title)
            lamp.waitFor()
            requests.waitForIdle()
            lamp.click()
            page.waitForURL("**/wishlist/*/item/*")
            itemUrl = page.url()
            page.setViewportSize(
                320,
                800,
            )
            val photos = page.locator(".gallery button")
            photos.last().tap()
            checkPhoto(
                page,
                6,
                6,
            )
            val actions = page.locator(".detail .actbar button")
            assertThat(actions).hasText("Edit")
            requests.waitForIdle()
            actions.click()
            assertThat(page.locator("#item-title")).hasValue(title)
            page.locator(".form img + button").last().click()
            button(
                page,
                "Save",
            ).click()
            for (width in widths) {
                page.setViewportSize(
                    width,
                    1450,
                )
                checkPhoto(
                    page,
                    1,
                )
                assertThat(actions).hasText("Edit")
                checkLayout(
                    page,
                    width,
                    "owner",
                )
                requests.waitForIdle()
                actions.click()
                assertThat(page.locator("#item-title")).hasValue(title)
                requests.waitForIdle()
                button(
                    page,
                    "Cancel",
                ).click()
            }

            actions.waitFor()
            requests.waitForIdle()
            page.navigate(owner.wishlistUrl)
            button(
                page,
                "Add Item",
            ).first().click()
            val unbroken = "TerracottaLampshade".repeat(4)
            assertThat(page.locator("#item-units")).hasValue("USD")
            page.locator("#item-title").fill(unbroken)
            page.locator("#item-desc").fill(unbroken.repeat(2))
            page.locator("#item-amount").fill("2")
            page.locator("#item-price").fill("89")
            val save = button(
                page,
                "Save",
            )
            save.click()
            val shade = page.locator(".content .card h3").filter(Locator.FilterOptions().setHasText(unbroken))
            shade.waitFor()
            requests.waitForIdle()
            shade.click()
            assertThat(page.locator(".gallery div.main-img")).isVisible()
            assertThat(photos).hasCount(0)
            assertThat(page.locator(".pricetag")).containsText("x2")
            for (width in widths) {
                page.setViewportSize(
                    width,
                    800,
                )
                assertShellFits(
                    page,
                    width,
                )
            }
            requests.waitForIdle()
            actions.click()
            assertThat(page.locator("#item-title")).hasValue(unbroken)
            uploadLampPhotos(
                page,
                1,
            )
            save.click()
            assertThat(page.locator(".gallery img.main-img")).isVisible()
            assertThat(photos).hasCount(0)
            requests.waitForIdle()
            assertTrue(reads.isEmpty())
        }

        lateinit var visitorRequests: ActiveRequests
        withPage(
            "item-detail-visitor",
            hasTouch = true,
            prepare = {
                visitorRequests = ActiveRequests(it)
                register(it)
            },
        ) { _, page, _ ->
            visitorRequests.waitForIdle()
            serveDetailCurrencies(page)
            page.navigate("${fixture.baseUrl}/user/${owner.profileId}/wishlists")
            val lamp = page.locator(".content").getByText(title)
            lamp.waitFor()
            visitorRequests.waitForIdle()
            lamp.click()
            val photos = page.locator(".gallery button")
            val actions = page.locator(".detail .actbar button")
            val price = page.locator(".detail .pricetag")
            val currency = page.locator(".detail select")
            for (width in widths) {
                page.setViewportSize(
                    width,
                    1450,
                )
                assertThat(actions).hasCount(2)
                assertThat(actions.first()).hasText("Copy to my wishlist")
                assertThat(actions.last()).hasText("Reserve this gift")
                checkPhoto(
                    page,
                    1,
                )
                photos.nth(1).tap()
                checkPhoto(
                    page,
                    2,
                )
                assertThat(price).containsText("89")
                checkLayout(
                    page,
                    width,
                    "visitor",
                )
                photos.last().press("Enter")
                checkPhoto(
                    page,
                    5,
                )
                assertThat(photos.last()).isFocused()
                for (control in listOf(
                    actions.first(),
                    actions.last(),
                    currency,
                    page.locator(".detail a").first(),
                    page.locator(".detail a").last(),
                )) {
                    page.keyboard().press("Tab")
                    assertThat(control).isFocused()
                }
                currency.selectOption("EUR")
                assertThat(price).containsText("44.5")
                currency.selectOption("")
                actions.last().click()
                assertThat(actions.last()).hasText("Cancel reservation")
                photos.first().press("Space")
                checkPhoto(
                    page,
                    1,
                )
                assertThat(page.locator(".actbar .pill")).hasText("Reserved by you")
                checkLayout(
                    page,
                    width,
                    "reserved",
                )
                actions.last().click()
                assertThat(actions.last()).hasText("Reserve this gift")
                assertThat(page.locator(".toast.show")).hasText("Reservation cancelled")
                assertThat(page.locator(".toast.show")).hasCount(0)
                assertThat(page.locator(".toast")).hasCSS(
                    "opacity",
                    "0",
                )
            }
        }

        withPage("item-detail-guest") { _, page, _ ->
            val requests = ActiveRequests(page)
            val reads = trackBookingReads(page)
            page.navigate(itemUrl)
            page.locator(".gallery button").first().waitFor()
            requests.waitForIdle()
            for (width in widths) {
                page.setViewportSize(
                    width,
                    1450,
                )
                assertThat(page.locator(".detail .actbar > *")).hasCount(0)
                checkLayout(
                    page,
                    width,
                    "guest",
                )
            }
            assertTrue(reads.isEmpty())
            page.navigate("${owner.wishlistUrl}/item/999999")
            page.waitForURL(owner.wishlistUrl)
        }
    }

    @Test
    fun responsiveWishlistDetail() {
        val listTitle = "Coffee and slow mornings at home with friends"
        val longItem = "TravelMugWithAnExtraLongUnbrokenTitleForNarrowScreens"
        val shortItem = "Ceramic pour-over set"
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "wishlist-detail")
        Files.createDirectories(screenshots)
        lateinit var account: ResponsiveAccount
        withPage("wishlist-detail-owner", prepare = { page ->
            serveDetailCurrencies(page)
            account = prepareResponsiveAccount(page, listTitle, defaultCurrency = "USD")
        }) { _, page, _ ->
            val requests = ActiveRequests(page)
            page.navigate(account.wishlistUrl)
            heading(page, listTitle).waitFor()
            page.setViewportSize(320, 740)
            assertThat(heading(page, "No items yet")).isVisible()
            assertThat(button(page, "Grid")).hasCount(0)
            assertThat(button(page, "Add Item")).isVisible()
            capture(page, screenshots.resolve("empty-320.png"))

            for ((item, price) in listOf(longItem to "42", shortItem to "27")) {
                button(page, "Add Item").first().click()
                assertThat(page.locator("#item-units")).hasValue("USD")
                page.locator("#item-title").fill(item)
                page.locator("#item-price").fill(price)
                button(page, "Save").click()
                assertThat(page.locator(".content .card h3").filter(Locator.FilterOptions().setHasText(item))).isVisible()
            }

            for (width in listOf(320, 375, 1280)) {
                page.setViewportSize(width, 740)
                val compact = width < 761
                button(page, "Grid").click()
                val cards = page.locator(".content .grid .card")
                assertThat(cards).hasCount(2)
                assertEquals(cards.nth(0).boundingBox().y, cards.nth(1).boundingBox().y)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("grid-$width.png"))
                button(page, "List").click()
                val rows = page.locator(".content .rows .row")
                assertThat(rows).hasCount(2)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("list-$width.png"))
                if (compact) {
                    button(page, "Options").click()
                    assertThat(page.locator("dialog[open]")).isVisible()
                }
                val controls = page.locator(if (compact) "dialog[open]" else ".content .toolbar")
                controls.locator("select").nth(0).selectOption("Title")
                controls.locator("select").nth(1).selectOption("EUR")
                assertThat(controls.locator("select").nth(1)).hasValue("EUR")
                assertThat(rows.first().locator("h3")).hasText(shortItem)
                assertThat(rows.first().locator(".rprice")).containsText("€")
                if (compact) {
                    capture(page, screenshots.resolve("options-$width.png"))
                    page.keyboard().press("Escape")
                    assertThat(button(page, "Options")).isFocused()
                    button(page, "Options").click()
                }
                button(page, "Edit").click()
                assertThat(heading(page, "Edit Wishlist")).isVisible()
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                heading(page, listTitle).waitFor()
                button(page, "Add Item").first().click()
                assertThat(heading(page, "New Item")).isVisible()
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                heading(page, listTitle).waitFor()
            }
        }

        for (width in listOf(320, 375)) {
            withPage("wishlist-detail-visitor-$width", prepare = { register(it) }) { context, page, _ ->
                context.grantPermissions(listOf("clipboard-read", "clipboard-write"))
                val requests = ActiveRequests(page)
                requests.waitForIdle()
                page.setViewportSize(width, 740)
                page.navigate(account.wishlistUrl)
                button(page, "Grid").click()
                page.locator(".content .grid").getByText(longItem).click()
                assertThat(heading(page, longItem)).isVisible()
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                button(page, "List").click()
                page.locator(".content .rows").getByText(shortItem).click()
                assertThat(heading(page, shortItem)).isVisible()
                requests.waitForIdle()
                page.navigate(account.wishlistUrl)
                button(page, "Copy to my profile").click()
                assertThat(page.getByText("Copy queued. It will appear in your profile shortly.")).isVisible()
                assertThat(button(page, "Copy to my profile")).isDisabled()
                capture(page, screenshots.resolve("copy-$width.png"))
                button(page, "Options").click()
                assertThat(button(page, "Edit")).hasCount(0)
                assertThat(page.locator("dialog[open] select")).hasCount(1)
                button(page, "Share").click()
                assertThat(page.getByText("Link copied to clipboard")).isVisible()
                assertEquals(account.wishlistUrl, page.evaluate("navigator.clipboard.readText()"))
            }
        }
    }

    private data class ResponsiveAccount(val username: String, val profileId: Long, val wishlistUrl: String)

    private fun prepareResponsiveAccount(
        page: Page,
        listTitle: String,
        defaultCurrency: String? = null,
    ): ResponsiveAccount {
        val requests = ActiveRequests(page)
        val username = register(page)
        button(page, "Settings").click()
        heading(page, "Edit profile").waitFor()
        val profileId = page.locator(".content .pagehead .subline").innerText().removePrefix("#").toLong()
        uploadAvatar(page)
        button(page, "My Lists").click()
        button(page, "New Wishlist").first().click()
        page.locator("#wl-title").fill(listTitle)
        defaultCurrency?.let { page.locator("#wl-default-units").fill(it) }
        button(page, "Save").click()
        page.locator(".content").getByText(listTitle, Locator.GetByTextOptions().setExact(true)).click()
        heading(page, listTitle).waitFor()
        page.waitForURL("**/wishlist/*")
        val wishlistUrl = page.url()
        requests.waitForIdle()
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

    /** Checks direct entry, validation, and both result layouts with synthetic completion responses. */
    @Test @Order(5) fun passwordChangeFitsMobileAndWorksOnDesktop() {
        val screenshots = Path.of(System.getProperty("browser.artifactsDir"), "password-change")
        Files.createDirectories(screenshots)
        val pending = "${fixture.baseUrl}/password-change/7/123e4567-e89b-42d3-a456-426614174000"

        for (width in listOf(320, 375, 1280)) {
            withPage("password-change-$width", hasTouch = width < 760) { _, page, _ ->
                val requests = ActiveRequests(page)
                page.setViewportSize(width, 700)
                var outcome = "Changed"
                var submissions = 0
                page.route("**/api/auth/completePasswordChange") { route ->
                    assertEquals("POST", route.request().method())
                    submissions++
                    route.fulfill(Route.FulfillOptions().setContentType("application/json").setBody("\"$outcome\""))
                }

                page.navigate(pending)
                val password = page.getByLabel("New password", Page.GetByLabelOptions().setExact(true))
                val confirmation = page.getByLabel("Confirm password", Page.GetByLabelOptions().setExact(true))
                val submit = button(page, "Change password")
                assertThat(heading(page, "Choose a new password")).isVisible()
                assertThat(submit).isDisabled()

                password.fill("short")
                confirmation.fill("different")
                assertThat(page.getByText("Passwords do not match")).isVisible()
                assertThat(page.getByText("Choose a password that meets the policy.")).isVisible()
                assertThat(submit).isDisabled()
                assertEquals(0, submissions)
                assertShellFits(page, width)

                password.fill("Synthetic-passphrase-42")
                assertThat(page.getByText("Choose a password that meets the policy.")).hasCount(0)
                capture(page, screenshots.resolve("$width-mismatch.png"))
                confirmation.fill("Synthetic-passphrase-42")
                assertThat(submit).isEnabled()
                if (width == 1280) confirmation.press("Enter") else submit.click()

                assertThat(page.getByRole(AriaRole.STATUS).filter(
                    Locator.FilterOptions().setHasText("Password changed. You can now sign in with the new password.")
                )).isVisible()
                assertThat(page).hasURL("${fixture.baseUrl}/password-changed")
                assertThat(password).hasCount(0)
                assertThat(confirmation).hasCount(0)
                assertEquals(1, submissions)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("$width-success.png"))
                button(page, "Continue").click()
                assertThat(heading(page, "Users")).isVisible()
                requests.waitForIdle()

                outcome = "InvalidApproval"
                page.navigate(pending)
                password.fill("Synthetic-passphrase-42")
                confirmation.fill("Synthetic-passphrase-42")
                submit.click()
                assertThat(page.getByRole(AriaRole.ALERT).filter(
                    Locator.FilterOptions().setHasText("This password-change link is no longer valid. Request a new email.")
                )).isVisible()
                assertThat(password).hasCount(0)
                assertThat(submit).hasCount(0)
                assertEquals(2, submissions)
                assertShellFits(page, width)
                capture(page, screenshots.resolve("$width-invalid-link.png"))
                button(page, "Continue").click()
                assertThat(heading(page, "Users")).isVisible()
                requests.waitForIdle()
            }
        }
    }

    /** Includes the unassigned option first, followed by the users in directory order. */
    private fun ownerChoices(page: Page) = page.locator(".form button[aria-pressed]")

    /** Exercises creation, discard, updates and persisted ownership against the served admin API. */
    @Test
    fun adminWishlistEditor() {
        val owner = "AlexandriaMontgomeryWilkinson"
        val similar = "AlexandriaMontgomeryWilliams"
        val screenshots = Path.of(
            System.getProperty("browser.artifactsDir"),
            "admin-wishlist-editor",
        )
        Files.createDirectories(screenshots)
        var ownerId = ""

        withPage("wishlist-similar-owner") {
            _, page, _ ->
            register(
                page,
                similar,
            )
        }
        withPage("wishlist-owner") {
            _, page, _ ->
            register(
                page,
                owner,
            )
            button(
                page,
                "Settings",
            ).click()
            heading(
                page,
                "Edit profile",
            ).waitFor()
            ownerId = page.locator(".content .pagehead .subline").innerText()
        }

        withPage(
            "admin-wishlist-editor",
            prepare = {
                page ->
                val requests = ActiveRequests(page)
                loginAsRoot(page)
                button(
                    page,
                    "Admin Panel",
                ).waitFor()
                requests.waitForIdle()
            },
        ) {
            _, page, _ ->
            val writes = mutableListOf<String>()
            page.onRequest {
                request ->
                if ("/api/admin/wishlists/" in request.url() && request.method() != "GET") {
                    writes.add(request.method())
                }
            }
            val content = page.locator(".content")
            val title = page.locator("#wl-title")
            val ownerField = page.locator("#wl-owner")
            val save = button(
                page,
                "Save",
            )
            val back = content.getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Back").setExact(true),
            )
            val choices = ownerChoices(page)
            val choice = choices.filter(Locator.FilterOptions().setHasText(owner))
            val other = choices.filter(Locator.FilterOptions().setHasText(similar))

            button(
                page,
                "Admin Panel",
            ).click()
            heading(
                page,
                "Admin Panel",
            ).waitFor()
            content.getByRole(
                AriaRole.BUTTON,
                Locator.GetByRoleOptions().setName("Wishlists").setExact(true),
            ).click()
            heading(
                page,
                "All Wishlists",
            ).waitFor()

            val pendingCreates = mutableListOf<Route>()
            page.route("**/api/admin/wishlists/create") {
                route ->
                pendingCreates.add(route)
            }

            for (width in listOf(
                320,
                375,
                1280,
            )) {
                val initial = "Garden $width"
                val updated = "Summer $width"
                val count = writes.size
                page.setViewportSize(
                    width,
                    800,
                )
                button(
                    page,
                    "Add Wishlist",
                ).click()
                assertThat(
                    heading(
                        page,
                        "New Wishlist",
                    ),
                ).isVisible()
                assertThat(save).isDisabled()
                assertThat(ownerField).isEnabled()
                ownerField.press("Enter")
                assertThat(choice).containsText(ownerId)
                ownerField.click()
                title.fill("  $initial  ")
                assertThat(title).hasValue("  $initial  ")
                assertThat(ownerField).isEnabled()
                assertThat(save).isDisabled()
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("create-$width.png"),
                )

                ownerField.press("Enter")
                assertThat(choice).containsText(ownerId)
                other.click()
                ownerField.click()
                choices.filter(Locator.FilterOptions().setHasText("Select owner")).click()
                assertThat(save).isDisabled()
                ownerField.click()
                choice.press("Enter")
                assertThat(ownerField).isFocused()
                assertThat(ownerField).containsText(owner)
                assertThat(ownerField).containsText(ownerId)
                ownerField.press("Space")
                assertThat(choice).hasAttribute(
                    "aria-pressed",
                    "true",
                )
                assertThat(other).hasAttribute(
                    "aria-pressed",
                    "false",
                )
                choice.scrollIntoViewIfNeeded()
                assertShellFits(
                    page,
                    width,
                )
                capture(
                    page,
                    screenshots.resolve("expanded-$width.png"),
                )
                ownerField.click()
                assertThat(save).isEnabled()

                back.click()
                button(
                    page,
                    "Cancel",
                ).click()
                assertThat(title).hasValue("  $initial  ")
                assertThat(ownerField).containsText(ownerId)
                save.click()
                page.waitForCondition {
                    pendingCreates.isNotEmpty()
                }
                assertThat(save).isDisabled()
                assertThat(title).isDisabled()
                assertThat(ownerField).isDisabled()
                pendingCreates.single().fulfill(Route.FulfillOptions().setStatus(300))
                pendingCreates.clear()
                assertEquals(
                    listOf("POST"),
                    writes.drop(count),
                )
                assertThat(page.getByRole(AriaRole.ALERT)).containsText("Could not save. Please try again.")
                assertThat(page.getByRole(AriaRole.ALERT)).isInViewport()
                assertThat(title).hasValue("  $initial  ")
                assertThat(save).isEnabled()
                capture(
                    page,
                    screenshots.resolve("save-failed-$width.png"),
                )
                save.click()
                page.waitForCondition {
                    pendingCreates.isNotEmpty()
                }
                pendingCreates.single().resume()
                pendingCreates.clear()

                val row = content.locator(".adminWishlistRow").filter(Locator.FilterOptions().setHasText(initial))
                assertThat(row).containsText("user $ownerId")
                row.click()

                fun openEdit(expected: String) {
                    assertThat(
                        heading(
                            page,
                            expected,
                        ),
                    ).isVisible()
                    button(
                        page,
                        "Edit Wishlist",
                    ).click()
                    assertThat(title).hasValue(expected)
                    assertThat(ownerField).containsText(owner)
                    assertThat(ownerField).containsText(ownerId)
                    assertThat(ownerField).isDisabled()
                    assertThat(save).isEnabled()
                }

                openEdit(initial)
                assertShellFits(
                    page,
                    width,
                )
                if (width < 760) {
                    val action = save.boundingBox()
                    val header = heading(
                        page,
                        "Edit Wishlist",
                    ).boundingBox()
                    val nav = page.locator(".sidebar").boundingBox()
                    assertTrue(action.height >= 44 && action.width == title.boundingBox().width)
                    assertTrue(nav.y - action.y - action.height in 0.0..48.0)
                    assertTrue(back.boundingBox().y < header.y + header.height)
                }
                capture(
                    page,
                    screenshots.resolve("edit-$width.png"),
                )
                title.fill("   ")
                assertThat(save).isDisabled()
                title.fill("Discard")
                back.click()
                assertThat(
                    button(
                        page,
                        "Confirm",
                    ),
                ).isInViewport()
                capture(
                    page,
                    screenshots.resolve("discard-$width.png"),
                )
                button(
                    page,
                    "Confirm",
                ).click()
                openEdit(initial)
                assertEquals(
                    count + 2,
                    writes.size,
                )

                title.fill("  $updated  ")
                failEditOnce(
                    page,
                    "/api/admin/wishlists/update/",
                    title,
                    "  $updated  ",
                    save,
                )
                assertEquals(
                    count + 2,
                    writes.size,
                )
                save.press("Enter")
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                openEdit(updated)
                assertThat(page.getByRole(AriaRole.ALERT)).hasCount(0)
                back.click()
                assertThat(
                    heading(
                        page,
                        updated,
                    ),
                ).isVisible()
                assertEquals(
                    listOf(
                        "POST",
                        "POST",
                        "PUT",
                    ),
                    writes.drop(count),
                )
                back.click()
            }
        }
    }

    /** Rejects one matching edit before fetch reaches the network, then verifies the retained draft. */
    private fun failEditOnce(
        page: Page,
        endpoint: String,
        title: Locator,
        draft: String,
        save: Locator,
    ) {
        page.evaluate(
            """endpoint => {
                const original = window.fetch;
                window.__editFailureCount = 0;
                window.fetch = function(url, init) {
                    if (String(url).includes(endpoint) && init && init.method === 'PUT') {
                        window.__editFailureCount++;
                        window.fetch = original;
                        return Promise.reject(new Error('Synthetic edit failure'));
                    }
                    return original.apply(this, arguments);
                };
            }""",
            endpoint,
        )
        assertThat(save).isEnabled()
        save.press("Enter")
        val alert = page.getByRole(AriaRole.ALERT)
        assertThat(alert).hasCount(1)
        assertThat(alert).containsText("Could not save. Please try again.")
        assertThat(title).hasValue(draft)
        assertThat(save).isEnabled()
        assertEquals(
            1,
            (page.evaluate("window.__editFailureCount") as Number).toInt(),
        )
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

    /** Waits for guest configuration before opening the initial desktop root login. */
    private fun loginAsRoot(page: Page) {
        page.navigate(fixture.baseUrl)
        button(page, "Register").first().waitFor()
        button(page, "Log in").first().click()
        page.locator("#auth-username").fill("root")
        page.locator("#auth-password").fill(fixture.rootPassword())
        button(page, "Submit").click()
    }

    private fun register(
        page: Page,
        username: String = "browser_${UUID.randomUUID().toString().replace("-", "").take(16)}",
    ): String {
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
        hasTouch: Boolean = false,
        trace: Boolean = true,
        prepare: (Page) -> Unit = {},
        block: (BrowserContext, Page, BrowserErrorCollector) -> Unit,
    ) {
        val context = fixture.newContext(hasTouch = hasTouch, trace = trace)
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
            if (trace) context.tracing().stop()
        } catch (failure: Throwable) {
            if (trace) fixture.captureFailure(context, page, testName)
            throw failure
        } finally {
            context.close()
        }
    }

}
