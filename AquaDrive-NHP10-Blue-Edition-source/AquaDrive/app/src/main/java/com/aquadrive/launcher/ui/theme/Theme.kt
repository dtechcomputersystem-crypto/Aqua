package com.aquadrive.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset

val ElectricBlue = Color(0xFF1E90FF)
val NeonCyan = Color(0xFF00E5FF)
val WarnAmber = Color(0xFFFFB020)
val AlertRed = Color(0xFFFF4D4D)

@Immutable
data class Palette(
    val isNight: Boolean,
    val bg: Color,
    val panel: Color,
    val panelHi: Color,
    val text: Color,
    val subtext: Color,
    val accent: Color,
    val accent2: Color
)

val NightPalette = Palette(
    isNight = true,
    bg = Color(0xFF05080F),
    panel = Color(0xFF0A1322),
    panelHi = Color(0xFF12213B),
    text = Color(0xFFFFFFFF),
    subtext = Color(0xFF9FB3D1),
    accent = ElectricBlue,
    accent2 = NeonCyan
)

val DayPalette = Palette(
    isNight = false,
    bg = Color(0xFFE6EFFA),
    panel = Color(0xFFF7FAFF),
    panelHi = Color(0xFFFFFFFF),
    text = Color(0xFF08142B),
    subtext = Color(0xFF4A5F80),
    accent = Color(0xFF0A66E8),
    accent2 = Color(0xFF00A8C6)
)

val LocalPalette = staticCompositionLocalOf { NightPalette }

object AquaColors {
    val current: Palette
        @Composable @ReadOnlyComposable get() = LocalPalette.current
}

val WallpaperNames = listOf("Midnight", "Cyan Glow", "Carbon")

/** Full-screen background for the selected wallpaper preset. */
@Composable
fun wallpaperBrush(index: Int): Brush {
    val p = LocalPalette.current
    return remember(index, p) {
        when (index) {
            1 -> Brush.radialGradient(
                colors = listOf(p.accent2.copy(alpha = if (p.isNight) 0.28f else 0.35f), p.bg),
                center = Offset(900f, 250f), radius = 1400f
            )
            2 -> Brush.linearGradient(
                colors = if (p.isNight) listOf(Color(0xFF0D0F14), Color(0xFF161B24), Color(0xFF07090D))
                else listOf(Color(0xFFDDE5F0), Color(0xFFEFF3F9), Color(0xFFD3DDEC))
            )
            else -> Brush.verticalGradient(
                colors = listOf(p.bg, if (p.isNight) Color(0xFF0A1A33) else Color(0xFFD2E3F8), p.bg)
            )
        }
    }
}

/** UI scale so the same layout works on 1024x600 (mdpi) and 1280x720 (hdpi) head units. */
@Composable
fun uiScale(): Float {
    val h = LocalConfiguration.current.screenHeightDp
    return (h / 540f).coerceIn(0.8f, 1.35f)
}

@Composable
fun AquaTheme(night: Boolean, content: @Composable () -> Unit) {
    val palette = if (night) NightPalette else DayPalette
    val scheme = if (night) darkColorScheme(
        primary = palette.accent, secondary = palette.accent2, background = palette.bg,
        surface = palette.panel, onSurface = palette.text, onBackground = palette.text, onPrimary = Color.White
    ) else lightColorScheme(
        primary = palette.accent, secondary = palette.accent2, background = palette.bg,
        surface = palette.panel, onSurface = palette.text, onBackground = palette.text, onPrimary = Color.White
    )
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
