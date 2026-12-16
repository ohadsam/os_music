package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.Bytes
import com.ohadsam.osmusic.core.library.Cleanup
import com.ohadsam.osmusic.core.library.Discover
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Suggestion
import com.ohadsam.osmusic.core.library.Why
import com.ohadsam.osmusic.core.youtube.SearchRules

class StorageActions(
    val onDeleteFile: (String) -> Unit = {}, val onArchive: (String) -> Unit = {}, val onDeleteAll: (String) -> Unit = {}, val onShare: (String) -> Unit = {},
    val onOpenArchive: () -> Unit = {}, val onBack: () -> Unit = {}, val onRemoveExtras: (List<String>) -> Unit = {}, val onReplace: (List<Pair<String, com.ohadsam.osmusic.core.youtube.Track>>) -> Unit = {},
)

/** How much the saved songs take, what the app suggests cleaning (and why), and every saved song with its size. Nothing happens unless a button is pressed. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun StorageScreen(lib: Library, nowMs: Long, labels: Map<String, String>, a: StorageActions, budgetMb: Int = 0, onBudget: (Int) -> Unit = {}) {
    val saved = remember(lib) { lib.songs.filter { it.file != null }.sortedByDescending { it.fileBytes } }
    val suggestions = remember(lib, nowMs, budgetMb) { Cleanup.suggest(lib, nowMs, budgetBytes = budgetMb * 1_048_576L) }
    val archived = lib.songs.count { it.archived }
    var confirmAll by remember { mutableStateOf<String?>(null) }
    var confirmExtras by remember { mutableStateOf(false) }
    var confirmForgotten by remember { mutableStateOf(false) }
    val forgotten = remember(lib, nowMs / 3_600_000) { Cleanup.forgotten(lib, nowMs) }
    val dupGroups = remember(lib) { Discover.duplicateGroups(lib.songs) }
    val versionGroups = remember(lib) { Discover.versionGroups(lib.songs) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(a.onBack)
            Text(stringResource(R.string.storage_title), style = MaterialTheme.typography.headlineSmall)
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.storage_summary, saved.size, Bytes.display(Cleanup.used(lib))), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.storage_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val used = Cleanup.used(lib)
                if (budgetMb > 0) {
                    val frac = (used.toFloat() / (budgetMb * 1_048_576f)).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { frac }, Modifier.fillMaxWidth().height(10.dp), color = if (used > budgetMb * 1_048_576L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    Text(stringResource(if (used > budgetMb * 1_048_576L) R.string.budget_over else R.string.budget_used, Bytes.display(used), Bytes.display(budgetMb * 1_048_576L)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(stringResource(R.string.budget_title), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 500, 1000, 2000, 5000).forEach { mb -> AppChip(budgetMb == mb, { onBudget(mb) }, { Text(if (mb == 0) stringResource(R.string.budget_none) else Bytes.display(mb * 1_048_576L)) }) }
                }
                if (dupGroups.isNotEmpty()) {
                    Text(stringResource(R.string.dupl_title, dupGroups.size), style = MaterialTheme.typography.titleSmall)
                    OutlinedBtn(stringResource(R.string.dup_remove), { confirmExtras = true }, Modifier.fillMaxWidth())
                }
                if (forgotten.isNotEmpty()) {
                    Text(stringResource(R.string.forgotten_title, forgotten.size), style = MaterialTheme.typography.titleSmall)
                    forgotten.take(4).forEach { Text("• " + it.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    if (forgotten.size > 4) Text(stringResource(R.string.forgotten_more, forgotten.size - 4), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedBtn(stringResource(R.string.forgotten_remove), { confirmForgotten = true }, Modifier.fillMaxWidth())
                }
                if (archived > 0) OutlinedBtn(stringResource(R.string.storage_archive, archived) + "  ›", a.onOpenArchive, Modifier.fillMaxWidth())
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (suggestions.isNotEmpty()) {
                item { Text(stringResource(R.string.cleanup_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary) }
                item { Text(stringResource(R.string.cleanup_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(suggestions, key = { "s" + it.videoId }) { s -> SuggestionCard(lib, s, a, onDeleteAll = { confirmAll = it }) }
            }
            if (saved.isEmpty()) item { EmptyState(Scene.Library, stringResource(R.string.storage_none)) }
            else {
                item { Text(stringResource(R.string.storage_saved_list), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary) }
                items(saved, key = { "f" + it.videoId }) { s ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(s.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                                Text(Bytes.display(s.fileBytes) + "  ·  " + (SearchRules.date(s.lastPlayedAt).takeIf { it.isNotEmpty() } ?: stringResource(R.string.storage_never_played)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { a.onShare(s.videoId) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.share_short)) }
                            TextButton(onClick = { a.onDeleteFile(s.videoId) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.delete_short)) }
                        }
                    }
                }
            }
            item { // tools at the end of the list, so the suggestions stay first
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HealthCheck(lib, { ids -> a.onRemoveExtras(ids) }, a.onReplace)
                    if (versionGroups.isNotEmpty()) {
                        Text(stringResource(R.string.versions_title, versionGroups.size), style = MaterialTheme.typography.titleSmall)
                        versionGroups.take(5).forEach { g -> Text("• " + g.first().title + "  (" + stringResource(R.string.versions_count, g.size) + ")", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
                        Text(stringResource(R.string.versions_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    }
                }
            }
        }
    }
    if (confirmForgotten) ConfirmDialog(stringResource(R.string.forgotten_confirm, forgotten.size), stringResource(R.string.dup_remove_short), { a.onRemoveExtras(forgotten.map { it.videoId }) }) { confirmForgotten = false }
    if (confirmExtras) { val extra = Discover.extras(dupGroups); ConfirmDialog(stringResource(R.string.dup_confirm, extra.size), stringResource(R.string.dup_remove_short), { a.onRemoveExtras(extra) }) { confirmExtras = false } }
    confirmAll?.let { id -> ConfirmDialog(stringResource(R.string.act_delete_all_confirm), stringResource(R.string.act_delete_all), { a.onDeleteAll(id) }) { confirmAll = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionCard(lib: Library, s: Suggestion, a: StorageActions, onDeleteAll: (String) -> Unit) {
    val song = lib.song(s.videoId) ?: return
    val why = if (s.why == Why.NEVER_PLAYED) stringResource(R.string.why_never, s.days, Bytes.display(s.bytes)) else stringResource(R.string.why_long, s.days, Bytes.display(s.bytes))
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(song.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(why, style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedBtn(stringResource(R.string.act_delete_file), { a.onDeleteFile(s.videoId) })
                OutlinedBtn(stringResource(R.string.act_archive), { a.onArchive(s.videoId) })
                OutlinedBtn(stringResource(R.string.act_delete_all), { onDeleteAll(s.videoId) })
            }
        }
    }
}

/** "Are my songs still there?": asks YouTube about each library song one by one (at most 100, slowly, cancelable), then offers to remove the ones that are gone. Nothing is removed without a tap on the confirmation. */
@Composable
private fun HealthCheck(lib: Library, onRemove: (List<String>) -> Unit, onReplace: (List<Pair<String, com.ohadsam.osmusic.core.youtube.Track>>) -> Unit) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var done by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var gone by remember { mutableStateOf<List<String>?>(null) }
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var fixes by remember { mutableStateOf<List<Pair<String, com.ohadsam.osmusic.core.youtube.Track>>?>(null) }
    var confirmFix by remember { mutableStateOf(false) }
    Text(stringResource(R.string.health_title), style = MaterialTheme.typography.titleSmall)
    if (running) {
        LinearProgressIndicator(progress = { if (total == 0) 0f else done.toFloat() / total }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.health_progress, done, total), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedBtn(stringResource(R.string.health_cancel), { job?.cancel() }, Modifier.fillMaxWidth())
    } else {
        OutlinedBtn("🔍 " + stringResource(R.string.health_btn), {
            val list = lib.songs.filter { !it.archived && !it.device && it.file == null }.take(100)
            job = scope.launch {
                running = true; done = 0; total = list.size; gone = null
                val bad = mutableListOf<String>()
                try {
                    for (s in list) {
                        if (kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.ohadsam.osmusic.youtube.YouTube.available(s.videoId) } == false) bad += s.videoId
                        done++; kotlinx.coroutines.delay(250)
                    }
                    gone = bad
                } finally { running = false }
            }
        }, Modifier.fillMaxWidth())
    }
    gone?.let { g ->
        if (g.isEmpty()) Text(stringResource(R.string.health_ok), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            Text(stringResource(R.string.health_found, g.size), style = MaterialTheme.typography.bodyMedium)
            if (finding) Text(stringResource(R.string.health_finding), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else OutlinedBtn("🔁 " + stringResource(R.string.health_replace_find), {
                job = scope.launch {
                    finding = true
                    try {
                        val have = lib.songs.map { it.videoId }.toSet(); val out = mutableListOf<Pair<String, com.ohadsam.osmusic.core.youtube.Track>>()
                        for (id in g) {
                            val s = lib.song(id) ?: continue
                            val c = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.ohadsam.osmusic.youtube.YouTube.search(com.ohadsam.osmusic.core.library.Replacement.query(s)) }.getOrDefault(emptyList()) }
                            com.ohadsam.osmusic.core.library.Replacement.pick(s, c, have + out.map { it.second.id })?.let { out += id to it }
                            kotlinx.coroutines.delay(400)
                        }
                        fixes = out
                    } finally { finding = false }
                }
            }, Modifier.fillMaxWidth())
            fixes?.let { f ->
                Text(stringResource(R.string.health_replace_found, f.size, g.size), style = MaterialTheme.typography.bodyMedium)
                f.take(4).forEach { (id, t) -> Text("• " + (lib.song(id)?.title.orEmpty()) + "  →  " + t.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2) }
                if (f.isNotEmpty()) OutlinedBtn(stringResource(R.string.health_replace_do), { confirmFix = true }, Modifier.fillMaxWidth())
            }
            OutlinedBtn(stringResource(R.string.health_remove), { confirm = true }, Modifier.fillMaxWidth())
            if (confirmFix) ConfirmDialog(stringResource(R.string.health_replace_confirm, fixes?.size ?: 0), stringResource(R.string.health_replace_do), { fixes?.let(onReplace); gone = null; fixes = null; confirmFix = false }, { confirmFix = false })
        }
        if (confirm) ConfirmDialog(stringResource(R.string.health_confirm, g.size), stringResource(R.string.health_remove), { onRemove(g); gone = null; confirm = false }, { confirm = false })
    }
}
