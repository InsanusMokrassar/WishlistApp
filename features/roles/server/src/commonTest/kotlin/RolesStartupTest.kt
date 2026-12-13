package dev.inmo.wishlist.features.roles.server

import dev.inmo.kroles.repos.BaseRoleSubject
import dev.inmo.kroles.repos.RolesRepo
import dev.inmo.kroles.roles.BaseRole
import dev.inmo.micro_utils.repos.deleteById
import dev.inmo.micro_utils.repos.versions.StandardVersionsRepo
import dev.inmo.micro_utils.repos.versions.StandardVersionsRepoProxy
import dev.inmo.wishlist.features.roles.common.models.NewUserRole
import dev.inmo.wishlist.features.roles.common.models.SuperAdminRole
import dev.inmo.wishlist.features.roles.common.models.UserRole
import dev.inmo.wishlist.features.users.common.models.NewUser
import dev.inmo.wishlist.features.users.common.models.RegisteredUser
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.users.common.repo.UsersRepo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Exercises the same startup operation used by the JVM plugin. */
@OptIn(ExperimentalCoroutinesApi::class)
class RolesStartupTest {
    /**
     * Observes collector starts and snapshot reads while retaining the fixture flows.
     * @param delegate Backing users repository.
     */
    private class ObservedUsers(private val delegate: UsersRepo) : UsersRepo by delegate {
        /** Whether the creation collector has entered its flow. */
        var creationReady = false
        /** Whether the deletion collector has entered its flow. */
        var deletionReady = false
        /** Number of snapshot requests. */
        var snapshots = 0
        /** Whether a snapshot request should fail. */
        var failSnapshot = false
        /** Signals when creation collection starts. */
        override val newObjectsFlow = delegate.newObjectsFlow.onStart { creationReady = true }
        /** Signals when deletion collection starts. */
        override val deletedObjectsIdsFlow = delegate.deletedObjectsIdsFlow.onStart { deletionReady = true }
        /** Counts snapshot requests and optionally injects a failure. */
        override suspend fun getAll(): Map<UserId, RegisteredUser> {
            snapshots++
            if (failSnapshot) throw IllegalStateException("snapshot failed")
            return delegate.getAll()
        }
    }

    /**
     * In-memory storage for the actual library version state machine.
     * @param stored Existing version, if any.
     * @param atGate Observation executed during the version read.
     */
    private class Versions(var stored: Int? = null, val atGate: () -> Unit = {}) : StandardVersionsRepoProxy<Unit> {
        /** Unit database used as the version callbacks receiver. */
        override val database = Unit
        /** Keys read by the gate. */
        val reads = mutableListOf<String>()
        /** Version writes made after a successful update. */
        val writes = mutableListOf<Pair<String, Int>>()
        /** Records the version read and observes collector readiness. */
        override suspend fun getTableVersion(tableName: String): Int? {
            reads += tableName
            atGate()
            return stored
        }
        /** Records the committed version. */
        override suspend fun updateTableVersion(tableName: String, version: Int) {
            writes += tableName to version
            stored = version
        }
    }

    /** Missing version backfills exact roles and both live subscriptions handle later events. */
    @Test
    fun backfillAndLiveEvents() = runTest {
        val root = RegisteredUser(UserId(1), Username("root"))
        val ordinary = RegisteredUser(UserId(2), Username("ordinary"))
        val pending = RegisteredUser(UserId(3), Username("pending"))
        val backing = FakeUsersRepo(listOf(root, ordinary, pending).associateBy { it.id })
        val users = ObservedUsers(backing)
        val roles = FakeRolesRepo()
        roles.includeDirect(BaseRoleSubject.Direct("3"), NewUserRole)
        val versions = Versions {
            runCurrent()
            assertTrue(users.creationReady)
            assertTrue(users.deletionReady)
        }
        startRoles(users, roles, backgroundScope, StandardVersionsRepo(versions))
        assertEquals(listOf("users_default_role_backfill"), versions.reads)
        assertEquals(listOf("users_default_role_backfill" to 1), versions.writes)
        assertEquals(1, users.snapshots)
        assertEquals(setOf(UserRole, SuperAdminRole), roles.getDirectRoles(BaseRoleSubject.Direct("1")).toSet())
        assertEquals(setOf(UserRole), roles.getDirectRoles(BaseRoleSubject.Direct("2")).toSet())
        assertEquals(setOf(NewUserRole), roles.getDirectRoles(BaseRoleSubject.Direct("3")).toSet())
        backing.create(listOf(NewUser(Username("later"))))
        runCurrent()
        val later = backing.getUserByUsername(Username("later"))!!
        val laterSubject = BaseRoleSubject.Direct(later.id.long.toString())
        assertEquals(setOf(UserRole), roles.getDirectRoles(laterSubject).toSet())
        roles.includeDirect(laterSubject, NewUserRole)
        backing.deleteById(later.id)
        runCurrent()
        assertTrue(roles.getDirectRoles(laterSubject).isEmpty())
    }

    /** The live collector must see root created after the migration snapshot. */
    @Test
    fun rootCreatedAfterSnapshotHasDefaultRoles() = runTest {
        val users = FakeUsersRepo()
        val roles = FakeRolesRepo()
        val versions = object : StandardVersionsRepoProxy<Unit> {
            override val database = Unit

            override suspend fun getTableVersion(tableName: String): Int? = null

            override suspend fun updateTableVersion(tableName: String, version: Int) {
                users.create(listOf(NewUser(Username("root"))))
            }
        }

        startRoles(users, roles, backgroundScope, StandardVersionsRepo(versions))
        runCurrent()

        val root = checkNotNull(users.getUserByUsername(Username("root")))
        val subject = BaseRoleSubject.Direct(root.id.long.toString())
        assertEquals(setOf(UserRole, SuperAdminRole), roles.getDirectRoles(subject).toSet())
    }

    /** A current version skips the snapshot but still installs both live handlers. */
    @Test
    fun currentVersionSkipsBackfillAndHandlesEvents() = runTest {
        val existing = RegisteredUser(UserId(1), Username("existing"))
        val backing = FakeUsersRepo(mapOf(existing.id to existing))
        val users = ObservedUsers(backing)
        val roles = FakeRolesRepo()
        val versions = Versions(1) {
            runCurrent()
            assertTrue(users.creationReady)
            assertTrue(users.deletionReady)
        }
        startRoles(users, roles, backgroundScope, StandardVersionsRepo(versions))
        assertEquals(0, users.snapshots)
        assertTrue(versions.writes.isEmpty())
        assertTrue(roles.getDirectRoles(BaseRoleSubject.Direct("1")).isEmpty())
        backing.create(listOf(NewUser(Username("root"))))
        runCurrent()
        val later = backing.getUserByUsername(Username("root"))!!
        val subject = BaseRoleSubject.Direct(later.id.long.toString())
        assertEquals(setOf(UserRole, SuperAdminRole), roles.getDirectRoles(subject).toSet())
        backing.deleteById(later.id)
        runCurrent()
        assertTrue(roles.getDirectRoles(subject).isEmpty())
    }

    /** A failed snapshot does not record the version and a later startup can retry. */
    @Test
    fun failedSnapshotLeavesVersionForRetry() = runTest {
        val user = RegisteredUser(UserId(1), Username("ordinary"))
        val users = ObservedUsers(FakeUsersRepo(mapOf(user.id to user)))
        val roles = FakeRolesRepo()
        val versions = Versions()
        val firstScope = CoroutineScope(backgroundScope.coroutineContext + Job())
        users.failSnapshot = true
        try {
            assertFailsWith<IllegalStateException> {
                startRoles(users, roles, firstScope, StandardVersionsRepo(versions))
            }
        } finally {
            firstScope.cancel()
        }
        assertEquals(null, versions.stored)
        users.failSnapshot = false
        startRoles(users, roles, backgroundScope, StandardVersionsRepo(versions))
        assertEquals(1, versions.stored)
        assertEquals(setOf(UserRole), roles.getDirectRoles(BaseRoleSubject.Direct("1")).toSet())
    }
    /** An ordinary callback failure is dropped and a subsequent event is still processed. */
    @Test
    fun callbackFailureDoesNotStopCollection() = runTest {
        val users = FakeUsersRepo()
        val backingRoles = FakeRolesRepo()
        var failNext = true
        val roles = object : RolesRepo by backingRoles {
            /** Fails one grant before delegating subsequent grants. */
            override suspend fun includeDirect(subject: BaseRoleSubject, role: BaseRole): Boolean {
                if (failNext) {
                    failNext = false
                    throw IllegalStateException("one-shot failure")
                }
                return backingRoles.includeDirect(subject, role)
            }
        }
        startRoles(users, roles, backgroundScope, StandardVersionsRepo(Versions(1)))
        runCurrent()
        users.create(listOf(NewUser(Username("first"))))
        runCurrent()
        users.create(listOf(NewUser(Username("second"))))
        runCurrent()
        val first = users.getUserByUsername(Username("first"))!!
        val second = users.getUserByUsername(Username("second"))!!
        assertTrue(backingRoles.getDirectRoles(BaseRoleSubject.Direct(first.id.long.toString())).isEmpty())
        assertEquals(setOf(UserRole), backingRoles.getDirectRoles(BaseRoleSubject.Direct(second.id.long.toString())).toSet())
    }

}
