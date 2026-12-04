package dev.inmo.wishlist.features.ui.users.ui

import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.NavigationNodeFactory
import dev.inmo.wishlist.features.auth.common.models.PasswordChangeEmailRequestResult
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.ui.users.JSPlugin
import dev.inmo.wishlist.features.users.common.models.EmailProfile
import dev.inmo.wishlist.features.users.common.models.UserId
import androidx.compose.runtime.Composition
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.promise
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.web.renderComposable
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLInputElement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Compose HTML DOM tests for owner password-email visibility and feedback. */
class UserEditViewBrowserTest {
    /** Returns the currently rendered password-email action, never a detached historical node. */
    private fun BrowserViewTestFixture.passwordChangeRequestButton(): HTMLButtonElement? {
        val buttons = host.querySelectorAll("button")
        return (0 until buttons.length)
            .mapNotNull { buttons.item(it) as? HTMLButtonElement }
            .firstOrNull { it.textContent == "Email me a password-change link" }
    }

    /** Mounts the production JS editor and proves the current DOM does not expose the password-email action. */
    private suspend fun CoroutineScope.assertPasswordChangeRequestHidden(
        model: UserEditTestUsersModel,
        ownerId: UserId,
        privateEmailMustBeHidden: Boolean,
        settled: () -> Boolean = { true },
        afterInitialRender: suspend (BrowserViewTestFixture) -> Unit = {},
    ) {
        val fixture = BrowserViewTestFixture.create()
        val application = startKoin {
            modules(
                module { with(JSPlugin) { setupDI(JsonObject(emptyMap())) } },
                module { single<UsersModel> { model } },
                module { single<UserEditViewInteractor> { RecordingUserEditInteractor() } },
            )
        }
        JSPlugin.startPlugin(application.koin)
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                navigationChain,
                config ->
                val edit = config as? UserEditViewConfig
                if (edit == null) NavigationNode.Empty(navigationChain, config)
                else UserEditView(navigationChain, edit)
            },
        )
        val chainJob = chain.start(this)
        val view = checkNotNull(chain.push(UserEditViewConfig(ownerId)) as? UserEditView)
        var composition: Composition? = null
        try {
            composition = renderComposable(fixture.host) { view.onDraw() }
            fixture.awaitRender()
            fixture.awaitRender()
            fixture.awaitRenderedState("requested owner-email state") { settled() }
            afterInitialRender(fixture)
            fixture.awaitRender()
            assertEquals(null, fixture.passwordChangeRequestButton())
            assertTrue(model.passwordChangeRequestedEmails.isEmpty())
            if (privateEmailMustBeHidden) {
                assertFalse(fixture.host.textContent.orEmpty().contains("owner@example.com"))
                assertEquals(null, fixture.host.querySelector("#settings-email"))
            }
        } finally {
            composition?.let { fixture.dispose(it, view, chain, chainJob, application) }
                ?: fixture.disposeUncomposed(view, chain, chainJob, application)
        }
    }

    /** Verifies the approved owner action is visible, busy-disabled, and reports failure. */
    @Test
    fun approvedOwnerRequestIsVisibleDisabledWhileBusyAndReportsDeliveryFailure() = MainScope().promise {
        val ownerId = UserId(7L)
        val email = Email("owner@example.com")
        val response = CompletableDeferred<PasswordChangeEmailRequestResult?>()
        val model = UserEditTestUsersModel(
            initialUserId = ownerId,
            initialProfile = EmailProfile(
                ownerId.long,
                email,
                emailApproved = true,
                pendingEmail = Email("pending@example.com"),
            ),
        ).apply {
            passwordChangeRequestHandler = { response.await() }
        }
        val fixture = BrowserViewTestFixture.create()
        val application = startKoin {
            modules(
                module { with(JSPlugin) { setupDI(JsonObject(emptyMap())) } },
                module { single<UsersModel> { model } },
                module { single<UserEditViewInteractor> { RecordingUserEditInteractor() } },
            )
        }
        JSPlugin.startPlugin(application.koin)
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                navigationChain,
                config ->
                val edit = config as? UserEditViewConfig
                if (edit == null) NavigationNode.Empty(navigationChain, config)
                else UserEditView(navigationChain, edit)
            },
        )
        val chainJob = chain.start(this)
        val view = checkNotNull(chain.push(UserEditViewConfig(ownerId)) as? UserEditView)
        var composition: Composition? = null
        try {
            composition = renderComposable(fixture.host) { view.onDraw() }
            fixture.awaitRender()
            fixture.awaitRender()
            val requestButton = requireNotNull(fixture.passwordChangeRequestButton())
            assertNotNull(fixture.host.querySelector(".fieldset > .fieldset > #settings-email"))
            fixture.awaitRenderedState("enabled owner password-change action") { !requestButton.disabled }
            val orderedControls = fixture.host.querySelectorAll("#settings-email-pending, #settings-email, button")
            val controls = (0 until orderedControls.length).mapNotNull {
                orderedControls.item(it)
            }
            val resend = controls.filterIsInstance<HTMLButtonElement>().first {
                it.textContent == "Resend verification"
            }
            val refresh = controls.filterIsInstance<HTMLButtonElement>().first {
                it.textContent == "Refresh email status"
            }
            val save = controls.filterIsInstance<HTMLButtonElement>().first {
                it.textContent == "Save and send verification"
            }
            val pending = requireNotNull(fixture.host.querySelector("#settings-email-pending"))
            val draft = requireNotNull(fixture.host.querySelector("#settings-email"))
            assertEquals(
                resend.parentElement?.parentElement,
                refresh.parentElement,
            )
            assertTrue(controls.indexOf(pending) < controls.indexOf(resend))
            assertTrue(controls.indexOf(resend) < controls.indexOf(refresh))
            assertTrue(controls.indexOf(refresh) < controls.indexOf(draft))
            assertTrue(controls.indexOf(draft) < controls.indexOf(save))
            assertEquals(
                listOf(
                    "button",
                    "button",
                    "button",
                ),
                listOf(
                    resend.type,
                    refresh.type,
                    save.type,
                ),
            )
            assertFalse(requestButton.disabled)

            requestButton.click()
            fixture.awaitRenderedState("disabled owner password-change action") { requestButton.disabled }
            assertTrue(requestButton.disabled)
            assertEquals(listOf(email), model.passwordChangeRequestedEmails)
            response.complete(PasswordChangeEmailRequestResult.DeliveryFailed)
            fixture.awaitRenderedState("password-change delivery failure feedback") {
                fixture.host.textContent.orEmpty().contains("Could not send the password-change email. Try again.")
            }
            assertTrue(
                fixture.host.textContent.orEmpty().contains("Could not send the password-change email. Try again."),
            )
        } finally {
            composition?.let { fixture.dispose(it, view, chain, chainJob, application) }
                ?: fixture.disposeUncomposed(view, chain, chainJob, application)
        }
    }

    /** Hides the owner password-email action after a disabled SMTP capability probe. */
    /** Verifies disabled SMTP hides the password-change request action. */
    @Test
    fun disabledSmtpHidesPasswordChangeRequest() = MainScope().promise {
        val ownerId = UserId(7L)
        val model = UserEditTestUsersModel(
            ownerId,
            EmailProfile(ownerId.long, Email("owner@example.com"), emailApproved = true),
        ).apply { emailFeatureEnabled = false }
        assertPasswordChangeRequestHidden(
            model,
            ownerId,
            privateEmailMustBeHidden = false,
            settled = { model.probeReads > 0 },
        )
    }

    /** Omits the request control while an owner has no stored private email. */
    /** Verifies a missing email hides the password-change request action. */
    @Test
    fun missingEmailHidesPasswordChangeRequest() = MainScope().promise {
        val ownerId = UserId(7L)
        val model = UserEditTestUsersModel(
            ownerId,
            EmailProfile(ownerId.long, email = null, emailApproved = false),
        )
        assertPasswordChangeRequestHidden(
            model,
            ownerId,
            privateEmailMustBeHidden = false,
            settled = { model.profileReads > 0 },
        )
    }

    /** Omits the request control while an owner's stored email is awaiting approval. */
    /** Verifies an unapproved email hides the password-change request action. */
    @Test
    fun unapprovedEmailHidesPasswordChangeRequest() = MainScope().promise {
        val ownerId = UserId(7L)
        val model = UserEditTestUsersModel(
            ownerId,
            EmailProfile(ownerId.long, Email("owner@example.com"), emailApproved = false),
        )
        assertPasswordChangeRequestHidden(
            model,
            ownerId,
            privateEmailMustBeHidden = false,
            settled = { model.profileReads > 0 },
        )
    }

    /** Keeps another profile's private owner-email controls and feedback out of the rendered DOM. */
    /** Verifies another user's editor hides private password-change controls. */
    @Test
    fun anotherUserHidesPrivatePasswordChangeControls() = MainScope().promise {
        val ownerId = UserId(7L)
        assertPasswordChangeRequestHidden(
            UserEditTestUsersModel(
                UserId(8L),
                EmailProfile(ownerId.long, Email("owner@example.com"), emailApproved = true),
            ),
            ownerId,
            privateEmailMustBeHidden = true,
        )
    }

    /** Keeps root authority from exposing another user's private owner-email controls or feedback. */
    /** Verifies root editing another user hides private password-change controls. */
    @Test
    fun rootOnOtherUserHidesPrivatePasswordChangeControls() = MainScope().promise {
        val ownerId = UserId(7L)
        assertPasswordChangeRequestHidden(
            UserEditTestUsersModel(
                UserId(8L),
                EmailProfile(ownerId.long, Email("owner@example.com"), emailApproved = true),
            ).apply { rootState.value = true },
            ownerId,
            privateEmailMustBeHidden = true,
        )
    }

    /** Removes the current request control during a held refresh instead of retaining the old approved branch. */
    /** Verifies refresh clearing the profile removes the current request action. */
    @Test
    fun heldRefreshRemovesCurrentPasswordChangeRequest() = MainScope().promise {
        val ownerId = UserId(7L)
        val heldProfile = CompletableDeferred<EmailProfile?>()
        var holdRefresh = false
        val model = UserEditTestUsersModel(
            ownerId,
            EmailProfile(ownerId.long, Email("owner@example.com"), emailApproved = true),
        ).apply {
            profileHandler = {
                if (holdRefresh) heldProfile.await() else profileState.value
            }
        }
        assertPasswordChangeRequestHidden(
            model,
            ownerId,
            privateEmailMustBeHidden = false,
            settled = { model.profileReads > 0 },
            afterInitialRender = {
                fixture ->
                assertNotNull(fixture.passwordChangeRequestButton())
                holdRefresh = true
                val buttons = fixture.host.querySelectorAll("button")
                requireNotNull(
                    (0 until buttons.length)
                        .mapNotNull { buttons.item(it) as? HTMLButtonElement }
                        .firstOrNull { it.textContent == "Refresh email status" },
                ).click()
                fixture.awaitRenderedState("held refresh with cleared private profile") {
                    model.profileReads >= 2 &&
                        fixture.passwordChangeRequestButton() == null
                }
            },
        )
        if (!heldProfile.isCompleted) heldProfile.complete(model.profileState.value)
    }
    /** Production browser owner gate keeps Sent beside failed GET and uses uncertainty only for an unknown POST. */
    @Test
    fun acknowledgedDeliveryReadFailureAndUnknownRequestRemainDistinct() = MainScope().promise {
        val ownerId = UserId(7L)
        val email = Email("owner@example.com")
        val profile = EmailProfile(ownerId.long, email, emailApproved = true)
        val model = UserEditTestUsersModel(ownerId, profile)
        lateinit var capturedViewModel: UserEditViewModel
        val fixture = BrowserViewTestFixture.create()
        val application = startKoin {
            modules(
                module { with(JSPlugin) { setupDI(JsonObject(emptyMap())) } },
                module { single<UsersModel> { model } },
                module {
                    single<UserEditViewInteractor> { RecordingUserEditInteractor() }
                    factory { parameters -> UserEditViewModel(parameters.get(), get(), get()).also { capturedViewModel = it } }
                },
            )
        }
        JSPlugin.startPlugin(application.koin)
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                navigationChain,
                config ->
                val edit = config as? UserEditViewConfig
                if (edit == null) NavigationNode.Empty(navigationChain, config)
                else UserEditView(navigationChain, edit)
            },
        )
        val chainJob = chain.start(this)
        val view = checkNotNull(chain.push(UserEditViewConfig(ownerId)) as? UserEditView)
        var composition: Composition? = null
        try {
            composition = renderComposable(fixture.host) { view.onDraw() }
            fixture.awaitRenderedState("approved owner") { fixture.passwordChangeRequestButton()?.disabled == false }
            model.profileHandler = { throw IllegalStateException("read") }
            requireNotNull(fixture.passwordChangeRequestButton()).click()
            fixture.awaitRenderedState("acknowledged email and failed read") {
                val text = fixture.host.textContent.orEmpty()
                text.contains("Password-change email sent.") && text.contains("Could not load email settings.")
            }
            assertFalse(fixture.host.textContent.orEmpty().contains("Could not send the password-change email."))
            model.profileHandler = { profile }
            capturedViewModel.onRefreshEmail()
            fixture.awaitRenderedState("same-owner recovery") { fixture.passwordChangeRequestButton()?.disabled == false }
            assertTrue(fixture.host.textContent.orEmpty().contains("Password-change email sent."))
            model.passwordChangeRequestResult = null
            requireNotNull(fixture.passwordChangeRequestButton()).click()
            fixture.awaitRenderedState("unknown request") { fixture.host.textContent.orEmpty().contains("The password-change email request could not be confirmed.") }
            assertFalse(fixture.host.textContent.orEmpty().contains("Could not send the password-change email."))
            model.passwordChangeRequestResult = PasswordChangeEmailRequestResult.DeliveryFailed
            requireNotNull(fixture.passwordChangeRequestButton()).click()
            fixture.awaitRenderedState("confirmed delivery failure") { fixture.host.textContent.orEmpty().contains("Could not send the password-change email.") }
            model.authorisedState.value = false
            fixture.awaitRenderedState("private owner feedback removed") { !fixture.host.textContent.orEmpty().contains("Could not send the password-change email.") }
            assertEquals(3, model.passwordChangeRequestedEmails.size)
        } finally {
            composition?.let { fixture.dispose(it, view, chain, chainJob, application) }
                ?: fixture.disposeUncomposed(view, chain, chainJob, application)
        }
    }

    /** Exercises independent admin and avatar permissions through the production renderer. */
    @Test
    fun permissionBranchesRemainIndependent() = MainScope().promise {
        val ownerId = UserId(7L)
        for (self in listOf(
            true,
            false,
        )) {
            val model = UserEditTestUsersModel(
                if (self) ownerId else UserId(8L),
                EmailProfile(
                    ownerId.long,
                    Email("owner@example.com"),
                    emailApproved = true,
                ),
            ).apply {
                rootState.value = self
                avatarForOthersState.value = !self
            }
            val fixture = BrowserViewTestFixture.create()
            val application = startKoin {
                modules(
                    module {
                        with(JSPlugin) {
                            setupDI(JsonObject(emptyMap()))
                        }
                    },
                    module {
                        single<UsersModel> {
                            model
                        }
                    },
                    module {
                        single<UserEditViewInteractor> {
                            RecordingUserEditInteractor()
                        }
                    },
                )
            }
            JSPlugin.startPlugin(application.koin)
            val chain = NavigationChain<ViewConfig>(
                parentNode = null,
                nodeFactory = NavigationNodeFactory {
                    navigationChain,
                    config ->
                    val edit = config as? UserEditViewConfig
                    if (edit == null) NavigationNode.Empty(
                        navigationChain,
                        config,
                    )
                    else UserEditView(
                        navigationChain,
                        edit,
                    )
                },
            )
            val chainJob = chain.start(this)
            val view = checkNotNull(chain.push(UserEditViewConfig(ownerId)) as? UserEditView)
            var composition: Composition? = null
            try {
                composition = renderComposable(fixture.host) {
                    view.onDraw()
                }
                fixture.awaitRenderedState("avatar permission") {
                    fixture.host.textContent.orEmpty().contains("Upload photo")
                }
                if (self) {
                    fixture.awaitRenderedState("admin and owner controls") {
                        fixture.host.querySelector("#settings-password") != null &&
                            fixture.host.querySelector("#settings-email") != null
                    }
                    assertNotNull(fixture.passwordChangeRequestButton())
                } else {
                    assertEquals(
                        null,
                        fixture.host.querySelector("#settings-password"),
                    )
                    assertEquals(
                        null,
                        fixture.host.querySelector("#settings-email"),
                    )
                    assertEquals(
                        null,
                        fixture.passwordChangeRequestButton(),
                    )
                    assertFalse(fixture.host.textContent.orEmpty().contains("owner@example.com"))
                }
                assertEquals(
                    self,
                    model.rootState.value,
                )
                assertEquals(
                    !self,
                    model.avatarForOthersState.value,
                )
            } finally {
                composition?.let {
                    fixture.dispose(
                        it,
                        view,
                        chain,
                        chainJob,
                        application,
                    )
                }
                    ?: fixture.disposeUncomposed(
                        view,
                        chain,
                        chainJob,
                        application,
                    )
            }
        }
    }

    /** Removes all private content when a live editor is retargeted. */
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun liveRetargetRemovesPrivateContentAndFeedback() = MainScope().promise {
        val scheduler = TestCoroutineScheduler()
        val dispatcher = StandardTestDispatcher(scheduler)
        val ownerId = UserId(7L)
        val model = UserEditTestUsersModel(
            ownerId,
            EmailProfile(
                ownerId.long,
                Email("owner@example.com"),
                emailApproved = true,
                pendingEmail = Email("pending@example.com"),
            ),
        ).apply {
            passwordChangeRequestResult = PasswordChangeEmailRequestResult.DeliveryFailed
        }
        lateinit var capturedViewModel: UserEditViewModel
        val fixture = BrowserViewTestFixture.create()
        val application = startKoin {
            modules(
                module {
                    with(JSPlugin) {
                        setupDI(JsonObject(emptyMap()))
                    }
                },
                module {
                    single<UsersModel> {
                        model
                    }
                },
                module {
                    single<UserEditViewInteractor> {
                        RecordingUserEditInteractor()
                    }
                    factory {
                        parameters ->
                        UserEditViewModel(
                            parameters.get(),
                            get(),
                            get(),
                            dispatcher,
                        ).also {
                            capturedViewModel = it
                        }
                    }
                },
            )
        }
        JSPlugin.startPlugin(application.koin)
        val chain = NavigationChain<ViewConfig>(
            parentNode = null,
            nodeFactory = NavigationNodeFactory {
                navigationChain,
                config ->
                val edit = config as? UserEditViewConfig
                if (edit == null) NavigationNode.Empty(
                    navigationChain,
                    config,
                )
                else UserEditView(
                    navigationChain,
                    edit,
                )
            },
        )
        val chainJob = chain.start(this)
        val view = checkNotNull(chain.push(UserEditViewConfig(ownerId)) as? UserEditView)
        var composition: Composition? = null
        try {
            composition = renderComposable(fixture.host) {
                view.onDraw()
            }
            scheduler.advanceUntilIdle()
            fixture.awaitRenderedState("owner controls") {
                fixture.passwordChangeRequestButton()?.disabled == false
            }
            capturedViewModel.onEmailChanged("draft@example.com")
            requireNotNull(fixture.passwordChangeRequestButton()).click()
            scheduler.advanceUntilIdle()
            fixture.awaitRenderedState("private feedback") {
                fixture.host.textContent.orEmpty().contains("Could not send the password-change email.")
            }
            fixture.awaitRenderedState("private draft") {
                (fixture.host.querySelector("#settings-email") as? HTMLInputElement)?.value == "draft@example.com"
            }
            assertEquals(
                "owner@example.com",
                (fixture.host.querySelector("#settings-email-saved") as HTMLInputElement).value,
            )
            assertEquals(
                "pending@example.com",
                (fixture.host.querySelector("#settings-email-pending") as HTMLInputElement).value,
            )
            fun assertPrivateContentAbsent() {
                val text = fixture.host.textContent.orEmpty()
                for (id in listOf(
                    "settings-email-saved",
                    "settings-email-pending",
                    "settings-email",
                )) {
                    assertEquals(
                        null,
                        fixture.host.querySelector("#$id"),
                    )
                }
                for (label in listOf(
                    "Password",
                    "Email",
                    "Resend verification",
                    "Refresh email status",
                    "Save and send verification",
                    "Could not send the password-change email.",
                    "owner@example.com",
                    "pending@example.com",
                    "draft@example.com",
                )) {
                    assertFalse(
                        text.contains(label),
                        label,
                    )
                }
                assertEquals(
                    null,
                    fixture.passwordChangeRequestButton(),
                )
            }
            view.config = UserEditViewConfig(UserId(8L))
            assertTrue(capturedViewModel.canManageOwnEmailState.value)
            assertEquals(
                Email("owner@example.com"),
                capturedViewModel.ownEmailProfileState.value?.email,
            )
            assertEquals(
                Email("pending@example.com"),
                capturedViewModel.ownEmailProfileState.value?.pendingEmail,
            )
            assertEquals(
                "draft@example.com",
                capturedViewModel.emailInputState.value,
            )
            assertEquals(
                PasswordChangeEmailRequestResult.DeliveryFailed,
                capturedViewModel.passwordChangeEmailResultState.value,
            )
            fixture.awaitRender()
            assertPrivateContentAbsent()
            scheduler.advanceUntilIdle()
            repeat(4) {
                fixture.awaitRender()
                assertPrivateContentAbsent()
            }
        } finally {
            composition?.let {
                fixture.dispose(
                    it,
                    view,
                    chain,
                    chainJob,
                    application,
                )
            }
                ?: fixture.disposeUncomposed(
                    view,
                    chain,
                    chainJob,
                    application,
                )
        }
    }

}
