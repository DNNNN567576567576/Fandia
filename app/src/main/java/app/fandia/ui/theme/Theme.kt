package app.fandia.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FandiaColors = darkColorScheme(
    primary = Accent,
    onPrimary = Bg, // contrast rule: never white on accent
    secondaryContainer = AccentSoft,
    onSecondaryContainer = Text,
    background = Bg,
    onBackground = Text,
    surface = Bg,
    onSurface = Text,
    surfaceContainer = Card,
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = Line,
)

@Composable
fun FandiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FandiaColors, typography = FandiaTypography, content = content)
}
