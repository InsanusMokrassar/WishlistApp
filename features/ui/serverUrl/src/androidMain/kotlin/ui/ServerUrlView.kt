package dev.inmo.wishlist.features.ui.serverUrl.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.serverUrl.ServerUrlStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the server URL editor screen. */
class ServerUrlView(
    chain: NavigationChain<ViewConfig>,
    config: ServerUrlViewConfig,
) : ComposeView<ServerUrlViewConfig, ViewConfig, ServerUrlViewModel>(config, chain) {
    override val viewModel: ServerUrlViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@ServerUrlView)
    }

    /** Keeps the address, Save and optional Cancel actions inside one scroll owner. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val url by viewModel.urlState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val saveEnabled by viewModel.saveEnabledState.collectAsState()
        val canEdit by viewModel.canEditState.collectAsState()
        val storedUrl by viewModel.storedUrlState.collectAsState()
        val saveFailed by viewModel.saveFailed.collectAsState()

        val canCancel by viewModel.canCancelState.collectAsState()
        BackHandler(
            enabled = canCancel,
            onBack = viewModel::onCancel,
        )

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionCard {
                Text(
                    ServerUrlStrings.title.translation(resources),
                    style = MaterialTheme.typography.headlineMedium,
                )
                OutlinedTextField(
                    value = if (canEdit || loading) url else storedUrl,
                    onValueChange = {
                        viewModel.onUrlChanged(it)
                    },
                    label = {
                        Text(ServerUrlStrings.urlPlaceholder.translation(resources))
                    },
                    singleLine = true,
                    enabled = !loading,
                    readOnly = !canEdit,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (saveEnabled && !loading) viewModel.onSave()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (canEdit || loading) {
                    Button(
                        onClick = viewModel::onSave,
                        enabled = saveEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(ServerUrlStrings.saveButton.translation(resources))
                    }
                } else {
                    Text(ServerUrlStrings.signOutToEdit.translation(resources))
                }
                if (saveFailed) {
                    Text(
                        ServerUrlStrings.saveFailed.translation(resources),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (canCancel) {
                    TextButton(
                        onClick = viewModel::onCancel,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(CommonStrings.cancel.translation(resources))
                    }
                }
            }
        }
    }
}
