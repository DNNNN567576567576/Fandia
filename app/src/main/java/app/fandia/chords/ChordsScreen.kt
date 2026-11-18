package app.fandia.chords

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fandia.R
import app.fandia.audio.Instrument
import app.fandia.audio.Player
import app.fandia.audio.Synth
import app.fandia.content.Chord
import app.fandia.content.Content
import app.fandia.ui.theme.Card
import app.fandia.ui.theme.Gold
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted

@Composable
fun ChordsScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val chords = remember { Content.chords(context) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(stringResource(R.string.tab_chords), style = MaterialTheme.typography.displayLarge)
                Text(
                    Instrument.tuning.joinToString(" · ") { Instrument.noteName(it) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                )
            }
        }
        items(chords, key = { it.id }) { ChordCard(it, onOpen) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(Muted, CircleShape))
                Text(
                    stringResource(R.string.not_checked),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Muted,
                )
            }
        }
    }
}

@Composable
private fun ChordCard(chord: Chord, onOpen: (String) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .background(Card, shape)
            .border(BorderStroke(1.dp, Line), shape)
            .clickable { onOpen(chord.id) }
            .padding(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(chord.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            Box(
                Modifier
                    .size(44.dp)
                    .clickable(onClickLabel = stringResource(R.string.strum)) { Player.play(chord.shapes[0], Synth.STRUM_MS) },
                contentAlignment = Alignment.Center,
            ) {
                if (chord.verified) {
                    Icon(painterResource(R.drawable.ic_play), null, Modifier.size(20.dp), tint = Gold)
                } else {
                    Box(Modifier.size(6.dp).background(Muted, CircleShape))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        ChordDiagram(chord.name, chord.shapes[0], Modifier.fillMaxWidth().height(56.dp).padding(end = 8.dp))
    }
}
