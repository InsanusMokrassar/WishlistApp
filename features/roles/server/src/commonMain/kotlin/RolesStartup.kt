package dev.inmo.wishlist.features.roles.server

import dev.inmo.kroles.repos.RolesRepo
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.micro_utils.repos.versions.VersionsRepo
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import kotlinx.coroutines.CoroutineScope

/** Version-tracking key, not a schema table name. */
private const val userRoleBackfillTableName = "users_default_role_backfill"

/** Target version for the default-role backfill. */
private const val userRoleBackfillVersion = 1

/**
 * Launches creation and deletion subscriptions on [scope], then awaits the versioned backfill.
 * The dispatcher determines when launched collectors become active. Event failures are logged and
 * dropped by the subscription helper; backfill failures propagate to the startup caller.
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
    usersRepo.newObjectsFlow.subscribeLoggingDropExceptions(scope) { user ->
        grantDefaultRolesIfUserExists(usersRepo, rolesRepo, user)
    }
    usersRepo.deletedObjectsIdsFlow.subscribeLoggingDropExceptions(scope) { userId ->
        removeDirectUserRoles(rolesRepo, userId)
    }

    versionsRepo.setTableVersion(
        tableName = userRoleBackfillTableName,
        version = userRoleBackfillVersion,
        onUpdate = { _, _ ->
            backfillDefaultRoles(usersRepo, rolesRepo)
        }
    )
}
