package dev.inmo.wishlist.client

import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditViewConfig
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistEditViewInteractor
import dev.inmo.wishlist.features.ui.wishlist.ui.WishlistViewConfig
import dev.inmo.wishlist.features.wishlist.common.models.WishlistId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Exercises the shared editor binding with real navigation nodes and no platform UI. */
@OptIn(ExperimentalCoroutinesApi::class)
class WishlistEditNavigationTest {
    /** Detail corresponding to the edited wishlist. */
    private val detail = WishlistViewConfig(WishlistId(23L))

    /** Unrelated history that must survive an editor exit. */
    private val other = WishlistViewConfig(WishlistId(42L))

    /** Discard and sign-out share this callback and must reuse the existing detail node. */
    @Test
    fun contextualBackResumesMatchingDetail() = withEditor(detail) {
        interactor, editor ->
        val original = editor.chain.stackFlow.value.first()
        interactor.onNavigateBackToParent(editor)
        advanceUntilIdle()

        assertSame(
            original,
            editor.chain.stackFlow.value.single()
        )
    }

    /** A reconstructed editor without history must still lead to its own detail. */
    @Test
    fun contextualBackReplacesStandaloneEditor() = withEditor {
        interactor, editor ->
        interactor.onNavigateBackToParent(editor)
        advanceUntilIdle()

        assertEquals(
            detail,
            editor.chain.stackFlow.value.single().config
        )
    }

    /** A different wishlist below the editor cannot serve as its logical parent. */
    @Test
    fun contextualBackKeepsUnrelatedHistory() = withEditor(other) {
        interactor, editor ->
        interactor.onNavigateBackToParent(editor)
        advanceUntilIdle()

        assertEquals(
            listOf(
                other,
                detail
            ),
            editor.chain.stackFlow.value.map {
                it.config
            }
        )
    }

    /** Successful deletion removes the immediate matching detail before leaving the editor. */
    @Test
    fun deletionSkipsMatchingDetail() = withEditor(
        other,
        detail
    ) {
        interactor, editor ->
        interactor.onDeleted(editor)
        advanceUntilIdle()

        assertEquals(
            other,
            editor.chain.stackFlow.value.single().config
        )
    }

    /** A successful delete must leave an unrelated immediate predecessor in place. */
    @Test
    fun deletionKeepsDifferentDetail() = withEditor(other) {
        interactor, editor ->
        interactor.onDeleted(editor)
        advanceUntilIdle()

        assertEquals(
            other,
            editor.chain.stackFlow.value.single().config
        )
    }

    /** A late success from a covered editor must leave the entire stack intact. */
    @Test
    fun deletionFromInactiveEditorDoesNothing() = withEditor(detail) {
        interactor, editor ->
        checkNotNull(editor.chain.push(other))
        runCurrent()
        val original = editor.chain.stackFlow.value.toList()

        interactor.onDeleted(editor)
        advanceUntilIdle()

        assertEquals(
            original,
            editor.chain.stackFlow.value
        )
    }

    /** Builds the supplied history below a live editor and tears down the chain and DI after each case. */
    private fun withEditor(
        vararg history: ViewConfig,
        exercise: suspend TestScope.(
            WishlistEditViewInteractor,
            NavigationNode<WishlistEditViewConfig, ViewConfig>
        ) -> Unit
    ) = runTest {
        val application = startKoin {
            modules(
                module {
                    with(ClientPlugin) {
                        setupDI(JsonObject(emptyMap()))
                    }
                }
            )
        }
        try {
            val chain = NavigationChain(
                parentNode = null,
                nodeFactory = NavigationNodeFactory<ViewConfig> {
                    navigationChain, config ->
                    NavigationNode.Empty(
                        navigationChain,
                        config
                    )
                }
            )
            val job = chain.start(this)
            try {
                runCurrent()
                for (config in history) {
                    checkNotNull(chain.push(config))
                    runCurrent()
                }

                @Suppress("UNCHECKED_CAST")
                val editor = checkNotNull(chain.push(WishlistEditViewConfig(detail.wishlistId)))
                    as NavigationNode<WishlistEditViewConfig, ViewConfig>
                runCurrent()
                exercise(
                    application.koin.get<WishlistEditViewInteractor>(),
                    editor
                )
            } finally {
                job.cancel()
            }
        } finally {
            stopKoin()
        }
    }
}
