package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.player.PlayState
import com.ohadsam.osmusic.player.PlayerUi

/** The radio picker: one big row per station; the playing one shows its state. Plain state in, lambdas out (screenshot-friendly). */
@Composable
fun RadioScreen(stations: List<RadioStation>, lang: String, player: PlayerUi, onPlay: (RadioStation) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(onBack)
            Text(stringResource(R.string.src_radio), style = MaterialTheme.typography.headlineSmall)
        }
        Text(stringResource(R.string.radio_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (stations.isEmpty()) {
            EmptyState(Scene.Radio, stringResource(R.string.radio_none))
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(stations, key = { it.id }) { st ->
                val mine = player.mediaId == "radio:${st.id}"
                Card(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).then(if (mine) Modifier.background(BrandBrush) else Modifier).clickable(role = Role.Button) { onPlay(st) },
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = if (mine) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f), contentColor = if (mine) Color.White else MaterialTheme.colorScheme.onSurface),
                ) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(st.name(lang), style = MaterialTheme.typography.titleLarge)
                            if (mine) Text(stateText(player), color = Color.White.copy(alpha = 0.85f))
                        }
                        if (mine && player.isPlaying) SoundBars(true, Color.White) else Text("▶", style = MaterialTheme.typography.titleLarge, color = if (mine) Color.White else MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun stateText(p: PlayerUi): String = when (p.state) {
    PlayState.BUFFERING -> stringResource(R.string.player_connecting)
    PlayState.PLAYING -> p.nowPlaying.ifEmpty { p.liveProgram.ifEmpty { stringResource(R.string.player_playing) } }
    PlayState.PAUSED -> stringResource(R.string.player_paused)
    PlayState.ERROR -> stringResource(if (p.error == "YT_BLOCKED") R.string.player_yt_blocked else R.string.player_error)
    PlayState.IDLE -> ""
}

/** Always-visible strip above the navigation bar while something is loaded: what plays, play/pause, stop. */
@Composable
fun MiniPlayer(player: PlayerUi, onToggle: () -> Unit, onStop: () -> Unit, onOpen: () -> Unit = {}, modifier: Modifier = Modifier, onNext: (() -> Unit)? = null, progress: Float = -1f, onPrevious: (() -> Unit)? = null) {
    Box(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).shadow(8.dp, RoundedCornerShape(28.dp), ambientColor = BrandViolet, spotColor = BrandViolet).clip(RoundedCornerShape(28.dp)).background(BrandBrush)) {
        Row(Modifier.swipeSongs(onNext != null && player.isSong, player.hasPrevious, player.hasNext, { onPrevious?.invoke() }, { onNext?.invoke() }).padding(start = 20.dp, end = 8.dp).heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
            player.videoId?.takeIf { player.isSong }?.let { vid -> // the song's picture, like the mini players of Spotify and YouTube Music
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.18f))) {
                    coil.compose.AsyncImage("https://i.ytimg.com/vi/$vid/default.jpg", null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
                Spacer(Modifier.width(10.dp))
            }
            if (player.isPlaying) { SoundBars(true, Color.White); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpen)) {
                Text(player.title, Modifier.slidingTitle(), style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                Text(stateText(player), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onToggle), contentAlignment = Alignment.Center) {
                Text(if (player.isPlaying) "❚❚" else "▶", style = MaterialTheme.typography.titleMedium, color = BrandViolet)
            }
            if (onNext != null && player.isSong && player.hasNext) {
                val nextCd = stringResource(R.string.cd_next)
                TextButton(onClick = onNext, Modifier.size(48.dp).semantics { contentDescription = nextCd }, contentPadding = PaddingValues(0.dp)) { Text("⏭", style = MaterialTheme.typography.titleLarge, color = Color.White) }
            }
            val closeCd = stringResource(R.string.player_stop)
            TextButton(onClick = onStop, Modifier.size(56.dp).semantics { contentDescription = closeCd }, contentPadding = PaddingValues(0.dp)) {
                Text("✕", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }
        if (progress >= 0f) androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) { // where the song is, a thin line along the bottom edge (left to right, like the seek bar)
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Color.White))
            }
        }
    }
}
