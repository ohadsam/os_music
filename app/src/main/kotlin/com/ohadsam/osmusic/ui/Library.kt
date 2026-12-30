package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.Folder
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.NameSuggester
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.TagDef
import com.ohadsam.osmusic.core.library.View
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.youtube.TrackText

/** View <-> short key (survives rotation / process death). */
fun viewKey(v: View): String = when (v) { View.All -> "all"; View.Recent -> "recent"; View.MostPlayed -> "most"; View.Favorites -> "fav"; View.Old -> "old"; View.Unfiled -> "unfiled"; View.Archived -> "archive"; is View.OfFolder -> "f:" + v.id }
fun viewOf(key: String): View = when {
    key == "all" -> View.All; key == "most" -> View.MostPlayed; key == "fav" -> View.Favorites; key == "old" -> View.Old; key == "unfiled" -> View.Unfiled; key == "archive" -> View.Archived
    key.startsWith("f:") -> View.OfFolder(key.substring(2)); else -> View.Recent
}

private val SMART = listOf(View.Recent to R.string.view_recent, View.Favorites to R.string.view_fav, View.MostPlayed to R.string.view_most, View.All to R.string.view_all, View.Unfiled to R.string.view_unfiled, View.Old to R.string.view_old)

/** What the library list is filtered by (kept in Root so it survives rotation). */
data class LibraryFilter(val viewKey: String = "recent", val query: String = "", val tags: Set<String> = emptySet(), val matchAll: Boolean = true)

class LibraryActions(
    val onFilter: (LibraryFilter) -> Unit = {}, val onPlay: (List<SongEntry>, Int) -> Unit = { _, _ -> }, val onFavorite: (SongEntry) -> Unit = {},
    val onMenu: (SongEntry) -> Unit = {}, val sel: Selection = Selection(), val onSel: (Selection) -> Unit = {}, val onBulk: (String, Set<String>) -> Unit = { _, _ -> }, val onFolders: () -> Unit = {}, val onTags: () -> Unit = {}, val onImport: () -> Unit = {}, val onBack: () -> Unit = {}, val onQueue: (SongEntry) -> Unit = {},
)

/** My library: search, smart views, folders and tags as chips, songs with a favourite heart and a menu. Plain state in, lambdas out. */
@Composable
fun LibraryScreen(lib: Library, filter: LibraryFilter, nowMs: Long, playingVideoId: String?, lang: String, actions: LibraryActions, labels: Map<String, String> = emptyMap()) {
    val view = viewOf(filter.viewKey)
    val songs = remember(lib, filter, nowMs) { lib.list(view, filter.query, nowMs, tagFilter = filter.tags, matchAll = filter.matchAll) }
    val used = remember(lib) { lib.usedTags() }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val sel = actions.sel.keepVisible(songs.map { it.videoId })
        if (sel.active) SelectionBar(sel, songs.map { it.videoId }, listOf(Bulk.PLAYLIST to stringResource(R.string.bulk_playlist), Bulk.TAG to stringResource(R.string.bulk_tag), Bulk.UNTAG to stringResource(R.string.bulk_untag), Bulk.FOLDER to stringResource(R.string.bulk_folder), Bulk.QUEUE to stringResource(R.string.bulk_queue), Bulk.DELETE to stringResource(R.string.bulk_delete)), actions.onSel) { k -> actions.onBulk(k, sel.ids) }
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { // two rows so the title never gets squeezed to one letter per line on a narrow phone or a big font
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackPill(actions.onBack)
                Text(stringResource(R.string.src_library), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedBtn("🏷 " + stringResource(R.string.tags_manage), actions.onTags, Modifier.weight(1f))
                OutlinedBtn("📁 " + stringResource(R.string.folders_manage), actions.onFolders, Modifier.weight(1f))
            }
        }
        SearchTextField(filter.query, { actions.onFilter(filter.copy(query = it)) }, stringResource(R.string.lib_search), Modifier.fillMaxWidth(), onVoice = { actions.onFilter(filter.copy(query = it)) }, shape = RoundedCornerShape(28.dp), leading = { Text("🔍") })
        OutlinedBtn(stringResource(R.string.lib_add_files), actions.onImport, Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SMART) { (v, label) -> AppChip(selected = filter.viewKey == viewKey(v), onClick = { actions.onFilter(filter.copy(viewKey = viewKey(v))) }, label = { Text(stringResource(label)) }) }
            if (lib.songs.any { it.archived }) item { AppChip(selected = filter.viewKey == "archive", onClick = { actions.onFilter(filter.copy(viewKey = "archive")) }, label = { Text("🗄 " + stringResource(R.string.view_archive)) }) }
            items(lib.folders) { f -> AppChip(selected = filter.viewKey == "f:" + f.id, onClick = { actions.onFilter(filter.copy(viewKey = "f:" + f.id)) }, label = { Text("📁 " + f.name) }) }
        }
        if (used.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            items(used, key = { it.id }) { t ->
                AppChip(selected = t.id in filter.tags, onClick = { actions.onFilter(filter.copy(tags = if (t.id in filter.tags) filter.tags - t.id else filter.tags + t.id)) }, label = { Text("🏷 " + t.name(lang)) })
            }
            if (filter.tags.size > 1) item {
                OutlinedBtn(stringResource(if (filter.matchAll) R.string.tags_all else R.string.tags_any), { actions.onFilter(filter.copy(matchAll = !filter.matchAll)) })
            }
        }
        if (songs.isEmpty()) {
            EmptyState(if (lib.songs.isEmpty()) Scene.Library else Scene.Search, stringResource(if (lib.songs.isEmpty()) R.string.lib_empty else R.string.lib_none))
        } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(songs, key = { _, s -> s.videoId }) { rowIndex, s ->
                val mine = s.videoId == playingVideoId
                val on = s.videoId in sel.ids
                Card(Modifier.fillMaxWidth().listEntry(rowIndex), shape = RoundedCornerShape(24.dp), colors = rowColors(on, mine), border = rowBorder(on)) {
                    Row(Modifier.padding(start = if (sel.active) 6.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (sel.active) Checkbox(on, { actions.onSel(sel.toggle(s.videoId)) }, Modifier.semantics { contentDescription = s.title })
                        Column(Modifier.weight(1f).tapOrSelect(sel, s.videoId, actions.onSel) { actions.onPlay(songs, songs.indexOf(s)) }.padding(vertical = 10.dp)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(if (s.device) "📱" else "", s.artist, TrackText.duration(s.durationSec), labels[s.videoId] ?: if (s.file != null) "💾 " + com.ohadsam.osmusic.core.library.Bytes.display(s.fileBytes) else "").filter { it.isNotEmpty() }.joinToString("  ·  "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val folder = lib.folders.firstOrNull { it.id == s.folderId }?.let { "📁 " + it.name }
                            val tagText = s.tags.mapNotNull { lib.tagDef(it)?.name(lang) }.joinToString(", ").takeIf { it.isNotEmpty() }?.let { "🏷 $it" }
                            listOfNotNull(folder, tagText).forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        val qd = stringResource(R.string.menu_queue)
                        TextButton(onClick = { actions.onQueue(s) }, Modifier.size(48.dp).semantics { contentDescription = qd }, contentPadding = PaddingValues(0.dp)) { Text("＋", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary) }
                        HeartButton(s.favorite, stringResource(R.string.cd_favorite)) { actions.onFavorite(s) }
                        val more = stringResource(R.string.cd_more)
                        TextButton(onClick = { actions.onMenu(s) }, Modifier.size(48.dp).semantics { contentDescription = more }, contentPadding = PaddingValues(0.dp)) {
                            Text("⋯", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
/** One song: rename (with suggestions and "restore original"), move to a folder, open on YouTube, share, remove. */
@Composable
fun SongDialog(
    song: SongEntry, folders: List<Folder>, tagDefs: List<TagDef>, lang: String, onTagToggle: (String, Boolean) -> Unit, onRename: (String) -> Unit, onRestore: () -> Unit, onMove: (String?) -> Unit,
    onOpenYt: () -> Unit, onShare: () -> Unit, onRemove: () -> Unit, onClose: () -> Unit, onPlayback: (Float, Float) -> Unit = { _, _ -> }, onPlaylist: () -> Unit = {}, onPlayNext: () -> Unit = {},
    onSaveFile: () -> Unit = {}, onDeleteFile: () -> Unit = {}, onShareFile: () -> Unit = {}, onUnarchive: () -> Unit = {}, onStudio: (() -> Unit)? = null,
) {
    var name by remember(song.videoId) { mutableStateOf(song.title) }
    var confirmRemove by remember(song.videoId) { mutableStateOf(false) }
    var part by rememberSaveable(song.videoId) { mutableStateOf(0) } // 0 actions, 1 name, 2 tags, 3 playback, 4 folder
    val suggestions = remember(song) { NameSuggester.suggest(song.originalTitle, song.artist, song.title) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.song_menu_title), maxLines = 1) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { // one part at a time instead of one very long list
                    listOf(R.string.song_tab_actions, R.string.song_tab_name, R.string.song_tags, R.string.song_playback, R.string.song_folder).forEachIndexed { i, r -> AppChip(part == i, { part = i }, { Text(stringResource(r)) }) }
                }
                when (part) {
                    0 -> {
                OutlinedBtn("⏭ " + stringResource(R.string.play_next), onPlayNext, Modifier.fillMaxWidth())
                OutlinedBtn(stringResource(R.string.lib_menu_playlist), onPlaylist, Modifier.fillMaxWidth())
                if (song.archived) OutlinedBtn(stringResource(R.string.unarchive), onUnarchive, Modifier.fillMaxWidth())
                if (!song.device && song.file == null) OutlinedBtn(stringResource(R.string.save_phone), onSaveFile, Modifier.fillMaxWidth())
                if (song.file != null || song.device) OutlinedBtn(stringResource(R.string.share_file), onShareFile, Modifier.fillMaxWidth())
                if (onStudio != null) {
                    OutlinedBtn("🎚 " + stringResource(R.string.studio_go), onStudio, Modifier.fillMaxWidth())
                    Text(stringResource(R.string.studio_go_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (song.file != null) OutlinedBtn(stringResource(R.string.delete_file), onDeleteFile, Modifier.fillMaxWidth())
                if (!song.device) OutlinedBtn(stringResource(R.string.yt_open), onOpenYt, Modifier.fillMaxWidth())
                OutlinedBtn(stringResource(R.string.logs_share), onShare, Modifier.fillMaxWidth())
                if (!confirmRemove) OutlinedBtn(stringResource(R.string.song_remove), { confirmRemove = true }, Modifier.fillMaxWidth())
                else BigButton(stringResource(R.string.song_remove_confirm), onRemove, Modifier.fillMaxWidth())
                    }
                    1 -> {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.song_name)) }, maxLines = 3)
                if (suggestions.isNotEmpty()) {
                    Text(stringResource(R.string.song_suggestions), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    suggestions.forEach { sg -> TextButton(onClick = { name = sg }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(sg, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(stringResource(R.string.song_save_name), { onRename(name) }, Modifier.weight(1f))
                    if (song.customTitle != null) OutlinedBtn(stringResource(R.string.song_restore), { onRestore(); name = song.originalTitle }, Modifier.weight(1f))
                }
                    }
                    2 -> {
                Text(stringResource(R.string.song_tags), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text(stringResource(R.string.song_tags_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagDefs.filter { !it.hidden || it.id in song.tags }.forEach { t ->
                        val on = t.id in song.tags
                        AppChip(selected = on, onClick = { onTagToggle(t.id, !on) },
                            label = { Text(t.name(lang) + if (on && t.id in song.autoTags && t.id !in song.manualTags) " ⚙" else "") })
                    }
                }
                    }
                    3 -> {
                Text(stringResource(R.string.song_playback), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                Text(stringResource(R.string.song_playback_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                var speedIdx by remember(song.videoId) { mutableIntStateOf(speeds.indices.minBy { kotlin.math.abs(speeds[it] - song.speed) }) }
                var vol by remember(song.videoId) { mutableFloatStateOf(song.volume) }
                Text(stringResource(R.string.song_speed_set, speeds[speedIdx].toString().removeSuffix(".0") + "x"))
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Slider(speedIdx.toFloat(), { speedIdx = it.toInt() }, valueRange = 0f..5f, steps = 4, onValueChangeFinished = { onPlayback(speeds[speedIdx], vol) })
                }
                Text(stringResource(R.string.song_volume_set, (vol * 100).toInt()))
                androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Slider(vol, { vol = it }, onValueChangeFinished = { onPlayback(speeds[speedIdx], vol) })
                }
                    }
                    else -> {
                Text(stringResource(R.string.song_folder), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                FolderPick(stringResource(R.string.folder_none), song.folderId == null) { onMove(null) }
                folders.forEach { f -> FolderPick("📁 " + f.name, song.folderId == f.id) { onMove(f.id) } }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun FolderPick(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface); if (selected) Text("✓", color = MaterialTheme.colorScheme.secondary)
    }
}

/** Create, rename, delete folders; mark the default folder for new songs; switch "file by artist" learning. */
@Composable
fun FoldersDialog(lib: Library, onAdd: (String) -> Unit, onRename: (String, String) -> Unit, onDelete: (String) -> Unit, onDefault: (String?) -> Unit, onLearn: (Boolean) -> Unit, onClose: () -> Unit) {
    var newName by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<String?>(null) }
    var editText by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.folders_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, Modifier.weight(1f), singleLine = true, label = { Text(stringResource(R.string.folder_new)) })
                    BigButton(stringResource(R.string.folder_add), { onAdd(newName); newName = "" }, enabled = newName.isNotBlank())
                }
                lib.folders.forEach { f ->
                    if (editing == f.id) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(editText, { editText = it }, Modifier.weight(1f), singleLine = true)
                        BigButton(stringResource(R.string.song_save_name), { onRename(f.id, editText); editing = null })
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📁 " + f.name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val def = lib.rules.defaultFolderId == f.id
                        val dd = stringResource(R.string.folder_default); val ed = stringResource(R.string.folder_rename); val dl = stringResource(R.string.folder_delete)
                        TextButton(onClick = { onDefault(if (def) null else f.id) }, Modifier.size(48.dp).semantics { contentDescription = dd }, contentPadding = PaddingValues(0.dp)) { Text(if (def) "★" else "☆", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(onClick = { editing = f.id; editText = f.name }, Modifier.size(48.dp).semantics { contentDescription = ed }, contentPadding = PaddingValues(0.dp)) { Text("✎", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(onClick = { confirmDelete = f.id }, Modifier.size(48.dp).semantics { contentDescription = dl }, contentPadding = PaddingValues(0.dp)) { Text("🗑", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface) }
                    }
                    if (confirmDelete == f.id) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.folder_delete_hint), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        BigButton(stringResource(R.string.folder_delete), { onDelete(f.id); confirmDelete = null })
                    }
                }
                if (lib.folders.isEmpty()) Text(stringResource(R.string.folders_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                else Text(stringResource(R.string.folders_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.folders_learn), Modifier.weight(1f)); Switch(checked = lib.rules.learn, onCheckedChange = onLearn)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } },
    )
}

/** Manage tags: add, rename (he + en), hide, merge into another, delete (with confirmation), bring back the built-in ones. */
@Composable
fun TagsDialog(lib: Library, lang: String, onAdd: (String, String) -> Unit, onEdit: (String, String, String) -> Unit, onHide: (String, Boolean) -> Unit, onMerge: (String, String) -> Unit, onDelete: (String) -> Unit, onReset: () -> Unit, onClose: () -> Unit) {
    var newHe by remember { mutableStateOf("") }; var newEn by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<String?>(null) }; var eHe by remember { mutableStateOf("") }; var eEn by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf<String?>(null) }
    var mergeFrom by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.tags_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.tags_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(newHe, { newHe = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.tag_new_he)) })
                OutlinedTextField(newEn, { newEn = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.tag_new_en)) })
                BigButton(stringResource(R.string.folder_add), { onAdd(newHe, newEn); newHe = ""; newEn = "" }, Modifier.fillMaxWidth(), enabled = newHe.isNotBlank() || newEn.isNotBlank())
                lib.tagDefs.forEach { t ->
                    if (editing == t.id) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(eHe, { eHe = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.tag_new_he)) })
                        OutlinedTextField(eEn, { eEn = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.tag_new_en)) })
                        BigButton(stringResource(R.string.song_save_name), { onEdit(t.id, eHe, eEn); editing = null }, Modifier.fillMaxWidth())
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.name(lang) + if (t.hidden) "  (" + stringResource(R.string.tag_hidden) + ")" else "", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (t.hidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        val dh = stringResource(R.string.tag_hide); val de = stringResource(R.string.folder_rename); val dm = stringResource(R.string.tag_merge); val dd = stringResource(R.string.folder_delete)
                        TextButton(onClick = { onHide(t.id, !t.hidden) }, Modifier.size(44.dp).semantics { contentDescription = dh }, contentPadding = PaddingValues(0.dp)) { Text(if (t.hidden) "🚫" else "👁", color = MaterialTheme.colorScheme.onSurface) }
                        TextButton(onClick = { editing = t.id; eHe = t.he; eEn = t.en }, Modifier.size(44.dp).semantics { contentDescription = de }, contentPadding = PaddingValues(0.dp)) { Text("✎", color = MaterialTheme.colorScheme.onSurface) }
                        Box {
                            TextButton(onClick = { mergeFrom = t.id }, Modifier.size(44.dp).semantics { contentDescription = dm }, contentPadding = PaddingValues(0.dp)) { Text("⇢", color = MaterialTheme.colorScheme.onSurface) }
                            DropdownMenu(expanded = mergeFrom == t.id, onDismissRequest = { mergeFrom = null }) {
                                lib.tagDefs.filter { it.id != t.id }.forEach { o -> DropdownMenuItem(text = { Text(stringResource(R.string.tag_merge_into, o.name(lang))) }, onClick = { onMerge(t.id, o.id); mergeFrom = null }) }
                            }
                        }
                        TextButton(onClick = { confirmDelete = t.id }, Modifier.size(44.dp).semantics { contentDescription = dd }, contentPadding = PaddingValues(0.dp)) { Text("🗑", color = MaterialTheme.colorScheme.onSurface) }
                    }
                    if (confirmDelete == t.id) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.tag_delete_hint), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        BigButton(stringResource(R.string.folder_delete), { onDelete(t.id); confirmDelete = null })
                    }
                }
                OutlinedBtn(stringResource(R.string.tags_reset), onReset, Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } },
    )
}
