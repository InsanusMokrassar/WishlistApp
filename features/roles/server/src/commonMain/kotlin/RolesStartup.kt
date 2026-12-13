package dev.inmo.wishlist.features.roles.server

import dev.inmo.kroles.repos.RolesRepo
import dev.inmo.micro_utils.coroutines.runCatchingLogging
import dev.inmo.micro_utils.repos.versions.VersionsRepo
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** Version-tracking key, not a schema table name. */
private const val userRoleBackfillTableName = "users_default_role_backfill"

/** Target version for the default-role backfill. */
private const val userRoleBackfillVersion = 1

/**
 * Subscribes to user creation and deletion before taking the versioned backfill snapshot.
 * Each collector starts in the caller until the hot flow has registered the subscriber.
 * Individual event failures are logged. Backfill failures propagate to the startup caller.
 *
 * @param usersRepo Source of live user events and the backfill snapshot.
 * @param rolesRepo Repository updated by the transition helpers.
 * @param scope Application-owned scope for the long-lived subscriptions.
 * @param versionsRepo Version gate for the one-time backfill.
 */
internal suspend fun <T> startRoles(
    usersRepo: UsersRepo,
    rolesRepo: RolesRepo,
    scope: CoroutineScope,
    versionsRepo: VersionsRepo<T>,
) {
    scope.launch(start = CoroutineStart.UNDISPATCHED) {
        usersRepo.newObjectsFlow.collect { user ->
            user.runCatchingLogging { grantDefaultRolesIfUserExists(usersRepo, rolesRepo, user) }
        }
    }
    scope.launch(start = CoroutineStart.UNDISPATCHED) {
        usersRepo.deletedObjectsIdsFlow.collect { userId ->
            userId.runCatchingLogging { removeDirectUserRoles(rolesRepo, userId) }
        }
    }

    versionsRepo.setTableVersion(
        tableName = userRoleBackfillTableName,
        version = userRoleBackfillVersion,
        onUpdate = { _, _ ->
            backfillDefaultRoles(usersRepo, rolesRepo)
        }
    )
}
