package app.fandia.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fandia.R
import app.fandia.audio.Player
import app.fandia.audio.Synth
import app.fandia.chords.ChordDiagram
import app.fandia.chords.StringLines
import app.fandia.content.Chord
import app.fandia.content.Content
import app.fandia.ui.components.MetronomeControls
import app.fandia.ui.components.StrumLane
import app.fandia.ui.components.card
import app.fandia.ui.components.rememberMetronome
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.Bg
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor

/** [onNext] gets the step after this one, or null after the last step. */
@Composable
fun StepScreen(
    unitId: String,
    index: Int,
    onBack: () -> Unit,
    onNext: (StepRef?) -> Unit,
    onTuner: () -> Unit,
    onChord: (String) -> Unit,
    onSong: (String) -> Unit,
) {
    val context = LocalContext.current
    val units = remember { Content.lessons(context) }
    val ref = units.firstOrNull { it.id == unitId }?.takeIf { index in it.steps.indices }?.let { StepRef(it, index) }
    val progress = rememberProgress()
    if (ref == null) return
    val step = ref.step
    val chords = remember { Content.chords(context).associateBy { it.id } }
    val isDone = ref.id in progress.done
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(ref.unit.title.text(), style = MaterialTheme.typography.labelLarge, color = Muted)
        Text(step.title(), style = MaterialTheme.typography.displayLarge)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (step.type) {
                "tune" -> {
                    Text(stringResource(R.string.learn_tune_hint), style = MaterialTheme.typography.bodyLarge, color = Muted)
                    Button(onTuner, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                        Text(stringResource(R.string.learn_open_tuner))
                    }
                }
                "chord" -> {
                    val chord = chords.getValue(step.chord!!)
                    ChordDiagram(chord.name, chord.shapes[0], Modifier.fillMaxWidth().height(140.dp))
                    Column { StringLines(chord.shapes[0]) }
                    Button({ Player.play(chord.shapes[0], Synth.STRUM_MS) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.strum)) }
                    Text(stringResource(R.string.learn_all_shapes), Modifier.clickable { onChord(chord.id) }.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge, color = Accent)
                }
                "change" -> {
                    val pair = step.chords.map { chords.getValue(it) }
                    val m = rememberMetronome(step.bpm, 4, 4)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEachIndexed { i, chord -> ChangeChord(chord, m.running && m.bar % 2 == i, Modifier.weight(1f)) }
                    }
                    Column(Modifier.card().padding(12.dp)) { MetronomeControls(m) }
                    Text(stringResource(R.string.learn_change_hint), style = MaterialTheme.typography.bodyLarge, color = Muted)
                }
                "pattern" -> {
                    val pattern = step.pattern!!
                    val m = rememberMetronome(step.bpm, step.beats, pattern.length)
                    Column(Modifier.card().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StrumLane(pattern, m.active)
                        MetronomeControls(m)
                    }
                    Text(stringResource(R.string.learn_meter, step.meter.orEmpty(), step.bpm), style = MaterialTheme.typography.bodyLarge, color = Muted)
                    chords["a"]?.let { a ->
                        Button({ Player.play(a.shapes[0], Synth.STRUM_MS) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.strum)) }
                    }
                }
                "song" -> {
                    val song = Content.songs(context).first { it.id == step.song }
                    Column(Modifier.fillMaxWidth().card().padding(16.dp)) {
                        Text(song.title.ka, style = MaterialTheme.typography.titleLarge, color = TextColor)
                        Text(song.title.en, style = MaterialTheme.typography.bodyLarge, color = Muted)
                        Text("${song.meter} · ${song.bpm} bpm", style = MaterialTheme.typography.bodyLarge, color = Muted)
                    }
                    Button({ onSong(song.id) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                        Text(stringResource(R.string.learn_open_song))
                    }
                }
            }
        }
        val next = stepAfter(units, ref)
        if (isDone) {
            OutlinedButton(
                { onNext(next) },
                Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                border = BorderStroke(1.dp, Line),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextColor),
            ) { Text(stringResource(R.string.learn_practised)) }
        } else {
            Button(
                { progress.mark(ref.id); onNext(next) },
                Modifier.padding(vertical = 12.dp).fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg),
            ) { Text(stringResource(R.string.learn_done)) }
        }
    }
}

@Composable
private fun ChangeChord(chord: Chord, highlighted: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.border(BorderStroke(1.dp, if (highlighted) Accent else Line), shape).clickable { Player.play(chord.shapes[0], Synth.STRUM_MS) }.padding(8.dp),
    ) {
        Text(chord.name, style = MaterialTheme.typography.titleLarge, color = TextColor)
        ChordDiagram(chord.name, chord.shapes[0], Modifier.fillMaxWidth().height(110.dp))
    }
}
