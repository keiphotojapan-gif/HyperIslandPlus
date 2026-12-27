package jp.keiphoto.hyperisland.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.liquiddroid.portable.RuneBackdrop
import dev.liquiddroid.portable.runeGlass

/** An app-owned scene, not wallpaper or system-window capture. */
@Composable
fun LiquidScene(dark: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.background
    val cool = if (dark) Color(0xFF32477B) else Color(0xFFB9CEFA)
    val warm = if (dark) Color(0xFF4B3567) else Color(0xFFE5CBF4)
    Canvas(modifier) {
        drawRect(base)
        if (enabled && size.width > 0f && size.height > 0f) {
            val extent = maxOf(size.width, size.height)
            drawRect(Brush.radialGradient(
                colors = listOf(cool.copy(alpha = if (dark) .55f else .78f), cool.copy(alpha = 0f)),
                center = Offset(size.width * .13f, size.height * .12f),
                radius = extent * .63f
            ))
            drawRect(Brush.radialGradient(
                colors = listOf(warm.copy(alpha = if (dark) .38f else .65f), warm.copy(alpha = 0f)),
                center = Offset(size.width * .95f, size.height * .72f),
                radius = extent * .55f
            ))
        }
    }
}

@Composable
fun LiquidSection(title: String, backdrop: RuneBackdrop?, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Text(title, color = scheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Column(
        Modifier.fillMaxWidth().runeGlass(
            backdrop = backdrop,
            shape = RoundedCornerShape(24.dp),
            tint = scheme.surface.copy(alpha = .86f),
            fallback = scheme.surface,
            blur = 14.dp
        ).padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** Keep the existing Material input semantics and callbacks; animate only selection styling. */
@Composable
fun LiquidChoiceCard(
    chosen: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(if (chosen) 1f else 0f, tween(180), label = "choice")
    OutlinedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { selected = chosen },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = lerp(scheme.surfaceVariant.copy(alpha = .32f), scheme.primary.copy(alpha = .14f), fraction)
        ),
        border = BorderStroke((1f + fraction).dp, lerp(scheme.outlineVariant, scheme.primary, fraction)),
        content = content
    )
}
