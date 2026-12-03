package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.player.PlayerUi

/** Songs from YouTube: one box for a search phrase or a pasted link; results play as a queue. Plain state in, lambdas out. */
@Composable
fun YouTubeScreen(
    query: String, onQuery: (String) -> Unit, results: List<Track>, loading: Boolean, message: Int?, player: PlayerUi,
    savedIds: Set<String>, onSearch: () -> Unit, onPlay: (Int) -> Unit, onAdd: (Track) -> Unit, onSave: (Track) -> Unit, onOpenYt: (Track) -> Unit, onShare: (Track) -> Unit, onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ " + stringResource(R.string.back)) }
            Text(stringResource(R.string.src_youtube), style = MaterialTheme.typography.headlineSmall)
        }
        OutlinedTextField(
            query, onQuery, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.yt_search_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        )
        BigButton(stringResource(R.string.yt_search), onSearch, Modifier.fillMaxWidth(), enabled = !loading && query.isNotBlank())
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp); Text(stringResource(R.string.yt_searching))
            }
            message != null -> EmptyState(if (message == R.string.yt_failed) Scene.Offline else Scene.Search, stringResource(message))
            results.isEmpty() -> Text(stringResource(R.string.yt_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(results, key = { _, t -> t.id }) { i, t ->
                val mine = player.mediaId == t.mediaId
                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.clickable(role = Role.Button) { onPlay(i) }.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOf(t.artist, TrackText.duration(t.durationSec)).filter { it.isNotEmpty() }.joinToString("  ·  "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onAdd(t) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(2.dp)) { Text(stringResource(R.string.yt_add), color = MaterialTheme.colorScheme.onSurface) }
                            TextButton(onClick = { onSave(t) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(2.dp)) { Text(stringResource(if (t.id in savedIds) R.string.yt_saved else R.string.yt_save), color = MaterialTheme.colorScheme.onSurface) }
                            TextButton(onClick = { onOpenYt(t) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(2.dp)) { Text(stringResource(R.string.yt_open_short), color = MaterialTheme.colorScheme.onSurface) }
                            TextButton(onClick = { onShare(t) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(2.dp)) { Text(stringResource(R.string.logs_share), color = MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
            }
        }
    }
}
