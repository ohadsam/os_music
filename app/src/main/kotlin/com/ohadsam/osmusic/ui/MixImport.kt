package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText

/** Where a pasted YouTube Mix / playlist link stands. */
sealed interface MixState {
    data object Loading : MixState
    data class Failed(val blocked: Boolean) : MixState
    data class Ready(val name: String, val tracks: List<Track>) : MixState
}

/**
 * A YouTube Mix (or playlist) read from a pasted link: the person sees every song with a tick box (all ticked), may rename it, play it, or make it a playlist of their own
 * with the ticked songs; the new playlist opens right away and can be edited like any other (remove, reorder, add, rename).
 */
@Composable
fun MixImportScreen(state: MixState, onPlay: (List<Track>, Int) -> Unit, onCreate: (String, List<Track>) -> Unit, onRetry: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { BackPill(onBack); Text(stringResource(R.string.mix_title), style = MaterialTheme.typography.headlineSmall) }
        when (state) {
            MixState.Loading -> Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp); Text(stringResource(R.string.mix_loading)) }
            is MixState.Failed -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (state.blocked) R.string.player_yt_blocked else R.string.mix_failed), color = MaterialTheme.colorScheme.error)
                BigButton(stringResource(R.string.mix_retry), onRetry, Modifier.fillMaxWidth())
            }
            is MixState.Ready -> MixReady(state, onPlay, onCreate)
        }
    }
}

@Composable
private fun ColumnScope.MixReady(s: MixState.Ready, onPlay: (List<Track>, Int) -> Unit, onCreate: (String, List<Track>) -> Unit) {
    var name by remember(s) { mutableStateOf(s.name.ifBlank { "Mix" }) }
    var picked by remember(s) { mutableStateOf(s.tracks.map { it.id }.toSet()) }
    val chosen = s.tracks.filter { it.id in picked }
    if (s.tracks.isEmpty()) { Text(stringResource(R.string.mix_empty), color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    OutlinedTextField(name, { name = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.pl_new_name_hint)) })
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.feed_chosen_of, chosen.size, s.tracks.size), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { picked = s.tracks.map { it.id }.toSet() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_select_all)) }
        TextButton(onClick = { picked = emptySet() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_clear)) }
    }
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(s.tracks.size, key = { s.tracks[it].id }) { i ->
            val t = s.tracks[i]; val on = t.id in picked
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = rowColors(on, false), border = rowBorder(on)) {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(on, { picked = if (on) picked - t.id else picked + t.id }, Modifier.semantics { contentDescription = t.title })
                    Column(Modifier.weight(1f).clickable { picked = if (on) picked - t.id else picked + t.id }.padding(vertical = 10.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOf(t.artist, TrackText.duration(t.durationSec)).filter { it.isNotEmpty() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    TextButton(onClick = { onPlay(s.tracks, i) }, Modifier.size(52.dp), contentPadding = PaddingValues(0.dp)) { Text("▶", style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedBtn("▶ " + stringResource(R.string.feed_play_chosen, chosen.size), { onPlay(chosen, 0) }, Modifier.weight(1f))
        BigButton("💾 " + stringResource(R.string.mix_create, chosen.size), { onCreate(name.trim().ifBlank { "Mix" }, chosen) }, Modifier.weight(1f), enabled = chosen.isNotEmpty())
    }
}
