package dev.inmo.wishlist.features.ui.users.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.BackButton
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the public user profile detail screen. */
class UserView(
    chain: NavigationChain<ViewConfig>,
    config: UserViewConfig,
) : ComposeView<UserViewConfig, ViewConfig, UserViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UserViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UserView)
    }

    override val title: String
        @Composable get() = UsersListStrings.profileTitle.translation(LocalResources.current)

    /** Centers the public avatar and name below Back and any authorized edit action. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        BackHandler(onBack = viewModel::onBack)
        val resources = LocalResources.current
        val user by viewModel.userState.collectAsState()
        val avatarId by viewModel.avatarIdState.collectAsState()
        val canEdit by viewModel.canEditState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                BackButton(UsersListStrings.backButton.translation(resources)) {
                    viewModel.onBack()
                }
                if (canEdit) {
                    Button(onClick = { viewModel.onEditUser() }) {
                        Text(UsersListStrings.editButton.translation(resources))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (loading) {
                CircularProgressIndicator()
            } else {
                SectionCard {
                    val id = avatarId
                    if (id != null) {
                        RemoteImage(
                            key = id.string,
                            loader = {
                                viewModel.loadImageBytes(id)
                            },
                            contentDescription = UsersListStrings.avatarLabel.translation(resources),
                            modifier = Modifier.align(Alignment.CenterHorizontally).size(76.dp).clip(CircleShape)
                        )
                    } else {
                        InitialAvatar(
                            name = user?.username?.string.orEmpty(),
                            id = config.userId.long,
                            modifier = Modifier.align(Alignment.CenterHorizontally).size(76.dp).clip(CircleShape),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        user?.username?.string ?: "#${config.userId.long}",
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }
    }
}
