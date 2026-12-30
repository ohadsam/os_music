package com.ohadsam.osmusic.ui

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongRepo
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.TagDef
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.playlist.PlaylistSort
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.search.Hit
import com.ohadsam.osmusic.core.search.SearchEntry
import com.ohadsam.osmusic.core.youtube.TrackText

/** Kinds of bulk action on ticked songs (Root decides how to do them). */
object Bulk { const val PLAYLIST = "playlist"; const val TAG = "tag"; const val UNTAG = "untag"; const val FOLDER = "folder"; const val QUEUE = "queue"; const val DELETE = "delete" }

/** "Home > Songs from YouTube > Other versions": every crumb but the last goes back to that screen. Long trails keep the first and the last two. */
@Composable
fun CrumbBar(labels: List<String>, onTap: (Int) -> Unit, modifier: Modifier = Modifier) {
    val idx: List<Int?> = if (labels.size <= 3) labels.indices.toList() else listOf(0, null, labels.size - 2, labels.size - 1)
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        idx.forEachIndexed { n, i ->
            if (n > 0) Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (i == null) Text("…", Modifier.padding(horizontal = 6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else if (i == labels.lastIndex) Text(labels[i], Modifier.padding(horizontal = 8.dp), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else TextButton(onClick = { onTap(i) }, Modifier.heightIn(min = 44.dp), contentPadding = PaddingValues(horizontal = 8.dp)) { Text(labels[i], maxLines = 1, color = MaterialTheme.colorScheme.secondary) }
        }
    }
}

/** The bar shown while songs are ticked: how many, select all / clear all, close, and the actions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectionBar(sel: Selection, visible: List<String>, actions: List<Pair<String, String>>, onSel: (Selection) -> Unit, onAction: (String) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val done = stringResource(R.string.sel_close)
                IconButton(onClick = { onSel(sel.exit()) }, Modifier.size(48.dp).semantics { contentDescription = done }) { Text("✕", style = MaterialTheme.typography.titleLarge) }
                Text(stringResource(R.string.sel_count, sel.count), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onSel(sel.selectAll(visible)) }, Modifier.heightIn(min = 48.dp), enabled = !sel.allSelected(visible)) { Text(stringResource(R.string.sel_all)) }
                TextButton(onClick = { onSel(sel.clearAll()) }, Modifier.heightIn(min = 48.dp), enabled = sel.count > 0) { Text(stringResource(R.string.sel_none)) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                actions.forEach { (k, label) -> OutlinedBtn(label, { if (sel.count > 0) onAction(k) }) }
            }
        }
    }
}

/** A row that opens on tap, or ticks when selecting; a long press starts selecting. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tapOrSelect(sel: Selection, id: String, onSel: (Selection) -> Unit, onTap: () -> Unit): Modifier =
    combinedClickable(role = Role.Button, onClick = { if (sel.active) onSel(sel.toggle(id)) else onTap() }, onLongClick = { onSel(if (sel.active) sel.toggle(id) else sel.start(id)) })

@Composable
fun NameDialog(title: String, label: String, initial: String, okLabel: String, onOk: (String) -> Unit, onClose: () -> Unit) {
    var v by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    val ok = { if (v.isNotBlank()) { onOk(v); onClose() } }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } } // the keyboard is ready at once, like the dialogs of YouTube and Spotify
    AlertDialog(onDismissRequest = onClose, title = { Text(title) },
        text = { OutlinedTextField(v, { v = it }, Modifier.fillMaxWidth().focusRequester(focus), singleLine = true, label = { Text(label) }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { ok() })) },
        confirmButton = { TextButton(onClick = { ok() }, Modifier.heightIn(min = 48.dp)) { Text(okLabel) } },
        dismissButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dialog_cancel)) } })
}

@Composable
fun ConfirmDialog(text: String, okLabel: String, onOk: () -> Unit, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, text = { Text(text) },
        confirmButton = { TextButton(onClick = { onOk(); onClose() }, Modifier.heightIn(min = 48.dp)) { Text(okLabel) } },
        dismissButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dialog_cancel)) } }) // a question is answered with Cancel, not "Close"
}

/** Pick one of several things (playlists, tags, folders); [extra] can add a "new..." field under the list. */
@Composable
fun ChooseDialog(title: String, items: List<Pair<String, String>>, onPick: (String) -> Unit, onClose: () -> Unit, note: String? = null, extra: (@Composable () -> Unit)? = null) {
    AlertDialog(onDismissRequest = onClose, title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                items.forEach { (id, label) -> OutlinedBtn(label, { onPick(id); onClose() }, Modifier.fillMaxWidth()) }
                extra?.invoke()
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } })
}

/** Choose a playlist, or type a name to make a new one. */
@Composable
fun PickPlaylistDialog(lists: List<Playlist>, note: String?, onPick: (String) -> Unit, onNew: (String) -> Unit, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    ChooseDialog(stringResource(R.string.pick_playlist_title), lists.map { it.id to "🎵 ${it.name} (${it.videoIds.size})" }, onPick, onClose, note) {
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.pl_new_name_hint)) })
        BigButton(stringResource(R.string.pl_create), { if (name.isNotBlank()) { onNew(name); onClose() } }, Modifier.fillMaxWidth(), enabled = name.isNotBlank())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagPlaylistDialog(tagDefs: List<TagDef>, lang: String, count: (Set<String>, Boolean) -> Int, onCreate: (String, Set<String>, Boolean) -> Unit, onClose: () -> Unit) {
    var tags by remember { mutableStateOf(emptySet<String>()) }
    var all by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val n = if (tags.isEmpty()) 0 else count(tags, all)
    AlertDialog(onDismissRequest = onClose, title = { Text(stringResource(R.string.pl_from_tags_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagDefs.filter { !it.hidden }.forEach { t -> AppChip(selected = t.id in tags, onClick = { tags = if (t.id in tags) tags - t.id else tags + t.id }, label = { Text(t.name(lang)) }) }
                }
                if (tags.size > 1) OutlinedBtn(stringResource(if (all) R.string.tags_all else R.string.tags_any), { all = !all })
                Text(if (tags.isEmpty()) "" else if (n == 0) stringResource(R.string.pl_from_tags_none) else stringResource(R.string.pl_from_tags_n, n), color = MaterialTheme.colorScheme.secondary)
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.pl_new_name_hint)) })
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(name, tags, all); onClose() }, Modifier.heightIn(min = 48.dp), enabled = n > 0 && name.isNotBlank()) { Text(stringResource(R.string.pl_create)) } },
        dismissButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } })
}

// ---------------------------------------------------------------- playlists

class PlaylistsActions(
    val onOpen: (String) -> Unit = {}, val onNew: () -> Unit = {}, val onSurprise: () -> Unit = {}, val onFromTags: () -> Unit = {}, val onFromSearches: () -> Unit = {}, val onSmart: () -> Unit = {}, val onWizard: () -> Unit = {}, val onBack: () -> Unit = {},
    val onReceive: () -> Unit = {}, val onShuffle: (String) -> Unit = {}, val onImport: () -> Unit = {},
)

/** Two buttons side by side with equal height; one under the other when the text is big or the phone narrow (never a word cut in half). */
@Composable
private fun Duo(modifier: Modifier, a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    if (c.fontScale > 1.3f || c.screenWidthDp < 340) Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) { a(Modifier.fillMaxWidth()); b(Modifier.fillMaxWidth()) }
    else Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) { a(Modifier.weight(1f).fillMaxHeight()); b(Modifier.weight(1f).fillMaxHeight()) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaylistsScreen(lib: Library, a: PlaylistsActions) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BackPill(a.onBack)
            Text(stringResource(R.string.playlists_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        // The two things people do most come first (like Spotify's "Create"); every other way to make a list folds under one button.
        Duo(Modifier.fillMaxWidth(),
            { m -> BigButton("＋ " + stringResource(R.string.pl_new), a.onNew, m) },
            { m -> BigButton("🎲 " + stringResource(R.string.pl_surprise), a.onSurprise, m) })
        var tools by rememberSaveable { mutableStateOf(false) }
        TextButton(onClick = { tools = !tools }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text((if (tools) "▴ " else "▾ ") + stringResource(R.string.pl_more_ways)) }
        if (tools) {
            Duo(Modifier.fillMaxWidth(),
                { m -> OutlinedBtn("✨ " + stringResource(R.string.smart_title), a.onSmart, m) },
                { m -> OutlinedBtn("🧙 " + stringResource(R.string.smart_wizard), a.onWizard, m) })
            Duo(Modifier.fillMaxWidth(),
                { m -> OutlinedBtn("🏷 " + stringResource(R.string.pl_from_tags), a.onFromTags, m) },
                { m -> OutlinedBtn("🔎 " + stringResource(R.string.pl_from_searches), a.onFromSearches, m) })
            Duo(Modifier.fillMaxWidth(),
                { m -> OutlinedBtn("📲 " + stringResource(R.string.nearby_receive), a.onReceive, m) },
                { m -> OutlinedBtn("🎧 " + stringResource(R.string.imp_btn), a.onImport, m) })
        }
        if (lib.playlists.isEmpty()) EmptyState(Scene.Library, stringResource(R.string.pl_empty))
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(lib.playlists.sortedByDescending { it.createdAt }, key = { it.id }) { p ->
                val (sec, _) = Playlists.totalSec(lib, p.id)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)).clickable(role = Role.Button) { a.onOpen(p.id) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val (c1, c2) = accentOf(p.id)
                    val art = ArtRes.forPlaylist(p.name)
                    if (art != null) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(art), contentDescription = null, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)))
                    else Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(c1, c2))), contentAlignment = Alignment.Center) { Text("🎵", style = MaterialTheme.typography.titleLarge) }
                    Column(Modifier.weight(1f).heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.pl_count, lib.playlistSongs(p.id).size, (sec / 60).toInt()) + if (p.temp) "  ·  " + stringResource(R.string.pl_temp) else "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val shuf = stringResource(R.string.pl_shuffle)
                    IconButton(onClick = { a.onShuffle(p.id) }, Modifier.size(52.dp).semantics { contentDescription = shuf }) { Text("🔀", style = MaterialTheme.typography.titleLarge) }
                }
            }
        }
    }
}

class PlaylistActions(
    val onPlay: (Boolean, String?) -> Unit = { _, _ -> }, val onRename: (String) -> Unit = {}, val onDuplicate: () -> Unit = {}, val onDelete: () -> Unit = {}, val onKeep: () -> Unit = {},
    val onSort: (PlaylistSort) -> Unit = {}, val onReverse: () -> Unit = {}, val onRemove: (Set<String>) -> Unit = {}, val onMove: (Int, Int) -> Unit = { _, _ -> },
    val onExtract: (Set<String>, String) -> Unit = { _, _ -> }, val onAddToOther: (Set<String>) -> Unit = {}, val onTag: (Set<String>) -> Unit = {}, val onShare: () -> Unit = {}, val onBack: () -> Unit = {},
    val onSuggest: (com.ohadsam.osmusic.core.suggest.Suggestion) -> Unit = {}, val onNearby: () -> Unit = {}, val onQueue: (String) -> Unit = {},
    val onDownloadAll: () -> Unit = {}, val onDeleteWithSongs: () -> Unit = {},
)

private fun PlaylistSort.label() = when (this) {
    PlaylistSort.TITLE -> R.string.pl_sort_title; PlaylistSort.ARTIST -> R.string.pl_sort_artist; PlaylistSort.NEWEST -> R.string.pl_sort_newest
    PlaylistSort.OLDEST -> R.string.pl_sort_oldest; PlaylistSort.SHORTEST -> R.string.pl_sort_shortest; PlaylistSort.LONGEST -> R.string.pl_sort_longest
}

@Composable
fun PlaylistScreen(lib: Library, p: Playlist, playingId: String?, sel: Selection, onSel: (Selection) -> Unit, a: PlaylistActions, hebrew: Boolean = true) {
    val songs = lib.playlistSongs(p.id)
    val visible = songs.map { it.videoId }
    val chosen = sel.keepVisible(visible).ids
    var menu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var reorder by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var inner by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var extract by remember { mutableStateOf(false) }
    val sec = songs.sumOf { it.durationSec }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sel.active) SelectionBar(sel.keepVisible(visible), visible, listOf("remove" to stringResource(R.string.pl_remove), "extract" to stringResource(R.string.pl_extract), "other" to stringResource(R.string.bulk_playlist), "tag" to stringResource(R.string.bulk_tag)), onSel) { k ->
            when (k) { "remove" -> { a.onRemove(chosen); onSel(sel.exit()) }; "extract" -> extract = true; "other" -> a.onAddToOther(chosen); "tag" -> a.onTag(chosen) }
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(a.onBack)
            Text(p.name, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Box {
                val cd = stringResource(R.string.pl_menu)
                IconButton(onClick = { menu = true }, Modifier.size(52.dp).semantics { contentDescription = cd }) { Text("⋮", style = MaterialTheme.typography.headlineSmall) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text(stringResource(R.string.pl_rename)) }, { menu = false; rename = true })
                    DropdownMenuItem({ Text(stringResource(R.string.pl_duplicate)) }, { menu = false; a.onDuplicate() })
                    DropdownMenuItem({ Text(stringResource(if (reorder) R.string.pl_reorder_done else R.string.pl_reorder)) }, { menu = false; reorder = !reorder })
                    DropdownMenuItem({ Text(stringResource(R.string.pl_sort)) }, { menu = false; sortMenu = true })
                    DropdownMenuItem({ Text(stringResource(R.string.pl_reverse)) }, { menu = false; a.onReverse() })
                    DropdownMenuItem({ Text(stringResource(R.string.pl_share)) }, { menu = false; a.onShare() })
                    DropdownMenuItem({ Text("📲 " + stringResource(R.string.nearby_send)) }, { menu = false; a.onNearby() })
                    DropdownMenuItem({ Text(stringResource(R.string.pl_delete)) }, { menu = false; confirmDelete = true })
                }
                DropdownMenu(sortMenu, { sortMenu = false }) { PlaylistSort.entries.forEach { s -> DropdownMenuItem({ Text(stringResource(s.label())) }, { sortMenu = false; a.onSort(s) }) } }
            }
        }
        Text(stringResource(R.string.pl_count, songs.size, (sec / 60).toInt()), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (p.temp) Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.pl_temp_note), Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = a.onKeep, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.pl_keep)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton("▶ " + stringResource(R.string.pl_play), { a.onPlay(false, null) }, Modifier.weight(1f), enabled = songs.isNotEmpty())
            OutlinedBtn("🔀 " + stringResource(R.string.pl_shuffle), { a.onPlay(true, null) }, Modifier.weight(1f))
        }
        val missing = remember(lib) { SongRepo.missing(lib, p.id).size }
        if (songs.isNotEmpty() && !sel.active) {
            if (missing > 0) OutlinedBtn("⬇ " + stringResource(R.string.pl_download_all, missing), a.onDownloadAll, Modifier.fillMaxWidth())
            else Text("✓ " + stringResource(R.string.pl_all_saved), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!sel.active) SuggestRow(remember(songs.map { it.videoId }, hebrew) { com.ohadsam.osmusic.core.suggest.Suggestions.forPlaylist(songs.map { it.title to it.artist }, hebrew, 6) }, hebrew, a.onSuggest)
        if (songs.size > 5) SearchTextField(inner, { inner = it }, stringResource(R.string.pl_inner_search), Modifier.fillMaxWidth())
        val shown = if (inner.isBlank()) songs else songs.filter { s -> inner.trim().lowercase().split(' ').all { w -> w in (s.title + " " + s.artist).lowercase() } }
        if (songs.isEmpty()) EmptyState(Scene.Library, stringResource(R.string.pl_empty_list))
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown.size, key = { shown[it].videoId }) { n ->
                val s = shown[n]; val i = songs.indexOf(s); val canMove = inner.isBlank()
                var rowH by remember { mutableStateOf(1f) }; var acc by remember { mutableStateOf(0f) }
                val idx by rememberUpdatedState(i)
                val last = songs.lastIndex
 val mine = s.videoId == playingId; val on = s.videoId in sel.ids
                Card(Modifier.fillMaxWidth().onSizeChanged { rowH = it.height.toFloat() + 24f }, shape = RoundedCornerShape(24.dp), colors = rowColors(on, mine), border = rowBorder(on)) {
                    Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (sel.active) Checkbox(on, { onSel(sel.toggle(s.videoId)) }, Modifier.semantics { contentDescription = s.title })
                        Column(Modifier.weight(1f).tapOrSelect(sel, s.videoId, onSel) { a.onPlay(false, s.videoId) }.padding(vertical = 10.dp, horizontal = 8.dp)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(s.artist, TrackText.duration(s.durationSec)).filter { it.isNotEmpty() }.joinToString("  ·  "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (!sel.active) { val qd = stringResource(R.string.menu_queue); IconButton(onClick = { a.onQueue(s.videoId) }, Modifier.size(48.dp).semantics { contentDescription = qd }) { Text("＋", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary) } }
                        if (reorder && !sel.active && canMove) {
                            val grab = stringResource(R.string.pl_drag)
                            Text("☰", Modifier.size(48.dp).wrapContentSize().semantics { contentDescription = grab }.pointerInput(s.videoId) {
                                detectDragGesturesAfterLongPress(
                                    onDrag = { c, d -> c.consume(); acc += d.y
                                        if (acc > rowH * 0.6f && idx < last) { a.onMove(idx, idx + 1); acc -= rowH } else if (acc < -rowH * 0.6f && idx > 0) { a.onMove(idx, idx - 1); acc += rowH } },
                                    onDragEnd = { acc = 0f }, onDragCancel = { acc = 0f })
                            }, style = MaterialTheme.typography.titleLarge)
                            val up = stringResource(R.string.pl_up); val down = stringResource(R.string.pl_down)
                            IconButton(onClick = { a.onMove(i, i - 1) }, Modifier.size(48.dp).semantics { contentDescription = up }, enabled = i > 0) { Text("▲") }
                            IconButton(onClick = { a.onMove(i, i + 1) }, Modifier.size(48.dp).semantics { contentDescription = down }, enabled = i < songs.lastIndex) { Text("▼") }
                        }
                    }
                }
            }
        }
    }
    if (rename) NameDialog(stringResource(R.string.pl_rename), stringResource(R.string.pl_new_name_hint), p.name, stringResource(R.string.song_save_name), a.onRename) { rename = false }
    if (extract) NameDialog(stringResource(R.string.pl_extract), stringResource(R.string.pl_extract_name), p.name, stringResource(R.string.pl_create), { n -> a.onExtract(chosen, n); onSel(sel.exit()) }) { extract = false }
    if (confirmDelete) {
        val excl = remember(lib, p.id) { SongRepo.exclusive(lib, p.id) }
        if (excl.isEmpty()) ConfirmDialog(stringResource(R.string.pl_delete_confirm, p.name), stringResource(R.string.pl_delete), a.onDelete) { confirmDelete = false }
        else AlertDialog(onDismissRequest = { confirmDelete = false },
            text = { Text(stringResource(R.string.pl_delete_ask, p.name, excl.size, excl.count { it.file != null })) },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    TextButton(onClick = { confirmDelete = false; a.onDeleteWithSongs() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.pl_delete_with_songs, excl.size)) }
                    TextButton(onClick = { confirmDelete = false; a.onDelete() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.pl_delete_only)) }
                    TextButton(onClick = { confirmDelete = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) }
                }
            })
    }
}

// ---------------------------------------------------------------- global search

@Composable
fun GlobalSearchScreen(query: String, onQuery: (String) -> Unit, hits: List<Hit>, recent: List<SearchEntry>, onHit: (Hit) -> Unit, onBack: () -> Unit,
    onYouTube: (String) -> Unit = {}, suggestions: List<com.ohadsam.osmusic.core.suggest.Suggestion> = emptyList(), hebrew: Boolean = true, onSuggest: (com.ohadsam.osmusic.core.suggest.Suggestion) -> Unit = {}) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(onBack)
            Text(stringResource(R.string.gs_title), style = MaterialTheme.typography.headlineSmall)
        }
        SearchTextField(query, onQuery, stringResource(R.string.gs_hint), Modifier.fillMaxWidth().focusRequester(focus), onVoice = onQuery, onSearch = { hits.firstOrNull()?.let(onHit) })
        if (query.isNotBlank()) { // one box for everything: the library results below, and the whole of YouTube one tap away
            Card(Modifier.fillMaxWidth().clickable(role = Role.Button) { onYouTube(query.trim()) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))) {
                Text("🔎 " + stringResource(R.string.gs_on_youtube, query.trim()), Modifier.padding(14.dp).heightIn(min = 40.dp).wrapContentHeight(), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            SuggestRow(suggestions, hebrew, onSuggest)
        }
        when {
            query.isBlank() -> {
                Text(stringResource(R.string.gs_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (recent.isNotEmpty()) {
                    Text(stringResource(R.string.hist_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(recent) { e -> AssistChip(onClick = { onQuery(e.query) }, label = { Text(e.query) }) } }
                }
            }
            hits.isEmpty() -> EmptyState(Scene.Search, stringResource(R.string.gs_none))
            else -> LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(hits.size) { i ->
                    val h = hits[i]
                    if (i == 0 || hits[i - 1].kind != h.kind) Text(stringResource(kindLabel(h.kind)), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Card(Modifier.fillMaxWidth().clickable(role = Role.Button) { onHit(h) }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp).heightIn(min = 40.dp), verticalArrangement = Arrangement.Center) {
                            Text(h.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (h.sub.isNotEmpty() && h.kind == "song") Text(h.sub, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun kindLabel(k: String) = when (k) {
    "action" -> R.string.gs_kind_action; "song" -> R.string.gs_kind_song; "playlist" -> R.string.gs_kind_playlist
    "folder" -> R.string.gs_kind_folder; "tag" -> R.string.gs_kind_tag; else -> R.string.gs_kind_history
}

// ---------------------------------------------------------------- search extras

/** Recent and often-searched phrases as chips with a small remove, and a clear button. */
@Composable
fun HistoryBlock(recent: List<SearchEntry>, often: List<SearchEntry>, onPick: (String) -> Unit, onRemove: (String) -> Unit, onClear: () -> Unit) {
    if (recent.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.hist_title), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            TextButton(onClick = onClear, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.hist_clear)) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            items(recent, key = { it.query }) { e ->
                val rm = stringResource(R.string.hist_remove)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(onClick = { onPick(e.query) }, label = { Text(e.query) })
                    IconButton(onClick = { onRemove(e.query) }, Modifier.size(44.dp).semantics { contentDescription = rm }) { Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        if (often.isNotEmpty()) {
            Text(stringResource(R.string.hist_often), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(often, key = { "o" + it.query }) { e -> AssistChip(onClick = { onPick(e.query) }, label = { Text("${e.query} · ${e.count}") }) } }
        }
    }
}

/** What we already hold for the typed search, shown before YouTube is asked. */
@Composable
fun LocalMatches(songs: List<SongEntry>, onPlay: (SongEntry) -> Unit, onAnyway: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.local_title), style = MaterialTheme.typography.titleMedium)
            songs.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOf(s.artist, stringResource(if (s.device || s.file != null) R.string.dup_file else R.string.dup_link)).filter { it.isNotEmpty() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onClick = { onPlay(s) }, Modifier.heightIn(min = 48.dp)) { Text("▶ " + stringResource(R.string.local_play)) }
                }
            }
            OutlinedBtn(stringResource(R.string.local_anyway), onAnyway, Modifier.fillMaxWidth())
        }
    }
}

/** The small always-there button of "Icons only" mode: one tap shows the button names for a few seconds (Root puts them away again), with a little grow animation. */
@Composable
fun PeekButton() {
    androidx.compose.animation.AnimatedVisibility(LiveLook.compact, enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(), exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut()) {
        val scale by androidx.compose.animation.core.animateFloatAsState(if (LiveLook.peek) 1.25f else 1f, label = "peek")
        val name = stringResource(R.string.density_peek)
        IconButton(onClick = { LiveLook.peek = !LiveLook.peek }, Modifier.size(44.dp).semantics { contentDescription = name }) {
            Text(if (LiveLook.peek) "✕" else "Aa", Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        }
    }
}
