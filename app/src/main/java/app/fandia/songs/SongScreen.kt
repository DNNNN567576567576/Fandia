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
import app.fandia.audio.Player
import app.fandia.audio.Synth
import app.fandia.content.Content
import app.fandia.ui.components.MetronomeControls
import app.fandia.ui.components.StrumLane
import app.fandia.ui.components.card
import app.fandia.ui.components.rememberMetronome
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SongScreen(id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val song = remember(id) { Content.songs(context).first { it.id == id } }
    val chords = remember { Content.chords(context).associateBy { normChord(it.name) } }
    val metro = rememberMetronome(song.bpm, song.beats, song.pattern.length)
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
    // Stop auto-scroll when the app goes to the background.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) auto = false }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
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
            StrumLane(song.pattern, metro.active)
            MetronomeControls(metro)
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
