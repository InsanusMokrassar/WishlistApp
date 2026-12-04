package dev.inmo.wishlist.features.admin.server.configurators

import dev.inmo.wishlist.features.common.server.configurators.APIApplicationRoutingConfigurator
import dev.inmo.micro_utils.repos.deleteById
import dev.inmo.wishlist.features.admin.common.Constants
import dev.inmo.wishlist.features.admin.common.models.NewUserWithPassword
import dev.inmo.wishlist.features.admin.common.models.asAdminUser
import dev.inmo.wishlist.features.admin.common.models.asAdminWishlist
import dev.inmo.wishlist.features.admin.common.models.asAdminWishlistItem
import dev.inmo.wishlist.features.admin.server.AdminFeature
import dev.inmo.wishlist.features.auth.common.models.Password
import dev.inmo.wishlist.features.auth.server.utils.getCallerUserIdOrAnswerUnauthorized
import dev.inmo.wishlist.features.email.common.models.EmailChangeCooldown
import dev.inmo.wishlist.features.roles.server.RolesFeature
import dev.inmo.wishlist.features.users.common.models.NewUser
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.users.common.repo.ReadUsersRepo
import dev.inmo.wishlist.features.users.common.repo.exceptions.DuplicateUserFieldException
import dev.inmo.wishlist.features.users.common.repo.exceptions.EmailChangeCooldownException
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlist
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlistInFeature
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlistItem
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemId
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistItemRepo
import dev.inmo.wishlist.features.wishlist.common.repo.WishlistRepo
import dev.inmo.wishlist.features.wishlist.server.services.WishlistService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route

/**
 * Registers authenticated admin user, wishlist and item routes, each guarded by the admin panel capability.
 *
 * @param adminFeature Admin feature providing user management operations.
 * @param usersRepo Read-only repository for user details.
 * @param wishlistService Wishlist service for scoped reads and creation.
 * @param wishlistRepo Repository for listing, updating and deleting wishlists.
 * @param wishlistItemRepo Repository for listing, creating, updating and deleting wishlist items.
 * @param rolesFeature Capability checker for authenticated callers.
 * @property adminFeature User management delegate used by the user routes.
 * @property usersRepo Source for the user detail projection.
 * @property wishlistService Delegate for owner-scoped lists, wishlist details and creation.
 * @property wishlistRepo Source for the global list and delegate for wishlist updates and deletion.
 * @property wishlistItemRepo Delegate for the wishlist item routes.
 * @property rolesFeature Source of the admin panel authorization decision on each request.
 */
class AdminRoutingsConfigurator(
    private val adminFeature: AdminFeature,
    private val usersRepo: ReadUsersRepo,
    private val wishlistService: WishlistService,
    private val wishlistRepo: WishlistRepo,
    private val wishlistItemRepo: WishlistItemRepo,
    private val rolesFeature: RolesFeature,
) : APIApplicationRoutingConfigurator.Element {

    /**
     * Resolves the authenticated caller and checks the admin panel capability.
     *
     * @return The authorized caller's ID, or null after a 401 or 403 response.
     */
    private suspend fun RoutingContext.requireAdmin(): UserId? {
        val callerId = getCallerUserIdOrAnswerUnauthorized() ?: return null
        if (!rolesFeature.isFunctionalityAvailable(
            callerId,
            Constants.adminPanelFunctionalityId,
        )) {
            call.respond(HttpStatusCode.Forbidden)
            return null
        }
        return callerId
    }

    /**
     * Reads the route parameter at [name] and attempts to parse it as a Long.
     *
     * @return The parsed value, or null after an empty 400 response for an absent or invalid parameter.
     */
    private suspend fun RoutingContext.parseLongParameter(name: String): Long? {
        val value = call.parameters[name]?.toLongOrNull()
        if (value == null) call.respond(HttpStatusCode.BadRequest)
        return value
    }

    /** Sends an empty 200 for true, 500 for false or 404 for null from a completed user mutation. */
    private suspend fun RoutingContext.respondUserMutation(result: Boolean?) {
        when (result) {
            true -> call.respond(HttpStatusCode.OK)
            false -> call.respond(HttpStatusCode.InternalServerError)
            null -> call.respond(HttpStatusCode.NotFound)
        }
    }

    /** Registers the route families inside the authenticated route receiver. */
    override fun Route.invoke() {
        authenticate {
            route(Constants.adminPrefixPathPart) {
                registerUsersRoutes()
                registerWishlistRoutes()
                registerWishlistItemRoutes()
            }
        }
    }

    /** Registers guarded user management routes on the authenticated receiver. */
    private fun Route.registerUsersRoutes() {
        route(Constants.usersPathPart) {
            get(Constants.usersGetAllPathPart) {
                requireAdmin() ?: return@get
                call.respond(adminFeature.usersManagement.getAll())
            }
            get("${Constants.usersGetByIdPathPart}/{id}") {
                requireAdmin() ?: return@get
                val id = parseLongParameter("id")?.let(::UserId) ?: return@get
                val user = usersRepo.getById(id) ?: run {
                    call.respond(HttpStatusCode.NotFound)
                    return@get
                }
                call.respond(user.asAdminUser())
            }
            post(Constants.usersCreatePathPart) {
                requireAdmin() ?: return@post
                val newUser = call.receive<NewUserWithPassword>()
                val result = try {
                    adminFeature.usersManagement.create(newUser)
                } catch (e: DuplicateUserFieldException) {
                    call.respond(HttpStatusCode.Conflict)
                    return@post
                }
                if (result == null) {
                    call.respond(HttpStatusCode.InternalServerError)
                } else {
                    call.respond(result)
                }
            }
            put("${Constants.usersUpdatePathPart}/{id}") {
                requireAdmin() ?: return@put
                val id = parseLongParameter("id")?.let(::UserId) ?: return@put
                val newUser = call.receive<NewUser>()
                val result = try {
                    adminFeature.usersManagement.update(
                        id,
                        newUser,
                    )
                } catch (e: EmailChangeCooldownException) {
                    call.respond(
                        HttpStatusCode.TooManyRequests,
                        EmailChangeCooldown(e.emailChangeAllowedAt),
                    )
                    return@put
                } catch (e: DuplicateUserFieldException) {
                    call.respond(HttpStatusCode.Conflict)
                    return@put
                }
                respondUserMutation(result)
            }
            put("${Constants.usersSetUsernamePathPart}/{id}") {
                requireAdmin() ?: return@put
                val id = parseLongParameter("id")?.let(::UserId) ?: return@put
                val username = call.receive<Username>()
                val result = try {
                    adminFeature.usersManagement.updateUsername(
                        id,
                        username,
                    )
                } catch (e: DuplicateUserFieldException) {
                    call.respond(HttpStatusCode.Conflict)
                    return@put
                }
                respondUserMutation(result)
            }
            put("${Constants.usersSetPasswordPathPart}/{id}") {
                requireAdmin() ?: return@put
                val id = parseLongParameter("id")?.let(::UserId) ?: return@put
                val password = call.receive<Password>()
                respondUserMutation(
                    adminFeature.usersManagement.setPassword(
                        id,
                        password,
                    ),
                )
            }
            delete("${Constants.usersDeletePathPart}/{id}") {
                requireAdmin() ?: return@delete
                val id = parseLongParameter("id")?.let(::UserId) ?: return@delete
                respondUserMutation(adminFeature.usersManagement.delete(id))
            }
        }
    }

    /** Registers guarded wishlist management routes on the authenticated receiver. */
    private fun Route.registerWishlistRoutes() {
        route(Constants.wishlistsPathPart) {
            get(Constants.wishlistsGetAllPathPart) {
                requireAdmin() ?: return@get
                call.respond(
                    wishlistRepo.getAll().values.map {
                        it.asAdminWishlist()
                    },
                )
            }
            get("${Constants.wishlistsGetByUserIdPathPart}/{userId}") {
                requireAdmin() ?: return@get
                val userId = parseLongParameter("userId")?.let(::UserId) ?: return@get
                call.respond(
                    wishlistService.getByUserId(userId).map {
                        it.asAdminWishlist()
                    },
                )
            }
            get("${Constants.wishlistsGetByIdPathPart}/{id}") {
                requireAdmin() ?: return@get
                val id = parseLongParameter("id")?.let(::WishlistId) ?: return@get
                val wishlist = wishlistService.getById(id) ?: run {
                    call.respond(HttpStatusCode.NotFound)
                    return@get
                }
                call.respond(wishlist.asAdminWishlist())
            }
            post(Constants.wishlistsCreatePathPart) {
                requireAdmin() ?: return@post
                val newWishlist = call.receive<NewWishlist>()
                val result = wishlistService.create(
                    NewWishlistInFeature(newWishlist.title),
                    newWishlist.userId,
                )
                if (result == null) {
                    call.respond(HttpStatusCode.InternalServerError)
                } else {
                    call.respond(result.asAdminWishlist())
                }
            }
            put("${Constants.wishlistsUpdatePathPart}/{id}") {
                requireAdmin() ?: return@put
                val id = parseLongParameter("id")?.let(::WishlistId) ?: return@put
                val newWishlist = call.receive<NewWishlistInFeature>()
                val existing = wishlistRepo.getById(id) ?: run {
                    call.respond(HttpStatusCode.NotFound)
                    return@put
                }
                val updated = wishlistRepo.update(
                    id,
                    NewWishlist(
                        existing.userId,
                        newWishlist.title,
                        existing.defaultPriceUnits,
                    ),
                )
                if (updated != null) {
                    call.respond(updated.asAdminWishlist())
                } else {
                    call.respond(HttpStatusCode.InternalServerError)
                }
            }
            delete("${Constants.wishlistsDeletePathPart}/{id}") {
                requireAdmin() ?: return@delete
                val id = parseLongParameter("id")?.let(::WishlistId) ?: return@delete
                if (!wishlistRepo.contains(id)) {
                    call.respond(HttpStatusCode.NotFound)
                    return@delete
                }
                wishlistRepo.deleteById(id)
                call.respond(HttpStatusCode.OK)
            }
        }
    }

    /** Registers guarded wishlist item management routes on the authenticated receiver. */
    private fun Route.registerWishlistItemRoutes() {
        route(Constants.wishlistItemsPathPart) {
            get("${Constants.wishlistItemsGetByWishlistIdPathPart}/{wishlistId}") {
                requireAdmin() ?: return@get
                val wishlistId = parseLongParameter("wishlistId")?.let(::WishlistId) ?: return@get
                call.respond(
                    wishlistItemRepo.getByWishlistId(wishlistId).map {
                        it.asAdminWishlistItem()
                    },
                )
            }
            post(Constants.wishlistItemsCreatePathPart) {
                requireAdmin() ?: return@post
                val newItem = call.receive<NewWishlistItem>()
                val result = wishlistItemRepo.create(listOf(newItem)).firstOrNull() ?: run {
                    call.respond(HttpStatusCode.InternalServerError)
                    return@post
                }
                call.respond(result.asAdminWishlistItem())
            }
            put("${Constants.wishlistItemsUpdatePathPart}/{id}") {
                requireAdmin() ?: return@put
                val id = parseLongParameter("id")?.let(::WishlistItemId) ?: return@put
                val newItem = call.receive<NewWishlistItem>()
                val updated = wishlistItemRepo.update(
                    id,
                    newItem,
                ) ?: run {
                    call.respond(HttpStatusCode.NotFound)
                    return@put
                }
                call.respond(updated.asAdminWishlistItem())
            }
            delete("${Constants.wishlistItemsDeletePathPart}/{id}") {
                requireAdmin() ?: return@delete
                val id = parseLongParameter("id")?.let(::WishlistItemId) ?: return@delete
                if (!wishlistItemRepo.contains(id)) {
                    call.respond(HttpStatusCode.NotFound)
                    return@delete
                }
                wishlistItemRepo.deleteById(id)
                call.respond(HttpStatusCode.OK)
            }
        }
    }
}
