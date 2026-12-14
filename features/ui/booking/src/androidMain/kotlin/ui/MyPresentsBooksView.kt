package dev.inmo.wishlist.features.ui.booking.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import dev.inmo.micro_utils.strings.translation
import dev.inmo.navigation.core.NavigationChain
import dev.inmo.navigation.mvvm.compose.ComposeView
import dev.inmo.wishlist.features.common.client.models.ViewConfig
import dev.inmo.wishlist.features.common.client.ui.components.ScreenTitle
import dev.inmo.wishlist.features.common.client.ui.components.SectionCard
import dev.inmo.wishlist.features.ui.booking.BookingStrings
import dev.inmo.wishlist.features.ui.topBar.ui.TopBarTitleProvider
import org.koin.core.component.inject
import org.koin.core.parameter.parametersOf

/**
 * Android Compose-Material3 view for the my-presents screen (scenario view B).
 *
 * Saved renders only the current caller’s reservations, without item navigation.
 */
class MyPresentsBooksView(
    chain: NavigationChain<ViewConfig>,
    config: MyPresentsBooksViewConfig,
) : ComposeView<MyPresentsBooksViewConfig, ViewConfig, MyPresentsBooksViewModel>(config, chain), TopBarTitleProvider {
    override val viewModel: MyPresentsBooksViewModel by inject(mode = LazyThreadSafetyMode.SYNCHRONIZED) {
        parametersOf(this@MyPresentsBooksView)
    }

    override val title: String
        @Composable get() = BookingStrings.reservedTitle.translation(LocalResources.current)

    /** Hides stale cards while loading and keeps the caller privacy message visible. */
    @Composable
    override fun onDraw() {
        super.onDraw()
        val resources = LocalResources.current
        val presents by viewModel.presentsState.collectAsState()
        val loading by viewModel.loadingState.collectAsState()

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(BookingStrings.reservedSubline.translation(resources))
            when {
                loading -> Text(BookingStrings.loading.translation(resources))
                presents.isEmpty() -> SectionCard {
                    ScreenTitle(BookingStrings.reservedEmptyTitle.translation(resources))
                    Text(BookingStrings.reservedEmptyBody.translation(resources))
                }
                else -> presents.forEach { item ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                BookingStrings.reservedFlag.translation(resources),
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            item.approximatePrice?.let {
                                price ->
                                val amount = if (item.amount > 1u) " · ×${item.amount}" else ""
                                Text(
                                    "≈ $price ${item.priceUnits}".trimEnd() + amount,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (item.description.isNotBlank()) Text(item.description)
                    }
                }
            }
        }
    }
}
