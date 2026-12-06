package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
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
fun ListeningScreen(songs: List<SongEntry>, nowMs: Long, onPlay: (SongEntry) -> Unit, onBack: () -> Unit, year: com.ohadsam.osmusic.core.library.YearSummary? = null, tagName: (String) -> String = { it }, onShareYear: (String) -> Unit = {}) {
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
            if (year != null && !year.isEmpty) item(key = "year") { YearCard(year, tagName, onShareYear) }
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

/** "Your year": a colourful card with what was added and heard this year, the favourite kinds of music and the favourite dancer; its text can be shared. */
@Composable
private fun YearCard(y: com.ohadsam.osmusic.core.library.YearSummary, tagName: (String) -> String, onShare: (String) -> Unit) {
    val genres = y.topGenres.joinToString(", ") { tagName(it.first) }
    val dancer = y.favouriteDancer?.replaceFirstChar { it.uppercase() }.orEmpty()
    val top = y.topSongs.firstOrNull()?.title.orEmpty()
    val text = stringResource(R.string.year_share, y.year, y.songsHeard, y.songsAdded) + (if (genres.isNotEmpty()) "\n" + stringResource(R.string.year_genres, genres) else "") + (if (dancer.isNotEmpty()) "\n" + stringResource(R.string.year_dancer, dancer) else "") + (if (top.isNotEmpty()) "\n" + stringResource(R.string.year_top, top) else "")
    Card(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent)) {
        Column(Modifier.fillMaxWidth().background(BrandBrush).padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.year_title, y.year), style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(stringResource(R.string.year_heard, y.songsHeard, y.songsAdded), color = androidx.compose.ui.graphics.Color.White)
            if (genres.isNotEmpty()) Text(stringResource(R.string.year_genres, genres), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f))
            if (dancer.isNotEmpty()) Text(stringResource(R.string.year_dancer, dancer), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f))
            if (top.isNotEmpty()) Text(stringResource(R.string.year_top, top), color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f), maxLines = 2)
            TextButton(onClick = { onShare(text) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.logs_share), color = androidx.compose.ui.graphics.Color.White) }
        }
    }
}
