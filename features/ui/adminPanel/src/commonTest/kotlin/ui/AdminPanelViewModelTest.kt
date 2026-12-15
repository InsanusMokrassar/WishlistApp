package dev.inmo.wishlist.features.ui.adminPanel.ui

import dev.inmo.kslog.common.KSLog
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.navigation.core.NavigationNodeState
import dev.inmo.wishlist.features.admin.common.models.AdminUser
import dev.inmo.wishlist.features.admin.common.models.AdminWishlist
import dev.inmo.wishlist.features.admin.common.models.AdminWishlistItem
import dev.inmo.wishlist.features.admin.common.models.NewUserWithPassword
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.NewUser
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlist
import dev.inmo.wishlist.features.wishlist.common.models.NewWishlistItem
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AdminPanelViewModelTest {
    /** Keeps navigation logs inside the test until its background workers stop. */
    private fun runSaveTest(block: suspend TestScope.() -> Unit) = runTest {
        withSilentPlatformLogs {
            try {
                block()
            } finally {
                withContext(NonCancellable) {
                    backgroundScope.coroutineContext[Job]?.cancelAndJoin()
                }
            }
        }
    }

    /** Failed admin wishlist update preserves the draft for one successful retry. */
    @Test
    fun adminListUpdateCanRetryAfterRejectedWrite() = runSaveTest {
        val attempts = SaveAttempts()
        val initialRead = CompletableDeferred<Unit>()
        val model = object : AdminPanelModel by DashboardTestModel() {
            override suspend fun getAllUsers(): List<AdminUser> {
                initialRead.await()
                return emptyList()
            }

            override suspend fun updateWishlist(
                id: WishlistId,
                userId: UserId,
                title: String
            ): Boolean =
                attempts.write(title)
        }
        val config = AdminWishlistEditViewConfig(
            WishlistId(10L),
            UserId(7L)
        )
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                parent, value ->
                NavigationNode.Empty(
                    parent,
                    value
                )
            },
            scope = backgroundScope,
        )
        val saved = Channel<Unit>(Channel.UNLIMITED)
        val interactor = object : AdminWishlistEditViewInteractor {
            override suspend fun onNavigateBack(node: NavigationNode<AdminWishlistEditViewConfig, ViewConfig>) = Unit

            override suspend fun onSaved(node: NavigationNode<AdminWishlistEditViewConfig, ViewConfig>) {
                saved.send(Unit)
            }
        }
        @Suppress("UNCHECKED_CAST")
        val node = checkNotNull(chain.push(config)) as NavigationNode<AdminWishlistEditViewConfig, ViewConfig>
        chain.stackFlow.first {
            it.lastOrNull() === node
        }
        val view = AdminWishlistEditViewModel(
            node,
            model,
            interactor
        )
        try {
            withContext(Dispatchers.Default) {
                withTimeout(6_000L) {
                    view.loadingState.first {
                        it
                    }
                    initialRead.complete(Unit)
                    view.loadingState.first {
                        !it
                    }
                    view.onTitleChanged("Retained draft")
                    view.onSave()
                    assertEquals(
                        "Retained draft",
                        attempts.titles.receive()
                    )
                    view.onSave()
                    attempts.results.send(false)
                    view.loadingState.first {
                        !it
                    }
                    assertTrue(view.saveFailed.value)
                    assertEquals(
                        "Retained draft",
                        view.titleState.value
                    )
                    assertTrue(saved.tryReceive().isFailure)
                    assertTrue(attempts.titles.tryReceive().isFailure)

                    view.onSave()
                    assertEquals(
                        "Retained draft",
                        attempts.titles.receive()
                    )
                    attempts.results.send(true)
                    saved.receive()
                    view.loadingState.first {
                        !it
                    }
                    assertFalse(view.saveFailed.value)
                    assertTrue(saved.tryReceive().isFailure)
                }
            }
        } finally {
            view.scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    /** Failed admin item creation preserves the draft for one successful retry. */
    @Test
    fun adminItemCreateCanRetryAfterRejectedWrite() = runSaveTest {
        val attempts = SaveAttempts()
        val model = object : AdminPanelModel by DashboardTestModel() {
            override suspend fun createWishlistItem(item: NewWishlistItem): AdminWishlistItem? =
                if (attempts.write(item.title)) {
                    AdminWishlistItem(
                        id = WishlistItemId(31L),
                        wishlistId = item.wishlistId,
                        title = item.title,
                        amount = item.amount,
                        approximatePrice = item.approximatePrice,
                        priceUnits = item.priceUnits,
                        links = item.links,
                        description = item.description,
                        priority = item.priority,
                        imageIds = item.imageIds,
                    )
                } else {
                    null
                }
        }
        val config = AdminWishlistItemEditViewConfig(
            null,
            WishlistId(10L)
        )
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                parent, value ->
                NavigationNode.Empty(
                    parent,
                    value
                )
            },
            scope = backgroundScope,
        )
        val saved = Channel<Unit>(Channel.UNLIMITED)
        val interactor = object : AdminWishlistItemEditViewInteractor {
            override suspend fun onNavigateBack(node: NavigationNode<AdminWishlistItemEditViewConfig, ViewConfig>) = Unit

            override suspend fun onSaved(node: NavigationNode<AdminWishlistItemEditViewConfig, ViewConfig>) {
                saved.send(Unit)
            }
        }
        @Suppress("UNCHECKED_CAST")
        val node = checkNotNull(chain.push(config)) as NavigationNode<AdminWishlistItemEditViewConfig, ViewConfig>
        chain.stackFlow.first {
            it.lastOrNull() === node
        }
        val view = AdminWishlistItemEditViewModel(
            node,
            model,
            interactor
        )
        try {
            withContext(Dispatchers.Default) {
                withTimeout(6_000L) {
                    view.onTitleChanged("Retained draft")
                    view.onSave()
                    assertEquals(
                        "Retained draft",
                        attempts.titles.receive()
                    )
                    view.onSave()
                    attempts.results.send(false)
                    view.loadingState.first {
                        !it
                    }
                    assertTrue(view.saveFailed.value)
                    assertEquals(
                        "Retained draft",
                        view.titleState.value
                    )
                    assertTrue(saved.tryReceive().isFailure)
                    assertTrue(attempts.titles.tryReceive().isFailure)

                    view.onSave()
                    assertEquals(
                        "Retained draft",
                        attempts.titles.receive()
                    )
                    attempts.results.send(true)
                    saved.receive()
                    view.loadingState.first {
                        !it
                    }
                    assertFalse(view.saveFailed.value)
                    assertTrue(saved.tryReceive().isFailure)
                }
            }
        } finally {
            view.scope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    private val alice = AdminUser(UserId(7L), Username("alice"), Email("alice@example.com"))
    private val bob = AdminUser(UserId(8L), Username("bob"), Email("bob@example.com"))
    private val recipient = Email("smtp-test@example.com")

    @Test
    fun loadsRealUsersWhenCapabilityProbeFails() = runTest {
        val model = DashboardTestModel().apply {
            usersHandler = { listOf(alice) }
            probeHandler = { throw IllegalStateException("SMTP probe unavailable") }
        }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()

            assertEquals(listOf(alice), viewModel.usersState.value)
            assertFalse(viewModel.usersLoadingState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
            assertFalse(viewModel.emailFeatureEnabledState.value)
        } finally {
            viewModel.scope.cancel()
        }
    }

    @Test
    fun logoutClearsSuspendedUsersRefreshBeforeLateResponse() = runTest {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val model = DashboardTestModel().apply {
            usersHandler = {
                entered.complete(Unit)
                withContext(NonCancellable) { release.await() }
                listOf(alice)
            }
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
        )
        try {
            runCurrent()
            assertTrue(entered.isCompleted)

            model.authorisedState.value = false
            runCurrent()
            assertTrue(viewModel.usersState.value.isEmpty())
            assertFalse(viewModel.usersLoadingState.value)

            release.complete(Unit)
            advanceUntilIdle()
            assertTrue(viewModel.usersState.value.isEmpty())
            assertFalse(viewModel.usersLoadingState.value)
        } finally {
            release.complete(Unit)
            viewModel.scope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    /** Checks that anonymous triggers skip reads and authorization restores loading. */
    @Test
    fun anonymousTriggersDoNotReadAndAuthorizationRestoresAutomatically() = runTest {
        withSilentPlatformLogs {
            var calls = 0
            val model = DashboardTestModel().apply {
                authorisedState.value = false
                usersHandler = {
                    calls += 1
                    listOf(alice)
                }
            }
            val node = adminPanelTestNode()
            val viewModel = AdminPanelViewModel(
                node,
                model,
                RecordingDashboardInteractor(),
                StandardTestDispatcher(testScheduler),
            )
            try {
                advanceUntilIdle()
                assertEquals(0, calls)
                node.changeState(NavigationNodeState.RESUMED)
                advanceUntilIdle()
                assertEquals(0, calls)
                viewModel.onRetryUsers()
                advanceUntilIdle()
                assertEquals(0, calls)
                assertTrue(viewModel.usersState.value.isEmpty())
                assertFalse(viewModel.usersLoadingState.value)
                assertFalse(viewModel.usersLoadFailedState.value)

                model.authorisedState.value = true
                advanceUntilIdle()
                assertEquals(1, calls)
                assertEquals(listOf(alice), viewModel.usersState.value)
                assertFalse(viewModel.usersLoadingState.value)
                assertFalse(viewModel.usersLoadFailedState.value)
            } finally {
                viewModel.scope.cancel()
            }
        }
    }

    /** Checks that logout clears populated state even after a late response. */
    @Test
    fun populatedLogoutClearsStateBeforeAndAfterLateResponse() = runTest {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val model = DashboardTestModel().apply {
            usersHandler = {
                listOf(alice)
            }
        }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertEquals(listOf(alice), viewModel.usersState.value)
            model.usersHandler = {
                entered.complete(Unit)
                withContext(NonCancellable) {
                    release.await()
                }
                listOf(bob)
            }
            viewModel.onRetryUsers()
            runCurrent()
            assertTrue(entered.isCompleted)
            assertTrue(viewModel.usersLoadingState.value)
            model.authorisedState.value = false
            runCurrent()
            assertTrue(viewModel.usersState.value.isEmpty())
            assertFalse(viewModel.usersLoadingState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
            release.complete(Unit)
            advanceUntilIdle()
            assertTrue(viewModel.usersState.value.isEmpty())
            assertFalse(viewModel.usersLoadingState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
        } finally {
            release.complete(Unit)
            viewModel.scope.cancel()
        }
    }

    /** Checks that stale failure and finalization cannot alter replacement loading. */
    @Test
    fun staleFailureAndFinalizationCannotChangeReplacementLoading() = runTest {
        val oldEntered = CompletableDeferred<Unit>()
        val releaseOld = CompletableDeferred<Unit>()
        val newEntered = CompletableDeferred<Unit>()
        val releaseNew = CompletableDeferred<Unit>()
        val model = DashboardTestModel()
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            model.usersHandler = {
                oldEntered.complete(Unit)
                withContext(NonCancellable) {
                    releaseOld.await()
                    throw IllegalStateException("late failure")
                }
            }
            viewModel.onRetryUsers()
            runCurrent()
            assertTrue(oldEntered.isCompleted)
            model.usersHandler = {
                newEntered.complete(Unit)
                releaseNew.await()
                listOf(bob)
            }
            viewModel.onRetryUsers()
            runCurrent()
            assertTrue(newEntered.isCompleted)
            releaseOld.complete(Unit)
            runCurrent()
            assertTrue(viewModel.usersLoadingState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
            assertTrue(viewModel.usersState.value.isEmpty())
            releaseNew.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(bob), viewModel.usersState.value)
            assertFalse(viewModel.usersLoadingState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
        } finally {
            releaseOld.complete(Unit)
            releaseNew.complete(Unit)
            viewModel.scope.cancel()
        }
    }

    /** Checks that lifecycle cancellation stops the request and prevents later reads. */
    @Test
    fun cancellingViewModelCancelsUsersRequestAndPreventsFurtherReads() = runTest {
        withSilentPlatformLogs {
            val entered = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            var calls = 0
            val model = DashboardTestModel().apply {
                usersHandler = {
                    calls += 1
                    entered.complete(Unit)
                    try {
                        CompletableDeferred<Unit>().await()
                        emptyList()
                    } finally {
                        cancelled.complete(Unit)
                    }
                }
            }
            val viewModel = AdminPanelViewModel(
                adminPanelTestNode(),
                model,
                RecordingDashboardInteractor(),
                StandardTestDispatcher(testScheduler),
            )
            try {
                runCurrent()
                assertTrue(entered.isCompleted)
                viewModel.scope.cancel()
                runCurrent()
                assertTrue(cancelled.isCompleted)
                val callsAtCancellation = calls
                viewModel.onRetryUsers()
                advanceUntilIdle()
                assertEquals(callsAtCancellation, calls)
            } finally {
                viewModel.scope.cancel()
            }
        }
    }

    @Test
    fun resumeRefreshesChangedUsersAndEmptyResultIsNotLoadFailure() = runTest {
        withSilentPlatformLogs {
            var currentUsers = listOf(alice)
            val model = DashboardTestModel().apply {
                usersHandler = { currentUsers }
            }
            val node = adminPanelTestNode()
            val viewModel = AdminPanelViewModel(
                node,
                model,
                RecordingDashboardInteractor(),
                StandardTestDispatcher(testScheduler),
            )
            try {
                advanceUntilIdle()
                assertEquals(listOf(alice), viewModel.usersState.value)

                currentUsers = listOf(bob)
                node.changeState(NavigationNodeState.RESUMED)
                advanceUntilIdle()
                assertEquals(listOf(bob), viewModel.usersState.value)

                currentUsers = emptyList()
                viewModel.onRetryUsers()
                advanceUntilIdle()
                assertTrue(viewModel.usersState.value.isEmpty())
                assertFalse(viewModel.usersLoadingState.value)
                assertFalse(viewModel.usersLoadFailedState.value)
            } finally {
                viewModel.scope.cancel()
            }
        }
    }

    @Test
    fun failedUsersLoadCanRetrySuccessfully() = runTest {
        var failLoad = true
        val model = DashboardTestModel().apply {
            usersHandler = {
                if (failLoad) throw IllegalStateException("users unavailable")
                listOf(alice)
            }
        }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertTrue(viewModel.usersState.value.isEmpty())
            assertTrue(viewModel.usersLoadFailedState.value)

            failLoad = false
            viewModel.onRetryUsers()
            advanceUntilIdle()

            assertEquals(listOf(alice), viewModel.usersState.value)
            assertFalse(viewModel.usersLoadFailedState.value)
            assertFalse(viewModel.usersLoadingState.value)
        } finally {
            viewModel.scope.cancel()
        }
    }

    @Test
    fun newerUsersRefreshWinsOverLateNonCooperativeOlderResponse() = runTest {
        val olderEntered = CompletableDeferred<Unit>()
        val releaseOlder = CompletableDeferred<Unit>()
        val model = DashboardTestModel().apply {
            usersHandler = { emptyList() }
        }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            model.usersHandler = {
                olderEntered.complete(Unit)
                withContext(NonCancellable) { releaseOlder.await() }
                listOf(alice)
            }
            viewModel.onRetryUsers()
            runCurrent()
            assertTrue(olderEntered.isCompleted)

            model.usersHandler = { listOf(bob) }
            viewModel.onRetryUsers()
            advanceUntilIdle()
            assertEquals(listOf(bob), viewModel.usersState.value)

            releaseOlder.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf(bob), viewModel.usersState.value)
            assertFalse(viewModel.usersLoadingState.value)
        } finally {
            releaseOlder.complete(Unit)
            viewModel.scope.cancel()
        }
    }

    @Test
    fun disabledSmtpNeverForwardsTestEmail() = runTest {
        val model = DashboardTestModel().apply { probeHandler = { false } }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertFalse(viewModel.emailFeatureEnabledState.value)

            viewModel.onSendTestEmail(recipient)
            advanceUntilIdle()

            assertTrue(model.sentRecipients.isEmpty())
            assertNull(viewModel.sendTestEmailState.value)
        } finally {
            viewModel.scope.cancel()
        }
    }

    @Test
    fun smtpBusyStateSuppressesDuplicateAndForwardsTrueFalseAndThrowResults() = runTest {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Boolean>()
        val model = DashboardTestModel().apply {
            sendHandler = {
                entered.complete(Unit)
                withContext(NonCancellable) { release.await() }
            }
        }
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            model,
            RecordingDashboardInteractor(),
            StandardTestDispatcher(testScheduler),
        )
        try {
            advanceUntilIdle()
            assertTrue(viewModel.emailFeatureEnabledState.value)

            viewModel.onSendTestEmail(recipient)
            viewModel.onSendTestEmail(Email("duplicate@example.com"))
            runCurrent()
            assertTrue(entered.isCompleted)
            assertEquals(listOf(recipient), model.sentRecipients)
            assertTrue(viewModel.sendTestEmailInProgressState.value)

            release.complete(true)
            advanceUntilIdle()
            assertEquals(true, viewModel.sendTestEmailState.value)
            assertFalse(viewModel.sendTestEmailInProgressState.value)

            model.sendHandler = { false }
            viewModel.onSendTestEmail(recipient)
            advanceUntilIdle()
            assertEquals(false, viewModel.sendTestEmailState.value)

            model.sendHandler = { throw IllegalStateException("SMTP unavailable") }
            viewModel.onSendTestEmail(recipient)
            advanceUntilIdle()
            assertEquals(false, viewModel.sendTestEmailState.value)
            assertFalse(viewModel.sendTestEmailInProgressState.value)
        } finally {
            release.complete(false)
            viewModel.scope.cancel()
        }
    }

    @Test
    fun cancellingSmtpRequestClearsBusyState() = runTest {
        withSilentPlatformLogs {
            val entered = CompletableDeferred<Unit>()
            val model = DashboardTestModel().apply {
                sendHandler = {
                    entered.complete(Unit)
                    CompletableDeferred<Boolean>().await()
                }
            }
            val viewModel = AdminPanelViewModel(
                adminPanelTestNode(),
                model,
                RecordingDashboardInteractor(),
                StandardTestDispatcher(testScheduler),
            )
            try {
                advanceUntilIdle()
                viewModel.onSendTestEmail(recipient)
                runCurrent()
                assertTrue(entered.isCompleted)
                assertTrue(viewModel.sendTestEmailInProgressState.value)

                viewModel.scope.cancel()
                advanceUntilIdle()

                assertFalse(viewModel.sendTestEmailInProgressState.value)
            } finally {
                viewModel.scope.cancel()
            }
        }
    }

    @Test
    fun dashboardCallbacksForwardExactDestinations() = runTest {
        val interactor = RecordingDashboardInteractor()
        val viewModel = AdminPanelViewModel(
            adminPanelTestNode(),
            DashboardTestModel(),
            interactor,
            StandardTestDispatcher(testScheduler),
        )
        try {
            viewModel.onOpenUsers()
            viewModel.onOpenWishlists()
            viewModel.onUserSelected(alice.id)
            advanceUntilIdle()

            assertEquals(1, interactor.openUsersCalls)
            assertEquals(1, interactor.openWishlistsCalls)
            assertEquals(listOf(alice.id), interactor.selectedUserIds)
        } finally {
            viewModel.scope.cancel()
        }
    }
}

private class DashboardTestModel : AdminPanelModel {
    val authorisedState = MutableStateFlow(true)
    var usersHandler: suspend () -> List<AdminUser> = { emptyList() }
    var probeHandler: suspend () -> Boolean = { true }
    var sendHandler: suspend (Email) -> Boolean = { false }
    val sentRecipients = mutableListOf<Email>()

    override val userAuthorisedState: StateFlow<Boolean> = authorisedState
    override suspend fun getAllUsers(): List<AdminUser> = usersHandler()
    override suspend fun getUserById(id: UserId): AdminUser? = null
    override suspend fun createUser(newUser: NewUserWithPassword): AdminUser? = null
    override suspend fun updateUser(id: UserId, newUser: NewUser): Boolean = false
    override suspend fun updateUsername(id: UserId, username: Username): Boolean = false
    override suspend fun deleteUser(id: UserId): Boolean = false
    override suspend fun getAllWishlists(): List<AdminWishlist> = emptyList()
    override suspend fun getWishlistsByUser(userId: UserId): List<AdminWishlist> = emptyList()
    override suspend fun getWishlistById(id: WishlistId): AdminWishlist? = null
    override suspend fun createWishlist(newWishlist: NewWishlist): AdminWishlist? = null
    override suspend fun updateWishlist(id: WishlistId, userId: UserId, title: String): Boolean = false
    override suspend fun deleteWishlist(id: WishlistId): Boolean = false
    override suspend fun getItemsByWishlist(wishlistId: WishlistId): List<AdminWishlistItem> = emptyList()
    override suspend fun createWishlistItem(item: NewWishlistItem): AdminWishlistItem? = null
    override suspend fun updateWishlistItem(id: WishlistItemId, item: NewWishlistItem): Boolean = false
    override suspend fun deleteWishlistItem(id: WishlistItemId): Boolean = false
    override suspend fun isEmailFeatureEnabled(): Boolean = probeHandler()
    override suspend fun sendTestEmail(recipient: Email): Boolean {
        sentRecipients += recipient
        return sendHandler(recipient)
    }
}

private class RecordingDashboardInteractor : AdminPanelViewInteractor {
    var openUsersCalls = 0
    var openWishlistsCalls = 0
    val selectedUserIds = mutableListOf<UserId>()

    override suspend fun onOpenUsers(node: NavigationNode<AdminPanelViewConfig, ViewConfig>) {
        openUsersCalls += 1
    }

    override suspend fun onOpenWishlists(node: NavigationNode<AdminPanelViewConfig, ViewConfig>) {
        openWishlistsCalls += 1
    }

    override suspend fun onUserSelected(node: NavigationNode<AdminPanelViewConfig, ViewConfig>, userId: UserId) {
        selectedUserIds += userId
    }
}

private fun adminPanelTestNode(): NavigationNode<AdminPanelViewConfig, ViewConfig> {
    val chain = NavigationChain<ViewConfig>(
        parentNode = null,
        nodeFactory = NavigationNodeFactory { _, _ -> null },
    )
    return NavigationNode.Empty(chain, AdminPanelViewConfig())
}

private suspend fun <T> withSilentPlatformLogs(block: suspend () -> T): T {
    val originalLogger = KSLog.default
    KSLog.default = KSLog { _, _, _, _ -> }
    return try {
        block()
    } finally {
        KSLog.default = originalLogger
    }
}

/** Controls the completion of each mutation after the editor sends its draft title. */
private class SaveAttempts {
    /** Draft titles in actual operation order. */
    val titles = Channel<String>(Channel.UNLIMITED)

    /** Success or rejection for each recorded mutation. */
    val results = Channel<Boolean>()

    /** Records an attempted mutation and waits so the test can dispatch a concurrent submission. */
    suspend fun write(title: String): Boolean {
        titles.send(title)
        return results.receive()
    }
}
