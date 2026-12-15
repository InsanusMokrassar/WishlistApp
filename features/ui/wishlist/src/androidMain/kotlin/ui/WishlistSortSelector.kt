package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.StringResource
import dev.inmo.micro_utils.strings.translation
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.ui.wishlist.labelResource

/**
 * Reusable Material3 sort-mode selector row: a "Sort" caption followed by one button per
 * [WishlistSortMode]. The [selected] mode uses a filled button and other modes use outlined buttons.
 *
 * @param selected Currently active sort mode.
 * @param onSortModeSelected Invoked with the mode the user picked.
 * @param noneLabel Label resource used for [WishlistSortMode.None]; defaults to [WishlistStrings.sortNone]
 * ("Grouped"). The detail screen passes [WishlistStrings.sortDefault] instead.
 * @param availableModes Modes to offer; defaults to all. Callers drop [WishlistSortMode.Cost] when
 * price sorting is not meaningful (currency feature disabled and items use mixed currencies).
 */
@Composable
fun WishlistSortSelector(
    selected: WishlistSortMode,
    onSortModeSelected: (WishlistSortMode) -> Unit,
    noneLabel: StringResource = WishlistStrings.sortNone,
    availableModes: List<WishlistSortMode> = WishlistSortMode.entries,
) {
    val resources = LocalResources.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            WishlistStrings.sortLabel.translation(resources),
            style = MaterialTheme.typography.bodySmall,
        )
        availableModes.forEach { mode ->
            val label = if (mode == WishlistSortMode.None) {
                noneLabel.translation(resources)
            } else {
                mode.labelResource().translation(resources)
            }
            WishlistOptionButton(
                label = label,
                selected = mode == selected,
            ) {
                onSortModeSelected(mode)
            }
        }
    }
}
