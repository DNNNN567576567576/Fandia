package app.fandia.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun FandiaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) FandiaColors.Dark else FandiaColors.Light
    // contrast rule: onPrimary = bg (never white on accent)
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.bg, secondaryContainer = c.accentSoft, onSecondaryContainer = c.text,
            background = c.bg, onBackground = c.text, surface = c.bg, onSurface = c.text,
            surfaceContainer = c.card, onSurfaceVariant = c.muted, outline = c.line, outlineVariant = c.line,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.bg, secondaryContainer = c.accentSoft, onSecondaryContainer = c.text,
            background = c.bg, onBackground = c.text, surface = c.bg, onSurface = c.text,
            surfaceContainer = c.card, onSurfaceVariant = c.muted, outline = c.line, outlineVariant = c.line,
        )
    }
    CompositionLocalProvider(LocalFandiaColors provides c) {
        MaterialTheme(colorScheme = colorScheme, typography = FandiaTypography, content = content)
    }
}
