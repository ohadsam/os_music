package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.smart.*
import com.ohadsam.osmusic.core.youtube.SearchRules
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.youtube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Runs every phrase on YouTube at the same time and merges the answers by popularity. Null = every search failed (offline or blocked). */
suspend fun smartFind(queries: List<String>, limit: Int): List<Track>? = withContext(Dispatchers.IO) {
    val lists = coroutineScope { queries.map { q -> async { runCatching { YouTube.search(q) }.onFailure { AppLog.e("smart", "search failed: ${it.javaClass.simpleName}") }.getOrNull() } }.awaitAll() }
    if (lists.all { it == null }) null else SmartRank.merge(lists.filterNotNull(), limit)
}

private fun Audience.res() = when (this) { Audience.ANY -> R.string.aud_any; Audience.KIDS -> R.string.aud_kids; Audience.TEENS -> R.string.aud_teens; Audience.ADULTS -> R.string.aud_adults; Audience.SENIORS -> R.string.aud_seniors }
private fun SongLang.res() = when (this) { SongLang.ANY -> R.string.wiz_lang_any; SongLang.HE -> R.string.wiz_lang_he; SongLang.EN -> R.string.wiz_lang_en }
private fun Mood.res() = when (this) { Mood.ANY -> R.string.mood_any; Mood.HAPPY -> R.string.mood_happy; Mood.CALM -> R.string.mood_calm; Mood.DANCE -> R.string.mood_dance; Mood.SENTIMENTAL -> R.string.mood_sentimental }
private fun TopicGroup.res() = when (this) { TopicGroup.HOLIDAY -> R.string.smart_grp_holiday; TopicGroup.EVENT -> R.string.smart_grp_event; TopicGroup.STYLE -> R.string.smart_grp_style; TopicGroup.MOOD -> R.string.smart_grp_mood; TopicGroup.ARTIST -> R.string.smart_grp_artist }

/**
 * Smart search (one screen, two ways in): [wizard] = false shows a topic box with ready-made subjects; true shows the
 * wizard form (subject, artist, audience, language, mood, era, how many). Both end in the same review list where the
 * person ticks songs and makes a playlist from all of them or only the ticked ones.
 */
@Composable
fun SmartScreen(hebrew: Boolean, wizard: Boolean, onMake: (String, List<Track>) -> Unit, lists: List<com.ohadsam.osmusic.core.playlist.Playlist>, onAddTo: (String, List<Track>) -> Unit, onPlay: (List<Track>, Int) -> Unit, onWizard: () -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var crit by remember { mutableStateOf(SmartCriteria()) }
    var typed by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Track>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    var loadingMore by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var inner by remember { mutableStateOf("") }
    var nameFor by remember { mutableStateOf<List<Track>?>(null) }
    var addFor by remember { mutableStateOf<List<Track>?>(null) }

    fun run(c: SmartCriteria) {
        val qs = SmartQuery.queries(c, hebrew); if (qs.isEmpty() || loading) return
        crit = c; loading = true; failed = false; inner = ""; round = 0
        scope.launch {
            val r = smartFind(qs, maxOf(c.count, 20))
            loading = false; failed = r == null; results = r?.take(c.count.coerceAtLeast(10)); picked = r?.take(c.count)?.map { it.id }?.toSet().orEmpty()
        }
    }

    fun more() {
        val qs = SmartQuery.more(crit, hebrew, ++round); if (qs.isEmpty() || loadingMore) return
        loadingMore = true
        scope.launch {
            val r = smartFind(qs, 30); loadingMore = false
            if (r != null) { val have = results.orEmpty().map { it.id }.toSet(); val fresh = r.filter { it.id !in have }.take(crit.count.coerceAtLeast(10)); results = results.orEmpty() + fresh; picked = picked + fresh.map { it.id } }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill({ if (results != null) results = null else onBack() })
            Text(stringResource(if (wizard) R.string.wiz_title else R.string.smart_title), style = MaterialTheme.typography.headlineSmall)
        }
        val res = results
        when {
            loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp); Text(stringResource(R.string.yt_searching)) }
            failed -> EmptyState(Scene.Offline, stringResource(R.string.yt_failed))
            res != null && res.isEmpty() -> EmptyState(Scene.Search, stringResource(R.string.smart_none))
            res != null -> {
                val shown = SearchRules.filter(res, inner)
                OutlinedTextField(inner, { inner = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.smart_filter_hint)) })
                if (inner.isNotBlank()) OutlinedBtn(stringResource(R.string.smart_deeper, inner.trim()), { run(crit.copy(topic = (crit.topic + " " + inner).trim())) }, Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.smart_count, shown.size), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { picked = picked + shown.map { it.id } }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_select_all)) }
                    TextButton(onClick = { picked = picked - shown.map { it.id }.toSet() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_clear)) }
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(shown.size, key = { shown[it].id }) { i ->
                        val t = shown[i]; val on = t.id in picked
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = rowColors(on, false), border = rowBorder(on)) {
                            Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(on, { picked = if (on) picked - t.id else picked + t.id }, Modifier.semantics { contentDescription = t.title })
                                Row(Modifier.weight(1f).clickable { picked = if (on) picked - t.id else picked + t.id }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!crowded()) thumbSize().let { (w, h) -> Thumb(t.thumb, Modifier.width(w).height(h)) }
                                    Column(Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(listOf(t.artist, TrackText.duration(t.durationSec), SearchRules.views(t.views).let { if (it.isEmpty()) "" else "▶ $it" }).filter { it.isNotEmpty() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                TextButton(onClick = { onPlay(res, res.indexOf(t)) }, Modifier.size(52.dp), contentPadding = PaddingValues(0.dp)) { Text("▶", style = MaterialTheme.typography.titleMedium) }
                            }
                        }
                    }
                }
                val chosen = res.filter { it.id in picked }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(stringResource(R.string.smart_chosen, chosen.size), { nameFor = chosen }, Modifier.weight(1f), enabled = chosen.isNotEmpty())
                    OutlinedBtn(stringResource(R.string.smart_all, res.size), { nameFor = res }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedBtn("▶ " + stringResource(R.string.smart_play_now), { onPlay(chosen.ifEmpty { res }, 0) }, Modifier.weight(1f))
                    OutlinedBtn(if (loadingMore) stringResource(R.string.yt_searching) else stringResource(R.string.smart_more), { more() }, Modifier.weight(1f))
                }
                OutlinedBtn("🔀 " + stringResource(R.string.pl_shuffle), { onPlay(chosen.ifEmpty { res }.shuffled(), 0) }, Modifier.fillMaxWidth())
                if (lists.isNotEmpty()) TextButton(onClick = { addFor = chosen.ifEmpty { res } }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_add_to)) }
            }
            wizard -> WizardForm(hebrew, crit, ::run)
            else -> SmartHome(hebrew, typed, { typed = it }, { run(SmartCriteria(topic = it)) }, onWizard)
        }
    }
    addFor?.let { list -> PickPlaylistDialog(lists, null, { id -> addFor = null; onAddTo(id, list) }, { n -> addFor = null; onMake(n, list) }) { addFor = null } }
    nameFor?.let { list ->
        NameDialog(stringResource(R.string.smart_name_title), stringResource(R.string.pl_new_name_hint), SmartQuery.name(crit).ifBlank { typed.take(40) }, stringResource(R.string.pl_create), { n -> nameFor = null; onMake(n, list) }) { nameFor = null }
    }
}

@Composable
private fun SmartHome(hebrew: Boolean, typed: String, onTyped: (String) -> Unit, onGo: (String) -> Unit, onWizard: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.smart_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(typed, onTyped, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.smart_hint)) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onGo(typed) }))
        BigButton(stringResource(R.string.smart_go), { onGo(typed) }, Modifier.fillMaxWidth(), enabled = typed.isNotBlank())
        OutlinedBtn(stringResource(R.string.smart_wizard), onWizard, Modifier.fillMaxWidth())
        TopicGroup.entries.forEach { g ->
            Text(stringResource(g.res()), style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SmartTopics.inGroup(g).size) { i -> val tp = SmartTopics.inGroup(g)[i]; AssistChip(onClick = { onGo(tp.phrase(hebrew)) }, label = { Text(tp.label(hebrew)) }, modifier = Modifier.heightIn(min = 48.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WizardForm(hebrew: Boolean, start: SmartCriteria, onBuild: (SmartCriteria) -> Unit) {
    var c by remember { mutableStateOf(start) }
    val decades = listOf("") + listOf("60s", "70s", "80s", "90s", "2000s", "2010s").map { d -> if (hebrew) "שנות ה-" + d.removeSuffix("s").let { if (it.length == 2) it else it } else d }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(c.topic, { c = c.copy(topic = it) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.wiz_topic)) })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(SmartTopics.all.filter { it.group != TopicGroup.ARTIST }.size) { i -> val tp = SmartTopics.all.filter { it.group != TopicGroup.ARTIST }[i]; AssistChip(onClick = { c = c.copy(topic = tp.phrase(hebrew)) }, label = { Text(tp.label(hebrew)) }, modifier = Modifier.heightIn(min = 48.dp)) } }
        OutlinedTextField(c.artist, { c = c.copy(artist = it) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.wiz_artist)) })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(SmartTopics.inGroup(TopicGroup.ARTIST).size) { i -> val tp = SmartTopics.inGroup(TopicGroup.ARTIST)[i]; AssistChip(onClick = { c = c.copy(artist = tp.phrase(hebrew)) }, label = { Text(tp.label(hebrew)) }, modifier = Modifier.heightIn(min = 48.dp)) } }
        ChipGroup(R.string.wiz_age, Audience.entries, c.audience, { it.res() }) { c = c.copy(audience = it) }
        ChipGroup(R.string.wiz_lang, SongLang.entries, c.lang, { it.res() }) { c = c.copy(lang = it) }
        ChipGroup(R.string.wiz_mood, Mood.entries, c.mood, { it.res() }) { c = c.copy(mood = it) }
        Text(stringResource(R.string.wiz_decade), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { decades.forEach { d -> AppChip(selected = c.decade == d, onClick = { c = c.copy(decade = d) }, label = { Text(if (d.isEmpty()) stringResource(R.string.mood_any) else d) }) } }
        ChipGroup(R.string.wiz_count, SmartQuery.COUNTS, c.count, { null }, { "$it" }) { c = c.copy(count = it) }
        BigButton(stringResource(R.string.wiz_build), { onBuild(c) }, Modifier.fillMaxWidth(), enabled = !c.isEmpty())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroup(title: Int, items: List<T>, selected: T, res: (T) -> Int?, text: @Composable (T) -> String = { "" }, onPick: (T) -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { x -> AppChip(selected = x == selected, onClick = { onPick(x) }, label = { Text(res(x)?.let { stringResource(it) } ?: text(x)) }) }
    }
}
