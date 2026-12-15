package dev.inmo.wishlist.features.ui.serverUrl.ui

import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the server URL editor screen.
 *
 * Holds the single `urlState` text input and a `loadingState`. Reads the saved
 * URL on init and prefills the field; on save delegates to [interactor].
 *
 * @param node Navigation node hosting this ViewModel.
 * @param model Persistence facade.
 * @param interactor Navigation delegate invoked after a successful save.
 * @param policy Optional host guard for session-bound address edits.
 */
class ServerUrlViewModel(
    private val node: NavigationNode<ServerUrlViewConfig, ViewConfig>,
    private val model: ServerUrlModel,
    private val interactor: ServerUrlViewInteractor,
    private val policy: ServerUrlEditPolicy? = null,
) : ViewModel<ViewConfig>(node) {
    private val _urlState = MutableRedeliverStateFlow("")
    val urlState = _urlState.asStateFlow()

    private val _loadingState = MutableStateFlow(false)

    /** Android reserves completion while navigation removes the accepted editor. */
    private val completed = MutableStateFlow(false)

    private val _storedUrlState = MutableStateFlow("")

    /** Saved address displayed when the session locks the editor. */
    val storedUrlState = _storedUrlState.asStateFlow()

    /** True when the initial address and navigation policy have been loaded. */
    private val ready = MutableStateFlow(false)

    /** Whether the host allows the visitor to edit the current address. */
    val canEditState = policy?.canEdit ?: MutableStateFlow(true).asStateFlow()

    private val _saveFailed = MutableStateFlow(false)

    /** Whether validation or persistence failed, leaving the draft available to retry. */
    val saveFailed = _saveFailed.asStateFlow()

    val loadingState = _loadingState.asStateFlow()

    /** True after initialization when editing is permitted, the draft is nonblank, and no save is in flight. */
    val saveEnabledState: StateFlow<Boolean> = combine(
        _urlState,
        _loadingState,
        canEditState,
        ready,
    ) {
        url, loading, canEdit, initialized ->
        initialized && canEdit && !loading && isEligibleUrl(url)
    }.stateIn(
        scope,
        SharingStarted.Eagerly,
        false,
    )

    /** Cancellation is available only when an address was already stored on entry. */
    private val _canCancelState = MutableRedeliverStateFlow(false)

    /** Protects first-run setup from dismissal with no usable address. */
    val canCancelState = _canCancelState.asStateFlow()

    /** Returns through the existing editor dismissal path without writing the draft. */
    fun onCancel() {
        scope.launchLoggingDropExceptions {
            if (_canCancelState.value && !_loadingState.value) interactor.onCancelled(node)
        }
    }

    init {
        scope.launchLoggingDropExceptions {
            _storedUrlState.value = model.getServerUrl().orEmpty()
            _urlState.value = _storedUrlState.value
            _canCancelState.value = _storedUrlState.value.isNotBlank()
            ready.value = true
        }
    }

    /** Handles edits to the URL input field. */
    fun onUrlChanged(input: String) {
        if (!canEditState.value || _loadingState.value) return
        _urlState.value = input
        _saveFailed.value = false
    }

    /** Returns whether editor input contains a non-whitespace character. */
    private fun isEligibleUrl(input: String): Boolean = input.isNotBlank()

    /**
     * Reserves one submission before launching its worker. The host policy rechecks
     * the current session at the write boundary and keeps it stable through navigation.
     */
    fun onSave() {
        val value = _urlState.value.trim()
        if (!ready.value || !canEditState.value || !isEligibleUrl(value)) return
        if (!_loadingState.compareAndSet(
            false,
            true
        )) return
        if (completed.value) {
            _loadingState.value = false
            return
        }
        _saveFailed.value = false
        scope.launchLoggingDropExceptions {
            try {
                if (policy == null) {
                    model.saveServerUrl(value)
                    interactor.onSaved(node)
                } else {
                    val normalized = policy.normalize(value)
                    if (normalized == null) {
                        _saveFailed.value = true
                        return@launchLoggingDropExceptions
                    }
                    policy.save {
                        val previous = _storedUrlState.value
                        if (previous.isNotBlank() && normalized == policy.normalizeStored(previous)) {
                            completed.value = true
                            interactor.onSaved(node)
                        } else {
                            withContext(NonCancellable) {
                                model.saveServerUrl(normalized)
                                completed.value = true
                                _storedUrlState.value = normalized
                                interactor.onAddressChanged(node)
                            }
                        }
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                _saveFailed.value = true
            } finally {
                _loadingState.value = false
            }
        }
    }
}
