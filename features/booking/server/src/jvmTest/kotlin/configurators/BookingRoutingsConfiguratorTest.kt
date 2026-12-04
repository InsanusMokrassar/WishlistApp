package dev.inmo.wishlist.features.booking.server.configurators

import dev.inmo.micro_utils.ktor.server.configurators.ApplicationRoutingConfigurator
import dev.inmo.wishlist.features.booking.common.models.*
import dev.inmo.wishlist.features.booking.common.repo.BookingRepo
import dev.inmo.wishlist.features.booking.server.services.*
import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.wishlist.common.models.*
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistItemRepo
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import kotlin.test.*

/** Characterizes mounted booking routes using the real service and in-memory repositories. */
class BookingRoutingsConfiguratorTest {
    /** Authenticated wishlist owner. */
    private val owner = UserId(1)

    /** Caller who reserves the item. */
    private val booker = UserId(2)

    /** Other authenticated caller. */
    private val other = UserId(3)

    /** Wishlist belonging to the owner. */
    private val wishlist = RegisteredWishlist(
        WishlistId(20),
        owner,
        "List",
    )

    /** Item belonging to the wishlist. */
    private val item = RegisteredWishlistItem(
        WishlistItemId(10),
        wishlist.id,
        "Bicycle",
    )

    /** Signed boundary item to check exact ID forwarding. */
    private val boundary = item.copy(id = WishlistItemId(Long.MIN_VALUE))

    /** Item whose parent is absent. */
    private val detached = item.copy(
        id = WishlistItemId(11),
        wishlistId = WishlistId(999),
    )

    /** In-memory booking store. */
    private val bookings = FakeBookingRepo()

    /** In-memory item store. */
    private val itemRepo = FakeWishlistItemRepo(
        listOf(
            item,
            boundary,
            detached,
        ).associateBy {
            it.id
        },
    )

    /** In-memory wishlist store. */
    private val wishlists = FakeWishlistRepo(mapOf(wishlist.id to wishlist))

    /** Item lookup count, used to observe rejected requests. */
    private var itemLookups = 0

    /** Repository wrapper that counts service lookups. */
    private val observedItems = object : WishlistItemRepo by itemRepo {
        override suspend fun getById(id: WishlistItemId): RegisteredWishlistItem? {
            itemLookups++
            return itemRepo.getById(id)
        }
    }

    /** Installs the production API mount and a deterministic test bearer provider. */
    private fun Application.setup(bookingRepo: BookingRepo = bookings) {
        install(Authentication) {
            bearer {
                authenticate { credential ->
                    when (credential.token) {
                        "owner" -> owner
                        "booker" -> booker
                        "other" -> other
                        "untyped" -> UserIdPrincipal("untyped")
                        else -> null
                    }
                }
            }
        }
        install(ContentNegotiation) {
            json(
                Json {
                    useArrayPolymorphism = true
                },
            )
        }
        val service = BookingService(
            bookingRepo,
            observedItems,
            wishlists,
        )
        val api = APIApplicationRoutingConfigurator(listOf(BookingRoutingsConfigurator(service)))
        with(ApplicationRoutingConfigurator(listOf(api))) {
            configure()
        }
    }

    /** Authentication and decoding failures stop before the service accesses item storage. */
    @Test
    fun authenticationAndParsingPrecedeService() = testApplication {
        application {
            setup()
        }
        val endpoints = listOf(
            HttpMethod.Get to "state",
            HttpMethod.Post to "book",
            HttpMethod.Post to "cancel",
        )
        for ((method, path) in endpoints) {
            for (token in listOf(
                null,
                "invalid",
                "untyped",
            )) {
                val response = client.request("/api/wishlistItemBooking/$path/not-a-number") {
                    this.method = method
                    if (token != null) bearerAuth(token)
                }
                assertEquals(
                    HttpStatusCode.Unauthorized,
                    response.status,
                )
            }
            for (id in listOf(
                "not-a-number",
                "9223372036854775808",
            )) {
                val response = client.request("/api/wishlistItemBooking/$path/$id") {
                    this.method = method
                    bearerAuth("booker")
                }
                assertEquals(
                    HttpStatusCode.BadRequest,
                    response.status,
                )
            }
            val missingSelector = client.request("/api/wishlistItemBooking/$path") {
                this.method = method
                bearerAuth("booker")
            }
            assertEquals(
                HttpStatusCode.NotFound,
                missingSelector.status,
            )
            assertEquals(
                0,
                itemLookups,
            )
            for (id in listOf(
                "999",
                "11",
            )) {
                val response = client.request("/api/wishlistItemBooking/$path/$id") {
                    this.method = method
                    bearerAuth("booker")
                }
                assertEquals(
                    HttpStatusCode.NotFound,
                    response.status,
                )
            }
            itemLookups = 0
        }
        for (token in listOf(
            null,
            "invalid",
            "untyped",
        )) {
            val response = client.get("/api/wishlistItemBooking/myPresentsBooks") {
                if (token != null) bearerAuth(token)
            }
            assertEquals(
                HttpStatusCode.Unauthorized,
                response.status,
            )
        }
        assertTrue(bookings.getAll().isEmpty())
        val response = client.get("/api/wishlistItemBooking/state/-9223372036854775808") {
            bearerAuth("booker")
        }
        assertEquals(
            HttpStatusCode.OK,
            response.status,
        )
    }

    /** A failed write returns a sanitized 500 and leaves the booking store unchanged. */
    @Test
    fun creationFailureReturnsSanitizedErrorWithoutMutation() = testApplication {
        val failing = object : BookingRepo by bookings {
            override suspend fun create(values: List<NewBooking>): List<RegisteredBooking> {
                error("private repository failure")
            }
        }
        application {
            setup(failing)
        }
        val response = client.post("/api/wishlistItemBooking/book/10") {
            bearerAuth("booker")
        }
        assertEquals(
            HttpStatusCode.InternalServerError,
            response.status,
        )
        assertFalse(response.bodyAsText().contains("private repository failure"))
        assertTrue(bookings.getAll().isEmpty())
    }

    /** Permissions, mutations and anonymous serialized states survive the route boundary. */
    @Test
    fun mountedRoutesPreserveBookingRulesAndWireStates() = testApplication {
        application {
            setup()
        }
        suspend fun request(
            method: HttpMethod,
            path: String,
            token: String,
        ) = client.request("/api/wishlistItemBooking/$path") {
            this.method = method
            bearerAuth(token)
        }
        suspend fun state(
            token: String,
            name: String,
        ) {
            val response = request(
                HttpMethod.Get,
                "state/10",
                token,
            )
            assertEquals(
                HttpStatusCode.OK,
                response.status,
            )
            val expected = Json.parseToJsonElement("[\"dev.inmo.wishlist.features.booking.common.models.BookingState.$name\",{}]")
            assertEquals(
                expected,
                Json.parseToJsonElement(response.bodyAsText()),
            )
        }
        suspend fun status(
            expected: HttpStatusCode,
            method: HttpMethod,
            path: String,
            token: String,
        ) {
            assertEquals(
                expected,
                request(
                    method,
                    path,
                    token,
                ).status,
            )
        }
        suspend fun ownerDenied() {
            status(
                HttpStatusCode.Forbidden,
                HttpMethod.Get,
                "state/10",
                "owner",
            )
            status(
                HttpStatusCode.Forbidden,
                HttpMethod.Post,
                "book/10",
                "owner",
            )
            status(
                HttpStatusCode.Forbidden,
                HttpMethod.Post,
                "cancel/10",
                "owner",
            )
        }
        ownerDenied()
        state(
            "booker",
            "Free",
        )
        status(
            HttpStatusCode.OK,
            HttpMethod.Post,
            "book/10",
            "booker",
        )
        val saved = bookings.getAll()
        assertEquals(
            1,
            saved.size,
        )
        status(
            HttpStatusCode.Conflict,
            HttpMethod.Post,
            "book/10",
            "other",
        )
        status(
            HttpStatusCode.Forbidden,
            HttpMethod.Post,
            "cancel/10",
            "other",
        )
        ownerDenied()
        assertEquals(
            saved,
            bookings.getAll(),
        )
        state(
            "booker",
            "BookedByMe",
        )
        state(
            "other",
            "Booked",
        )
        val otherPresents = request(
            HttpMethod.Get,
            "myPresentsBooks",
            "other",
        )
        assertEquals(
            Json.parseToJsonElement("[]"),
            Json.parseToJsonElement(otherPresents.bodyAsText()),
        )
        status(
            HttpStatusCode.OK,
            HttpMethod.Post,
            "cancel/10",
            "booker",
        )
        state(
            "booker",
            "Free",
        )
        status(
            HttpStatusCode.OK,
            HttpMethod.Post,
            "cancel/10",
            "booker",
        )
        assertTrue(bookings.getAll().isEmpty())
    }
}
