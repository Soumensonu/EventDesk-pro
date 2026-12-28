package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class EventDeskGlassTokens(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardStrongTop: Color,
    val cardStrongBottom: Color,
    val topBevel: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val subtleBorder: Color,
    val goldAccent: Color,
    val goldText: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val chipFill: Color,
    val scrim: Color,
    val goldBrush: Brush,
    val backgroundBrush: Brush
)

val DarkGlassTokens = EventDeskGlassTokens(
    isDark = true,
    bgTop = ObsidianBgTop,
    bgBottom = ObsidianBgBottom,
    cardTop = ObsidianCardTop,
    cardBottom = ObsidianCardBottom,
    cardStrongTop = ObsidianCardStrongTop,
    cardStrongBottom = ObsidianCardStrongBottom,
    topBevel = ObsidianTopBevel,
    shadowAmbient = Color(0x88000000),
    shadowSpot = Color(0xA6000000),
    glassFill = ObsidianGlassFill,
    glassFillStrong = ObsidianGlassFillStrong,
    glassBorder = ObsidianGlassBorder,
    subtleBorder = ObsidianSubtleBorder,
    goldAccent = GoldPrimary,
    goldText = GoldHighlight,
    textPrimary = PearlText,
    textMuted = SlateMuted,
    chipFill = Color(0x22FFFFFF),
    scrim = Color(0xC205070E),
    goldBrush = Brush.linearGradient(
        colors = listOf(GoldHighlight, GoldPrimary, GoldShadow)
    ),
    backgroundBrush = Brush.verticalGradient(
        colors = listOf(ObsidianBgTop, Color(0xFF0A0F1A), ObsidianBgBottom)
    )
)

val LightGlassTokens = EventDeskGlassTokens(
    isDark = false,
    bgTop = DaylightBgTop,
    bgBottom = DaylightBgBottom,
    cardTop = DaylightCardTop,
    cardBottom = DaylightCardBottom,
    cardStrongTop = DaylightCardStrongTop,
    cardStrongBottom = DaylightCardStrongBottom,
    topBevel = DaylightTopBevel,
    shadowAmbient = Color(0x160F172A),
    shadowSpot = Color(0x200F172A),
    glassFill = DaylightGlassFill,
    glassFillStrong = DaylightGlassFillStrong,
    glassBorder = DaylightGlassBorder,
    subtleBorder = DaylightSubtleBorder,
    goldAccent = GoldShadow,
    goldText = GoldDeep,
    textPrimary = DaylightText,
    textMuted = DaylightMuted,
    chipFill = Color(0x120F172A),
    scrim = Color(0x700F172A),
    goldBrush = Brush.linearGradient(
        colors = listOf(GoldPrimary, GoldShadow, GoldDeep)
    ),
    backgroundBrush = Brush.verticalGradient(
        colors = listOf(DaylightBgTop, Color(0xFFE9EEF5), DaylightBgBottom)
    )
)

val LocalGlassTokens = staticCompositionLocalOf { DarkGlassTokens }

private val DarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBgTop,
    primaryContainer = Color(0xFF2B2414),
    onPrimaryContainer = GoldHighlight,
    secondary = GoldHighlight,
    onSecondary = ObsidianBgTop,
    secondaryContainer = Color(0xFF1F2740),
    onSecondaryContainer = PearlText,
    tertiary = StatusEmerald,
    onTertiary = Color.White,
    background = ObsidianBgTop,
    onBackground = PearlText,
    surface = ObsidianSurface,
    onSurface = PearlText,
    surfaceVariant = Color(0xFF1D2640),
    onSurfaceVariant = SlateMuted,
    outline = ObsidianGlassBorder,
    error = StatusCrimson,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = GoldShadow,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF4EBD0),
    onPrimaryContainer = GoldDeep,
    secondary = GoldPrimary,
    onSecondary = DaylightText,
    secondaryContainer = Color(0xFFE7E2D6),
    onSecondaryContainer = DaylightText,
    tertiary = StatusEmerald,
    onTertiary = Color.White,
    background = DaylightBgTop,
    onBackground = DaylightText,
    surface = DaylightSurface,
    onSurface = DaylightText,
    surfaceVariant = Color(0xFFEAE5D9),
    onSurfaceVariant = DaylightMuted,
    outline = DaylightGlassBorder,
    error = StatusCrimson,
    onError = Color.White
)

val EventDeskShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EventDeskTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val tokens = if (darkTheme) DarkGlassTokens else LightGlassTokens
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EventDeskTypography,
            shapes = EventDeskShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object EventDeskTokens {
    val current: EventDeskGlassTokens
        @Composable get() = LocalGlassTokens.current
}
