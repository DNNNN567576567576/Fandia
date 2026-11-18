package app.fandia.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap

import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.fandia.R
import app.fandia.audio.Metronome
import app.fandia.audio.Player
import app.fandia.audio.Synth
import app.fandia.content.Content
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.AccentSoft
import app.fandia.ui.theme.Bg
import app.fandia.ui.theme.Card
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SongScreen(id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val song = remember(id) { Content.songs(context).first { it.id == id } }
    val chords = remember { Content.chords(context).associateBy { normChord(it.name) } }
    val metro = remember { Metronome() }
    var running by remember { mutableStateOf(false) }
    var bpm by rememberSaveable { mutableIntStateOf(song.bpm.coerceIn(40, 200)) }
    var active by remember { mutableIntStateOf(-1) }
    val scroll = rememberScrollState()
    var auto by remember { mutableStateOf(false) }
    var speed by rememberSaveable { mutableFloatStateOf(30f) } // dp per second
    val density = LocalDensity.current.density

    // Keep the screen awake while a song is open.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    // Silence the metronome and scrolling when the app goes to the background.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { running = false; auto = false } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // Restarts on every bpm change; the finally block also covers leaving the screen.
    LaunchedEffect(running, bpm) {
        if (!running) return@LaunchedEffect
        try {
            if (!metro.start(bpm, song.beats)) {
                running = false
                return@LaunchedEffect
            }
            val perEighth = metro.framesPerBar / song.pattern.length.toFloat()
            while (true) {
                withFrameNanos { active = (metro.position() / perEighth).toInt().coerceIn(0, song.pattern.length - 1) }
            }
        } finally {
            metro.stop()
            active = -1
        }
    }
    LaunchedEffect(auto, speed) {
        if (!auto) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val want = speed * density * (now - last) / 1e9f
            last = now
            if (scroll.scrollBy(want) < want * 0.5f) { auto = false; break } // reached the end
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
            Column {
                Text(song.title.ka, style = MaterialTheme.typography.displayLarge)
                Text(
                    stringResource(R.string.song_info, song.title.en, song.meter, song.bpm),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                )
            }
        }
        Column(Modifier.padding(top = 12.dp).card().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
                song.pattern.forEachIndexed { i, c -> StrokeCell(c, i == active, Modifier.weight(1f).widthIn(max = 40.dp).aspectRatio(1f)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).background(Accent, CircleShape).clickable { running = !running },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(if (running) R.drawable.ic_stop else R.drawable.ic_play),
                        stringResource(if (running) R.string.metronome_stop else R.string.metronome_start),
                        tint = Bg,
                    )
                }
                Spacer(Modifier.weight(1f))
                StepButton("−") { bpm = (bpm - 2).coerceAtLeast(40) }
                Text("$bpm", Modifier.widthIn(min = 56.dp), style = MaterialTheme.typography.titleLarge, color = TextColor, textAlign = TextAlign.Center)
                StepButton("+") { bpm = (bpm + 2).coerceAtMost(200) }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(top = 12.dp)
                .pointerInput(Unit) { // a touch on the lyrics takes over from auto-scroll
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        auto = false
                    }
                }
                .verticalScroll(scroll),
        ) {
            song.lines.forEach { line ->
                if (line.isEmpty()) {
                    Spacer(Modifier.height(12.dp))
                } else {
                    val segments = parseChordPro(line)
                    val hasChords = segments.any { it.chord != null }
                    FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        groupWords(segments).forEach { word ->
                            Row {
                                word.forEach { seg ->
                                    val chord = seg.chord?.let { chords[normChord(it)] }
                                    Column {
                                        if (hasChords) {
                                            Text(
                                                seg.chord ?: " ",
                                                Modifier
                                                    .then(if (chord != null) Modifier.clickable { Player.play(chord.shapes[0], Synth.STRUM_MS) } else Modifier)
                                                    .padding(end = 6.dp),
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                                color = if (chord != null) Accent else Muted,
                                            )
                                        }
                                        Text(seg.text, style = MaterialTheme.typography.bodyLarge, color = TextColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Row(Modifier.padding(vertical = 12.dp).fillMaxWidth().card().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton({ auto = !auto }) {
                Icon(
                    painterResource(if (auto) R.drawable.ic_pause else R.drawable.ic_play),
                    stringResource(R.string.autoscroll),
                    tint = TextColor,
                )
            }
            Slider(
                speed,
                { speed = it },
                Modifier.weight(1f).padding(end = 12.dp),
                valueRange = 10f..120f,
                colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Line),
            )
        }
    }
}

private fun Modifier.card(): Modifier {
    val shape = RoundedCornerShape(16.dp)
    return background(Card, shape).border(BorderStroke(1.dp, Line), shape)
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
    Canvas(modifier.background(if (on) AccentSoft else Color.Transparent, shape).border(BorderStroke(1.dp, if (on) Accent else Line), shape)) {
        val mid = Offset(size.width / 2, size.height / 2)
        if (c == '.') {
            drawCircle(Muted, size.minDimension * 0.07f, mid)
        } else {
            val h = size.minDimension * 0.22f // half the arrow's length; arrowhead wings are 0.5 of that
            val dir = if (c == 'D') 1f else -1f
            val sw = size.minDimension * 0.07f
            val tip = Offset(mid.x, mid.y + dir * h)
            drawLine(TextColor, Offset(mid.x, mid.y - dir * h), tip, sw, StrokeCap.Round)
            drawLine(TextColor, tip, Offset(mid.x - h * 0.6f, tip.y - dir * h * 0.6f), sw, StrokeCap.Round)
            drawLine(TextColor, tip, Offset(mid.x + h * 0.6f, tip.y - dir * h * 0.6f), sw, StrokeCap.Round)
        }
    }
}
