package app.fandia.chords

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fandia.R
import app.fandia.audio.Instrument
import app.fandia.audio.Player
import app.fandia.audio.Synth
import app.fandia.content.Content
import app.fandia.songs.normChord
import app.fandia.songs.practicePairs
import app.fandia.tune.TuningChip
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChordDetailScreen(id: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val chord = remember(id) { Content.chords(context).first { it.id == id } }
    val pairs = remember(id) {
        val all = Content.chords(context)
        practicePairs(Content.songs(context), normChord(chord.name)).mapNotNull { n -> all.firstOrNull { normChord(it.name) == n } }.take(3)
    }
    val vibration = remember { List(3) { Animatable(1f) } }
    val scope = rememberCoroutineScope()
    fun play(gapMs: Int) {
        Player.play(chord.shapes[0], gapMs)
        (2 downTo 0).forEachIndexed { rank, s ->
            scope.launch {
                delay(rank * gapMs.toLong())
                vibration[s].snapTo(0f)
                vibration[s].animateTo(1f, tween(600, easing = LinearEasing))
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(chord.name, style = MaterialTheme.typography.displayLarge)
        if (!chord.verified) {
            Text(stringResource(R.string.not_checked_hint), style = MaterialTheme.typography.bodyLarge, color = Muted)
        }
        ChordDiagram(chord.name, chord.shapes[0], Modifier.padding(vertical = 16.dp).fillMaxWidth().height(140.dp)) { vibration[it].value }
        StringLines(chord.shapes[0])
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({ play(Synth.STRUM_MS) }, Modifier.weight(1f)) { Text(stringResource(R.string.strum)) }
            OutlinedButton(
                { play(Synth.ARPEGGIO_MS) },
                Modifier.weight(1f),
                border = BorderStroke(1.dp, Line),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextColor),
            ) { Text(stringResource(R.string.one_by_one)) }
        }
        if (chord.shapes.size > 1) {
            Text(stringResource(R.string.another_way), Modifier.padding(top = 28.dp), style = MaterialTheme.typography.bodyLarge, color = Muted)
            chord.shapes.drop(1).forEach { shape ->
                ChordDiagram(chord.name, shape, Modifier.padding(top = 12.dp).fillMaxWidth().height(90.dp).clickable { Player.play(shape, Synth.STRUM_MS) })
                StringLines(shape)
            }
        }
        if (pairs.isNotEmpty()) {
            Text(stringResource(R.string.often_with), Modifier.padding(top = 28.dp), style = MaterialTheme.typography.bodyLarge, color = Muted)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pairs.forEach { TuningChip(it.name, false, Modifier.width(72.dp)) { onOpen(it.id) } }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
internal fun StringLines(frets: List<Int>) {
    frets.withIndex().reversed().forEach { (s, f) -> // listed top to bottom like the diagram: 3, 2, 1
        val open = Instrument.noteName(Instrument.tuning[s])
        Text(
            if (f == 0) stringResource(R.string.string_line_open, s + 1, open)
            else stringResource(R.string.string_line_fret, s + 1, open, Instrument.noteName(Instrument.midi(s, f)), f),
            style = MaterialTheme.typography.bodyLarge,
            color = Muted,
        )
    }
}
