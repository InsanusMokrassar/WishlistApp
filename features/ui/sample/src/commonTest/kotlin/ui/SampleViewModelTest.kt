package dev.inmo.wishlist.features.ui.sample.ui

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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks the displayed text through the ViewModel on its real dispatcher. */
class SampleViewModelTest {
    /** Keeps loading until the first status and preserves the raw content and null rendering. */
    @Test
    fun displaysStatusAfterFetch() = runTest {
        withContext(Dispatchers.Default) {
            val model = RecordingModel()
            withViewModel(model) {
                model.calls.first {
                    it.isNotEmpty()
                }
                assertEquals(
                    listOf("fetch"),
                    model.calls.value,
                )
                assertEquals(
                    "Loading...",
                    textState.value,
                )

                model.text.complete("<b>sample</b>")
                model.status.subscriptionCount.first {
                    it == 1
                }
                assertEquals(
                    listOf(
                        "fetch",
                        "status",
                    ),
                    model.calls.value,
                )
                assertEquals(
                    "Loading...",
                    textState.value,
                )

                val answers = listOf(
                    "online" to "<b>sample</b>\n\n - Server status answer: online",
                    null to "<b>sample</b>\n\n - Server status answer: null",
                    "<i>recovered</i>" to "<b>sample</b>\n\n - Server status answer: <i>recovered</i>",
                )
                for ((answer, expected) in answers) {
                    model.status.emit(answer)
                    textState.first {
                        it == expected
                    }
                }
            }
        }
    }

    /** Leaves loading visible and never subscribes after the initial fetch fails. */
    @Test
    fun failedFetchDoesNotSubscribe() = runTest {
        withContext(Dispatchers.Default) {
            val model = RecordingModel()
            withViewModel(model) {
                val initialLoad = model.fetchJob.await()
                model.text.completeExceptionally(IllegalStateException("offline"))
                initialLoad.join()
                assertEquals(
                    "Loading...",
                    textState.value,
                )
                assertEquals(
                    listOf("fetch"),
                    model.calls.value,
                )
                assertEquals(
                    0,
                    model.status.subscriptionCount.value,
                )
            }
        }
    }

    /** Bounds the real ViewModel and contains its logging until all workers stop. */
    private suspend fun withViewModel(
        model: SampleModel,
        block: suspend SampleViewModel.() -> Unit,
    ) {
        val original = KSLog.default
        KSLog.default = KSLog {
            _, _, _, _ ->
        }
        try {
            val viewModel = SampleViewModel(
                sampleTestNode(),
                model,
            )
            try {
                withTimeout(6_000L) {
                    viewModel.block()
                }
            } finally {
                withContext(NonCancellable) {
                    checkNotNull(viewModel.scope.coroutineContext[Job]).cancelAndJoin()
                }
            }
        } finally {
            KSLog.default = original
        }
    }

    /** Records admissions before handing control to the test's deferred inputs. */
    private class RecordingModel : SampleModel {
        /** Deferred initial sample text. */
        val text = CompletableDeferred<String>()

        /** Actual job requesting the initial text. */
        val fetchJob = CompletableDeferred<Job>()

        /** Test-supplied responses published after the collector attaches. */
        val status = MutableSharedFlow<String?>()

        /** Ordered source calls from the ViewModel's dispatcher. */
        val calls = MutableStateFlow<List<String>>(emptyList())

        /** Records the initial fetch and waits for the controlled response. */
        override suspend fun getSampleText(): String {
            calls.update {
                it + "fetch"
            }
            fetchJob.complete(checkNotNull(currentCoroutineContext()[Job]))
            return text.await()
        }

        /** Records collection admission and returns the controlled status stream. */
        override fun serverStatusFlow(): Flow<String?> {
            calls.update {
                it + "status"
            }
            return status
        }
    }
}

/** Creates the detached lifecycle owner for the tested ViewModel. */
private fun sampleTestNode(): NavigationNode<SampleViewConfig, ViewConfig> {
    val chain = NavigationChain<ViewConfig>(
        parentNode = null,
        nodeFactory = NavigationNodeFactory {
            _, _ ->
            null
        },
    )
    return NavigationNode.Empty(
        chain,
        SampleViewConfig(),
    )
}
