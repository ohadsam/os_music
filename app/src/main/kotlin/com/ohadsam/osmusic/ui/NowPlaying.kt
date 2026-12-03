package com.ohadsam.osmusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.player.PlayerUi

/** Callbacks of the full player, grouped so the screen (and its screenshot test) stays easy to call. */
class PlayerActions(
    val toggle: () -> Unit = {}, val next: () -> Unit = {}, val previous: () -> Unit = {}, val back10: () -> Unit = {}, val forward30: () -> Unit = {},
    val seekTo: (Long) -> Unit = {}, val speed: () -> Unit = {}, val shuffle: () -> Unit = {}, val repeat: () -> Unit = {}, val volume: (Float) -> Unit = {},
    val openYt: () -> Unit = {}, val share: () -> Unit = {}, val stop: () -> Unit = {}, val save: () -> Unit = {},
)

/** The full player. Songs get seek/skip/speed/shuffle/repeat; radio shows the essentials only. */
@Composable
fun NowPlayingScreen(player: PlayerUi, positionMs: Long, durationMs: Long, volume: Float, saved: Boolean, actions: PlayerActions, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ " + stringResource(R.string.back)) }
        }
        Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(140.dp))
        Text(player.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 3)
        val sub = if (player.isSong) player.artist else stateText(player)
        if (sub.isNotEmpty()) Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (player.isSong) {
            var drag by remember { mutableStateOf<Float?>(null) }
            val dur = durationMs.coerceAtLeast(1)
            Slider(value = drag ?: (positionMs.toFloat() / dur).coerceIn(0f, 1f), onValueChange = { drag = it },
                onValueChangeFinished = { drag?.let { actions.seekTo((it * dur).toLong()) }; drag = null }, enabled = durationMs > 0,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "position" })
            Row(Modifier.fillMaxWidth()) {
                Text(TrackText.duration(((drag?.times(dur) ?: positionMs.toFloat()) / 1000).toLong()).ifEmpty { "0:00" }); Spacer(Modifier.weight(1f)); Text(TrackText.duration(durationMs / 1000))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            if (player.isSong) {
                Glyph("⇄", stringResource(R.string.cd_shuffle), actions.shuffle, on = player.shuffle)
                Glyph("⏮", stringResource(R.string.cd_previous), actions.previous, enabled = player.hasPrevious)
                Glyph("↺10", stringResource(R.string.cd_back10), actions.back10)
            }
            BigGlyph(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), actions.toggle)
            if (player.isSong) {
                Glyph("30↻", stringResource(R.string.cd_forward30), actions.forward30)
                Glyph("⏭", stringResource(R.string.cd_next), actions.next, enabled = player.hasNext)
                Glyph(when (player.repeat) { 2 -> "🔂"; else -> "🔁" }, stringResource(R.string.cd_repeat), actions.repeat, on = player.repeat != 0)
            }
        }
        }
        if (player.isSong) OutlinedBtn(stringResource(R.string.speed_label, "%.2f".format(player.speed).trimEnd('0').trimEnd('.')), actions.speed, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.volume_label)); Slider(volume, actions.volume, Modifier.weight(1f).semantics { contentDescription = "volume" })
        }
        if (player.isYouTube) OutlinedBtn(stringResource(if (saved) R.string.lib_saved else R.string.lib_save), actions.save, Modifier.fillMaxWidth())
        if (player.isSong) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (player.isYouTube) OutlinedBtn(stringResource(R.string.yt_open), actions.openYt, Modifier.weight(1f)); OutlinedBtn(stringResource(R.string.logs_share), actions.share, Modifier.weight(1f))
        }
        OutlinedBtn(stringResource(R.string.player_stop), actions.stop, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Glyph(text: String, description: String, onClick: () -> Unit, on: Boolean = false, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp).semantics { contentDescription = description }, contentPadding = PaddingValues(0.dp)) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun BigGlyph(text: String, description: String, onClick: () -> Unit) {
    FilledIconButton(onClick = onClick, modifier = Modifier.size(68.dp).semantics { contentDescription = description }) { Text(text, style = MaterialTheme.typography.headlineSmall) }
}
