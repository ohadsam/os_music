package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongEntry

/** A song the studio can work on: saved on the phone or taken from the phone's files (online songs must be saved first). */
fun studioReady(song: SongEntry?): Boolean = song != null && (song.file != null || song.device)

/**
 * The studio: the one place for everything that changes the sound of a song (song editor, multi-track mix, karaoke maker). It is reached from the song menu
 * ("Go to the studio", with that song already chosen) or from the Home screen (then it asks which song). [onKaraoke] is null when the song already is a karaoke version.
 */
@Composable
fun StudioScreen(song: SongEntry?, songs: List<SongEntry>, onPick: (SongEntry) -> Unit, onEditor: () -> Unit, onRemix: () -> Unit, onKaraoke: (() -> Unit)?, onBack: () -> Unit, onVideo: (() -> Unit)? = null) {
    var picking by remember { mutableStateOf(false) }
    val ready = studioReady(song)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(onBack)
            Column(Modifier.weight(1f)) {
                Text("🎚 " + stringResource(R.string.studio_title), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                Text(stringResource(R.string.studio_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button) { picking = true }.padding(16.dp).heightIn(min = 64.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🎵", style = MaterialTheme.typography.headlineSmall)
                Column(Modifier.weight(1f)) {
                    Text(song?.title ?: stringResource(R.string.studio_pick), style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    if (song != null && song.artist.isNotBlank()) Text(song.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Text(stringResource(R.string.studio_change), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
            if (song != null && !ready) Text(stringResource(R.string.studio_need_file), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            StudioCard("✂", stringResource(R.string.ed_title), stringResource(R.string.ed_btn_hint), ready, onEditor)
            StudioCard("🎛", stringResource(R.string.rx_btn), stringResource(R.string.rx_btn_hint), ready, onRemix)
            if (onVideo != null) StudioCard("🎬", stringResource(R.string.video_card), stringResource(R.string.video_card_sub), true, onVideo)
            StudioCard("🎤", stringResource(R.string.karaoke_make), stringResource(if (ready && onKaraoke == null) R.string.studio_is_karaoke else R.string.karaoke_hint), ready && onKaraoke != null, { onKaraoke?.invoke() })
        }
    }
    if (picking) StudioPicker(songs, onPick = { picking = false; onPick(it) }, onClose = { picking = false })
}

@Composable
private fun StudioCard(emoji: String, title: String, hint: String, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(emoji, style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BigButton(stringResource(R.string.studio_open), { if (enabled) onClick() }, Modifier.fillMaxWidth(), enabled = enabled)
    }
}

@Composable
private fun StudioPicker(songs: List<SongEntry>, onPick: (SongEntry) -> Unit, onClose: () -> Unit) {
    // only songs the studio can work on are listed (saved on the phone or from its files)
    JoinPicker(songs.filter { studioReady(it) }, onPick, onClose, title = R.string.studio_pick)
}
