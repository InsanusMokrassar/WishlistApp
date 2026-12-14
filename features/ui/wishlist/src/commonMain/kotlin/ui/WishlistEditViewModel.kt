package dev.inmo.wishlist.features.ui.wishlist.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.onResumeFlow
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.utils.subscribeOnLoggedOut
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.takeWhile

/**
 * ViewModel for the wishlist create/edit screen.
 *
 * When [WishlistEditViewConfig.wishlistId] is null, operates in create mode.
 * When non-null, loads the existing wishlist and pre-fills the title field.
 *
 * Back navigation shows a discard-changes confirmation modal when [isDirtyState] is `true`.
 * Navigation side-effects are delegated to [interactor].
 *
 * On logout this screen exits unconditionally to its non-edit view, bypassing the dirty-changes
 * confirm dialog: CREATE mode pops the form ([WishlistEditViewInteractor.onNavigateBack]);
 * EDIT mode returns to the wishlist detail view
 * ([WishlistEditViewInteractor.onNavigateBackToParent]).
 *
 * @param node Navigation node this ViewModel is bound to.
 * @param model Wishlist data source.
 * @param interactor Navigation delegate for this screen.
 */
class WishlistEditViewModel(
    private val node: NavigationNode<WishlistEditViewConfig, ViewConfig>,
    private val model: WishlistsModel,
    private val interactor: WishlistEditViewInteractor
) : ViewModel<ViewConfig>(node) {
    /** `true` when this screen is in create mode (no existing wishlist id). */
    val isCreating: Boolean = node.config.wishlistId == null

    private val _titleState = MutableRedeliverStateFlow("")

    /** Current value of the title input field. */
    val titleState = _titleState.asStateFlow()

    private val _defaultPriceUnitsState = MutableRedeliverStateFlow("")

    /** Current default currency/units pre-filled into new items of this wishlist. */
    val defaultPriceUnitsState = _defaultPriceUnitsState.asStateFlow()

    private val _backLabelState = MutableRedeliverStateFlow<String?>(null)

    /**
     * Label for the contextual Back button. In EDIT mode Back returns to the edited
     * wishlist's detail screen, so the label is that wishlist's title (set once the wishlist loads).
     * In CREATE mode there is no parent entity, so this stays `null` and the view falls back to the
     * generic back string.
     */
    val backLabelState = _backLabelState.asStateFlow()

    private val _isDirtyState = MutableRedeliverStateFlow(false)

    /** `true` when any field has been modified since the screen was opened. */
    val isDirtyState = _isDirtyState.asStateFlow()

    private val _loadingState = MutableStateFlow(false)

    /** `true` while a network request is in flight. */
    val loadingState = _loadingState.asStateFlow()

    /** Prevents a second write while a confirmed edit awaits navigation. */
    private val saveCompleted = MutableStateFlow(false)

    /** Signals that the last mutation failed and the current draft can be retried. */
    private val _saveFailed = MutableStateFlow(false)

    /** Whether to show the retry message for this draft. */
    val saveFailed = _saveFailed.asStateFlow()

    private val _showConfirmDialogState = MutableRedeliverStateFlow(false)

    /** `true` when the discard-changes confirmation dialog should be visible. */
    val showConfirmDialogState = _showConfirmDialogState.asStateFlow()

    private val _showDeleteDialogState = MutableRedeliverStateFlow(false)

    /** `true` when the delete-wishlist confirmation dialog should be visible. */
    val showDeleteDialogState = _showDeleteDialogState.asStateFlow()

    /** `true` when this screen edits an existing wishlist and may therefore offer deletion. */
    val canDelete: Boolean = !isCreating

    init {
        var inited = false
        merge(flowOf(Unit), node.onResumeFlow).takeWhile { inited == false }.subscribeLoggingDropExceptions(scope) {
            node.config.wishlistId?.let { id ->
                _loadingState.value = true
                try {
                    val wishlist = model.getWishlist(id)
                    if (wishlist != null) {
                        _titleState.value = wishlist.title
                        _defaultPriceUnitsState.value = wishlist.defaultPriceUnits
                        _backLabelState.value = wishlist.title
                    }
                } finally {
                    _loadingState.value = false
                }
            }
            inited = true
        }
        model.userAuthorisedState.subscribeOnLoggedOut(scope) {
            when {
                isCreating -> interactor.onNavigateBack(node)
                else -> interactor.onNavigateBackToParent(node)
            }
        }
    }

    /**
     * Updates the title field and marks the form as dirty.
     *
     * @param title New title value.
     */
    fun onTitleChanged(title: String) {
        _titleState.value = title
        _isDirtyState.value = true
    }

    /**
     * Updates the default currency/units field and marks the form as dirty.
     *
     * @param units New default currency/units label.
     */
    fun onDefaultPriceUnitsChanged(units: String) {
        _defaultPriceUnitsState.value = units
        _isDirtyState.value = true
    }

    /**
     * Attempts to navigate back. Shows confirm dialog when [isDirtyState] is `true`, otherwise
     * navigates to the logical parent: in EDIT mode the wishlist's detail screen (via
     * [WishlistEditViewInteractor.onNavigateBackToParent]); in CREATE mode a plain pop (via
     * [WishlistEditViewInteractor.onNavigateBack]).
     */
    fun onBack() {
        if (_isDirtyState.value) {
            _showConfirmDialogState.value = true
        } else {
            navigateBack()
        }
    }

    /** Confirms discarding changes and navigates to the logical parent (see [onBack]). */
    fun onConfirmBack() {
        _showConfirmDialogState.value = false
        navigateBack()
    }

    /**
     * Returns to the wishlist detail in edit mode or pops the form in create mode.
     */
    private fun navigateBack() {
        scope.launchLoggingDropExceptions {
            if (isCreating) {
                interactor.onNavigateBack(node)
            } else {
                interactor.onNavigateBackToParent(node)
            }
        }
    }

    /** Cancels the confirm dialog, returning the user to the form. */
    fun onCancelBack() {
        _showConfirmDialogState.value = false
    }

    /** Requests wishlist deletion: shows the delete confirmation dialog. No-op in create mode. */
    fun onDelete() {
        if (!canDelete) return
        _showDeleteDialogState.value = true
    }

    /**
     * Dismisses the dialog and requests deletion in edit mode. Clears loading even on failure.
     * A true result triggers [WishlistEditViewInteractor.onDeleted]. A false result returns
     * to the previous screen via [WishlistEditViewInteractor.onNavigateBack].
     */
    fun onConfirmDelete() {
        val id = node.config.wishlistId ?: run {
            _showDeleteDialogState.value = false
            return
        }
        scope.launchLoggingDropExceptions {
            _showDeleteDialogState.value = false
            _loadingState.value = true
            val deleted = try {
                model.deleteWishlist(id)
            } finally {
                _loadingState.value = false
            }
            if (deleted) interactor.onDeleted(node) else interactor.onNavigateBack(node)
        }
    }

    /** Cancels the delete dialog, returning the user to the form. */
    fun onCancelDelete() {
        _showDeleteDialogState.value = false
    }

    /** Captures the current draft and reserves a single validated write. */
    fun onSave() {
        val title = _titleState.value.trim()
        if (title.isBlank()) return
        val defaultPriceUnits = _defaultPriceUnitsState.value.trim()
        val id = node.config.wishlistId
        saveWishlist {
            if (id == null) {
                model.createWishlist(
                    title,
                    defaultPriceUnits
                ) != null
            } else {
                model.updateWishlist(
                    id,
                    title,
                    defaultPriceUnits
                )
            }
        }
    }

    /** Closes the originating editor only after a confirmed write. */
    private fun saveWishlist(write: suspend () -> Boolean) {
        if (node.chain.stackFlow.value.lastOrNull() !== node || !model.userAuthorisedState.value) return
        if (!_loadingState.compareAndSet(
            false,
            true
        )) return
        if (saveCompleted.value) {
            _loadingState.value = false
            return
        }
        _saveFailed.value = false
        scope.launchLoggingDropExceptions {
            try {
                val saved = write()
                saveCompleted.value = saved
                _saveFailed.value = !saved
                if (saved && model.userAuthorisedState.value && node.chain.stackFlow.value.lastOrNull() === node) {
                    interactor.onSaved(node)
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
