package com.ohadsam.osmusic.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongEntry

/**
 * Kids mode: a few big colourful song tiles and one big play / pause button. No menus, no search, no small targets; the bottom bar and Back are off.
 * Leaving takes a deliberate long press on the lock (a child cannot do it by accident). It is a simple screen, not a lock on the phone: the Home button still works.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KidsScreen(songs: List<SongEntry>, playingId: String?, isPlaying: Boolean, onPlay: (SongEntry) -> Unit, onToggle: () -> Unit, onExit: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🧸 " + stringResource(R.string.kids_title), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            val exitCd = stringResource(R.string.kids_exit_cd)
            Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface).combinedClickable(role = Role.Button, onClick = {}, onLongClick = onExit, onLongClickLabel = exitCd).semantics { contentDescription = exitCd }, contentAlignment = Alignment.Center) { Text("🔒", style = MaterialTheme.typography.titleLarge) }
        }
        Text(stringResource(R.string.kids_exit_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (songs.isEmpty()) Text(stringResource(R.string.kids_empty), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        else LazyVerticalGrid(GridCells.Fixed(2), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs, key = { it.videoId }) { s ->
                val (c1, c2) = accentOf(s.videoId)
                Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(c1, c2)))
                    .combinedClickable(role = Role.Button, onClick = { onPlay(s) }).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text((if (s.videoId == playingId && isPlaying) "🎶 " else "") + s.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 4)
                }
            }
        }
        if (playingId != null) {
            val cd = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play)
            Box(Modifier.fillMaxWidth().heightIn(min = 88.dp).clip(RoundedCornerShape(44.dp)).background(BrandBrush).combinedClickable(role = Role.Button, onClick = onToggle).semantics { contentDescription = cd }, contentAlignment = Alignment.Center) {
                Text(if (isPlaying) "❚❚" else "▶", style = MaterialTheme.typography.displaySmall, color = Color.White)
            }
        }
    }
}
