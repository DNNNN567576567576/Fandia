package app.fandia.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FandiaColors(
    val bg: Color,
    val card: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val gold: Color,
) {
    companion object {
        val Dark = FandiaColors(
            bg = Color(0xFF13111C),
            card = Color(0xFF1D1A2A),
            line = Color(0xFF2C2840),
            text = Color(0xFFEEE7F4),
            muted = Color(0xFF8F88A6),
            accent = Color(0xFF9B6BE8),
            accentSoft = Color(0xFF2B2145),
            gold = Color(0xFFD4B06A),
        )
        val Light = FandiaColors(
            bg = Color(0xFFF7F4FA),
            card = Color(0xFFFFFFFF),
            line = Color(0xFFE2DAEE),
            text = Color(0xFF1E1A2B),
            muted = Color(0xFF6A6382),
            accent = Color(0xFF6E45C9),
            accentSoft = Color(0xFFECE4FB),
            gold = Color(0xFF94712E),
        )
    }
}

val LocalFandiaColors = staticCompositionLocalOf { FandiaColors.Dark }

val Bg: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.bg
val Card: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.card
val Line: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.line
val Text: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.text
val Muted: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.muted
val Accent: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.accent
val AccentSoft: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.accentSoft
val Gold: Color @Composable @ReadOnlyComposable get() = LocalFandiaColors.current.gold
