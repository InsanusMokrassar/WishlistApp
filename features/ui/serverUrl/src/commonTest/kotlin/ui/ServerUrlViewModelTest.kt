package dev.inmo.wishlist.features.ui.serverUrl.ui

import dev.inmo.kslog.common.KSLog
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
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
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Checks server URL edits and save ordering through the real ViewModel worker. */
class ServerUrlViewModelTest {
    /** Cancellation dismisses an existing-address editor without saving its replacement draft. */
    @Test
    fun cancellationPreservesTheStoredAddress() = withFixture {
        model.prefill.complete("https://stored.example")
        model.reader.await().join()
        assertTrue(view.canCancelState.value)
        view.onUrlChanged("https://other.example")
        view.onCancel()
        assertSame(
            node,
            interactor.cancelled.await(),
        )
        assertTrue(model.attempts.tryReceive().isFailure)
        assertTrue(interactor.calls.value.isEmpty())
    }

    /** First-run drafts must be saved before navigation can proceed. */
    @Test
    fun firstRunCannotDismissADraft() = withFixture {
        model.prefill.complete(null)
        model.reader.await().join()
        view.onUrlChanged("https://example.test")
        assertFalse(view.canCancelState.value)
        val existing = worker.children.toSet()
        view.onCancel()
        worker.children.filterNot {
            it in existing
        }.toList().joinAll()
        assertFalse(interactor.cancelled.isCompleted)
        assertTrue(model.attempts.tryReceive().isFailure)
        assertTrue(interactor.calls.value.isEmpty())
    }

    /** Preserves prefilling, rejects blank dispatches and saves the trimmed nonblank value. */
    @Test
    fun preservesAdmissionAndNormalSaveOrdering() = withFixture {
        assertEquals(
            "",
            view.urlState.value,
        )
        assertFalse(view.saveEnabledState.value)
        model.prefill.complete("  https://stored.example  ")
        view.urlState.first {
            it == "  https://stored.example  "
        }
        view.saveEnabledState.first {
            it
        }
        val blankInputs = listOf(
            "",
            " \t",
            "\u2003",
        )
        for (blank in blankInputs) {
            view.onUrlChanged("example.test")
            view.saveEnabledState.first {
                it
            }
            view.onUrlChanged(blank)
            view.saveEnabledState.first {
                !it
            }
            awaitBlankSubmission()
            assertTrue(model.attempts.tryReceive().isFailure)
            assertTrue(interactor.calls.value.isEmpty())
        }

        val padded = "  https://updated.example/service  "
        val normalized = "https://updated.example/service"
        view.onUrlChanged(padded)
        view.saveEnabledState.first {
            it
        }
        assertEquals(
            padded,
            view.urlState.value,
        )
        view.onSave()
        val attempt = model.attempts.receive()
        assertEquals(
            normalized,
            attempt.value,
        )
        view.saveEnabledState.first {
            !it
        }
        assertTrue(view.loadingState.value)
        assertTrue(model.persisted.value.isEmpty())
        assertTrue(interactor.calls.value.isEmpty())

        val existingJobs = worker.children.toSet()
        view.onSave()
        worker.children.filterNot {
            it in existingJobs
        }.toList().joinAll()
        assertTrue(model.attempts.tryReceive().isFailure)

        attempt.release.complete(Unit)
        attempt.worker.join()
        assertFalse(view.loadingState.value)
        val committed = interactor.calls.value.single()
        assertSame(
            node,
            committed.first,
        )
        assertEquals(
            listOf(normalized),
            committed.second,
        )
    }

    /** Clears loading after failures or cancellation and preserves the successful retry write. */
    @Test
    fun persistenceFailureAndCallbackFailureLeaveExpectedState() = withFixture {
        model.prefill.complete(null)
        model.reader.await().join()
        assertEquals(
            "",
            view.urlState.value,
        )
        view.onUrlChanged("  example.test  ")
        view.saveEnabledState.first {
            it
        }
        view.onSave()
        val rejected = model.attempts.receive()
        rejected.release.completeExceptionally(IllegalStateException("fixture write failure"))
        rejected.worker.join()
        assertFalse(view.loadingState.value)
        assertTrue(view.saveFailed.value)
        assertEquals(
            "  example.test  ",
            view.urlState.value
        )
        assertTrue(interactor.calls.value.isEmpty())
        assertTrue(model.persisted.value.isEmpty())
        view.saveEnabledState.first {
            it
        }

        interactor.fail.value = true
        view.onSave()
        val retry = model.attempts.receive()
        retry.release.complete(Unit)
        retry.worker.join()
        assertFalse(view.loadingState.value)
        assertSame(
            node,
            interactor.calls.value.single().first,
        )
        assertEquals(
            listOf("example.test"),
            model.persisted.value,
        )
        assertTrue(model.attempts.tryReceive().isFailure)

        view.onSave()
        val cancelled = model.attempts.receive()
        assertTrue(view.loadingState.value)
        cancelled.worker.cancelAndJoin()
        assertFalse(view.loadingState.value)
        assertEquals(
            1,
            interactor.calls.value.size,
        )
        assertEquals(
            listOf("example.test"),
            model.persisted.value,
        )
    }

    /** Runs with real coroutine synchronization and contains Android test logging until shutdown. */
    private fun withFixture(block: suspend Fixture.() -> Unit) = runTest {
        withContext(Dispatchers.Default) {
            val original = KSLog.default
            KSLog.default = KSLog {
                _, _, _, _ ->
            }
            try {
                val fixture = Fixture()
                try {
                    withTimeout(6_000L) {
                        fixture.block()
                    }
                } finally {
                    withContext(NonCancellable) {
                        fixture.worker.cancelAndJoin()
                    }
                }
            } finally {
                KSLog.default = original
            }
        }
    }

    /** Owns the detached registered ViewModel and its controlled boundaries. */
    private class Fixture {
        /** Read and write boundary controlled by the test. */
        val model = Model()

        /** Observer of writes that have finished by the time navigation begins. */
        val interactor = Interactor(model)

        /** Exact editor node passed into the ViewModel. */
        val node = NavigationNode.Empty(
            NavigationChain<ViewConfig>(
                nodeFactory = NavigationNodeFactory {
                    _, _ ->
                    null
                },
                parentNode = null,
            ),
            ServerUrlViewConfig(),
        )

        /** Editor under test. */
        val view = ServerUrlViewModel(
            node,
            model,
            interactor,
        )

        /** ViewModel scope parent that owns each action and the derived state collector. */
        val worker = checkNotNull(view.scope.coroutineContext[Job])

        /** Waits for any newly dispatched blank submission before inspecting side effects. */
        suspend fun awaitBlankSubmission() {
            val existing = worker.children.toSet()
            view.onSave()
            worker.children.filterNot {
                it in existing
            }.toList().joinAll()
        }
    }

    /** One save reaching persistence with the real worker job and a controllable outcome. */
    private class Attempt(
        /** Value supplied by the editor after normalization. */
        val value: String?,
        /** Child update job that owns the save and its navigation callback. */
        val worker: Job,
        /** Test-controlled outcome for this persistence request. */
        val release: CompletableDeferred<Unit> = CompletableDeferred(),
    )

    /** Captures prefill and persistence boundaries without assuming scheduler ordering. */
    private class Model : ServerUrlModel {
        /** Controls the initial read result. */
        val prefill = CompletableDeferred<String?>()
        /** Captures the actual job that performs the initial read. */
        val reader = CompletableDeferred<Job>()
        /** Save calls waiting for their test-controlled result. */
        val attempts = Channel<Attempt>(Channel.UNLIMITED)
        /** Successfully persisted values in completion order. */
        val persisted = MutableStateFlow<List<String?>>(emptyList())

        /** Allows the test to observe and finish the editor's actual prefill job. */
        override suspend fun getServerUrl(): String? {
            reader.complete(checkNotNull(currentCoroutineContext()[Job]))
            return prefill.await()
        }

        /** Publishes each attempt and records persistence only after a successful response. */
        override suspend fun saveServerUrl(url: String?) {
            val attempt = Attempt(
                url,
                checkNotNull(currentCoroutineContext()[Job]),
            )
            attempts.send(attempt)
            attempt.release.await()
            persisted.update {
                it + url
            }
        }
    }

    /** Records the callback and the values that are already persisted at its entry. */
    private class Interactor(private val model: Model) : ServerUrlViewInteractor {
        /** Distinguishes cancellation from a confirmed save. */
        val cancelled = CompletableDeferred<NavigationNode<ServerUrlViewConfig, ViewConfig>>()

        /** Captures the exact node returned without a write. */
        override suspend fun onCancelled(node: NavigationNode<ServerUrlViewConfig, ViewConfig>) {
            cancelled.complete(node)
        }

        /** Sampled node and durable writes for each callback. */
        val calls = MutableStateFlow<List<Pair<NavigationNode<ServerUrlViewConfig, ViewConfig>, List<String?>>>>(emptyList())
        /** Enables a controlled callback failure after recording the handoff. */
        val fail = MutableStateFlow(false)

        /** Records the save-to-navigation boundary and throws when the test requests failure. */
        override suspend fun onSaved(node: NavigationNode<ServerUrlViewConfig, ViewConfig>) {
            calls.update {
                it + (node to model.persisted.value)
            }
            check(!fail.value) {
                "fixture navigation failure"
            }
        }
    }
}
