package dev.inmo.wishlist.features.ui.wishlist.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.CommonStrings
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.wishlist.WishlistStrings
import dev.inmo.wishlist.features.ui.wishlist.utils.pickImageFile
import dev.inmo.wishlist.features.wishlist.common.models.Priority
import dev.inmo.wishlist.features.wishlist.common.models.displayText
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the wishlist item create/edit screen. */
class WishlistItemEditView(
    chain: NavigationChain<ViewConfig>,
    config: WishlistItemEditViewConfig,
) : ComposeView<WishlistItemEditViewConfig, ViewConfig, WishlistItemEditViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: WishlistItemEditViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@WishlistItemEditView)
    }

    override val title: String
        @Composable get() {
            val resources = LocalResources.current
            return if (viewModel.isCreating) WishlistStrings.newItemTitle.translation(resources)
                else WishlistStrings.editItemTitle.translation(resources)
        }

    /** Groups the item draft by purpose and blocks Save during uploads or with repeated links. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val title by viewModel.titleState.collectAsState()
        val backLabel by viewModel.backLabelState.collectAsState()
        val description by viewModel.descriptionState.collectAsState()
        val amount by viewModel.amountState.collectAsState()
        val price by viewModel.priceState.collectAsState()
        val priceUnits by viewModel.priceUnitsState.collectAsState()
        val priority by viewModel.priorityState.collectAsState()
        val links by viewModel.linksState.collectAsState()
        val duplicateLinks = links.distinctBy {
            it.url.trim()
        }.size != links.size
        val newLinkTitle by viewModel.newLinkTitleState.collectAsState()
        val newLink by viewModel.newLinkState.collectAsState()
        val imageIds by viewModel.imageIdsState.collectAsState()
        val uploadingImage by viewModel.uploadingImageState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()
        val showDialog by viewModel.showConfirmDialogState.collectAsState()
        val showDeleteDialog by viewModel.showDeleteDialogState.collectAsState()

        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.onCancelDelete() },
                title = { Text(WishlistStrings.confirmDeleteItemTitle.translation(resources)) },
                text = { Text(WishlistStrings.confirmDeleteItemMessage.translation(resources)) },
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    onValueChange = {
                        viewModel.onTitleChanged(it)
                    },
                    label = {
                        Text(WishlistStrings.titleLabel.translation(resources))
                    },
                    singleLine = true,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        viewModel.onDescriptionChanged(it)
                    },
                    label = {
                        Text(WishlistStrings.descriptionLabel.translation(resources))
                    },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        viewModel.onAmountChanged(it)
                    },
                    label = {
                        Text(WishlistStrings.amountLabel.translation(resources))
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = {
                            viewModel.onPriceChanged(it)
                        },
                        label = {
                            Text(WishlistStrings.priceLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PriceUnitsSelector(
                        label = WishlistStrings.priceUnitsLabel.translation(resources),
                        value = priceUnits,
                        enabled = !loading,
                        onValueChange = {
                            viewModel.onPriceUnitsChanged(it)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            SectionCard {
                Text(
                    WishlistStrings.priorityLabel.translation(resources),
                    style = MaterialTheme.typography.titleSmall,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WishlistOptionButton(
                        label = WishlistStrings.prioritySmall.translation(resources),
                        selected = priority == Priority.Small,
                        enabled = !loading,
                    ) {
                        viewModel.onPrioritySelected(Priority.Small)
                    }
                    WishlistOptionButton(
                        label = WishlistStrings.priorityMedium.translation(resources),
                        selected = priority == Priority.Medium,
                        enabled = !loading,
                    ) {
                        viewModel.onPrioritySelected(Priority.Medium)
                    }
                    WishlistOptionButton(
                        label = WishlistStrings.priorityHigh.translation(resources),
                        selected = priority == Priority.High,
                        enabled = !loading,
                    ) {
                        viewModel.onPrioritySelected(Priority.High)
                    }
                    WishlistOptionButton(
                        label = WishlistStrings.priorityCustom.translation(resources),
                        selected = priority is Priority.Custom,
                        enabled = !loading,
                    ) {
                        viewModel.onPrioritySelected(Priority.Custom((priority as? Priority.Custom)?.weight ?: 0u))
                    }
                }
                if (priority is Priority.Custom) {
                    OutlinedTextField(
                        value = (priority as Priority.Custom).weight.toString(),
                        onValueChange = {
                            viewModel.onCustomWeightChanged(it)
                        },
                        label = {
                            Text(WishlistStrings.priorityCustomWeightLabel.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            SectionCard {
                Text(
                    WishlistStrings.linksLabel.translation(resources),
                    style = MaterialTheme.typography.titleSmall,
                )
                links.forEachIndexed {
                    index, link ->
                    ListRow(
                        trailing = {
                            TextButton(
                                onClick = {
                                    viewModel.onRemoveLink(index)
                                },
                            ) {
                                Text(WishlistStrings.removeLinkButton.translation(resources))
                            }
                        }
                    ) {
                        Text(
                            link.displayText,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newLink,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                        ),
                        onValueChange = {
                            viewModel.onNewLinkChanged(it)
                        },
                        label = {
                            Text(WishlistStrings.newLinkPlaceholder.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newLinkTitle,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!loading && newLink.isNotBlank()) viewModel.onAddLink()
                            },
                        ),
                        onValueChange = {
                            viewModel.onNewLinkTitleChanged(it)
                        },
                        label = {
                            Text(WishlistStrings.linkTitlePlaceholder.translation(resources))
                        },
                        singleLine = true,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.onAddLink()
                        },
                        enabled = !loading && newLink.isNotBlank()
                    ) {
                        Text(WishlistStrings.addLinkButton.translation(resources))
                    }
                }
            }

            SectionCard {
                Text(
                    WishlistStrings.imagesLabel.translation(resources),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (imageIds.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        imageIds.forEachIndexed {
                            index, id ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                RemoteImage(
                                    key = id.string,
                                    loader = {
                                        viewModel.loadImageBytes(id)
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(96.dp)
                                )
                                TextButton(
                                    onClick = {
                                        viewModel.onRemoveImage(index)
                                    },
                                    enabled = !loading,
                                ) {
                                    Text(
                                        WishlistStrings.removeImageAt.translation(resources).format(
                                            index + 1,
                                            imageIds.size,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        viewModel.onPickImage(::pickImageFile) {
                            it.delete()
                        }
                    },
                    enabled = !loading && !uploadingImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (uploadingImage) WishlistStrings.uploadingImage.translation(resources)
                        else WishlistStrings.addImageButton.translation(resources)
                    )
                }
            }

            if (duplicateLinks) {
                Text(
                    WishlistStrings.duplicateLinksHint.translation(resources),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (saveFailed) {
                Text(
                    CommonStrings.saveFailed.translation(resources),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = viewModel::onSave,
                enabled = !loading && !uploadingImage && !duplicateLinks && title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(WishlistStrings.saveButton.translation(resources))
            }
            if (viewModel.canDelete) {
                Button(
                    onClick = { viewModel.onDelete() },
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
