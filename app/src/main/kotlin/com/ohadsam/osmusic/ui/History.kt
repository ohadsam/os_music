package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.ohadsam.osmusic.core.history.PlayEntry
import com.ohadsam.osmusic.core.history.PlayLog
import com.ohadsam.osmusic.core.search.SearchEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.Instant
import java.time.ZoneId

/** One place for everything that was played and everything that was searched. Tap a play to play it again, tap a search to run it again; each line can be removed, each list cleared. */
@Composable
fun HistoryScreen(
    plays: PlayLog, searches: List<SearchEntry>, onPlay: (PlayEntry) -> Unit, onSearch: (SearchEntry) -> Unit,
    onRemovePlay: (PlayEntry) -> Unit, onRemoveSearch: (SearchEntry) -> Unit, onClearPlays: () -> Unit, onClearSearches: () -> Unit, onBack: () -> Unit,
    onPlayNext: (PlayEntry) -> Unit = {}, onAddToQueue: (PlayEntry) -> Unit = {}, onAddToList: (PlayEntry) -> Unit = {}, onSaveSong: (PlayEntry) -> Unit = {}, isSaved: (PlayEntry) -> Boolean = { false },
) {
    var tab by remember { mutableIntStateOf(0) }
    val zone = remember { ZoneId.systemDefault() }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(onBack)
            Text(stringResource(R.string.history_title), style = MaterialTheme.typography.headlineSmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppChip(tab == 0, { tab = 0 }, { Text(stringResource(R.string.history_plays, plays.entries.size)) })
            AppChip(tab == 1, { tab = 1 }, { Text(stringResource(R.string.history_searches, searches.size)) })
        }
        if (tab == 0) {
            if (plays.entries.isEmpty()) EmptyState(Scene.Search, stringResource(R.string.history_plays_empty))
            else {
                TextButton(onClick = onClearPlays, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.history_clear_plays)) }
                val today = LocalDate.now(zone)
                val loc = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] // the date follows the app language, not the JVM default
                val fmt = remember(loc) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(loc) }
                val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    plays.byDay(zone).forEach { (day, list) ->
                        item(key = "d$day") {
                            Text(
                                when (day) { today -> stringResource(R.string.history_today); today.minusDays(1) -> stringResource(R.string.history_yesterday); else -> day.format(fmt) },
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(list, key = { "p${it.atMs}${it.videoId}" }) { e ->
                            val rm = stringResource(R.string.history_remove)
                            Card(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
                                Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f).clickable(role = androidx.compose.ui.semantics.Role.Button) { onPlay(e) }.padding(vertical = 10.dp)) {
                                        Text(e.title.ifBlank { e.videoId }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(listOf(e.artist, Instant.ofEpochMilli(e.atMs).atZone(zone).format(timeFmt)).filter { it.isNotBlank() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    PlayMenu(e, onPlay, onPlayNext, onAddToQueue, onAddToList, onSaveSong, isSaved(e), onRemovePlay)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (searches.isEmpty()) EmptyState(Scene.Search, stringResource(R.string.history_searches_empty))
            else {
                TextButton(onClick = onClearSearches, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.history_clear_searches)) }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(searches, key = { "s${it.scope}${it.query}" }) { e ->
                        val rm = stringResource(R.string.history_remove)
                        Card(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
                            Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable(role = androidx.compose.ui.semantics.Role.Button) { onSearch(e) }.padding(vertical = 10.dp)) {
                                    Text("🔍 " + e.query, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(stringResource(R.string.history_search_meta, e.count, Instant.ofEpochMilli(e.lastMs).atZone(zone).toLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(androidx.compose.ui.platform.LocalConfiguration.current.locales[0]))), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onRemoveSearch(e) }, Modifier.size(52.dp).semantics { contentDescription = rm }) { Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The ⋮ button of a played song: everything you may want to do with it in one place, each a big line (play, play next, queue, playlist, save, remove from the history). */
@Composable
private fun PlayMenu(e: PlayEntry, onPlay: (PlayEntry) -> Unit, onNext: (PlayEntry) -> Unit, onQueue: (PlayEntry) -> Unit, onList: (PlayEntry) -> Unit, onSave: (PlayEntry) -> Unit, saved: Boolean, onRemove: (PlayEntry) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val cd = stringResource(R.string.cd_more)
    Box {
        IconButton(onClick = { open = true }, Modifier.size(52.dp).semantics { contentDescription = cd }) { Text("⋮", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        DropdownMenu(open, { open = false }) {
            val items = listOfNotNull<Triple<String, Int, (PlayEntry) -> Unit>>(
                Triple("▶", R.string.hist_m_play, onPlay), Triple("⏭", R.string.play_next, onNext), Triple("➕", R.string.hist_m_queue, onQueue), Triple("📋", R.string.bulk_playlist, onList),
                if (saved) null else Triple("💾", R.string.lib_save, onSave), Triple("🗑", R.string.hist_m_remove, onRemove))
            items.forEach { (glyph, label, go) -> DropdownMenuItem(text = { Text("$glyph  " + stringResource(label), style = MaterialTheme.typography.bodyLarge) }, onClick = { open = false; go(e) }, modifier = Modifier.heightIn(min = 52.dp)) }
        }
    }
}
