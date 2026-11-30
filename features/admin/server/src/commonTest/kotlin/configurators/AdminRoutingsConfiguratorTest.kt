package dev.inmo.wishlist.features.admin.server.configurators

import dev.inmo.wishlist.features.admin.common.Constants
import dev.inmo.wishlist.features.admin.server.AdminFeature
import dev.inmo.wishlist.features.admin.server.FakePasswordsRepo
import dev.inmo.wishlist.features.admin.server.FakeUsersRepo
import dev.inmo.wishlist.features.admin.server.FakeWishlistItemRepo
import dev.inmo.wishlist.features.admin.server.FakeWishlistRepo
import dev.inmo.wishlist.features.admin.server.NoopRolesRepo
import dev.inmo.wishlist.features.admin.server.UsersManagementFeature
import dev.inmo.wishlist.features.auth.server.services.AuthFeatureService
import dev.inmo.wishlist.features.auth.server.repo.PasswordsRepo
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.email.common.models.EmailChangeCooldown
import dev.inmo.wishlist.features.email.server.services.EmailVerificationAccountCoordinator
import dev.inmo.wishlist.features.roles.common.models.FunctionalityId
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.models.NewUser
import dev.inmo.wishlist.features.users.common.models.RegisteredUser
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import dev.inmo.wishlist.features.users.common.repo.ExposedUsersRepo
import dev.inmo.wishlist.features.users.common.repo.exceptions.DuplicateUserFieldException
import dev.inmo.wishlist.features.users.common.repo.exceptions.EmailChangeCooldownException
import dev.inmo.wishlist.features.wishlist.common.models.RegisteredWishlist
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlist
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlistItem
import dev.inmo.wishlist.features.wishlist.common.models.Priority
import dev.inmo.wishlist.features.wishlist.common.models.RegisteredWishlistItem
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemId
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemLink
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistRepo
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistItemRepo
import dev.inmo.wishlist.features.wishlist.server.services.WishlistService
import io.ktor.client.request.request
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.application.install
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.bearer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.ktor.serialization.kotlinx.json.json
import korlibs.time.DateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.mindrot.jbcrypt.BCrypt
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Verifies guarded admin route behavior using controlled repositories. */
class AdminRoutingsConfiguratorTest {
    /** Identity resolved for the root bearer token. */
    private val rootId = UserId(1L)

    /** Identity resolved for the ordinary bearer token. */
    private val otherId = UserId(2L)

    /** Seeded target with an approved email and an ID distinct from both bearer callers. */
    private val user = RegisteredUser(
        UserId(17L),
        Username("alice"),
        Email("alice@example.com"),
        emailApproved = true,
    )

    /** Checks that all admin routes deny missing, rejected and ordinary credentials before protected input or access. */
    @Test
    fun everyAdminRouteRejectsUnauthenticatedAndNonAdminCallersBeforeInput() = testApplication {
        val accesses = mutableListOf<String>()
        val receives = mutableListOf<Unit>()
        val userBacking = FakeUsersRepo(mapOf(user.id to user))
        val users = object : UsersRepo by userBacking {
            /** Records a users list call and delegates to the backing repository. */
            override suspend fun getAll(): Map<UserId, RegisteredUser> {
                accesses += "users.getAll"
                return userBacking.getAll()
            }

            /**
             * Records a user lookup and delegates to the backing repository.
             *
             * @return The user, or null when the ID is absent.
             */
            override suspend fun getById(id: UserId): RegisteredUser? {
                accesses += "users.getById"
                return userBacking.getById(id)
            }

            /** Records a user create call and returns the rows created by the backing repository. */
            override suspend fun create(values: List<NewUser>): List<RegisteredUser> {
                accesses += "users.create"
                return userBacking.create(values)
            }

            /**
             * Records a user update and delegates to the backing repository.
             *
             * @return The updated user, or null when the ID is absent.
             */
            override suspend fun update(
                id: UserId,
                value: NewUser,
            ): RegisteredUser? {
                accesses += "users.update"
                return userBacking.update(
                    id,
                    value,
                )
            }

            /**
             * Records a username update and delegates to the backing repository.
             *
             * @return The renamed user, or null when the ID is absent.
             */
            override suspend fun updateUsername(
                id: UserId,
                username: Username,
            ): RegisteredUser? {
                accesses += "users.updateUsername"
                return userBacking.updateUsername(
                    id,
                    username,
                )
            }

            /** Records a user existence check and returns the backing repository decision. */
            override suspend fun contains(id: UserId): Boolean {
                accesses += "users.contains"
                return userBacking.contains(id)
            }
        }
        val wishlistBacking = FakeWishlistRepo()
        val wishlists = object : WishlistRepo by wishlistBacking {
            /** Records a wishlist list call and delegates to the backing repository. */
            override suspend fun getAll(): Map<WishlistId, RegisteredWishlist> {
                accesses += "wishlists.getAll"
                return wishlistBacking.getAll()
            }

            /**
             * Records a wishlist lookup and delegates to the backing repository.
             *
             * @return The wishlist, or null when the ID is absent.
             */
            override suspend fun getById(id: WishlistId): RegisteredWishlist? {
                accesses += "wishlists.getById"
                return wishlistBacking.getById(id)
            }

            /** Records an owner-scoped list call and returns the matching wishlists from the backing repository. */
            override suspend fun getByUserId(userId: UserId): List<RegisteredWishlist> {
                accesses += "wishlists.getByUserId"
                return wishlistBacking.getByUserId(userId)
            }

            /** Records a wishlist create call and returns the rows created by the backing repository. */
            override suspend fun create(values: List<NewWishlist>): List<RegisteredWishlist> {
                accesses += "wishlists.create"
                return wishlistBacking.create(values)
            }

            /**
             * Records a wishlist update and delegates to the backing repository.
             *
             * @return The updated wishlist, or null when the ID is absent.
             */
            override suspend fun update(
                id: WishlistId,
                value: NewWishlist,
            ): RegisteredWishlist? {
                accesses += "wishlists.update"
                return wishlistBacking.update(
                    id,
                    value,
                )
            }

            /** Records a wishlist existence check and returns the backing repository decision. */
            override suspend fun contains(id: WishlistId): Boolean {
                accesses += "wishlists.contains"
                return wishlistBacking.contains(id)
            }
        }
        val itemBacking = FakeWishlistItemRepo()
        val items = object : WishlistItemRepo by itemBacking {
            /** Records a wishlist-scoped item read and returns the backing repository result. */
            override suspend fun getByWishlistId(wishlistId: WishlistId): List<RegisteredWishlistItem> {
                accesses += "items.getByWishlistId"
                return itemBacking.getByWishlistId(wishlistId)
            }

            /** Records an item create call and returns the rows created by the backing repository. */
            override suspend fun create(values: List<NewWishlistItem>): List<RegisteredWishlistItem> {
                accesses += "items.create"
                return itemBacking.create(values)
            }

            /**
             * Records an item update and delegates to the backing repository.
             *
             * @return The backing fake result, which is the existing item or null when the ID is absent.
             */
            override suspend fun update(
                id: WishlistItemId,
                value: NewWishlistItem,
            ): RegisteredWishlistItem? {
                accesses += "items.update"
                return itemBacking.update(
                    id,
                    value,
                )
            }

            /** Records an item existence check and returns the backing repository decision. */
            override suspend fun contains(id: WishlistItemId): Boolean {
                accesses += "items.contains"
                return itemBacking.contains(id)
            }
        }
        val roleCalls = mutableListOf<Pair<UserId, FunctionalityId>>()
        val roles = object : RolesFeature {
            /**
             * Records the checked caller and functionality.
             *
             * @return True only when the caller ID matches the configured root ID.
             */
            override suspend fun isFunctionalityAvailable(
                userId: UserId,
                functionalityId: FunctionalityId,
            ): Boolean {
                roleCalls += userId to functionalityId
                return userId == rootId
            }
        }
        val passwords = RecordingPasswordsRepo()
        installAdminRoutes(
            users,
            wishlists = wishlists,
            wishlistItems = items,
            roles = roles,
            receives = receives,
            passwords = passwords,
        )
        val routes = listOf(
            Triple(
                HttpMethod.Get,
                "users/getAll",
                "",
            ),
            Triple(
                HttpMethod.Get,
                "users/getById/17",
                "",
            ),
            Triple(
                HttpMethod.Post,
                "users/create",
                """{"username":"new","password":"secret"}""",
            ),
            Triple(
                HttpMethod.Put,
                "users/update/17",
                """{"username":"new"}""",
            ),
            Triple(
                HttpMethod.Put,
                "users/setUsername/17",
                "\"new\"",
            ),
            Triple(
                HttpMethod.Put,
                "users/setPassword/17",
                "\"secret\"",
            ),
            Triple(
                HttpMethod.Delete,
                "users/delete/17",
                "",
            ),
            Triple(
                HttpMethod.Get,
                "wishlists/getAll",
                "",
            ),
            Triple(
                HttpMethod.Get,
                "wishlists/getByUserId/2",
                "",
            ),
            Triple(
                HttpMethod.Get,
                "wishlists/getById/31",
                "",
            ),
            Triple(
                HttpMethod.Post,
                "wishlists/create",
                """{"userId":2,"title":"new"}""",
            ),
            Triple(
                HttpMethod.Put,
                "wishlists/update/31",
                """{"title":"new"}""",
            ),
            Triple(
                HttpMethod.Delete,
                "wishlists/delete/31",
                "",
            ),
            Triple(
                HttpMethod.Get,
                "wishlistItems/getByWishlistId/31",
                "",
            ),
            Triple(
                HttpMethod.Post,
                "wishlistItems/create",
                """{"wishlistId":31,"title":"new"}""",
            ),
            Triple(
                HttpMethod.Put,
                "wishlistItems/update/71",
                """{"wishlistId":31,"title":"new"}""",
            ),
            Triple(
                HttpMethod.Delete,
                "wishlistItems/delete/71",
                "",
            ),
        )
        routes.forEach {
            (
            method,
            path,
            body,
        ) ->
            listOf(
                null,
                "Bearer invalid",
                "Bearer other",
            ).forEach {
                authorization ->
                val response = client.request("/api/admin/$path") {
                    this.method = method
                    authorization?.let {
                        header(
                            HttpHeaders.Authorization,
                            it,
                        )
                    }
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
                assertEquals(
                    if (authorization == null || authorization == "Bearer invalid") HttpStatusCode.Unauthorized else HttpStatusCode.Forbidden,
                    response.status,
                    "$method $path",
                )
                assertEquals(
                    "",
                    response.bodyAsText(),
                )
                assertEquals(
                    emptyList(),
                    accesses,
                )
                assertEquals(
                    emptyList(),
                    receives,
                )
                assertEquals(
                    0,
                    passwords.writes,
                )
                assertEquals(
                    0,
                    passwords.removals,
                )
                assertEquals(
                    0,
                    passwords.reads,
                )
            }
        }
        assertEquals(
            List(17) {
                otherId to Constants.adminPanelFunctionalityId
            },
            roleCalls,
        )
        listOf(
            "users/setUsername/bad" to "\"valid\"",
            "users/setUsername/17" to "{",
        ).forEach {
            (
            path,
            body,
        ) ->
            val response = client.put("/api/admin/$path") {
                header(
                    HttpHeaders.Authorization,
                    "Bearer other",
                )
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            assertEquals(
                HttpStatusCode.Forbidden,
                response.status,
            )
            assertEquals(
                "",
                response.bodyAsText(),
            )
            assertEquals(
                emptyList(),
                accesses,
            )
            assertEquals(
                emptyList(),
                receives,
            )
        }
        assertEquals(
            List(19) {
                otherId to Constants.adminPanelFunctionalityId
            },
            roleCalls,
        )
        val numericRoutes = listOf(
            HttpMethod.Get to "users/getById",
            HttpMethod.Put to "users/update",
            HttpMethod.Put to "users/setUsername",
            HttpMethod.Put to "users/setPassword",
            HttpMethod.Delete to "users/delete",
            HttpMethod.Get to "wishlists/getByUserId",
            HttpMethod.Get to "wishlists/getById",
            HttpMethod.Put to "wishlists/update",
            HttpMethod.Delete to "wishlists/delete",
            HttpMethod.Get to "wishlistItems/getByWishlistId",
            HttpMethod.Put to "wishlistItems/update",
            HttpMethod.Delete to "wishlistItems/delete",
        )
        numericRoutes.forEach {
            (
            method,
            path,
        ) ->
            listOf(
                "bad",
                "9223372036854775808",
            ).forEach {
                parameter ->
                val response = client.request("/api/admin/$path/$parameter") {
                    this.method = method
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody("\"valid\"")
                }
                assertEquals(
                    HttpStatusCode.BadRequest,
                    response.status,
                )
                assertEquals(
                    "",
                    response.bodyAsText(),
                )
                assertEquals(
                    emptyList(),
                    accesses,
                )
                assertEquals(
                    emptyList(),
                    receives,
                )
            }
        }
        val malformed = client.put("/api/admin/users/setUsername/17") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("{")
        }
        assertEquals(
            HttpStatusCode.BadRequest,
            malformed.status,
        )
        assertEquals(
            emptyList(),
            accesses,
        )
        assertEquals(
            1,
            receives.size,
        )
    }

    /** Checks malformed and overflowing numeric parameters across all route families. */
    @Test
    fun numericParametersRejectMalformedValuesAcrossResourceGroups() = testApplication {
        installAdminRoutes(FakeUsersRepo(mapOf(user.id to user)))
        val routes = listOf(
            HttpMethod.Get to "users/getById",
            HttpMethod.Put to "users/update",
            HttpMethod.Put to "users/setUsername",
            HttpMethod.Put to "users/setPassword",
            HttpMethod.Delete to "users/delete",
            HttpMethod.Get to "wishlists/getByUserId",
            HttpMethod.Get to "wishlists/getById",
            HttpMethod.Put to "wishlists/update",
            HttpMethod.Delete to "wishlists/delete",
            HttpMethod.Get to "wishlistItems/getByWishlistId",
            HttpMethod.Put to "wishlistItems/update",
            HttpMethod.Delete to "wishlistItems/delete",
        )
        routes.forEach {
            (
            method,
            path,
        ) ->
            listOf(
                "bad",
                "9223372036854775808",
            ).forEach {
                value ->
                val response = client.request("/api/admin/$path/$value") {
                    this.method = method
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody("{")
                }
                assertEquals(
                    HttpStatusCode.BadRequest,
                    response.status,
                    "$method $path/$value",
                )
            }
        }
    }

    /** Distinguishes an accepted signed identifier from an unmatched path segment. */
    @Test
    fun signedAndMissingIdentifiersReachDifferentBoundaries() = testApplication {
        val backing = FakeUsersRepo(mapOf(user.id to user))
        val reads = mutableListOf<UserId>()
        val users = object : UsersRepo by backing {
            /**
             * Records the lookup ID and delegates to the backing repository.
             *
             * @return The matching user, or null when the ID is absent.
             */
            override suspend fun getById(id: UserId): RegisteredUser? {
                reads += id
                return backing.getById(id)
            }
        }
        installAdminRoutes(users)
        val signed = client.request("/api/admin/users/getById/-17") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
        }
        assertEquals(
            HttpStatusCode.NotFound,
            signed.status,
        )
        assertEquals(
            "",
            signed.bodyAsText(),
        )
        assertEquals(
            listOf(UserId(-17)),
            reads,
        )
        reads.clear()
        val missing = client.request("/api/admin/users/getById") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
        }
        assertEquals(
            HttpStatusCode.NotFound,
            missing.status,
        )
        assertEquals(
            emptyList(),
            reads,
        )
    }

    /** Checks capability withdrawal for the same caller and distinct target. */
    @Test
    fun adminCapabilityIsCheckedForEachRequestAndCanBeRevoked() = testApplication {
        val calls = mutableListOf<Pair<UserId, FunctionalityId>>()
        var allowed = true
        val roles = object : RolesFeature {
            /**
             * Records the caller and functionality checked for each request.
             *
             * @return The current fixture capability decision, which can change between requests.
             */
            override suspend fun isFunctionalityAvailable(
                userId: UserId,
                functionalityId: FunctionalityId,
            ): Boolean {
                calls += userId to functionalityId
                return allowed
            }
        }
        val backing = FakeUsersRepo(mapOf(user.id to user))
        val reads = mutableListOf<UserId>()
        val users = object : UsersRepo by backing {
            /**
             * Records the target ID and delegates to the backing repository.
             *
             * @return The matching user, or null when the ID is absent.
             */
            override suspend fun getById(id: UserId): RegisteredUser? {
                reads += id
                return backing.getById(id)
            }
        }
        installAdminRoutes(
            users,
            roles = roles,
        )
        val first = client.request("/api/admin/users/getById/17") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
        }
        allowed = false
        val second = client.request("/api/admin/users/getById/17") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
        }
        assertEquals(
            HttpStatusCode.OK,
            first.status,
        )
        assertEquals(
            HttpStatusCode.Forbidden,
            second.status,
        )
        assertEquals(
            "",
            second.bodyAsText(),
        )
        assertEquals(
            Json.parseToJsonElement("{\"id\":17,\"username\":\"alice\",\"email\":\"alice@example.com\",\"emailApproved\":true}"),
            Json.parseToJsonElement(first.bodyAsText()),
        )
        assertEquals(
            listOf(user.id),
            reads,
        )
        assertEquals(
            listOf(
            rootId to Constants.adminPanelFunctionalityId,
            rootId to Constants.adminPanelFunctionalityId,
        ),
            calls,
        )
    }

    /** Checks cross-owner update forwarding and its unwrapped response. */
    @Test
    fun crossOwnerWishlistUpdatePreservesOwnerAndUnits() = testApplication {
        val id = WishlistId(31L)
        val original = RegisteredWishlist(
            id,
            otherId,
            "old",
            "EUR",
        )
        val backing = FakeWishlistRepo(mapOf(id to original))
        val writes = mutableListOf<Pair<WishlistId, NewWishlist>>()
        val wishlists = object : WishlistRepo by backing {
            /**
             * Records the exact wishlist command and delegates to the backing repository.
             *
             * @return The updated wishlist, or null when the ID is absent.
             */
            override suspend fun update(
                id: WishlistId,
                value: NewWishlist,
            ): RegisteredWishlist? {
                writes += id to value
                return backing.update(
                    id,
                    value,
                )
            }
        }
        installAdminRoutes(
            FakeUsersRepo(mapOf(user.id to user)),
            wishlists = wishlists,
        )
        val response = client.put("/api/admin/wishlists/update/31") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("{\"title\":\"new\",\"defaultPriceUnits\":\"USD\"}")
        }
        assertEquals(
            HttpStatusCode.OK,
            response.status,
        )
        assertEquals(
            original.copy(title = "new"),
            wishlists.getById(id),
        )
        assertEquals(
            listOf(
                id to NewWishlist(
                    otherId,
                    "new",
                    "EUR",
                ),
            ),
            writes,
        )
        assertEquals(
            Json.parseToJsonElement("{\"id\":31,\"userId\":2,\"title\":\"new\",\"defaultPriceUnits\":\"EUR\"}"),
            Json.parseToJsonElement(response.bodyAsText()),
        )
    }

    /** Checks resource-specific update and deletion outcomes at the installed routes. */
    @Test
    fun wishlistUpdateAndDeletesPreserveResourceOutcomes() = testApplication {
        val id = WishlistId(31)
        val original = RegisteredWishlist(
            id,
            otherId,
            "old",
            "EUR",
        )
        val backing = FakeWishlistRepo(mapOf(id to original))
        val reads = mutableListOf<WishlistId>()
        val writes = mutableListOf<Pair<WishlistId, NewWishlist>>()
        val wishlists = object : WishlistRepo by backing {
            /**
             * Records the requested wishlist ID and delegates to the backing repository.
             *
             * @return The matching wishlist, or null when the ID is absent.
             */
            override suspend fun getById(id: WishlistId): RegisteredWishlist? {
                reads += id
                return backing.getById(id)
            }

            /**
             * Records the attempted wishlist update and leaves the backing repository untouched.
             *
             * @return Null to simulate an unsuccessful write.
             */
            override suspend fun update(
                id: WishlistId,
                value: NewWishlist,
            ): RegisteredWishlist? {
                writes += id to value
                return null
            }
        }
        installAdminRoutes(
            FakeUsersRepo(),
            wishlists = wishlists,
        )
        suspend fun request(
            method: HttpMethod,
            path: String,
            body: String = "",
        ) =
            client.request("/api/admin/wishlists/$path") {
                this.method = method
                header(
                    HttpHeaders.Authorization,
                    "Bearer root",
                )
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        val missing = request(
            HttpMethod.Put,
            "update/999",
            "{\"title\":\"new\"}",
        )
        assertEquals(
            HttpStatusCode.NotFound,
            missing.status,
        )
        assertEquals(
            "",
            missing.bodyAsText(),
        )
        assertEquals(
            listOf(WishlistId(999)),
            reads,
        )
        assertEquals(
            emptyList(),
            writes,
        )
        val failed = request(
            HttpMethod.Put,
            "update/31",
            "{\"title\":\"new\",\"defaultPriceUnits\":\"USD\"}",
        )
        assertEquals(
            HttpStatusCode.InternalServerError,
            failed.status,
        )
        assertEquals(
            "",
            failed.bodyAsText(),
        )
        assertEquals(
            listOf(
                id to NewWishlist(
                    otherId,
                    "new",
                    "EUR",
                ),
            ),
            writes,
        )
        assertEquals(
            original,
            backing.getById(id),
        )
        assertEquals(
            HttpStatusCode.OK,
            request(
            HttpMethod.Delete,
            "delete/31",
        ).status,
        )
        assertEquals(
            null,
            backing.getById(id),
        )
        assertEquals(
            HttpStatusCode.NotFound,
            request(
            HttpMethod.Delete,
            "delete/31",
        ).status,
        )
    }

    /** Checks cross-owner item forwarding, mixed link decoding, failure responses and deletion. */
    @Test
    fun itemUpdateCreateFailureAndDeletePreserveOutcomes() = testApplication {
        val id = WishlistItemId(71)
        val storedParent = RegisteredWishlist(
            WishlistId(52),
            rootId,
            "stored",
            "EUR",
        )
        val suppliedParent = RegisteredWishlist(
            WishlistId(51),
            otherId,
            "supplied",
            "EUR",
        )
        val original = RegisteredWishlistItem(
            id,
            storedParent.id,
            "old",
        )
        val backing = FakeWishlistItemRepo(mapOf(id to original))
        val writes = mutableListOf<Pair<WishlistItemId, NewWishlistItem>>()
        var returnItem = true
        val creates = mutableListOf<List<NewWishlistItem>>()
        val items = object : WishlistItemRepo by backing {
            /**
             * Records the item ID and update command without writing to the backing repository.
             *
             * @return A response fixture with the submitted parent, title and links and default remaining fields, or null when failure is enabled.
             */
            override suspend fun update(
                id: WishlistItemId,
                value: NewWishlistItem,
            ): RegisteredWishlistItem? {
                writes += id to value
                return if (returnItem) RegisteredWishlistItem(
                    id = id,
                    wishlistId = value.wishlistId,
                    title = value.title,
                    links = value.links,
                ) else null
            }

            /**
             * Records the submitted items and leaves the backing repository untouched.
             *
             * @return An empty list to simulate a create that produced no items.
             */
            override suspend fun create(values: List<NewWishlistItem>): List<RegisteredWishlistItem> {
                creates += values
                return emptyList()
            }
        }
        installAdminRoutes(
            FakeUsersRepo(),
            wishlists = FakeWishlistRepo(
                mapOf(
                    storedParent.id to storedParent,
                    suppliedParent.id to suppliedParent,
                ),
            ),
            wishlistItems = items,
        )
        val body = """{"wishlistId":51,"title":"new","links":["https://legacy.example",{"url":"https://titled.example","title":"Shop"}]}"""
        suspend fun request(
            method: HttpMethod,
            path: String,
        ) =
            client.request("/api/admin/wishlistItems/$path") {
                this.method = method
                header(
                    HttpHeaders.Authorization,
                    "Bearer root",
                )
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        val updated = request(
            HttpMethod.Put,
            "update/71",
        )
        assertEquals(
            HttpStatusCode.OK,
            updated.status,
        )
        val expectedItem = NewWishlistItem(
            wishlistId = WishlistId(51),
            title = "new",
            amount = 1u,
            approximatePrice = null,
            priceUnits = "",
            links = listOf(
                WishlistItemLink("https://legacy.example"),
                WishlistItemLink(
                    "https://titled.example",
                    "Shop",
                ),
            ),
            description = "",
            priority = Priority.Medium,
            imageIds = emptyList(),
        )
        val expectedUpdate = id to expectedItem
        assertEquals(
            expectedUpdate,
            writes.single(),
        )
        assertEquals(
            Json.parseToJsonElement("""{"id":71,"wishlistId":51,"title":"new","amount":1,"approximatePrice":null,"priceUnits":"","links":["https://legacy.example",{"url":"https://titled.example","title":"Shop"}],"description":"","priority":50,"imageIds":[]}"""),
            Json.parseToJsonElement(updated.bodyAsText()),
        )
        returnItem = false
        val missing = request(
            HttpMethod.Put,
            "update/71",
        )
        assertEquals(
            HttpStatusCode.NotFound,
            missing.status,
        )
        assertEquals(
            "",
            missing.bodyAsText(),
        )
        assertEquals(
            listOf(
                expectedUpdate,
                expectedUpdate,
            ),
            writes,
        )
        val failedCreate = request(
            HttpMethod.Post,
            "create",
        )
        assertEquals(
            HttpStatusCode.InternalServerError,
            failedCreate.status,
        )
        assertEquals(
            "",
            failedCreate.bodyAsText(),
        )
        assertEquals(
            listOf(expectedItem),
            creates.single(),
        )
        assertEquals(
            HttpStatusCode.OK,
            request(
            HttpMethod.Delete,
            "delete/71",
        ).status,
        )
        assertEquals(
            null,
            backing.getById(id),
        )
        assertEquals(
            HttpStatusCode.NotFound,
            request(
            HttpMethod.Delete,
            "delete/71",
        ).status,
        )
    }

    /** Checks authorization and email preservation during username changes. */
    @Test
    fun usernameRouteRequiresRootAndPreservesEmailApproval() = testApplication {
        val users = FakeUsersRepo(mapOf(user.id to user))
        installAdminRoutes(users)

        listOf(
            null,
            "Bearer other",
        ).forEach {
            authorization ->
            val response = client.put("/api/admin/users/setUsername/${user.id.long}") {
                authorization?.let {
                    header(
                        HttpHeaders.Authorization,
                        it,
                    )
                }
                contentType(ContentType.Application.Json)
                setBody("\"renamed\"")
            }
            assertEquals(
                if (authorization == null) HttpStatusCode.Unauthorized else HttpStatusCode.Forbidden,
                response.status,
            )
        }

        val response = client.put("/api/admin/users/setUsername/${user.id.long}") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("\"renamed\"")
        }
        assertEquals(
            HttpStatusCode.OK,
            response.status,
        )
        assertEquals(
            "",
            response.bodyAsText(),
        )
        assertEquals(
            user.copy(username = Username("renamed")),
            users.getById(user.id),
        )
    }

    /** Checks malformed IDs, malformed bodies and absent users on the username route. */
    @Test
    fun usernameRouteMapsMalformedInputAndMissingUserToExistingStatuses() = testApplication {
        val users = FakeUsersRepo(mapOf(user.id to user))
        installAdminRoutes(users)

        val malformedId = client.put("/api/admin/users/setUsername/not-a-number") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("\"renamed\"")
        }
        assertEquals(
            HttpStatusCode.BadRequest,
            malformedId.status,
        )

        val malformedBody = client.put("/api/admin/users/setUsername/${user.id.long}") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("{")
        }
        assertEquals(
            HttpStatusCode.BadRequest,
            malformedBody.status,
        )

        val absent = client.put("/api/admin/users/setUsername/999") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("\"renamed\"")
        }
        assertEquals(
            HttpStatusCode.NotFound,
            absent.status,
        )
        assertEquals(
            "",
            absent.bodyAsText(),
        )
    }

    /** Checks duplicate username rejection without mutation. */
    @Test
    fun usernameRouteMapsRepositoryDuplicateToConflictWithoutMutatingStoredUser() = testApplication {
        val backing = FakeUsersRepo(mapOf(user.id to user))
        installAdminRoutes(DuplicateOnUpdateUsersRepo(backing))

        val response = client.put("/api/admin/users/setUsername/${user.id.long}") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("\"duplicate\"")
        }

        assertEquals(
            HttpStatusCode.Conflict,
            response.status,
        )
        assertEquals(
            "",
            response.bodyAsText(),
        )
        assertEquals(
            user,
            backing.getById(user.id),
        )
    }

    /** Checks typed cooldown response and atomic user state. */
    @Test
    fun fullUpdateMapsCooldownWithoutPartiallyRenamingUser() = testApplication {
        val backing = FakeUsersRepo(mapOf(user.id to user))
        installAdminRoutes(CooldownOnUpdateUsersRepo(backing))

        val response = client.put("/api/admin/users/update/${user.id.long}") {
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("{\"username\":\"renamed\",\"email\":\"replacement@example.com\"}")
        }

        assertEquals(
            HttpStatusCode.TooManyRequests,
            response.status,
        )
        assertEquals(
            EmailChangeCooldown(DateTime.fromUnixMillis(123456789L)),
            Json.decodeFromString(
                EmailChangeCooldown.serializer(),
                response.bodyAsText(),
            ),
        )
        assertEquals(
            user,
            backing.getById(user.id),
        )
    }

    /** Checks successful creation and duplicate rejection before a second credential write. */
    @Test
    fun createUserReturnsProjectionAndRejectsDuplicate() = testApplication {
        val backing = FakeUsersRepo()
        val users = object : UsersRepo by backing {
            /** Creates users through the backing repository or throws [DuplicateUserFieldException] for an existing username. */
            override suspend fun create(values: List<NewUser>): List<RegisteredUser> {
                if (values.any {
                        backing.getUserByUsername(it.username) != null
                    }) {
                    throw DuplicateUserFieldException()
                }
                return backing.create(values)
            }
        }
        val passwords = RecordingPasswordsRepo()
        installAdminRoutes(
            users,
            passwords = passwords,
        )
        suspend fun create() = client.request("/api/admin/users/create") {
            method = HttpMethod.Post
            header(
                HttpHeaders.Authorization,
                "Bearer root",
            )
            contentType(ContentType.Application.Json)
            setBody("""{"username":"created","password":"secret"}""")
        }
        val first = create()
        assertEquals(
            HttpStatusCode.OK,
            first.status,
        )
        assertEquals(
            Json.parseToJsonElement("""{"id":1,"username":"created","email":null}"""),
            Json.parseToJsonElement(first.bodyAsText()),
        )
        assertEquals(
            1,
            passwords.writes,
        )
        val hash = checkNotNull(passwords.get(UserId(1)))
        assertFalse(hash.string == "secret")
        val duplicate = create()
        assertEquals(
            HttpStatusCode.Conflict,
            duplicate.status,
        )
        assertEquals(
            "",
            duplicate.bodyAsText(),
        )
        assertEquals(
            hash,
            passwords.get(UserId(1)),
        )
        assertEquals(
            1,
            passwords.writes,
        )
        assertEquals(
            1,
            backing.getAll().size,
        )
    }

    /** Checks user mutation statuses, the stored replacement password and the absence of a missing-target write. */
    @Test
    fun userMutationsReturnExpectedStatusesForPresentAndMissingTargets() = testApplication {
        val users = FakeUsersRepo(mapOf(user.id to user))
        val passwords = RecordingPasswordsRepo()
        installAdminRoutes(
            users,
            passwords = passwords,
        )
        suspend fun request(
            method: HttpMethod,
            path: String,
            body: String = "",
        ) =
            client.request("/api/admin/users/$path") {
                this.method = method
                header(
                    HttpHeaders.Authorization,
                    "Bearer root",
                )
                contentType(ContentType.Application.Json)
                setBody(body)
            }

        val missingUpdate = request(
            HttpMethod.Put,
            "update/999",
            "{\"username\":\"missing\"}",
        )
        assertEquals(
            HttpStatusCode.NotFound,
            missingUpdate.status,
        )
        assertEquals(
            "",
            missingUpdate.bodyAsText(),
        )
        val changedPassword = request(
            HttpMethod.Put,
            "setPassword/17",
            "\"new-password\"",
        )
        assertEquals(
            HttpStatusCode.OK,
            changedPassword.status,
        )
        assertEquals(
            "",
            changedPassword.bodyAsText(),
        )
        assertEquals(
            1,
            passwords.writes,
        )
        val hash = assertNotNull(passwords.get(UserId(17)))
        assertTrue(
            BCrypt.checkpw(
                "new-password",
                hash.string,
            ),
        )

        val missingPasswordTarget = request(
            HttpMethod.Put,
            "setPassword/999",
            "\"new-password\"",
        )
        assertEquals(
            HttpStatusCode.NotFound,
            missingPasswordTarget.status,
        )
        assertEquals(
            "",
            missingPasswordTarget.bodyAsText(),
        )
        assertEquals(
            1,
            passwords.writes,
        )
        assertEquals(
            null,
            passwords.get(UserId(999)),
        )
        for (id in listOf(
            17,
            999,
        )) {
            val response = request(
                HttpMethod.Delete,
                "delete/$id",
            )
            assertEquals(
                if (id == 17) HttpStatusCode.OK else HttpStatusCode.NotFound,
                response.status,
            )
            assertEquals(
                "",
                response.bodyAsText(),
            )
        }
        assertEquals(
            null,
            users.getById(user.id),
        )
    }

    /** Checks root-only deadline disclosure, exact cooldown expiry and SQLite repository atomicity. */
    @Test
    fun realCooldownFullUpdateReturnsTyped429AndKeepsDeniedCallersPrivate() {
        val file = Files.createTempFile(
            "wishlist-admin-routes",
            ".sqlite",
        )
        val database = Database.connect(
            url = "jdbc:sqlite:${file.toAbsolutePath()}",
            driver = "org.sqlite.JDBC",
        )
        try {
            var now = DateTime.fromUnixMillis(1_000L)
            val users = ExposedUsersRepo(
                database,
                now = {
                    now
                },
            )
            val addressA = Email("route-real-a@example.com")
            val addressB = Email("route-real-b@example.com")
            val duplicate = Email("route-real-duplicate@example.com")
            val target = runBlocking {
                users.create(
                    listOf(
                        NewUser(
                            Username("route-real"),
                            addressA,
                        ),
                    ),
                ).single().also {
                    checkNotNull(
                        users.approveEmail(
                            it.id,
                            addressA,
                            cooldownMillis = 10L,
                        ),
                    )
                }
            }
            runBlocking {
                users.create(
                    listOf(
                        NewUser(
                            Username("route-duplicate"),
                            duplicate,
                        ),
                    ),
                )
            }
            val approved = runBlocking {
                checkNotNull(users.getById(target.id))
            }
            val approvedProfile = runBlocking {
                checkNotNull(users.getEmailProfileFresh(target.id))
            }

            testApplication {
                installAdminRoutes(
                    users,
                    cooldownMillis = 10L,
                )
                val updateBody = "{\"username\":\"must-not-rename\",\"email\":\"${addressB.string}\"}"
                val rootRejected = client.put("/api/admin/users/update/${target.id.long}") {
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody(updateBody)
                }
                assertEquals(
                    HttpStatusCode.TooManyRequests,
                    rootRejected.status,
                )
                assertEquals(
                    EmailChangeCooldown(DateTime.fromUnixMillis(1_010L)),
                    Json.decodeFromString(
                        EmailChangeCooldown.serializer(),
                        rootRejected.bodyAsText(),
                    ),
                )
                assertEquals(
                    approved,
                    users.getById(target.id),
                )
                assertEquals(
                    approvedProfile,
                    users.getEmailProfileFresh(target.id),
                )
                val cooldownJson = Json.parseToJsonElement(rootRejected.bodyAsText()).jsonObject
                assertEquals(
                    setOf("emailChangeAllowedAt"),
                    cooldownJson.keys,
                )
                val deadline = checkNotNull(cooldownJson["emailChangeAllowedAt"]).jsonPrimitive
                assertFalse(deadline.isString)
                assertEquals(
                    1_010.0,
                    deadline.double,
                )

                listOf(
                    null,
                    "Bearer other",
                ).forEach {
                    authorization ->
                    val denied = client.put("/api/admin/users/update/${target.id.long}") {
                        authorization?.let {
                            header(
                                HttpHeaders.Authorization,
                                it,
                            )
                        }
                        contentType(ContentType.Application.Json)
                        setBody(updateBody)
                    }
                    assertEquals(
                        if (authorization == null) HttpStatusCode.Unauthorized else HttpStatusCode.Forbidden,
                        denied.status,
                    )
                    assertFalse(denied.bodyAsText().contains("emailChangeAllowedAt"))
                }

                val rename = client.put("/api/admin/users/setUsername/${target.id.long}") {
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody("\"route-renamed\"")
                }
                assertEquals(
                    HttpStatusCode.OK,
                    rename.status,
                )
                assertEquals(
                    approved.copy(username = Username("route-renamed")),
                    users.getById(target.id),
                )
                assertEquals(
                    approvedProfile,
                    users.getEmailProfileFresh(target.id),
                )

                now = DateTime.fromUnixMillis(1_010L)
                val replacement = client.put("/api/admin/users/update/${target.id.long}") {
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody("{\"username\":\"route-expired\",\"email\":\"${addressB.string}\"}")
                }
                assertEquals(
                    HttpStatusCode.OK,
                    replacement.status,
                )
                assertEquals(
                    "",
                    replacement.bodyAsText(),
                )
                assertEquals(
                    approved.copy(username = Username("route-expired")),
                    users.getById(target.id),
                )
                assertEquals(
                    addressB,
                    users.getEmailProfileFresh(target.id)?.pendingEmail,
                )

                val beforeDuplicate = users.getById(target.id)
                val profileBeforeDuplicate = users.getEmailProfileFresh(target.id)
                val duplicateResponse = client.put("/api/admin/users/update/${target.id.long}") {
                    header(
                        HttpHeaders.Authorization,
                        "Bearer root",
                    )
                    contentType(ContentType.Application.Json)
                    setBody("{\"username\":\"duplicate-attempt\",\"email\":\"${duplicate.string}\"}")
                }
                assertEquals(
                    HttpStatusCode.Conflict,
                    duplicateResponse.status,
                )
                assertEquals(
                    beforeDuplicate,
                    users.getById(target.id),
                )
                assertEquals(
                    profileBeforeDuplicate,
                    users.getEmailProfileFresh(target.id),
                )
            }
        } finally {
            try {
                TransactionManager.closeAndUnregister(database)
            } finally {
                Files.deleteIfExists(file)
            }
        }
    }

    /**
     * Mounts the admin routes under /api with fixture bearer identities and JSON negotiation.
     *
     * @param users Repository for user management, detail reads, authentication and account coordination.
     * @param cooldownMillis Email-change cooldown configured for the account coordinator.
     * @param wishlists Repository for wishlist routes, wishlist service and user deletion.
     * @param wishlistItems Repository for item routes and user deletion.
     * @param roles Capability checker used by the admin guard.
     * @param passwords Credential storage used by the authentication service.
     * @param receives Optional list that receives one entry for every call receive event via a test plugin.
     */
    private fun ApplicationTestBuilder.installAdminRoutes(
        users: UsersRepo,
        cooldownMillis: Long = 0L,
        wishlists: WishlistRepo = FakeWishlistRepo(),
        wishlistItems: WishlistItemRepo = FakeWishlistItemRepo(),
        roles: RolesFeature = RootOnlyRolesFeature(rootId),
        passwords: PasswordsRepo = FakePasswordsRepo(),
        receives: MutableList<Unit>? = null,
    ) {
        val management = UsersManagementFeature(
            usersRepo = users,
            authService = AuthFeatureService(
                users,
                users,
                passwords,
            ),
            wishlistRepo = wishlists,
            wishlistItemRepo = wishlistItems,
            accountCoordinator = EmailVerificationAccountCoordinator(
                users,
                NoopRolesRepo,
                cooldownMillis,
            ),
        )
        application {
            if (receives != null) {
                install(
                    createApplicationPlugin("ReceiveProbe") {
                        onCallReceive {
                            receives += Unit
                        }
                    },
                )
            }
            install(Authentication) {
                bearer {
                    authenticate {
                        credential ->
                        when (credential.token) {
                            "root" -> rootId
                            "other" -> otherId
                            else -> null
                        }
                    }
                }
            }
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                    },
                )
            }
            routing {
                route("/api") {
                    with(
                        AdminRoutingsConfigurator(
                            adminFeature = AdminFeature(management),
                            usersRepo = users,
                            wishlistService = WishlistService(wishlists),
                            wishlistRepo = wishlists,
                            wishlistItemRepo = wishlistItems,
                            rolesFeature = roles,
                        )
                    ) {
                        invoke()
                    }
                }
            }
        }
    }

    /**
     * Counts calls to read, write and remove credentials while delegating storage.
     *
     * @param delegate Repository that performs the credential operations.
     * @property delegate Storage used to forward counted calls and other repository operations.
     */
    private class RecordingPasswordsRepo(
        private val delegate: PasswordsRepo = FakePasswordsRepo(),
    ) : PasswordsRepo by delegate {
        /** Number of attempted delegated read calls. */
        var reads = 0
            private set

        /** Number of attempted delegated write calls. */
        var writes = 0
            private set

        /** Number of attempted delegated removal calls. */
        var removals = 0
            private set

        /**
         * Counts the read before looking up the user in the delegate.
         *
         * @return The stored password hash, or null when the delegate has no credential for the user.
         */
        override suspend fun get(k: UserId): Password? {
            reads++
            return delegate.get(k)
        }

        /** Counts the write before forwarding the credential map to the delegate. */
        override suspend fun set(toSet: Map<UserId, Password>) {
            writes++
            delegate.set(toSet)
        }

        /** Counts the removal before forwarding the user IDs to the delegate. */
        override suspend fun unset(toUnset: List<UserId>) {
            removals++
            delegate.unset(toUnset)
        }
    }

    /**
     * Provides a root-only role decision for the route fixture.
     *
     * @param rootId Caller identity granted access in this fixture.
     * @property rootId User ID compared against each checked caller.
     */
    private class RootOnlyRolesFeature(private val rootId: UserId) : RolesFeature {
        /**
         * Checks the configured root caller for any functionality passed by the fixture.
         *
         * @return True when the checked user ID equals the configured root ID.
         */
        override suspend fun isFunctionalityAvailable(
            userId: UserId,
            functionalityId: FunctionalityId,
        ): Boolean =
            userId == rootId
    }

    /**
     * Rejects username writes as duplicate while delegating other operations.
     *
     * @param delegate Users repository for operations outside the simulated duplicate.
     * @property delegate Backing repository for the fixture's unaffected operations.
     */
    private class DuplicateOnUpdateUsersRepo(private val delegate: UsersRepo) : UsersRepo by delegate {
        /** Throws [DuplicateUserFieldException] before reaching the backing repository. */
        override suspend fun updateUsername(
            id: UserId,
            username: Username,
        ): RegisteredUser? {
            throw DuplicateUserFieldException()
        }
    }

    /**
     * Simulates repository rejection of a full user update during email cooldown.
     *
     * @param delegate Users repository for operations outside the simulated cooldown rejection.
     * @property delegate Backing repository for the fixture's unaffected operations.
     */
    private class CooldownOnUpdateUsersRepo(private val delegate: UsersRepo) : UsersRepo by delegate {
        /** Throws [EmailChangeCooldownException] with a fixed deadline of 123456789 Unix milliseconds before writing. */
        override suspend fun update(
            id: UserId,
            value: NewUser,
        ): RegisteredUser? {
            throw EmailChangeCooldownException(DateTime.fromUnixMillis(123456789L))
        }
    }
}
