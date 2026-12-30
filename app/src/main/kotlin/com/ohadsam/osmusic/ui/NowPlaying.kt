package com.ohadsam.osmusic.ui

import com.ohadsam.osmusic.core.sleep.SleepPlan
import com.ohadsam.osmusic.core.sleep.SleepTimer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.player.PlayState
import com.ohadsam.osmusic.player.PlayerUi

/** Callbacks of the full player, grouped so the screen (and its screenshot test) stays easy to call. */
class PlayerActions(
    val toggle: () -> Unit = {}, val next: () -> Unit = {}, val previous: () -> Unit = {}, val back10: () -> Unit = {}, val forward30: () -> Unit = {},
    val seekTo: (Long) -> Unit = {}, val speed: () -> Unit = {}, val shuffle: () -> Unit = {}, val repeat: () -> Unit = {}, val volume: (Float) -> Unit = {},
    val openYt: () -> Unit = {}, val share: () -> Unit = {}, val stop: () -> Unit = {}, val save: () -> Unit = {}, val volumeDone: () -> Unit = {},
    val addSongs: () -> Unit = {}, val similar: () -> Unit = {}, val lyrics: () -> Unit = {}, val dark: () -> Unit = {}, val sleepStart: (SleepPlan) -> Unit = {}, val sleepAtEnd: (Boolean) -> Unit = {}, val sleepCancel: () -> Unit = {}, val driving: () -> Unit = {}, val video: (Boolean) -> Unit = {}, val queue: () -> List<com.ohadsam.osmusic.player.PlayerController.QueueItem> = { emptyList() }, val queueMove: (Int, Int) -> Unit = { _, _ -> }, val queueRemove: (Int) -> Unit = {}, val queueJump: (Int) -> Unit = {}, val videoSurface: (android.view.SurfaceView?) -> Unit = {}, val shareCard: () -> Unit = {}, val queueFill: (String) -> Unit = {}, val voice: () -> Unit = {}, val nearby: () -> Unit = {}, val queueSave: (String) -> Unit = {}, val sing: () -> Unit = {}, val autoNext: Boolean = false, val onAutoNext: (Boolean) -> Unit = {}, val songRadio: () -> Unit = {}, val artistPage: () -> Unit = {},
)

/** The "pick the next song for me" switch of the player. */
@Composable
fun AutoNextChip(on: Boolean, onChange: (Boolean) -> Unit) {
    FilterChip(on, { onChange(!on) }, label = { Text("🎲 " + stringResource(R.string.auto_next), maxLines = 2) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
}

/** The full player. Songs get seek/skip/speed/shuffle/repeat; radio shows the essentials only. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    player: PlayerUi, positionMs: Long, durationMs: Long, volume: Float, saved: Boolean, actions: PlayerActions, onBack: () -> Unit, sleepEndAt: Long = 0L, sleepPlan: SleepPlan = SleepPlan(), sleepMode: String = "", showArt: Boolean = true, liveGlow: Boolean = true, cardModifier: Modifier = Modifier,
    stage: @Composable () -> Unit = { Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(140.dp)) },
    lyricsSlot: @Composable (Long) -> Unit = {},
    suggestSlot: @Composable () -> Unit = {},
    nextSlot: @Composable () -> Unit = {},
    upNextSlot: @Composable () -> Unit = {},
) {
    val ambient = rememberAmbient(player)
    var compact by rememberSaveable { mutableStateOf(false) } // "Shrink": the player becomes one slim bar so the queue, search and suggestions fit on the screen
    val stageCd = stringResource(R.string.stage_cd)
    var dir by remember { mutableIntStateOf(1) } // which way the card slides when the song changes (1 = next)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val still = reduceMotion()
    val pulse = if (liveGlow) rememberBeatLevel(player.state == PlayState.PLAYING) else null // the glow at the top breathes with the music
    Box(Modifier.fillMaxSize().drawBehind { val p = pulse?.value ?: 0f; drawRect(Brush.verticalGradient(listOf(ambient.first.copy(alpha = 0.26f + 0.24f * p), Color.Transparent), endY = 1400f + 500f * p)) }) {
    if (showArt) player.videoId?.let { id -> // the song's own picture, blurred (Android 12+; older phones just see the glow) and faint, behind everything
        coil.compose.AsyncImage("https://i.ytimg.com/vi/$id/mqdefault.jpg", null, Modifier.fillMaxSize().blur(32.dp).graphicsLayer { alpha = 0.22f }, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackPill(onBack)
            Spacer(Modifier.weight(1f))
            if (player.isSong) FilledTonalButton(onClick = { compact = !compact }, Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(horizontal = 16.dp)) { Text(if (compact) "⤢ " + stringResource(R.string.np_expand) else "⤡ " + stringResource(R.string.np_shrink), maxLines = 1) } // a clear pill, like the back button
            val closeCd = stringResource(R.string.player_stop)
            IconButton(onClick = actions.stop, Modifier.size(52.dp).semantics { contentDescription = closeCd }) { Text("✕", style = MaterialTheme.typography.titleLarge) }
        }
        if (compact && player.isSong) { CompactBar(player, positionMs, durationMs, actions); upNextSlot() } else {
        if (player.state == PlayState.ERROR && player.error == "YT_BLOCKED") EmptyState(Scene.YouTube, stringResource(R.string.player_yt_blocked)) else Box(Modifier.fillMaxWidth().then(cardModifier).swipeSongs(player.isSong, player.hasPrevious, player.hasNext, { dir = -1; actions.previous() }, { dir = 1; actions.next() }).semantics(mergeDescendants = true) { contentDescription = stageCd }.clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.background).background(Brush.verticalGradient(listOf(ambient.first.copy(alpha = 0.45f), ambient.second.copy(alpha = 0.12f)))).padding(vertical = 18.dp), contentAlignment = Alignment.Center) {
            if (still) stage() else androidx.compose.animation.AnimatedContent(player.mediaId, transitionSpec = {
                val s = (if (dir > 0) 1 else -1) * (if (rtl) -1 else 1)
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300)) { w -> s * w / 3 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(260))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(300)) { w -> -s * w / 3 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)))
            }, label = "stage") { id -> androidx.compose.runtime.key(id) { stage() } }
        }
        Text(player.title, Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 3) // a screen reader says the new song by itself
        val live = !player.isSong && player.state == PlayState.PLAYING && player.liveSong.isNotEmpty()
        if (live) { // radio: the song on now, artist and name apart
            Text("🎵 " + player.liveSong, Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 3)
            if (player.liveArtist.isNotEmpty()) Text(player.liveArtist, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        } else if (!player.isSong && player.state == PlayState.PLAYING && player.liveProgram.isEmpty() && player.radioInfo) Text(stringResource(R.string.radio_no_info), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (!player.isSong && player.state == PlayState.PLAYING && player.liveProgram.isNotEmpty()) Text("📻 " + player.liveProgram, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)
        val sub = if (player.isSong) player.artist else if (live) "" else stateText(player)
        if (sub.isNotEmpty() && !(player.state == PlayState.ERROR && player.error == "YT_BLOCKED")) Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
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
        // Seven controls need ~380 dp: on narrow phones (or a big font) shuffle and repeat move to a second row so nothing is cut off.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 400.dp && player.isSong
            val shuffleBtn: @Composable () -> Unit = { Glyph("⇄", stringResource(R.string.cd_shuffle), actions.shuffle, on = player.shuffle) }
            val repeatBtn: @Composable () -> Unit = { IconGlyph(if (player.repeat == 2) R.drawable.ic_repeat_one else R.drawable.ic_repeat, null, stringResource(R.string.cd_repeat), actions.repeat, on = player.repeat != 0) }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (player.isSong) {
                        if (!narrow) shuffleBtn()
                        Glyph("⏮", stringResource(R.string.cd_previous), { dir = -1; actions.previous() }, enabled = player.hasPrevious)
                        IconGlyph(R.drawable.ic_rewind10, "10", stringResource(R.string.cd_back10), actions.back10)
                    }
                    BigGlyph(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), actions.toggle, Brush.linearGradient(listOf(ambient.first, ambient.second)), ambient.first)
                    if (player.isSong) {
                        IconGlyph(R.drawable.ic_forward30, "30", stringResource(R.string.cd_forward30), actions.forward30)
                        Glyph("⏭", stringResource(R.string.cd_next), { dir = 1; actions.next() }, enabled = player.hasNext)
                        if (!narrow) repeatBtn()
                    }
                }
                if (narrow) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally)) { shuffleBtn(); repeatBtn() }
            }
        }
        }
        if (player.isYouTube) VideoSection(actions)
        if (player.isSong) upNextSlot() // the next songs and the suggestions, right under the controls
        var showQueue by remember { mutableStateOf(false) }
        if (showQueue) QueueDialog(actions, { showQueue = false }, fillOnly = player.isSong)
        // The things people do with a song, as compact chips that wrap (one tap each); the rarely used settings fold away under "More options".
        if (player.isSong) FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            PlayerChip("🎯", stringResource(R.string.queue_fill_btn)) { showQueue = true }
            PlayerChip("📝", stringResource(R.string.lyrics_btn), actions.lyrics)
            PlayerChip("🎤", stringResource(R.string.sing_btn), actions.sing)
            PlayerChip("📻", stringResource(R.string.song_radio_btn), actions.songRadio)
            if (player.artist.isNotBlank()) PlayerChip("👤", stringResource(R.string.art_btn), actions.artistPage)
            PlayerChip("✨", stringResource(R.string.similar_btn), actions.similar)
            PlayerChip("🎙", stringResource(R.string.player_voice_btn), actions.voice)
            if (player.isYouTube) PlayerChip(if (saved) "✔" else "💾", stringResource(if (saved) R.string.lib_saved else R.string.lib_save), actions.save)
            PlayerChip("↗", stringResource(R.string.logs_share), actions.share)
            PlayerChip("🖼", stringResource(R.string.share_card_btn), actions.shareCard)
        }
        if (player.isSong) lyricsSlot(positionMs)
        if (player.isSong) suggestSlot()
        if (player.isSong) nextSlot()
        var more by rememberSaveable { mutableStateOf(false) }
        val showMore = more || !player.isSong
        if (player.isSong) OutlinedBtn((if (more) "⌃ " else "⌄ ") + stringResource(R.string.player_more), { more = !more }, Modifier.fillMaxWidth())
        if (showMore) {
            val left = SleepTimer.minutesLeft(System.currentTimeMillis(), sleepEndAt)
            var bed by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (player.isSong) PlayerChip("⏩", stringResource(R.string.speed_label, "%.2f".format(player.speed).trimEnd('0').trimEnd('.')), actions.speed)
                PlayerChip("🚗", stringResource(R.string.drive_title), actions.driving)
                PlayerChip("🌑", stringResource(R.string.dark_btn), actions.dark)
                PlayerChip("🌙", if (left > 0) stringResource(R.string.sleep_on, left) else when (sleepMode) { "song" -> stringResource(R.string.sleep_song_on); "list" -> stringResource(R.string.sleep_list_on); else -> stringResource(R.string.sleep_off) }, { bed = true })
                if (player.isYouTube) PlayerChip("▶️", stringResource(R.string.yt_open), actions.openYt)
                if (player.isYouTube) PlayerChip("📲", stringResource(R.string.nearby_send), actions.nearby)
            }
            if (bed) BedtimeDialog(sleepPlan, left > 0 || sleepMode.isNotEmpty(), actions.sleepStart, actions.sleepCancel, onClose = { bed = false }, onAtEnd = actions.sleepAtEnd)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.volume_label)); Slider(volume, actions.volume, Modifier.weight(1f).semantics { contentDescription = "volume" }, onValueChangeFinished = actions.volumeDone)
            }
            QuickVolume(volume) { actions.volume(it); actions.volumeDone() }
        }
        OutlinedBtn(stringResource(R.string.player_stop), actions.stop, Modifier.fillMaxWidth())
        }
    }
    }
}


@Composable
private fun Glyph(text: String, description: String, onClick: () -> Unit, on: Boolean = false, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp).semantics { contentDescription = description }, contentPadding = PaddingValues(0.dp)) {
        Text(text, style = MaterialTheme.typography.titleLarge, color = if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
    }
}

/** A vector icon button (>= 52 dp) with an optional small number under the icon; mirrored buttons never need mirroring because the player row is forced left-to-right. */
@Composable
private fun IconGlyph(icon: Int, label: String?, description: String, onClick: () -> Unit, on: Boolean = false) {
    val tint = if (on) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
    TextButton(onClick = onClick, modifier = Modifier.size(52.dp).semantics { contentDescription = description }, contentPadding = PaddingValues(0.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            if (label != null) Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
        }
    }
}

@Composable
private fun BigGlyph(text: String, description: String, onClick: () -> Unit, brush: Brush = BrandBrush, glow: Color = BrandViolet, size: androidx.compose.ui.unit.Dp = 76.dp) {
    Box(Modifier.size(size).shadow(12.dp, CircleShape, ambientColor = glow, spotColor = glow).clip(CircleShape).background(brush)
        .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.headlineSmall, color = Color.White)
    }
}

/** "Show video": off by default; on shows the picture in a 16:9 box that can be made bigger. Off again returns to audio only (saves data). */
@Composable
private fun VideoSection(actions: PlayerActions) {
    var on by rememberSaveable { mutableStateOf(false) }
    var big by rememberSaveable { mutableStateOf(false) }
    DisposableEffect(on) { if (on) actions.video(true); onDispose { if (on) actions.video(false) } }
    AssistChip(onClick = { on = !on }, label = { Text("🎬  " + stringResource(if (on) R.string.video_hide else R.string.video_show)) }, modifier = Modifier.heightIn(min = 40.dp))
    if (on) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { android.view.SurfaceView(it).also { v -> actions.videoSurface(v) } }, modifier = Modifier.fillMaxWidth().aspectRatio(if (big) 1f else 16f / 9f).clip(RoundedCornerShape(20.dp)),
            onRelease = { actions.videoSurface(null) },
        )
        OutlinedBtn(stringResource(if (big) R.string.video_smaller else R.string.video_bigger), { big = !big }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.video_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A compact action on the player: a glyph and a short word, wraps with its neighbours. */
@Composable
private fun PlayerChip(glyph: String, label: String, onClick: () -> Unit) {
    val show = LiveLook.labels // icons only until the peek button is tapped
    AssistChip(onClick = onClick, label = { Text(if (show) "$glyph  $label" else glyph, maxLines = 1) }, modifier = Modifier.animateContentSize().semantics { contentDescription = label })
}

/** "Up next": the next few songs of the queue right on the player (tap one to jump to it; "Queue" above opens the whole list to reorder). Nothing shows when the song is the last. */
@Composable
fun UpNextList(next: List<com.ohadsam.osmusic.player.PlayerController.QueueItem>, onJump: (Int) -> Unit) {
    if (next.isEmpty()) return
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.up_next), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        next.forEach { q ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp)).clickable(role = androidx.compose.ui.semantics.Role.Button) { onJump(q.index) }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("▸", color = MaterialTheme.colorScheme.secondary)
                Column(Modifier.weight(1f)) {
                    Text(q.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                    if (q.artist.isNotBlank()) Text(q.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The shrunk player: picture, title, artist, previous / play / next and a thin progress line in one narrow card. */
@Composable
private fun CompactBar(player: PlayerUi, positionMs: Long, durationMs: Long, actions: PlayerActions) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                    val id = player.videoId
                    if (id != null) coil.compose.AsyncImage("https://i.ytimg.com/vi/$id/default.jpg", null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) else Text("🎵")
                }
                Column(Modifier.weight(1f)) {
                    Text(player.title, Modifier.semantics { liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite }, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (player.artist.isNotBlank()) Text(player.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BigGlyph(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), actions.toggle, size = 52.dp)
                    Glyph("⏭", stringResource(R.string.cd_next), actions.next, enabled = player.hasNext)
                }
            }
            LinearProgressIndicator(progress = { if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f }, Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
}
