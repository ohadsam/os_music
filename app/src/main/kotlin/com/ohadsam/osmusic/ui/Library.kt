package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import com.ohadsam.osmusic.core.library.View
import com.ohadsam.osmusic.core.youtube.TrackText

/** View <-> short key (survives rotation / process death). */
fun viewKey(v: View): String = when (v) { View.All -> "all"; View.Recent -> "recent"; View.MostPlayed -> "most"; View.Favorites -> "fav"; View.Old -> "old"; View.Unfiled -> "unfiled"; is View.OfFolder -> "f:" + v.id }
fun viewOf(key: String): View = when {
    key == "all" -> View.All; key == "most" -> View.MostPlayed; key == "fav" -> View.Favorites; key == "old" -> View.Old; key == "unfiled" -> View.Unfiled
    key.startsWith("f:") -> View.OfFolder(key.substring(2)); else -> View.Recent
}

private val SMART = listOf(View.Recent to R.string.view_recent, View.Favorites to R.string.view_fav, View.MostPlayed to R.string.view_most, View.All to R.string.view_all, View.Unfiled to R.string.view_unfiled, View.Old to R.string.view_old)

/** My library: search, smart views and folders as chips, songs with a favourite heart and a menu. Plain state in, lambdas out. */
@Composable
fun LibraryScreen(
    lib: Library, viewKey: String, onView: (String) -> Unit, query: String, onQuery: (String) -> Unit, nowMs: Long, playingVideoId: String?,
    onPlay: (List<SongEntry>, Int) -> Unit, onFavorite: (SongEntry) -> Unit, onMenu: (SongEntry) -> Unit, onFolders: () -> Unit, onBack: () -> Unit,
) {
    val view = viewOf(viewKey)
    val songs = remember(lib, viewKey, query, nowMs) { lib.list(view, query, nowMs) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ " + stringResource(R.string.back)) }
            Text(stringResource(R.string.src_library), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onFolders, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.folders_manage)) }
        }
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.lib_search)) })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SMART) { (v, label) -> FilterChip(selected = viewKey == viewKey(v), onClick = { onView(viewKey(v)) }, label = { Text(stringResource(label)) }) }
            items(lib.folders) { f -> FilterChip(selected = viewKey == "f:" + f.id, onClick = { onView("f:" + f.id) }, label = { Text("📁 " + f.name) }) }
        }
        if (songs.isEmpty()) {
            Text(stringResource(if (lib.songs.isEmpty()) R.string.lib_empty else R.string.lib_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(songs, key = { it.videoId }) { s ->
                val mine = s.videoId == playingVideoId
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable(role = Role.Button) { onPlay(songs, songs.indexOf(s)) }.padding(vertical = 10.dp)) {
                            Text(s.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(s.artist, TrackText.duration(s.durationSec), lib.folders.firstOrNull { it.id == s.folderId }?.let { "📁 " + it.name }.orEmpty()).filter { it.isNotEmpty() }.joinToString("  ·  "),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        val fav = stringResource(R.string.cd_favorite)
                        TextButton(onClick = { onFavorite(s) }, Modifier.size(48.dp).semantics { contentDescription = fav }, contentPadding = PaddingValues(0.dp)) {
                            Text(if (s.favorite) "♥" else "♡", style = MaterialTheme.typography.titleLarge, color = if (s.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
                        }
                        val more = stringResource(R.string.cd_more)
                        TextButton(onClick = { onMenu(s) }, Modifier.size(48.dp).semantics { contentDescription = more }, contentPadding = PaddingValues(0.dp)) {
                            Text("⋯", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** One song: rename (with suggestions and "restore original"), move to a folder, open on YouTube, share, remove. */
@Composable
fun SongDialog(
    song: SongEntry, folders: List<Folder>, onRename: (String) -> Unit, onRestore: () -> Unit, onMove: (String?) -> Unit,
    onOpenYt: () -> Unit, onShare: () -> Unit, onRemove: () -> Unit, onClose: () -> Unit,
) {
    var name by remember(song.videoId) { mutableStateOf(song.title) }
    var confirmRemove by remember(song.videoId) { mutableStateOf(false) }
    val suggestions = remember(song) { NameSuggester.suggest(song.originalTitle, song.artist, song.title) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.song_menu_title), maxLines = 1) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.song_name)) }, maxLines = 3)
                if (suggestions.isNotEmpty()) {
                    Text(stringResource(R.string.song_suggestions), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    suggestions.forEach { sg -> TextButton(onClick = { name = sg }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(sg, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton(stringResource(R.string.song_save_name), { onRename(name) }, Modifier.weight(1f))
                    if (song.customTitle != null) OutlinedBtn(stringResource(R.string.song_restore), { onRestore(); name = song.originalTitle }, Modifier.weight(1f))
                }
                Text(stringResource(R.string.song_folder), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                FolderPick(stringResource(R.string.folder_none), song.folderId == null) { onMove(null) }
                folders.forEach { f -> FolderPick("📁 " + f.name, song.folderId == f.id) { onMove(f.id) } }
                OutlinedBtn(stringResource(R.string.yt_open), onOpenYt, Modifier.fillMaxWidth())
                OutlinedBtn(stringResource(R.string.logs_share), onShare, Modifier.fillMaxWidth())
                if (!confirmRemove) OutlinedBtn(stringResource(R.string.song_remove), { confirmRemove = true }, Modifier.fillMaxWidth())
                else BigButton(stringResource(R.string.song_remove_confirm), onRemove, Modifier.fillMaxWidth())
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
