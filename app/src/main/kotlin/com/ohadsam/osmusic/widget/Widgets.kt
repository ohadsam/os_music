package com.ohadsam.osmusic.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.LocalContext
import com.ohadsam.osmusic.MainActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.LocaleHelper
import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.widget.LibraryPick
import com.ohadsam.osmusic.core.widget.LibraryPicks
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.player.trackItem
import com.ohadsam.osmusic.core.widget.WidgetSnapshot
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.player.PlaybackService
import com.ohadsam.osmusic.radio.RadioStations
import kotlinx.coroutines.guava.await

private val Night = Color(0xFF0B0A1F); private val Surface = Color(0xFF17153A); private val Violet = Color(0xFF7C3AED)
private val Cyan = Color(0xFF22D3EE); private val Ink = Color(0xFFF4F1FF); private val Muted = Color(0xFFD9D4F5)

/** Redraws both widgets (called by the playback service when the player changes). */
suspend fun updateWidgets(ctx: Context) { RadioWidget().updateAll(ctx); PlayerWidget().updateAll(ctx); BigPlayerWidget().updateAll(ctx); LibraryWidget().updateAll(ctx) }

/** Only the player widget (its dancer steps to the next frame); the radio widget has nothing that moves. */
suspend fun updatePlayerWidget(ctx: Context) { PlayerWidget().updateAll(ctx); BigPlayerWidget().updateAll(ctx) }

// ---- actions (run when a widget is tapped; they talk to the playback service through a short-lived MediaController)
private val STATION = ActionParameters.Key<String>("station")
private val CMD = ActionParameters.Key<String>("cmd")
private val PICK = ActionParameters.Key<String>("pick")

internal suspend fun <T> withController(ctx: Context, block: suspend (MediaController) -> T): T? = try {
    val c = MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))).buildAsync().await()
    try { block(c) } finally { c.release() }
} catch (e: Exception) { AppLog.e("widget", "cannot reach the player: ${e.javaClass.simpleName}: ${e.message}"); null }

class PlayStationAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[STATION] ?: return
        val prefs = Prefs(context)
        val st = RadioStations.load(context).firstOrNull { it.id == id } ?: return
        AppLog.i("widget", "play station $id")
        withController(context) { c ->
            val item = MediaItem.Builder().setMediaId("radio:${st.id}").setUri(st.urls.first())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(st.name(prefs.lang)).setArtist(LocaleHelper.wrap(context).getString(R.string.radio_artist)).setIsPlayable(true).build()).build()
            c.setMediaItem(item); c.prepare(); c.play()
        }
        prefs.resume = ResumeSnapshot("radio", st.id, savedAtMs = System.currentTimeMillis()).encode()
    }
}

class TransportAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val cmd = parameters[CMD] ?: return
        // after a restart the player is empty but the widget still shows the last song: Play then continues it
        if (cmd == "toggle" && withController(context) { c -> c.mediaItemCount == 0 } == true) { continueLast(context); return }
        withController(context) { c ->
            when (cmd) {
                "toggle" -> if (c.isPlaying || c.playWhenReady) c.pause() else if (c.mediaItemCount > 0) { c.prepare(); c.play() }
                "next" -> c.seekToNextMediaItem()
                "prev" -> c.seekToPreviousMediaItem()
                "back" -> c.seekBack()
                "forward" -> c.seekForward()
                "close" -> { c.stop(); c.clearMediaItems() } // the X: stop and take it off the widget and the notification
            }
        }
        if (cmd == "close") { val prefs = Prefs(context); prefs.widgetSnap = ""; prefs.resume = ""; runCatching { updateWidgets(context) } } // nothing left to "continue" either
    }
}

/** "Continue" on the player widgets: starts what was playing last (a radio station, or a song from where it stopped) without opening the app. */
class ContinueAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) = continueLast(context)
}

internal suspend fun continueLast(context: Context) {
        val prefs = Prefs(context)
        val r = ResumeSnapshot.decode(prefs.resume)?.takeIf { it.shouldOffer(System.currentTimeMillis()) } ?: return
        AppLog.i("widget", "continue ${r.source}:${r.id}")
        if (r.source == "radio") {
            val st = RadioStations.load(context).firstOrNull { it.id == r.id } ?: return
            withController(context) { c ->
                val item = MediaItem.Builder().setMediaId("radio:${st.id}").setUri(st.urls.first())
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(st.name(prefs.lang)).setArtist(LocaleHelper.wrap(context).getString(R.string.radio_artist)).setIsPlayable(true).build()).build()
                c.setMediaItem(item); c.prepare(); c.play()
            }
        } else {
            val song = readLibrary(context).song(r.id) ?: return
            withController(context) { c -> c.setMediaItems(listOf(trackItem(song.toTrack())), 0, r.positionMs); c.setPlaybackSpeed(r.speed); c.prepare(); c.play() }
        }
}

/** The line for the "Continue" button, or null when there is nothing to continue (something already plays, or nothing was playing lately). */
private fun continueTitle(ctx: Context, prefs: Prefs, snap: WidgetSnapshot): String? {
    if (snap.active) return null
    val r = ResumeSnapshot.decode(prefs.resume)?.takeIf { it.shouldOffer(System.currentTimeMillis()) } ?: return null
    return prefs.resumeTitle.ifBlank { if (r.source == "radio") RadioStations.load(ctx).firstOrNull { it.id == r.id }?.name(prefs.lang).orEmpty() else "" }.ifBlank { r.id }
}

@Composable
private fun ContinueBtn(label: String) {
    Box(GlanceModifier.fillMaxWidth().height(44.dp).padding(2.dp).background(Violet).cornerRadius(18.dp)
        .clickable(actionRunCallback<ContinueAction>()), contentAlignment = Alignment.Center) {
        Text(label, style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1)
    }
}

// ---- radio widget: the stations as big buttons + what plays now
class RadioWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = Prefs(context); val lang = prefs.lang
        val stations = RadioStations.load(context)
        val snap = WidgetSnapshot.decode(prefs.widgetSnap)
        val text = LocaleHelper.wrap(context)
        provideContent { RadioContent(stations, lang, snap, text.getString(R.string.widget_radio_empty), text.getString(R.string.widget_now)) }
    }
}

@Composable
private fun RadioContent(stations: List<RadioStation>, lang: String, snap: WidgetSnapshot, emptyText: String, nowLabel: String) {
    Column(GlanceModifier.fillMaxSize().background(Night).cornerRadius(20.dp).padding(8.dp).clickable(openApp(LocalContext.current))) {
        if (stations.isEmpty()) Text(emptyText, style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp))
        else {
            if (snap.isRadio && snap.playing) Text("$nowLabel ${snap.title}", GlanceModifier.fillMaxWidth().padding(bottom = 4.dp), style = TextStyle(color = ColorProvider(Cyan), fontSize = 12.sp), maxLines = 1)
            stations.take(4).chunked(2).forEach { row ->
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    row.forEach { st ->
                        val mine = snap.stationId == st.id && snap.playing
                        Box(GlanceModifier.defaultWeight().fillMaxSize().padding(3.dp)) {
                            Box(GlanceModifier.fillMaxSize().background(if (mine) Violet else Surface).cornerRadius(16.dp)
                                .clickable(actionRunCallback<PlayStationAction>(actionParametersOf(STATION to st.id))), contentAlignment = Alignment.Center) {
                                Text(st.name(lang), style = TextStyle(color = ColorProvider(Ink), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---- player widget: dancer pose + title + transport
class PlayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = Prefs(context)
        val snap = WidgetSnapshot.decode(prefs.widgetSnap)
        val dancer = if (!prefs.visualizer || prefs.dancer == "off") null else if (prefs.dancer == "auto") Dancers.forSong(snap.mediaId.ifEmpty { null }) else prefs.dancer
        val pose = dancer?.let { poseBitmap(context, it, snap) }
        val t = LocaleHelper.wrap(context)
        val idle = t.getString(R.string.widget_player_idle)
        val cont = continueTitle(context, prefs, snap)?.let { t.getString(R.string.widget_continue, it) }
        provideContent { PlayerContent(snap, pose, idle, t.getString(R.string.widget_next_label), cont) }
    }
}

/** The last decoded sprite sheets (a dance is redrawn every 1.5 s, so decoding the sheet each time would waste battery). */
private val sheets = android.util.LruCache<String, Bitmap>(3)

private fun poseBitmap(ctx: Context, dancer: String, snap: WidgetSnapshot, px: Int = 160): Bitmap? = runCatching {
    val (anim, frame) = WidgetSnapshot.pose(snap.playing, System.currentTimeMillis())
    val path = Dancers.sprite(dancer, anim)
    val sheet = sheets.get(path) ?: ctx.assets.open(path).use { BitmapFactory.decodeStream(it) }.also { sheets.put(path, it) }
    val cell = Bitmap.createBitmap(sheet, (frame % 4) * 256, (frame / 4) * 256, 256, 256)
    Bitmap.createScaledBitmap(cell, px, px, true).also { if (it !== cell) cell.recycle() }
}.onFailure { AppLog.w("widget", "pose not loaded: ${it.message}") }.getOrNull()

@Composable
private fun PlayerContent(snap: WidgetSnapshot, pose: Bitmap?, idleText: String, nextLabel: String, continueLabel: String? = null) {
    Row(GlanceModifier.fillMaxSize().background(Night).cornerRadius(20.dp).padding(8.dp).clickable(openApp(LocalContext.current)), verticalAlignment = Alignment.CenterVertically) {
        if (pose != null) { Image(ImageProvider(pose), contentDescription = null, modifier = GlanceModifier.size(64.dp)); Spacer(GlanceModifier.width(6.dp)) }
        Column(GlanceModifier.defaultWeight()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (snap.active) snap.title else idleText, GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                if (snap.active) CloseBtn()
            }
            if (snap.subtitle.isNotEmpty()) Text(snap.subtitle, style = TextStyle(color = ColorProvider(Muted), fontSize = 12.sp), maxLines = 1)
            if (snap.active && snap.next.isNotEmpty()) Text("$nextLabel ${snap.next}", style = TextStyle(color = ColorProvider(Cyan), fontSize = 10.sp), maxLines = 1) // what comes after, small
            Spacer(GlanceModifier.height(4.dp))
            if (continueLabel != null) ContinueBtn(continueLabel) else
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Btn("⏮", "prev"); Btn("↺", "back"); Btn(if (snap.playing) "❚❚" else "▶", "toggle", big = true); Btn("↻", "forward"); Btn("⏭", "next")
            }
        }
    }
}

/** A tap on the widget opens the app (on the playlists list when [to] is "playlists"). */
private fun openApp(ctx: Context, to: String? = null) = actionStartActivity(Intent(ctx, MainActivity::class.java).apply {
    if (to != null) { action = "com.ohadsam.osmusic.SHORTCUT"; putExtra("to", to) }
})

/** The small X on the player widgets: stops the music and clears the widget. */
@Composable
private fun CloseBtn() {
    Box(GlanceModifier.size(32.dp).padding(2.dp).background(Surface).cornerRadius(14.dp)
        .clickable(actionRunCallback<TransportAction>(actionParametersOf(CMD to "close"))), contentAlignment = Alignment.Center) {
        Text("✕", style = TextStyle(color = ColorProvider(Ink), fontSize = 13.sp, textAlign = TextAlign.Center))
    }
}

@Composable
private fun Btn(glyph: String, cmd: String, big: Boolean = false) {
    Box(GlanceModifier.size(if (big) 44.dp else 36.dp).padding(2.dp).background(if (big) Violet else Surface).cornerRadius(16.dp)
        .clickable(actionRunCallback<TransportAction>(actionParametersOf(CMD to cmd))), contentAlignment = Alignment.Center) {
        Text(glyph, style = TextStyle(color = ColorProvider(Ink), fontSize = if (big) 18.sp else 15.sp, textAlign = TextAlign.Center))
    }
}

// ---- library widget: big buttons that start a shuffled mix of the library, favourites, most played, a folder or a playlist
private fun readLibrary(ctx: Context) = LibraryCodec.decode(runCatching { java.io.File(ctx.filesDir, "library.txt").takeIf { it.exists() }?.readText() }.getOrNull())

class PlayLibraryAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val key = parameters[PICK] ?: return
        val tracks = LibraryPicks.queue(readLibrary(context), key, System.nanoTime()).map { it.toTrack() }
        if (tracks.isEmpty()) return
        AppLog.i("widget", "play library mix $key (${tracks.size})")
        withController(context) { c -> c.setMediaItems(tracks.map(::trackItem), 0, 0L); c.prepare(); c.play() }
    }
}

class LibraryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val picks = LibraryPicks.picks(readLibrary(context))
        val t = LocaleHelper.wrap(context)
        val names = mapOf(LibraryPicks.ALL to t.getString(R.string.widget_lib_all), LibraryPicks.FAV to t.getString(R.string.widget_lib_fav), LibraryPicks.TOP to t.getString(R.string.widget_lib_top))
        provideContent { LibraryContent(picks, names, t.getString(R.string.widget_lib_empty)) }
    }
}

@Composable
private fun LibraryContent(picks: List<LibraryPick>, names: Map<String, String>, emptyText: String) {
    Column(GlanceModifier.fillMaxSize().background(Night).cornerRadius(20.dp).padding(8.dp).clickable(openApp(LocalContext.current))) {
        if (picks.isEmpty()) Text(emptyText, style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp))
        else picks.chunked(2).forEach { row ->
            Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                row.forEach { p ->
                    Box(GlanceModifier.defaultWeight().fillMaxSize().padding(3.dp)) {
                        Box(GlanceModifier.fillMaxSize().background(Surface).cornerRadius(16.dp).clickable(actionRunCallback<PlayLibraryAction>(actionParametersOf(PICK to p.key))), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🔀 " + (p.label ?: names[p.key].orEmpty()), style = TextStyle(color = ColorProvider(Ink), fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center), maxLines = 1)
                                Text(p.count.toString(), style = TextStyle(color = ColorProvider(Cyan), fontSize = 12.sp, textAlign = TextAlign.Center))
                            }
                        }
                    }
                }
            }
        }
    }
}

class LibraryWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = LibraryWidget() }
class RadioWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = RadioWidget() }
/** The big player widget (4x2): a large dancer, the song, the next song and the transport buttons. */
class BigPlayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = Prefs(context)
        val snap = WidgetSnapshot.decode(prefs.widgetSnap)
        val dancer = if (!prefs.visualizer || prefs.dancer == "off") null else if (prefs.dancer == "auto") Dancers.forSong(snap.mediaId.ifEmpty { null }) else prefs.dancer
        val pose = dancer?.let { poseBitmap(context, it, snap, 240) }
        val t = LocaleHelper.wrap(context)
        val cont = continueTitle(context, prefs, snap)?.let { t.getString(R.string.widget_continue, it) }
        provideContent { BigPlayerContent(snap, pose, t.getString(R.string.widget_player_idle), t.getString(R.string.widget_next_label), cont) }
    }
}

@Composable
private fun BigPlayerContent(snap: WidgetSnapshot, pose: Bitmap?, idleText: String, nextLabel: String, continueLabel: String? = null) {
    Row(GlanceModifier.fillMaxSize().background(Night).cornerRadius(24.dp).padding(12.dp).clickable(openApp(LocalContext.current)), verticalAlignment = Alignment.CenterVertically) {
        if (pose != null) { Image(ImageProvider(pose), contentDescription = null, modifier = GlanceModifier.size(110.dp)); Spacer(GlanceModifier.width(8.dp)) }
        Column(GlanceModifier.defaultWeight()) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (snap.active) snap.title else idleText, GlanceModifier.defaultWeight(), style = TextStyle(color = ColorProvider(Ink), fontSize = 16.sp, fontWeight = FontWeight.Bold), maxLines = 2)
                if (snap.active) CloseBtn()
            }
            if (snap.subtitle.isNotEmpty()) Text(snap.subtitle, style = TextStyle(color = ColorProvider(Muted), fontSize = 13.sp), maxLines = 1)
            if (snap.next.isNotEmpty()) { Spacer(GlanceModifier.height(2.dp)); Text("$nextLabel ${snap.next}", style = TextStyle(color = ColorProvider(Cyan), fontSize = 12.sp), maxLines = 1) }
            Spacer(GlanceModifier.height(6.dp))
            if (continueLabel != null) ContinueBtn(continueLabel) else
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Btn("⏮", "prev"); Btn(if (snap.playing) "❚❚" else "▶", "toggle", big = true); Btn("⏭", "next")
                Box(GlanceModifier.size(36.dp).padding(2.dp).background(Surface).cornerRadius(16.dp).clickable(openApp(LocalContext.current, "playlists")), contentAlignment = Alignment.Center) {
                    Text("🎵", style = TextStyle(color = ColorProvider(Ink), fontSize = 15.sp, textAlign = TextAlign.Center))
                }
            }
        }
    }
}

class PlayerWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = PlayerWidget() }
class BigPlayerWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = BigPlayerWidget() }
