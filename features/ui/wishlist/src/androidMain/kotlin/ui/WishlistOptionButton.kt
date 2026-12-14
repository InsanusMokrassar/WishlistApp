package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

/**
 * Renders a priority, sort or view option as a selectable button.
 *
 * @param label Localized option text.
 * @param selected `true` when this option is the active option (filled vs outlined).
 * @param enabled Disables the button while a request is in flight.
 * @param onClick Invoked when the option is clicked.
 */
@Composable
internal fun WishlistOptionButton(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val option = Modifier.semantics {
        this.selected = selected
    }
    if (selected) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = option,
        ) {
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = option,
        ) {
            Text(label)
        }
    }
}
