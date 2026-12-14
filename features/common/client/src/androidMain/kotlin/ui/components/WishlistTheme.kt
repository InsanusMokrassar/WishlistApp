package dev.inmo.wishlist.features.common.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Maps the compact Web palette to native Material roles, including card and form surfaces. */
@Composable
fun WishlistTheme(content: @Composable () -> Unit) {
    val type = Typography()
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF5751CB),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEDEBFF),
            onPrimaryContainer = Color(0xFF423BA6),
            secondaryContainer = Color(0xFFDEF4EE),
            onSecondaryContainer = Color(0xFF16614D),
            tertiaryContainer = Color(0xFFFFEADA),
            onTertiaryContainer = Color(0xFF8D451B),
            background = Color(0xFFFAFAFC),
            surface = Color.White,
            surfaceVariant = Color.White,
            surfaceContainerHighest = Color.White,
            onSurface = Color(0xFF19191D),
            onSurfaceVariant = Color(0xFF5E5E6C),
            outline = Color(0xFF797987),
            outlineVariant = Color(0xFFE0DFE7),
        ),
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
        ),
        typography = Typography(
            titleLarge = type.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            ),
            titleMedium = type.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            headlineSmall = type.headlineSmall.copy(fontWeight = FontWeight.Bold),
            labelLarge = type.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        ),
        content = content,
    )
}

/** Groups related fields or read-only values within one bordered surface on a scrolling page. */
@Composable
fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}
