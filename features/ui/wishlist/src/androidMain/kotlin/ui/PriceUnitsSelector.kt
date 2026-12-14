package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.wishlist.features.currency.common.utils.PriceUnitsResolver
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings

/**
 * Android Material3 currency/units input: a free-text field (custom currency) paired with a dropdown of
 * preset currencies taken from [PriceUnitsResolver]. Typing a currency code (or symbol) into the field
 * filters the dropdown via [PriceUnitsResolver.search] — e.g. typing `USD` surfaces `$` — and picking
 * an entry overwrites the text with its symbol; the user may also type any custom value.
 *
 * @param label Localized caption for the input.
 * @param value Current units string.
 * @param enabled Disables both controls while a request is in flight.
 * @param onValueChange Invoked with the new units string (preset pick or manual edit).
 * @param onDone Optional validated submit action for the final field of a wishlist form.
 * @param modifier Layout modifier applied to the row.
 */
@Composable
fun PriceUnitsSelector(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    val results = remember(value) { PriceUnitsResolver.search(value).ifEmpty { PriceUnitsResolver.entries } }
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (enabled) onDone?.invoke()
                },
            ),
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        Box {
            OutlinedButton(
                onClick = {
                    expanded = true
                },
                enabled = enabled,
            ) {
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = WishlistStrings.currencyPresets.translation(LocalResources.current),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                results.forEach { (code, symbol) ->
                    DropdownMenuItem(
                        text = { Text("${code.code}  $symbol") },
                        onClick = {
                            expanded = false
                            onValueChange(symbol)
                        }
                    )
                }
            }
        }
    }
}
