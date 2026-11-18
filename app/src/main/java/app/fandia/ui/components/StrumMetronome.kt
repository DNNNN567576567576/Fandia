package app.fandia.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.fandia.R
import app.fandia.audio.Metronome
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.AccentSoft
import app.fandia.ui.theme.Bg
import app.fandia.ui.theme.Card
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor

class MetronomeState(startBpm: Int) {
    var running by mutableStateOf(false)
    var bpm by mutableIntStateOf(startBpm.coerceIn(40, 200))

    /** Index of the lit strum slot, -1 when stopped. */
    var active by mutableIntStateOf(-1)

    /** Bars completed since the metronome started. */
    var bar by mutableIntStateOf(0)
}

/** Runs a [Metronome] of [beats] per bar while [MetronomeState.running]; stops it when the screen is left or the app is backgrounded. */
@Composable
fun rememberMetronome(startBpm: Int, beats: Int, slots: Int): MetronomeState {
    val state = rememberSaveable(saver = listSaver(save = { listOf(it.bpm) }, restore = { MetronomeState(it[0]) })) { MetronomeState(startBpm) }
    val metro = remember { Metronome() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) state.running = false }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // Restarts on every bpm change; the finally block also covers leaving the screen.
    LaunchedEffect(state.running, state.bpm) {
        if (!state.running) {
            state.bar = 0 // a fresh start begins on the first chord; a tempo change mid-run keeps the count
            return@LaunchedEffect
        }
        try {
            if (!metro.start(state.bpm, beats)) {
                state.running = false
                return@LaunchedEffect
            }
            val perSlot = metro.framesPerBar / slots.toFloat()
            var last = 0
            while (true) {
                withFrameNanos {
                    val pos = metro.position()
                    if (pos < last) state.bar++ // the position wraps once per bar
                    last = pos
                    state.active = (pos / perSlot).toInt().coerceIn(0, slots - 1)
                }
            }
        } finally {
            metro.stop()
            state.active = -1
        }
    }
    return state
}

@Composable
fun Modifier.card(): Modifier {
    val shape = RoundedCornerShape(16.dp)
    return background(Card, shape).border(BorderStroke(1.dp, Line), shape)
}

@Composable
fun StrumLane(pattern: String, active: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        pattern.forEachIndexed { i, c -> StrokeCell(c, i == active, Modifier.weight(1f).widthIn(max = 40.dp).aspectRatio(1f)) }
    }
}

@Composable
fun MetronomeControls(state: MetronomeState) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(52.dp).background(Accent, CircleShape).clickable { state.running = !state.running },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (state.running) R.drawable.ic_stop else R.drawable.ic_play),
                stringResource(if (state.running) R.string.metronome_stop else R.string.metronome_start),
                tint = Bg,
            )
        }
        Spacer(Modifier.weight(1f))
        StepButton("−") { state.bpm = (state.bpm - 2).coerceAtLeast(40) }
        Text("${state.bpm}", Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.titleLarge, color = TextColor, textAlign = TextAlign.Center)
        StepButton("+") { state.bpm = (state.bpm + 2).coerceAtMost(200) }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = Accent)
    }
}

@Composable
private fun StrokeCell(c: Char, on: Boolean, modifier: Modifier) {
    val shape = CircleShape
    val muted = Muted
    val textC = TextColor
    Canvas(modifier.background(if (on) AccentSoft else Color.Transparent, shape).border(BorderStroke(1.dp, if (on) Accent else Line), shape)) {
        val mid = Offset(size.width / 2, size.height / 2)
        if (c == '.') {
            drawCircle(muted, size.minDimension * 0.07f, mid)
        } else {
            val h = size.minDimension * 0.22f // half the arrow's length; arrowhead wings are 0.5 of that
            val dir = if (c == 'D') 1f else -1f
            val sw = size.minDimension * 0.07f
            val tip = Offset(mid.x, mid.y + dir * h)
            drawLine(textC, Offset(mid.x, mid.y - dir * h), tip, sw, StrokeCap.Round)
            drawLine(textC, tip, Offset(mid.x - h * 0.6f, tip.y - dir * h * 0.6f), sw, StrokeCap.Round)
            drawLine(textC, tip, Offset(mid.x + h * 0.6f, tip.y - dir * h * 0.6f), sw, StrokeCap.Round)
        }
    }
}
