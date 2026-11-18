package app.fandia.chords

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.fandia.R
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.Gold
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val VIBRATION_CYCLES = 6

/** [vibe] gives each string's animation progress 0..1 (1 = at rest); the string wobbles while it runs. */
@Composable
fun ChordDiagram(name: String, frets: List<Int>, modifier: Modifier = Modifier, vibe: (Int) -> Float = { 1f }) {
    val measurer = rememberTextMeasurer()
    val numberStyle = MaterialTheme.typography.labelLarge.copy(color = Muted)
    val desc = name + ": " + frets.mapIndexed { i, f ->
        if (f == 0) stringResource(R.string.diagram_open, i + 1) else stringResource(R.string.diagram_fret, i + 1, f)
    }.joinToString(", ")
    // shortcut: assumes the fingered frets span at most 4 frets; widen the window if a chord ever needs more
    val base = if (frets.max() > 4) frets.filter { it > 0 }.min() else 1
    val bar = frets[0] > 0 && frets.all { it == frets[0] } // one finger across all strings
    val lineC = Line
    val gold = Gold
    val textC = Text
    val accent = Accent
    Canvas(modifier.semantics { contentDescription = desc }) {
        val left = 18.dp.toPx()
        val right = 4.dp.toPx()
        val pad = 6.dp.toPx()
        val ext = 3.dp.toPx()
        val cell = (size.width - left - right) / 4
        val gap = (size.height - 2 * pad) / 2
        val end = size.width - right
        fun y(s: Int) = pad + (2 - s) * gap // string 1 at the bottom, as the player sees it when holding the panduri

        for (k in 1..4) drawLine(lineC, Offset(left + k * cell, y(2) - ext), Offset(left + k * cell, y(0) + ext), 1.dp.toPx())
        if (base == 1) {
            drawLine(gold, Offset(left, y(2) - ext), Offset(left, y(0) + ext), 3.dp.toPx())
        } else {
            drawLine(lineC, Offset(left, y(2) - ext), Offset(left, y(0) + ext), 1.dp.toPx())
            val label = measurer.measure(base.toString(), numberStyle)
            drawText(label, topLeft = Offset(0f, y(1) - label.size.height / 2f))
        }

        for (s in 0..2) {
            val t = vibe(s)
            val amp = (1 - t) * sin(2 * PI * VIBRATION_CYCLES * t).toFloat() * 3.dp.toPx()
            val path = Path().apply {
                moveTo(left, y(s))
                for (i in 1..24) lineTo(left + (end - left) * i / 24, y(s) + amp * sin(PI * i / 24).toFloat())
            }
            drawPath(path, textC, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        }

        val r = min(cell, gap) * 0.28f
        if (bar) {
            val x = left + (frets[0] - base + 0.5f) * cell
            val w = r * 0.65f // slimmer than a dot so the bar reads as one finger, not a block
            drawRoundRect(accent, Offset(x - w, y(2) - w), Size(2 * w, y(0) - y(2) + 2 * w), CornerRadius(w))
        } else frets.forEachIndexed { s, f ->
            if (f > 0) drawCircle(accent, r, Offset(left + (f - base + 0.5f) * cell, y(s)))
        }
    }
}
