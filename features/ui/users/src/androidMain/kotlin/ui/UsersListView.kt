package dev.inmo.wishlist.features.ui.users.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.ListRow
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import dev.inmo.wishlist.features.ui.users.UsersListStrings
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/** Android Compose-Material3 view for the users list screen. */
class UsersListView(
    chain: NavigationChain<ViewConfig>,
    config: UsersListViewConfig,
) : ComposeView<UsersListViewConfig, ViewConfig, UsersListViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: UsersListViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@UsersListView)
    }

    override val title: String
        @Composable get() = UsersListStrings.title.translation(LocalResources.current)

    /** Shows a single accessible row per user and a signed-in shortcut to the current profile. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val users by viewModel.usersState.collectAsState()
        val avatars by viewModel.avatarsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()
        val failed by viewModel.failedState.collectAsState()
        val currentUserId by viewModel.currentUserIdState.collectAsState()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (currentUserId != null) {
                item {
                    OutlinedButton(
                        onClick = viewModel::onMyProfile,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(UsersListStrings.myProfileButton.translation(resources))
                    }
                }
            }
            when {
                loading -> item {
                    CircularProgressIndicator()
                }
                failed -> item {
                    Text(UsersListStrings.loadFailed.translation(resources))
                    OutlinedButton(onClick = viewModel::retry) {
                        Text(UsersListStrings.retry.translation(resources))
                    }
                }
                users.isEmpty() -> item {
                    Text(UsersListStrings.empty.translation(resources))
                }
                else -> items(
                    users,
                    key = {
                        it.id.long
                    },
                ) {
                    user ->
                    ListRow(
                        onSelect = {
                            viewModel.onUserSelected(user.id)
                        },
                        leading = {
                            val avatar = Modifier.size(38.dp).clip(CircleShape)
                            val id = avatars[user.id]
                            if (id != null) {
                                RemoteImage(
                                    key = id.string,
                                    loader = {
                                        viewModel.loadImageBytes(id)
                                    },
                                    contentDescription = null,
                                    modifier = avatar,
                                )
                            } else {
                                InitialAvatar(
                                    user.username.string,
                                    user.id.long,
                                    avatar,
                                )
                            }
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                user.username.string,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The same account keeps its tint in the directory and public profile. */
@Composable
internal fun InitialAvatar(
    name: String,
    id: Long,
    modifier: Modifier,
) {
    val palette = MaterialTheme.colorScheme
    val (background, foreground) = when (id % 3) {
        0L -> palette.primaryContainer to palette.onPrimaryContainer
        1L -> palette.secondaryContainer to palette.onSecondaryContainer
        else -> palette.tertiaryContainer to palette.onTertiaryContainer
    }
    Box(
        modifier = modifier.background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            name.take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = foreground,
        )
    }
}
