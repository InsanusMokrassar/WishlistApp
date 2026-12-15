package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.CommonStrings
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the wishlist create/edit screen. */
class WishlistEditView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistEditViewConfig,
) : ComposeView<WishlistEditViewConfig, ViewConfig, WishlistEditViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistEditView)
    }

    override val title: String
        @Composable get() {
            val resources = LocalResources.current
            return if (viewModel.isCreating) WishlistStrings.createWishlistButton.translation(resources)
                else WishlistStrings.editWishlistTitle.translation(resources)
        }

    /** Shows a scrollable title and currency form with guarded save and discard actions. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val title by viewModel.titleState.collectAsState()
        val backLabel by viewModel.backLabelState.collectAsState()
        val defaultPriceUnits by viewModel.defaultPriceUnitsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()
        val showDeleteDialog by viewModel.showDeleteDialogState.collectAsState()

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.onCancelDelete() },
                title = { Text(WishlistStrings.confirmDeleteWishlistTitle.translation(resources)) },
                text = { Text(WishlistStrings.confirmDeleteWishlistMessage.translation(resources)) },
                confirmButton = {
                    Button(
                        onClick = { viewModel.onConfirmDelete() },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(WishlistStrings.confirmDeleteButton.translation(resources))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onCancelDelete() }) {
                        Text(WishlistStrings.cancelButton.translation(resources))
                    }
                }
            )
        }

        if (showDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.onCancelBack() },
                title = { Text(WishlistStrings.confirmDiscardTitle.translation(resources)) },
                text = { Text(WishlistStrings.confirmDiscardMessage.translation(resources)) },
                confirmButton = {
                    Button(onClick = { viewModel.onConfirmBack() }) {
                        Text(WishlistStrings.confirmButton.translation(resources))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onCancelBack() }) {
                        Text(WishlistStrings.cancelButton.translation(resources))
                    }
                }
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackButton(backLabel ?: WishlistStrings.backButton.translation(resources)) { viewModel.onBack() }
            }
            SectionCard {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        viewModel.onTitleChanged(it)
                    },
                    label = {
                        Text(WishlistStrings.titleLabel.translation(resources))
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
                PriceUnitsSelector(
                    label = WishlistStrings.defaultCurrencyLabel.translation(resources),
                    onDone = {
                        if (!loading && title.isNotBlank()) viewModel.onSave()
                    },
                    value = defaultPriceUnits,
                    enabled = !loading,
                    onValueChange = {
                        viewModel.onDefaultPriceUnitsChanged(it)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (saveFailed) {
                    Text(
                        CommonStrings.saveFailed.translation(resources),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Button(
                    onClick = viewModel::onSave,
                    enabled = !loading && title.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(WishlistStrings.saveButton.translation(resources))
                }
                if (viewModel.canDelete) {
                    Button(
                        onClick = {
                            viewModel.onDelete()
                        },
                        enabled = !loading,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(WishlistStrings.deleteButton.translation(resources))
                    }
                }
            }
        }
    }
}
