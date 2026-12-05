package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.ListeningStats
import com.ohadsam.osmusic.core.library.SongEntry

/** "Your listening": totals, the week, the most played songs and artists. Private: computed on the phone from the play counts the library keeps. */
@Composable
fun ListeningScreen(songs: List<SongEntry>, nowMs: Long, onPlay: (SongEntry) -> Unit, onBack: () -> Unit) {
    val st = remember(songs, nowMs / 60_000) { ListeningStats.of(songs, nowMs) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BackPill(onBack)
            Text(stringResource(R.string.stats_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        if (st.totalPlays == 0) { EmptyState(Scene.Library, stringResource(R.string.stats_empty)); return@Column }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(st.totalPlays.toString(), stringResource(R.string.stats_plays), Modifier.weight(1f))
            StatCard(st.songsPlayed.toString(), stringResource(R.string.stats_songs), Modifier.weight(1f))
            StatCard(st.playedThisWeek.toString(), stringResource(R.string.stats_week), Modifier.weight(1f))
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text(stringResource(R.string.stats_top_songs), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary) }
            items(st.topSongs, key = { "s" + it.id }) { s ->
                Card(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), colors = rowColors(false, false), border = rowBorder(false)) {
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onPlay(s) }.padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            if (s.artist.isNotEmpty()) Text(s.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Text(stringResource(R.string.stats_times, s.playCount), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            if (st.topArtists.isNotEmpty()) {
                item { Text(stringResource(R.string.stats_top_artists), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary) }
                items(st.topArtists, key = { "a" + it.first }) { (a, n) ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text(a, Modifier.weight(1f), maxLines = 1); Text(stringResource(R.string.stats_times, n), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier) {
    Card(modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}
