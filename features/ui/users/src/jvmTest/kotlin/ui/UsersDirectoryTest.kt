package dev.inmo.wishlist.features.ui.users.ui

import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.wishlist.features.common.client.configurators.SerializationConfigurator
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.users.client.KtorUsersFeature
import dev.inmo.wishlist.features.users.common.models.UserId
import dev.inmo.wishlist.features.users.common.models.Username
import dev.inmo.wishlist.features.users.common.models.UsersFeatureUser
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Exercises directory response admission and the shared ViewModel recovery path. */
class UsersDirectoryTest {
    /** A non-success JSON array must fail before decoding; the next successful read can recover. */
    @Test
    fun nonSuccessArrayFailsAndRetryDecodesUsers() = runBlocking {
        var calls = 0
        val client = HttpClient(
            MockEngine {
                request ->
                assertTrue(request.url.encodedPath.endsWith("/users/getAll"))
                calls += 1
                respond(
                    if (calls == 1) "[]" else """[{"id":17,"username":"Fixture"}]""",
                    if (calls == 1) HttpStatusCode.ServiceUnavailable else HttpStatusCode.OK,
                    headersOf(
                        HttpHeaders.ContentType,
                        "application/json",
                    ),
                )
            }
        ) {
            with(SerializationConfigurator(Json)) {
                configure()
            }
        }
        try {
            val feature = KtorUsersFeature(client)
            assertTrue(
                runCatching {
                    feature.getAll()
                }.isFailure
            )
            assertEquals(
                listOf(
                    UsersFeatureUser(
                        UserId(17),
                        Username("Fixture"),
                    )
                ),
                feature.getAll(),
            )
        } finally {
            client.close()
        }
    }

    /** Failure, one retry, and an avatar failure retain the returned names. */
    @Test
    fun failureRetryAndAvatarFallback() = runBlocking {
        val model = UserEditTestUsersModel(
            null,
            null,
        )
        val avatar = CompletableDeferred<Unit>()
        val first = UsersFeatureUser(
            UserId(17),
            Username("Fixture"),
        )
        val second = UsersFeatureUser(
            UserId(18),
            Username("Second"),
        )
        val secondAvatar = FileId("second-avatar")
        var reads = 0
        model.usersHandler = {
            reads += 1
            if (reads == 1) error("offline")
            listOf(
                first,
                second,
            )
        }
        model.avatarHandler = {
            id ->
            if (id == first.id) {
                avatar.await()
                error("avatar unavailable")
            }
            secondAvatar
        }
        val viewModel = createViewModel(model)
        try {
            withTimeout(5000) {
                while (!viewModel.failedState.value || viewModel.loadingState.value) {
                    delay(10)
                }
            }
            viewModel.retry()
            withTimeout(5000) {
                while (viewModel.usersState.value.size != 2 || viewModel.loadingState.value) {
                    delay(10)
                }
            }
            assertEquals(
                2,
                reads,
            )
            assertFalse(viewModel.failedState.value)
            assertTrue(viewModel.avatarsState.value.isEmpty())
            avatar.complete(Unit)
            withTimeout(5000) {
                while (viewModel.avatarsState.value[second.id] != secondAvatar) {
                    delay(10)
                }
            }
            assertEquals(
                listOf(
                    first,
                    second,
                ),
                viewModel.usersState.value,
            )
            assertEquals(
                mapOf(second.id to secondAvatar),
                viewModel.avatarsState.value,
            )
            assertFalse(viewModel.failedState.value)
        } finally {
            viewModel.scope.cancel()
        }
    }

    /** A decoded empty response completes without a failure. */
    @Test
    fun successfulEmptyIsNotFailure() = runBlocking {
        val model = UserEditTestUsersModel(
            null,
            null,
        )
        val viewModel = createViewModel(model)
        try {
            withTimeout(5000) {
                while (viewModel.loadingState.value) {
                    delay(10)
                }
            }
            assertTrue(viewModel.usersState.value.isEmpty())
            assertFalse(viewModel.failedState.value)
        } finally {
            viewModel.scope.cancel()
        }
    }

    /** Creates an isolated list node and a no-op navigation delegate. */
    private fun createViewModel(model: UsersModel): UsersListViewModel {
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                _, _ ->
                null
            },
        )
        val node = NavigationNode.Empty(
            chain,
            UsersListViewConfig(),
        )
        val interactor = object : UsersListViewInteractor {
            override suspend fun onUserSelected(
                node: NavigationNode<UsersListViewConfig, ViewConfig>,
                userId: UserId,
            ) = Unit

            override suspend fun onOpenProfile(
                node: NavigationNode<UsersListViewConfig, ViewConfig>,
                userId: UserId,
            ) = Unit
        }
        return UsersListViewModel(
            node,
            model,
            interactor,
        )
    }
}
