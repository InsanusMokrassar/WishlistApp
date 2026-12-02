package dev.inmo.wishlist.features.ui.booking.ui

import dev.inmo.kslog.common.KSLog
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.navigation.core.NavigationNodeState
import dev.inmo.wishlist.features.booking.common.models.BookingFeatureItem
import dev.inmo.wishlist.features.booking.common.models.BookingState
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import dev.inmo.wishlist.features.wishlist.common.models.WishlistItemId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Compares public actions through the real shared ViewModel and a controlled model. */
class BookingViewModelTest {
    /** Verifies two loading intervals, operation routing and refresh after false and true. */
    @Test
    fun bothActionsRefreshTheSameItemAfterNormalCompletion() = withFixture {
        for ((index, operation) in listOf(
                "book",
                "cancel",
            ).withIndex()) {
            val mutate = CompletableDeferred<Boolean>()
            val refresh = CompletableDeferred<BookingState?>()
            model.booking = {
                mutate.await()
            }
            model.cancelling = {
                mutate.await()
            }
            model.fetch = {
                refresh.await()
            }
            val before = view.bookingState.value
            val histories = model.calls.value
            val action = if (operation == "book") view::onBook else view::onCancelBooking
            val running = start(action)
            assertEquals(
                histories + (operation to item),
                model.calls.first {
                    it.size > histories.size
                },
            )
            assertTrue(view.loadingState.value)
            assertEquals(
                before,
                view.bookingState.value,
            )
            mutate.complete(index == 1)
            val expected = histories + listOf(
                operation to item,
                "get" to item,
            )
            assertEquals(
                expected,
                model.calls.first {
                    it.size == expected.size
                },
            )
            assertTrue(view.loadingState.value)
            assertEquals(
                before,
                view.bookingState.value,
            )
            val after = if (index == 0) BookingState.BookedByMe else null
            refresh.complete(after)
            running.joinAll()
            assertEquals(
                after,
                view.bookingState.value,
            )
            assertFalse(view.loadingState.value)
        }
    }

    /** Retains the prior state and refresh policy on failures and a subsequent resume. */
    @Test
    fun failureIntervalsAndResumeKeepTheirExistingEffects() = withFixture {
        model.booking = {
            error("fixture mutation failure")
        }
        start(view::onBook).joinAll()
        assertEquals(
            listOf(
                "get" to item,
                "book" to item,
            ),
            model.calls.value,
        )
        assertFalse(view.loadingState.value)
        assertEquals(
            BookingState.Free,
            view.bookingState.value,
        )

        model.cancelling = {
            false
        }
        model.fetch = {
            error("fixture read failure")
        }
        start(view::onCancelBooking).joinAll()
        assertEquals(
            listOf(
                "get",
                "book",
                "cancel",
                "get",
            ),
            model.calls.value.map {
                it.first
            },
        )
        assertFalse(view.loadingState.value)
        assertEquals(
            BookingState.Free,
            view.bookingState.value,
        )

        model.fetch = {
            BookingState.Booked
        }
        node.changeState(NavigationNodeState.RESUMED)
        view.bookingState.first {
            it == BookingState.Booked
        }
        view.loadingState.first {
            !it
        }
        assertEquals(
            listOf(
                "get",
                "book",
                "cancel",
                "get",
                "get",
            ),
            model.calls.value.map {
                it.first
            },
        )
        assertTrue(
            model.calls.value.all {
                it.second == item
            },
        )
    }

    /** Cancelling during mutation clears loading and does not start a new fetch. */
    @Test
    fun cancellationStopsBeforeRefresh() = withFixture {
        val suspended = CompletableDeferred<Boolean>()
        model.booking = {
            suspended.await()
        }
        start(view::onBook)
        model.calls.first {
            it.size == 2
        }
        assertTrue(view.loadingState.value)
        view.scope.cancel()
        view.scope.coroutineContext[Job]!!.join()
        assertFalse(view.loadingState.value)
        assertEquals(
            listOf(
                "get" to item,
                "book" to item,
            ),
            model.calls.value,
        )
        assertEquals(
            BookingState.Free,
            view.bookingState.value,
        )
    }

    /** Preserves the navigation library's real default dispatcher and bounds fixture lifetime. */
    private fun withFixture(block: suspend Fixture.() -> Unit) = runTest {
        withContext(Dispatchers.Default) {
            val original = KSLog.default
            KSLog.default = KSLog {
                _, _, _, _ ->
            }
            val fixture = Fixture()
            try {
                withTimeout(6000) {
                    fixture.view.bookingState.first {
                        it == BookingState.Free
                    }
                    fixture.view.loadingState.first {
                        !it
                    }
                    fixture.block()
                }
            } finally {
                fixture.view.scope.cancel()
                fixture.view.scope.coroutineContext[Job]!!.join()
                KSLog.default = original
            }
        }
    }

    /** Owns the selected navigation node, which has a different parent wishlist ID. */
    private class Fixture {
        /** Item selected by the node. */
        val item = WishlistItemId(701L)
        /** Controlled model backing the ViewModel. */
        val model = Model()
        /** Real navigation node used to trigger resume. */
        val node: NavigationNode<BookingViewConfig, ViewConfig> = NavigationNode.Empty(
            NavigationChain<ViewConfig>(
                nodeFactory = NavigationNodeFactory {
                    _, _ ->
                    null
                },
                parentNode = null,
            ),
            BookingViewConfig(
                item,
                WishlistId(42L),
            ),
        )
        /** ViewModel under test. */
        val view = BookingViewModel(
            node,
            model,
        )

        /** Returns the actual action jobs so completion and scope cleanup can be observed. */
        fun start(action: () -> Unit): List<Job> {
            val owner = view.scope.coroutineContext[Job]!!
            val existing = owner.children.toSet()
            action()
            return owner.children.filterNot {
                it in existing
            }.toList()
        }
    }

    /** Records each operation immediately before its controllable suspension point. */
    private class Model : BookingModel {
        /** Ordered operations and their item IDs. */
        val calls = MutableStateFlow(emptyList<Pair<String, WishlistItemId>>())
        /** Controlled read response. */
        var fetch: suspend () -> BookingState? = {
            BookingState.Free
        }
        /** Controlled booking response. */
        var booking: suspend () -> Boolean = {
            true
        }
        /** Controlled cancellation response. */
        var cancelling: suspend () -> Boolean = {
            true
        }

        /** Records the state read for the requested item, then returns or propagates the controlled read outcome. */
        override suspend fun getBookingState(itemId: WishlistItemId): BookingState? {
            val response = fetch
            calls.update {
                it + ("get" to itemId)
            }
            return response()
        }

        /** Records the reserve request for the requested item before awaiting the configured mutation outcome. */
        override suspend fun bookItem(itemId: WishlistItemId): Boolean {
            val response = booking
            calls.update {
                it + ("book" to itemId)
            }
            return response()
        }

        /** Records the cancellation request for the requested item before awaiting the configured mutation outcome. */
        override suspend fun cancelBooking(itemId: WishlistItemId): Boolean {
            val response = cancelling
            calls.update {
                it + ("cancel" to itemId)
            }
            return response()
        }

        /** Returns an empty reserved list because the inline action fixture supplies no reserved-list data. */
        override suspend fun myPresentsBooks(): List<BookingFeatureItem> = emptyList()
    }
}
