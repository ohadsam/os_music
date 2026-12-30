package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.Folder
import com.ohadsam.osmusic.core.youtube.Track

/** The one menu of a search result: play, queue, save (to a folder), share, open on YouTube, and "more" (tags, speed, volume, rename) which saves the song first. */
@Composable
fun TrackMenuDialog(
    track: Track, inLibrary: Boolean, folders: List<Folder>,
    onPlay: () -> Unit, onQueue: () -> Unit, onSave: (String?) -> Unit, onMore: () -> Unit, onShare: () -> Unit, onOpenYt: () -> Unit, onClose: () -> Unit,
    onSaveFile: () -> Unit = {}, onPlaylist: () -> Unit = {}, onVersions: () -> Unit = {}, onSelect: () -> Unit = {}, onLater: () -> Unit = {},
    suggestions: List<com.ohadsam.osmusic.core.suggest.Suggestion> = emptyList(), hebrew: Boolean = true, onSuggest: (com.ohadsam.osmusic.core.suggest.Suggestion) -> Unit = {}, onNearby: () -> Unit = {},
) {
    var pickFolder by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) } // the everyday actions first; the rest one tap away (like the menus of YouTube Music and Spotify)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(track.title, maxLines = 2) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!pickFolder) {
                    SuggestRow(suggestions, hebrew, { onSuggest(it); onClose() })
                    BigButton(stringResource(R.string.menu_play), { onPlay(); onClose() }, Modifier.fillMaxWidth())
                    OutlinedBtn(stringResource(R.string.menu_queue), { onQueue(); onClose() }, Modifier.fillMaxWidth())
                    OutlinedBtn("🕒 " + stringResource(R.string.later_btn), { onLater(); onClose() }, Modifier.fillMaxWidth())
                    if (inLibrary) Text(stringResource(R.string.menu_in_library), color = MaterialTheme.colorScheme.secondary, modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight())
                    else {
                        OutlinedBtn(stringResource(R.string.menu_save), { onSave(null); onClose() }, Modifier.fillMaxWidth())
                        if (folders.isNotEmpty()) OutlinedBtn(stringResource(R.string.menu_save_folder), { pickFolder = true }, Modifier.fillMaxWidth())
                    }
                    OutlinedBtn(stringResource(R.string.lib_menu_playlist), { onPlaylist(); onClose() }, Modifier.fillMaxWidth())
                    OutlinedBtn(stringResource(R.string.menu_share), { onShare(); onClose() }, Modifier.fillMaxWidth())
                    TextButton(onClick = { more = !more }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text((if (more) "▴ " else "▾ ") + stringResource(if (more) R.string.menu_fewer_options else R.string.menu_more_options)) }
                    if (more) {
                        OutlinedBtn(stringResource(R.string.save_phone), { onSaveFile(); onClose() }, Modifier.fillMaxWidth())
                        OutlinedBtn(stringResource(R.string.menu_versions), { onVersions(); onClose() }, Modifier.fillMaxWidth())
                        OutlinedBtn(stringResource(R.string.menu_select), { onSelect(); onClose() }, Modifier.fillMaxWidth())
                        OutlinedBtn(stringResource(R.string.menu_more), { onMore(); onClose() }, Modifier.fillMaxWidth())
                        OutlinedBtn("📲 " + stringResource(R.string.nearby_send), { onNearby(); onClose() }, Modifier.fillMaxWidth())
                        OutlinedBtn(stringResource(R.string.yt_open), { onOpenYt(); onClose() }, Modifier.fillMaxWidth())
                    }
                } else {
                    Text(stringResource(R.string.menu_save_folder), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    folders.forEach { f -> OutlinedBtn("📁 " + f.name, { onSave(f.id); onClose() }, Modifier.fillMaxWidth()) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } },
    )
}
