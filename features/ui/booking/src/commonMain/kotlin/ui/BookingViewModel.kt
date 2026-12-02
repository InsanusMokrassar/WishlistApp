package dev.inmo.wishlist.features.ui.booking.ui

import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.micro_utils.coroutines.subscribeLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.core.onResumeFlow
import dev.inmo.navigation.mvvm.ViewModel
import dev.inmo.wishlist.features.booking.common.models.BookingState
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge

/**
 * ViewModel for scenario view A — the gift-booking view.
 *
 * Loads the booking state of [BookingViewConfig.itemId] visible to the caller and drives the
 * book / cancel actions. When [bookingState] is `null` (caller is owner or anonymous — server
 * enforced) the view renders nothing, so the view itself self-gates booking availability.
 *
 * The view is embedded inline inside the wishlist item screen (drawn via the item view's
 * `InjectNavigationChain` / `InjectNavigationNode`), so it owns no back navigation of its own.
 *
 * @param node Navigation node this ViewModel is bound to.
 * @param model Booking data source.
 */
class BookingViewModel(
    private val node: NavigationNode<BookingViewConfig, ViewConfig>,
    private val model: BookingModel
) : ViewModel<ViewConfig>(node) {
    private val _bookingState = MutableRedeliverStateFlow<BookingState?>(null)

    /**
     * Booking state visible to the caller, or `null` when hidden (owner / anonymous). The view
     * shows booking controls only when this is non-null.
     */
    val bookingState = _bookingState.asStateFlow()

    private val _loadingState = MutableRedeliverStateFlow(false)

    /** `true` while a booking network request is in flight. */
    val loadingState = _loadingState.asStateFlow()

    init {
        merge(flowOf(Unit), node.onResumeFlow).subscribeLoggingDropExceptions(scope) {
            reloadBookingState()
        }
    }

    /**
     * Reloads [bookingState] for the configured item.
     *
     * Reflects the latest server-side state (including the `null`/hidden result for owners and
     * anonymous callers).
     */
    private suspend fun reloadBookingState() {
        _loadingState.value = true
        try {
            _bookingState.value = model.getBookingState(node.config.itemId)
        } finally {
            _loadingState.value = false
        }
    }

    /** Reserves the configured item and refreshes after a normal response. */
    fun onBook() {
        performBookingAction {
            model.bookItem(node.config.itemId)
        }
    }

    /** Cancels the caller's reservation and refreshes after a normal response. */
    fun onCancelBooking() {
        performBookingAction {
            model.cancelBooking(node.config.itemId)
        }
    }

    /**
     * Runs one mutation and reloads after any normal return, including `false`.
     * Loading clears between the mutation and reload and also clears if either fails.
     * A thrown mutation skips the reload, and a failed reload leaves the previous state intact.
     * Views disable their controls while loading, but dispatch itself remains unguarded.
     */
    private fun performBookingAction(action: suspend () -> Boolean) {
        scope.launchLoggingDropExceptions {
            _loadingState.value = true
            try {
                action()
            } finally {
                _loadingState.value = false
            }
            reloadBookingState()
        }
    }
}
