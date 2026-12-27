package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.core.defaultGlassColors
import io.github.neoruaa.glasmio.core.glasmioTextStyles
import jp.keiphoto.hyperisland.R

// Apple HIG public system color values; semantic background roles adapted to Android.
object IosPalette {
    fun blue(dark: Boolean) = if (dark) Color(0xFF0091FF) else Color(0xFF0088FF)
    fun green(dark: Boolean) = if (dark) Color(0xFF30D158) else Color(0xFF34C759)
    fun red(dark: Boolean) = if (dark) Color(0xFFFF4245) else Color(0xFFFF383C)
    fun prominent(dark: Boolean) = if (dark) Color(0xFF5CB8FF) else Color(0xFF1E6EF4)
    fun orange(dark: Boolean) = if (dark) Color(0xFFFF9230) else Color(0xFFFF8D28)
    fun indigo(dark: Boolean) = if (dark) Color(0xFF6D7CFF) else Color(0xFF6155F5)
    fun purple(dark: Boolean) = if (dark) Color(0xFFDB34F2) else Color(0xFFCB30E0)
    fun teal(dark: Boolean) = if (dark) Color(0xFF00D2E0) else Color(0xFF00C3D0)
    fun gray4(dark: Boolean) = if (dark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6)
    fun gray5(dark: Boolean) = if (dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)
    fun gray6(dark: Boolean) = if (dark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
}

@OptIn(ExperimentalTextApi::class)
private val inter = FontFamily(*listOf(400, 500, 590, 600, 700).map { weight ->
    Font(R.font.inter_variable, weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
}.toTypedArray())

@Composable
fun HyperTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = remember(dark) {
        val blue = IosPalette.blue(dark)
        val native = defaultGlassColors(dark, blue)
        val base = if (dark) darkColorScheme() else lightColorScheme()
        val bg = if (dark) Color.Black else IosPalette.gray6(false)
        val surface = native.elevatedBackground
        val fg = native.content
        val muted = if (dark) Color(0xFFAEAEB2) else Color(0xFF636366)
        base.copy(primary = blue, onPrimary = if (dark) Color.Black else Color.White,
            primaryContainer = IosPalette.gray5(dark), onPrimaryContainer = fg,
            secondary = muted, onSecondary = surface, secondaryContainer = IosPalette.gray5(dark), onSecondaryContainer = fg,
            tertiary = muted, onTertiary = surface, tertiaryContainer = IosPalette.gray5(dark), onTertiaryContainer = fg,
            background = bg, onBackground = fg, surface = surface, onSurface = fg,
            surfaceVariant = IosPalette.gray5(dark), onSurfaceVariant = muted,
            surfaceTint = Color.Transparent, inverseSurface = fg, inverseOnSurface = surface, inversePrimary = blue,
            error = IosPalette.red(dark), onError = if (dark) Color.Black else Color.White,
            errorContainer = if (dark) Color(0xFF421D22) else Color(0xFFFFE5E5), onErrorContainer = IosPalette.red(dark),
            outline = muted, outlineVariant = IosPalette.gray4(dark),
            surfaceDim = bg, surfaceBright = surface,
            surfaceContainerLowest = bg, surfaceContainerLow = surface,
            surfaceContainer = surface, surfaceContainerHigh = IosPalette.gray5(dark),
            surfaceContainerHighest = IosPalette.gray4(dark), scrim = Color.Black)
    }
    val typography = remember {
        val s = glasmioTextStyles(inter)
        Typography(displayLarge = s[IosTextStyle.LargeTitle, IosTextVariant.Emphasized],
            displayMedium = s[IosTextStyle.Title1, IosTextVariant.Emphasized],
            displaySmall = s[IosTextStyle.Title2, IosTextVariant.Emphasized],
            headlineLarge = s[IosTextStyle.LargeTitle, IosTextVariant.Emphasized].copy(fontWeight = FontWeight.Bold, fontSynthesis = FontSynthesis.All),
            headlineMedium = s[IosTextStyle.Title1, IosTextVariant.Emphasized],
            headlineSmall = s[IosTextStyle.Title2, IosTextVariant.Emphasized].copy(fontWeight = FontWeight.SemiBold, fontSynthesis = FontSynthesis.All),
            titleLarge = s[IosTextStyle.Title3, IosTextVariant.Emphasized], titleMedium = s.headline.copy(fontWeight = FontWeight.SemiBold, fontSynthesis = FontSynthesis.All),
            titleSmall = s[IosTextStyle.Subheadline, IosTextVariant.Emphasized],
            bodyLarge = s.body.copy(fontWeight = FontWeight.Normal), bodyMedium = s.subheadline, bodySmall = s.footnote,
            labelLarge = s[IosTextStyle.Body, IosTextVariant.Emphasized], labelMedium = s.caption1, labelSmall = s.caption2)
    }
    MaterialTheme(colorScheme = scheme, typography = typography,
        shapes = Shapes(RoundedCornerShape(8.dp), RoundedCornerShape(12.dp), RoundedCornerShape(18.dp),
            RoundedCornerShape(26.dp), RoundedCornerShape(38.dp)), content = content)
}
