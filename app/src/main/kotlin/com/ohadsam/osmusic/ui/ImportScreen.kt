package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.playlist.ImportList
import com.ohadsam.osmusic.core.playlist.ImportMatch
import com.ohadsam.osmusic.core.playlist.ImportSong
import com.ohadsam.osmusic.core.playlist.ImportedList
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.youtube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** One song of the imported list and what we found for it (null = nothing). [on] = it goes into the new playlist. */
private class Found(val song: ImportSong, val match: ImportMatch?, val on: Boolean)

/**
 * Import a list from Spotify (data-export JSON, Exportify CSV) or plain text: read it, look every song up on YouTube
 * (a few at a time), let the person untick wrong ones, then make a normal playlist. [fileIn] = (file name, text) picked by the activity.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportScreen(fileIn: Pair<String, String>?, onFileHandled: () -> Unit, onPickFile: () -> Unit, onMake: (String, List<Track>) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var lists by remember { mutableStateOf<List<ImportedList>?>(null) }
    var chosen by remember { mutableIntStateOf(0) }
    var done by remember { mutableIntStateOf(0) }
    var job by remember { mutableStateOf<Job?>(null) }
    var found by remember { mutableStateOf<List<Found>?>(null) }
    var allFailed by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    fun read() { lists = ImportList.parse(text, fileName); chosen = 0; found = null; allFailed = false; name = lists?.firstOrNull()?.name.orEmpty() }
    LaunchedEffect(fileIn) { if (fileIn != null) { fileName = fileIn.first; text = fileIn.second; onFileHandled(); read() } }

    fun search(l: ImportedList) {
        done = 0; found = null; allFailed = false
        job = scope.launch {
            val gate = Semaphore(4); val errors = java.util.concurrent.atomic.AtomicInteger(); val count = java.util.concurrent.atomic.AtomicInteger()
            val out = withContext(Dispatchers.IO) { coroutineScope {
                l.songs.map { s -> async { gate.withPermit {
                    val r = runCatching { YouTube.search(s.query) }.onFailure { errors.incrementAndGet() }.getOrNull()
                    val m = r?.let { ImportList.pick(s, it) }
                    done = count.incrementAndGet(); Found(s, m, m != null)
                } } }.awaitAll()
            } }
            allFailed = errors.get() == l.songs.size; found = out; job = null
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BackPill({ job?.cancel(); onBack() })
            Text(stringResource(R.string.imp_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        val f = found
        if (f == null) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Text(stringResource(R.string.imp_help), style = MaterialTheme.typography.bodyLarge) }
                item { BigButton("📂 " + stringResource(R.string.imp_choose), onPickFile, Modifier.fillMaxWidth(), enabled = job == null) }
                item { OutlinedTextField(text, { text = it; lists = null }, Modifier.fillMaxWidth().heightIn(min = 120.dp), label = { Text(stringResource(R.string.imp_paste)) }, enabled = job == null) }
                item { OutlinedBtn(stringResource(R.string.imp_read), { read() }, Modifier.fillMaxWidth()) }
                val ls = lists
                if (ls != null && ls.isEmpty()) item { Text(stringResource(R.string.imp_none), color = MaterialTheme.colorScheme.error) }
                if (ls != null && ls.isNotEmpty()) {
                    if (ls.size > 1) item {
                        Text(stringResource(R.string.imp_which), style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ls.forEachIndexed { i, l -> FilterChip(i == chosen, { chosen = i; name = l.name }, { Text("${l.name} (${l.songs.size})") }) }
                        }
                    }
                    val l = ls[chosen.coerceIn(ls.indices)]
                    item { Text(stringResource(R.string.imp_count, l.songs.size, l.name), style = MaterialTheme.typography.titleMedium) }
                    item {
                        if (job != null) {
                            LinearProgressIndicator(progress = { done / l.songs.size.toFloat() }, Modifier.fillMaxWidth())
                            Text(stringResource(R.string.imp_progress, done, l.songs.size))
                            OutlinedBtn(stringResource(R.string.imp_stop), { job?.cancel(); job = null }, Modifier.fillMaxWidth())
                        } else BigButton("🔎 " + stringResource(R.string.imp_search), { search(l) }, Modifier.fillMaxWidth())
                    }
                }
            }
        } else if (allFailed) {
            Text(stringResource(R.string.imp_offline), color = MaterialTheme.colorScheme.error)
            OutlinedBtn(stringResource(R.string.imp_again), { found = null; allFailed = false }, Modifier.fillMaxWidth())
        } else {
            var marks by remember(f) { mutableStateOf(f.map { it.on }) }
            val picked = f.indices.filter { marks[it] }
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.imp_name)) })
            BigButton(stringResource(R.string.imp_make, picked.size), { onMake(name.ifBlank { "Spotify" }, picked.mapNotNull { f[it].match?.track }) }, Modifier.fillMaxWidth(), enabled = picked.isNotEmpty())
            val missing = f.count { it.match == null }
            if (missing > 0) Text(stringResource(R.string.imp_notfound, missing) + ": " + f.filter { it.match == null }.joinToString(", ") { it.song.title }, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(f) { i, x ->
                    val m = x.match ?: return@itemsIndexed
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(marks[i], { v -> marks = marks.toMutableList().also { it[i] = v } })
                        Column(Modifier.weight(1f)) {
                            Text(x.song.query, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text((if (m.sure) "" else "⚠ ") + m.track.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
