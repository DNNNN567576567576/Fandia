package app.fandia.songs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.fandia.R
import app.fandia.content.Content
import app.fandia.content.Song
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted

@Composable
fun SongsScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val songs = remember { Content.songs(context) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp)) {
        item {
            Text(stringResource(R.string.tab_songs), style = MaterialTheme.typography.displayLarge)
            if (songs.isEmpty()) {
                Text(stringResource(R.string.songs_empty), style = MaterialTheme.typography.bodyLarge, color = Muted)
            } else {
                Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(1.dp).background(Line))
            }
        }
        items(songs, key = { it.id }) { SongRow(it, onOpen) }
    }
}

@Composable
private fun SongRow(song: Song, onOpen: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onOpen(song.id) }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(song.title.ka, style = MaterialTheme.typography.headlineMedium)
            Text(song.title.en, style = MaterialTheme.typography.bodyLarge, color = Muted)
        }
        Text("${song.meter} · ${song.bpm}", style = MaterialTheme.typography.bodyLarge, color = Muted)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
}
