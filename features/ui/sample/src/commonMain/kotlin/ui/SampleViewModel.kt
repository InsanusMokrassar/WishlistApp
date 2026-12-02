package dev.inmo.wishlist.features.ui.sample.ui

import dev.inmo.micro_utils.coroutines.MutableRedeliverStateFlow
import dev.inmo.micro_utils.coroutines.launchLoggingDropExceptions
import dev.inmo.navigation.core.NavigationNode
import dev.inmo.navigation.mvvm.ViewModel
import kotlinx.coroutines.flow.asStateFlow
import dev.inmo.wishlist.features.common.client.models.ViewConfig

/**
 * Presents sample text and subsequent server status updates for a navigation node.
 *
 * @param node Navigation node owning the ViewModel scope.
 * @param model Source of the initial text and status updates.
 */
class SampleViewModel(
    private val node: NavigationNode<SampleViewConfig, ViewConfig>,
    private val model: SampleModel
) : ViewModel<ViewConfig>(node) {
    /** Mutable backing state for the displayed text. */
    private val _textState = MutableRedeliverStateFlow("Loading...")

    /** Current loading or formatted sample and server status text. */
    val textState = _textState.asStateFlow()

    init {
        scope.launchLoggingDropExceptions {
            val basePart = model.getSampleText()
            model.serverStatusFlow().collect {
                _textState.value = formatStatus(
                    basePart,
                    it,
                )
            }
        }
    }
}

/**
 * Formats the fetched text and nullable server status exactly as displayed.
 *
 * @param baseText Fetched sample text.
 * @param status Latest server status, or null after an unsuccessful echo.
 * @return The full text displayed by the platform view.
 */
private fun formatStatus(
    baseText: String,
    status: String?,
): String = "$baseText\n\n - Server status answer: $status"
