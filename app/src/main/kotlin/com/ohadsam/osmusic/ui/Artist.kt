package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.suggest.Suggestion
import com.ohadsam.osmusic.core.youtube.TrackText

/** An artist page: the person's songs by this artist (play all, shuffle, tap one), a search for more on YouTube and chips for similar artists and styles. Plain state in, lambdas out. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ArtistScreen(artist: String, songs: List<SongEntry>, similar: List<Suggestion>, hebrew: Boolean, onPlay: (List<SongEntry>, Int) -> Unit, onShuffle: (List<SongEntry>) -> Unit, onMore: () -> Unit, onSimilar: (Suggestion) -> Unit, onBack: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "top") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackPill(onBack)
                    Text(artist, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (songs.isNotEmpty()) {
                    Text(stringResource(R.string.art_count, songs.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BigButton("▶ " + stringResource(R.string.art_play), { onPlay(songs, 0) }, Modifier.weight(1f))
                        OutlinedBtn("🔀 " + stringResource(R.string.art_shuffle), { onShuffle(songs) }, Modifier.weight(1f))
                    }
                } else Text(stringResource(R.string.art_none), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedBtn("🔎 " + stringResource(R.string.art_more), onMore, Modifier.fillMaxWidth())
                if (similar.isNotEmpty()) {
                    Text(stringResource(R.string.art_similar), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { similar.forEach { s -> AssistChip(onClick = { onSimilar(s) }, label = { Text(s.label(hebrew), maxLines = 1) }) } }
                }
            }
        }
        items(songs.size, key = { songs[it].videoId }) { i ->
            val s = songs[i]
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { onPlay(songs, i) }.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(TrackText.duration(s.durationSec), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
