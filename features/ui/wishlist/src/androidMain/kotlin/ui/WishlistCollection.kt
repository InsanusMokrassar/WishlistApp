package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.currency.common.models.CurrencyCode
import dev.inmo.wishlist.features.currency.common.models.CurrencyRates
import dev.inmo.wishlist.features.currency.common.utils.formatItemPriceWithAmount
import dev.inmo.wishlist.features.files.common.models.FileId
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.wishlist.common.models.WishlistsFeatureItem

/** One scroll owner for the toolbar, section headings and one- or two-column item collection. */
@Composable
internal fun WishlistCollection(
    mode: WishlistViewMode,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (mode == WishlistViewMode.Grid) 2 else 1),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Headers and feedback span both columns when cards are displayed. */
internal fun LazyGridScope.fullWidth(content: @Composable () -> Unit) {
    item(
        span = {
            GridItemSpan(maxLineSpan)
        },
    ) {
        content()
    }
}

/** Shows presentation controls in a bounded dialog. Changes apply through the caller immediately. */
@Composable
internal fun DisplayOptions(content: @Composable () -> Unit) {
    val resources = LocalResources.current
    var open by remember {
        mutableStateOf(false)
    }
    val label = WishlistStrings.displayOptions.translation(resources)
    OutlinedButton(
        onClick = {
            open = true
        },
    ) {
        Text(label)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = {
                open = false
            },
            title = {
                Text(label)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    content()
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        open = false
                    },
                ) {
                    Text(WishlistStrings.closeDisplayOptions.translation(resources))
                }
            },
        )
    }
}

/** Both collection screens keep the displayed title, selected item, currency and loader together. */
@Composable
internal fun CollectionItem(
    mode: WishlistViewMode,
    item: WishlistsFeatureItem,
    wishlistTitle: String?,
    currency: CurrencyCode?,
    rates: CurrencyRates?,
    loadImage: suspend (FileId) -> ByteArray?,
    onSelect: () -> Unit,
) {
    val price = formatItemPriceWithAmount(
        item.approximatePrice,
        item.priceUnits,
        item.amount,
        currency,
        rates,
    )
    if (mode == WishlistViewMode.Grid) {
        WishlistItemCard(
            item = item,
            wishlistTitle = wishlistTitle,
            loadImageBytes = loadImage,
            priceText = price,
            onSelect = onSelect,
        )
        return
    }

    ListRow(
        onSelect = onSelect,
        leading = {
            val thumbnail = Modifier.size(48.dp).clip(MaterialTheme.shapes.small)
            val image = item.imageIds.firstOrNull()
            if (image != null) {
                RemoteImage(
                    key = image.string,
                    loader = {
                        loadImage(image)
                    },
                    contentDescription = null,
                    modifier = thumbnail,
                )
            } else {
                WishlistItemImagePlaceholder(modifier = thumbnail)
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                if (wishlistTitle == null) item.title else "${item.title} ($wishlistTitle)",
                style = MaterialTheme.typography.titleMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityBadge(item.priority)
                if (price.isNotEmpty()) {
                    Text(
                        price,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            if (item.description.isNotBlank()) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
