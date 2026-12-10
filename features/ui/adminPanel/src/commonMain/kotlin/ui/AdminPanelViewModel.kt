package dev.inmo.wishlist.features.ui.adminPanel.ui

import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.onResumeFlow
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.wishlist.features.admin.common.models.AdminUser
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.email.common.models.Email
import dev.inmo.wishlist.features.users.common.models.UserId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/**
 * ViewModel for the admin panel dashboard screen.
 *
 * Handles navigation to sub-screens and the root-only "send test email" action.
 * Delegates navigation to [interactor]; delegates data to [model].
 *
 * @param node Navigation node this ViewModel is bound to.
 * @param model Admin data source, also provides email feature capability.
 * @param interactor Navigation delegate for this screen.
 * @param dispatcher UI dispatcher for dashboard lifecycle transitions. Production uses
 *   [Dispatchers.Main.immediate]; deterministic tests inject a shared serial test dispatcher.
 */
class AdminPanelViewModel(
    private val node: NavigationNode<AdminPanelViewConfig, ViewConfig>,
    private val model: AdminPanelModel,
    private val interactor: AdminPanelViewInteractor,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
) : ViewModel<ViewConfig>(node) {
    /**
     * UI-confined child scope with the ViewModel lifecycle [kotlinx.coroutines.Job] inherited from
     * [scope]. UI callbacks, collectors, and continuations all use this scope so request versions,
     * jobs, authorization checks, and dashboard publications remain serial.
     */
    private val workScope = CoroutineScope(scope.coroutineContext + dispatcher)

    private val _usersState = MutableRedeliverStateFlow<List<AdminUser>>(emptyList())

    /** Current registered users shown on the dashboard. */
    val usersState: StateFlow<List<AdminUser>> = _usersState.asStateFlow()

    private val _usersLoadingState = MutableRedeliverStateFlow(false)

    /** `true` while the dashboard is loading registered users. */
    val usersLoadingState: StateFlow<Boolean> = _usersLoadingState.asStateFlow()

    private val _usersLoadFailedState = MutableRedeliverStateFlow(false)

    /** `true` when the most recent users refresh failed. */
    val usersLoadFailedState: StateFlow<Boolean> = _usersLoadFailedState.asStateFlow()

    private val _emailFeatureEnabledState = MutableRedeliverStateFlow(false)

    /** Whether SMTP delivery is available for the root-only test-email form. */
    val emailFeatureEnabledState: StateFlow<Boolean> = _emailFeatureEnabledState.asStateFlow()

    private val _sendTestEmailInProgressState = MutableRedeliverStateFlow(false)

    /** `true` while a test-email request is in flight. */
    val sendTestEmailInProgressState: StateFlow<Boolean> = _sendTestEmailInProgressState.asStateFlow()


    /**
     * Holds the result of the most recent send-test-email attempt.
     *
     * `null` = not yet attempted; `true` = last send succeeded; `false` = last send failed.
     */
    private val _sendTestEmailState = MutableRedeliverStateFlow<Boolean?>(null)

    /** Observable result of the last [onSendTestEmail] call. */
    val sendTestEmailState: StateFlow<Boolean?> = _sendTestEmailState.asStateFlow()

    /**
     * Owns one dashboard's users refresh lifecycle. All work uses the ViewModel's serial
     * lifecycle scope; generation checks prevent cancelled older requests from publishing.
     */
    private inner class UsersLoader {
        /** Identifies the current request generation so stale work cannot publish state. */
        private var usersRequestVersion = 0L

        /** Tracks refresh work for cancellation when replaced or when logout occurs. */
        private var usersRefreshJob: Job? = null

        init {
            merge(flowOf(Unit), node.onResumeFlow).subscribeLoggingDropExceptions(workScope) {
                requestUsersRefresh()
            }
            model.userAuthorisedState.subscribeLoggingDropExceptions(workScope) { authorised ->
                if (authorised) {
                    requestUsersRefresh()
                } else {
                    clearUsers()
                }
            }
        }

        /** Invalidates pending work and clears private rows as soon as logout is observed. */
        private fun clearUsers() {
            usersRequestVersion += 1
            usersRefreshJob?.cancel()
            usersRefreshJob = null
            _usersState.value = emptyList()
            _usersLoadingState.value = false
            _usersLoadFailedState.value = false
        }

        /** Starts a newest-wins users refresh without delaying authorization/logout observation. */
        fun requestUsersRefresh() {
            usersRefreshJob?.cancel()
            usersRefreshJob = workScope.launch {
                refreshUsers()
            }
        }

        /** Publishes only the current generation and checks authorization for success. Cancellation propagates. */
        private suspend fun refreshUsers() {
            if (!model.userAuthorisedState.value) {
                usersRequestVersion += 1
                _usersState.value = emptyList()
                _usersLoadingState.value = false
                _usersLoadFailedState.value = false
                return
            }

            val requestVersion = ++usersRequestVersion
            _usersLoadingState.value = true
            _usersLoadFailedState.value = false
            try {
                val users = model.getAllUsers()
                if (requestVersion == usersRequestVersion && model.userAuthorisedState.value) {
                    _usersState.value = users
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                if (requestVersion == usersRequestVersion) {
                    _usersState.value = emptyList()
                    _usersLoadFailedState.value = true
                }
            } finally {
                if (requestVersion == usersRequestVersion) {
                    _usersLoadingState.value = false
                }
            }
        }
    }

    /** Owns the users refresh lifecycle for this ViewModel. */
    private val usersLoader = UsersLoader()

    init {
        workScope.launchLoggingDropExceptions {
            _emailFeatureEnabledState.value = try {
                model.isEmailFeatureEnabled()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                false
            }
        }
    }

    /** Called when the user taps the Users section button. */
    fun onOpenUsers() {
        workScope.launchLoggingDropExceptions { interactor.onOpenUsers(node) }
    }

    /** Called when the user taps the Wishlists section button. */
    fun onOpenWishlists() {
        workScope.launchLoggingDropExceptions { interactor.onOpenWishlists(node) }
    }

    /** Retries loading users after a transient dashboard failure. */
    fun onRetryUsers() {
        usersLoader.requestUsersRefresh()
    }

    /** Opens the selected registered user's admin detail screen. */
    fun onUserSelected(userId: UserId) {
        workScope.launchLoggingDropExceptions { interactor.onUserSelected(node, userId) }
    }

    /**
     * Sends a test email to [recipient] via the server's SMTP configuration.
     *
     * Updates [sendTestEmailState] with the server's response. Only root callers succeed
     * server-side — authorization is enforced by the server's `requireRoot` guard.
     *
     * @param recipient Validated target address.
     */
    fun onSendTestEmail(recipient: Email) {
        if (!_emailFeatureEnabledState.value || _sendTestEmailInProgressState.value) {
            return
        }
        _sendTestEmailInProgressState.value = true
        workScope.launchLoggingDropExceptions {
            try {
                _sendTestEmailState.value = model.sendTestEmail(recipient)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                _sendTestEmailState.value = false
            } finally {
                _sendTestEmailInProgressState.value = false
            }
        }
    }
}
