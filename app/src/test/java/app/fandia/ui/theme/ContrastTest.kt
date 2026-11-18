package app.fandia.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private fun lin(c: Float) = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    private fun lum(c: Color) = 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    private fun ratio(a: Color, b: Color): Double {
        val (hi, lo) = lum(a).coerceAtLeast(lum(b)) to lum(a).coerceAtMost(lum(b))
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun bothPalettesMeetAA() {
        mapOf("dark" to FandiaColors.Dark, "light" to FandiaColors.Light).forEach { (name, c) ->
            val pairs = mapOf(
                "text/bg" to (c.text to c.bg), "text/card" to (c.text to c.card),
                "muted/bg" to (c.muted to c.bg), "muted/card" to (c.muted to c.card),
                "accent/card" to (c.accent to c.card), "gold/card" to (c.gold to c.card),
                "bg-on-accent" to (c.bg to c.accent),
            )
            pairs.forEach { (k, p) ->
                val r = ratio(p.first, p.second)
                assertTrue("$name $k = $r", r >= 4.5)
            }
        }
    }
}
