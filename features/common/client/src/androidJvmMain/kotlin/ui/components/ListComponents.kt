package dev.inmo.wishlist.features.common.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Screen heading rendered with the Material3 headline typography.
 *
 * @param text Already-translated heading text.
 * @param modifier Modifier applied to the headline (e.g. `Modifier.weight(1f)` inside a row).
 */
@Composable
fun ScreenTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        modifier = modifier.semantics {
            heading()
        },
        style = MaterialTheme.typography.headlineSmall,
    )
}

/** Secondary navigation keeps the primary action visually prominent and ellipsizes long parents. */
@Composable
fun BackButton(
    text: String,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) {
        Text(
            text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Single clickable list row inside a `LazyColumn`, carrying a primary label and optional leading/trailing content.
 *
 * @param text Already-translated primary label of the row.
 * @param onSelect Invoked when the user clicks the row label; `null` makes the label non-interactive.
 * @param leading Optional leading content (e.g. an avatar/thumbnail) rendered at the row's start.
 * @param trailing Optional trailing content (e.g. action buttons) rendered at the row's end.
 */
@Composable
fun ListRow(
    text: String,
    onSelect: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    ListRow(
        onSelect = onSelect,
        leading = leading,
        trailing = trailing,
        content = {
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
            )
        },
    )
}

/**
 * Single clickable list row inside a `LazyColumn`, with a caller-provided primary content slot and optional leading/trailing content.
 *
 * Use this overload when the primary cell needs more than a single label (secondary text, prices, etc.).
 *
 * @param onSelect Invoked when the user clicks the primary content; `null` makes the content non-interactive.
 * @param leading Optional leading content (e.g. an avatar/thumbnail) rendered at the row's start.
 * @param trailing Optional trailing content (e.g. action buttons) rendered at the row's end.
 * @param content Primary content of the row.
 */
@Composable
fun ListRow(
    onSelect: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val primary = Modifier.weight(1f).heightIn(min = 56.dp)
            val cell = if (onSelect == null) {
                primary
            } else {
                primary.clickable(
                    role = Role.Button,
                    onClick = onSelect,
                )
            }
            Row(
                modifier = cell.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading?.invoke()
                Box(modifier = Modifier.weight(1f)) {
                    content()
                }
            }
            trailing?.invoke()
        }
    }
}
