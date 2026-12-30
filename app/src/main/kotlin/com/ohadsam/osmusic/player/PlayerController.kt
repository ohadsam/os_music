package com.ohadsam.osmusic.player

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import android.os.Bundle
import androidx.media3.session.SessionCommand
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.sleep.SleepPlan
import com.ohadsam.osmusic.core.queue.PlaybackRules
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.YouTubeLink
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.launch

/** The UI's handle on the playback service: connects a MediaController, exposes [ui] as Compose state, plays radio (with backup URLs) and YouTube songs (ExoPlayer's playlist = the queue), saves "where I was". */
class PlayerController(private val ctx: Context, private val prefs: Prefs, private val stations: List<RadioStation>) {
    var ui by mutableStateOf(PlayerUi())
        private set

    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var current: RadioStation? = null
    private var urlIndex = 0
    private var whenReady: (() -> Unit)? = null

    // ---- radio: song / programme from the broadcaster's own site when the stream sends nothing (see core/radio/RadioFallback.kt)
    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main)
    private var pollJob: kotlinx.coroutines.Job? = null
    private var pollStation: String? = null
    private var extra: com.ohadsam.osmusic.core.radio.RadioFallback.Info? = null
    private var extraFor: String? = null

    /** The Settings switch for radio song/programme info changed: stop asking (and forget the answer), then redraw. */
    fun refreshRadioInfo() { if (!prefs.radioInfo) { pollJob?.cancel(); pollJob = null; pollStation = null; extra = null }; sync() }

    /** Keeps asking the station's site (every 20 s) while that station plays; stops when something else plays or the music is paused. */
    private fun watchFallback(stationId: String?, playing: Boolean) {
        if (stationId == null || !playing || com.ohadsam.osmusic.core.radio.RadioFallback.sourceOf(stationId) == null) { pollJob?.cancel(); pollJob = null; pollStation = null; return }
        if (pollStation == stationId && pollJob?.isActive == true) return
        pollJob?.cancel(); pollStation = stationId
        val source = com.ohadsam.osmusic.core.radio.RadioFallback.sourceOf(stationId) ?: return
        pollJob = scope.launch {
            while (true) {
                val info = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.ohadsam.osmusic.radio.RadioSite.fetch(source) }
                if (info != extra || extraFor != stationId) { extra = info; extraFor = stationId; sync() }
                kotlinx.coroutines.delay(20_000)
            }
        }
    }

    /** Library lookup (set by the UI): the speed and volume a song always plays at, or null (radio, not in the library). */
    var playbackFor: (String) -> Pair<Float, Float>? = { null }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.takeIf { it.startsWith("yt:") || it.startsWith("file:") }?.substringAfter(':') ?: return
            playbackFor(id)?.let { (speed, vol) -> controller?.let { it.playbackParameters = PlaybackParameters(PlaybackRules.clampSpeed(speed)); it.volume = vol } }
        }
        override fun onEvents(player: Player, events: Player.Events) { sync(); if (!player.isPlaying) saveResume() }
        override fun onPlayerError(error: PlaybackException) {
            val st = current
            if (st != null && ui.mediaId == "radio:${st.id}" && urlIndex + 1 < st.urls.size) {
                urlIndex++
                AppLog.w("radio", "${st.id}: ${error.errorCodeName}, trying backup #$urlIndex")
                startRadio()
            } else {
                AppLog.e("player", "${ui.mediaId}: ${error.errorCodeName}")
                ui = ui.copy(state = PlayState.ERROR, error = if (error.message?.contains("yt_blocked") == true) "YT_BLOCKED" else error.errorCodeName)
            }
        }
    }

    init {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get(); controller = c
                c.addListener(listener); sync()
                whenReady?.invoke(); whenReady = null
            } catch (e: Exception) { AppLog.e("player", "cannot connect to the playback service: ${e.message}") }
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun withController(block: (MediaController) -> Unit) { val c = controller; if (c != null) block(c) else whenReady = { controller?.let(block) } }

    // ---- radio
    fun playStation(st: RadioStation) { current = st; urlIndex = 0; startRadio() }

    private fun startRadio() {
        val st = current ?: return
        withController { c ->
            val item = MediaItem.Builder().setMediaId("radio:${st.id}").setUri(st.urls[urlIndex])
                .setMediaMetadata(MediaMetadata.Builder().setTitle(st.name(prefs.lang)).setArtist(ctx.getString(R.string.radio_artist)).setIsPlayable(true).build()).build()
            c.setMediaItem(item); c.prepare(); c.play()
            AppLog.i("radio", "play ${st.id} (url #$urlIndex)")
            prefs.resume = ResumeSnapshot("radio", st.id, savedAtMs = System.currentTimeMillis()).encode()
            ui = PlayerUi(mediaId = item.mediaId, title = st.name(prefs.lang), state = PlayState.BUFFERING)
        }
    }

    // ---- songs
    /** Plays [tracks] as the queue, starting at [start]. */
    class QueueItem(val index: Int, val title: String, val current: Boolean, val mediaId: String = "", val artist: String = "")

    /** The songs in the play queue, in order (read from the media session; call again after every change). */
    fun queue(): List<QueueItem> {
        val c = controller ?: return emptyList()
        return (0 until c.mediaItemCount).map { QueueItem(it, c.getMediaItemAt(it).mediaMetadata.title?.toString().orEmpty(), it == c.currentMediaItemIndex, c.getMediaItemAt(it).mediaId, c.getMediaItemAt(it).mediaMetadata.artist?.toString().orEmpty()) }
    }
    fun moveInQueue(index: Int, delta: Int) { val c = controller ?: return; com.ohadsam.osmusic.core.queue.QueueRules.moveTarget(index, delta, c.mediaItemCount)?.let { c.moveMediaItem(index, it) } }
    fun removeFromQueue(index: Int) { controller?.let { if (it.mediaItemCount > 1 && index != it.currentMediaItemIndex) it.removeMediaItem(index) } }
    /** Swaps the queued song at [index] for [t] (the playing one stays). */
    fun replaceInQueue(index: Int, t: Track) { controller?.let { if (index != it.currentMediaItemIndex && index in 0 until it.mediaItemCount) it.replaceMediaItem(index, toItem(t)) } }
    /** Clears the songs that come after the playing one, from [from] on (or all of them when null); returns how many were removed. */
    fun clearUpcoming(from: Int? = null): Int {
        val c = controller ?: return 0
        val r = com.ohadsam.osmusic.core.queue.QueueRules.clearRange(c.mediaItemCount, c.currentMediaItemIndex, from) ?: return 0
        c.removeMediaItems(r.first, r.last + 1); return r.last - r.first + 1
    }
    fun jumpInQueue(index: Int) { controller?.let { it.seekTo(index, 0); it.play() } }

    /** "Play next": the song goes right after the one playing (or starts, when nothing is playing). */
    fun playNext(t: Track) {
        withController { c ->
            if (c.mediaItemCount == 0) { c.setMediaItems(listOf(toItem(t))); c.prepare(); c.play() }
            else c.addMediaItem(c.currentMediaItemIndex + 1, toItem(t))
        }
    }

    fun playTracks(tracks: List<Track>, start: Int, positionMs: Long = 0) {
        if (tracks.isEmpty()) return
        current = null
        withController { c ->
            val items = tracks.map(::toItem)
            c.setMediaItems(items, start.coerceIn(0, items.lastIndex), positionMs); c.prepare(); c.play()
            val t = tracks[start.coerceIn(0, tracks.lastIndex)]
            AppLog.i("player", "play song ${t.id} (queue ${tracks.size})")
            ui = PlayerUi(mediaId = t.mediaId, title = t.title, artist = t.artist, state = PlayState.BUFFERING, speed = c.playbackParameters.speed)
            saveResume()
        }
    }

    fun addToQueue(t: Track) = withController { c ->
        if (c.mediaItemCount == 0 || !ui.isSong) playTracks(listOf(t), 0) else c.addMediaItem(toItem(t))
    }

    /** A local copy (phone file or saved download) plays from the file; a YouTube song points at its page and is resolved when loaded. */
    private fun toItem(t: Track) = trackItem(t)

    // ---- transport
    fun toggle() {
        val c = controller ?: return
        when {
            c.isPlaying || c.playWhenReady && c.playbackState == Player.STATE_BUFFERING -> c.pause()
            ui.state == PlayState.ERROR || c.playbackState == Player.STATE_IDLE -> {
                if (ui.isSong) { c.prepare(); c.play() } else { urlIndex = 0; if (current == null) current = stations.firstOrNull { "radio:${it.id}" == ui.mediaId }; startRadio() }
            }
            else -> c.play()
        }
    }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPreviousMediaItem() }
    fun seekBy(deltaMs: Long) = controller?.let { it.seekTo(PlaybackRules.seekBy(it.currentPosition, deltaMs, it.duration.coerceAtLeast(0))) }
    fun seekTo(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)) }
    /** When the bedtime timer ends (0 = off); the service does the work, so it keeps running with the app closed. The last plan is remembered for the dialog. */
    var sleepEndAt by mutableStateOf(0L)
        private set
    private val sleepPrefs get() = ctx.getSharedPreferences("sleep", Context.MODE_PRIVATE)
    fun sleepPlan(): SleepPlan = sleepPrefs.let { SleepPlan(it.getInt("min", 30), it.getInt("fade", 10), it.getInt("floor", 0), it.getBoolean("stop", true)).sane() }
    fun startSleep(plan: SleepPlan) {
        val p = plan.sane()
        sleepPrefs.edit().putInt("min", p.minutes).putInt("fade", p.fadeMinutes).putInt("floor", p.floorPct).putBoolean("stop", p.stopAtEnd).apply()
        sleepEndAt = System.currentTimeMillis() + p.minutes * 60_000L
        controller?.sendCustomCommand(SessionCommand(NotifCommands.SLEEP, Bundle.EMPTY), Bundle().apply { putInt("min", p.minutes); putInt("fade", p.fadeMinutes); putInt("floor", p.floorPct); putBoolean("stop", p.stopAtEnd) })
    }
    /** "Until the song ends" (song) or "until the list ends": "" when neither is waiting. */
    var sleepMode by mutableStateOf("")
        private set
    fun sleepAtEnd(song: Boolean) {
        sleepEndAt = 0L; sleepMode = if (song) "song" else "list"
        controller?.sendCustomCommand(SessionCommand(NotifCommands.SLEEP, Bundle.EMPTY), Bundle().apply { putString("mode", sleepMode) })
    }
    fun cancelSleep() {
        if (sleepMode.isNotEmpty()) controller?.sendCustomCommand(SessionCommand(NotifCommands.SLEEP, Bundle.EMPTY), Bundle().apply { putString("mode", "off") })
        sleepMode = ""
        sleepEndAt = 0L
        controller?.sendCustomCommand(SessionCommand(NotifCommands.SLEEP, Bundle.EMPTY), Bundle().apply { putInt("min", 0) })
    }
    /** Turns the picture of the current YouTube song on or off (off = audio only again). */
    fun setVideo(on: Boolean) { controller?.sendCustomCommand(SessionCommand(NotifCommands.VIDEO, Bundle.EMPTY), Bundle().apply { putBoolean("on", on) }) }
    fun setVideoSurface(v: android.view.SurfaceView?) { val c = controller ?: return; if (v != null) c.setVideoSurfaceView(v) else c.clearVideoSurface() }
    fun cycleSpeed() { controller?.let { val s = PlaybackRules.nextSpeed(it.playbackParameters.speed); it.playbackParameters = PlaybackParameters(PlaybackRules.clampSpeed(s)); sync() } }
    /** Sets speed and volume now (used when a song's own settings change while it plays). */
    fun setSpeedVolume(speed: Float, vol: Float) { controller?.let { it.playbackParameters = PlaybackParameters(PlaybackRules.clampSpeed(speed)); it.volume = vol.coerceIn(0f, 1f); sync() } }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled; sync() } }
    fun cycleRepeat() { controller?.let { it.repeatMode = when (it.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF }; sync() } }
    var volume: Float
        get() = controller?.volume ?: 1f
        set(v) { controller?.volume = v.coerceIn(0f, 1f) }
    fun positionMs() = controller?.currentPosition ?: 0L
    fun durationMs() = controller?.duration?.takeIf { it > 0 } ?: 0L

    fun stop() { saveResume(); controller?.run { stop(); clearMediaItems() }; ui = PlayerUi() }

    fun release() { saveResume(); controller?.removeListener(listener); future?.let { MediaController.releaseFuture(it) }; controller = null }

    private fun saveResume() {
        val c = controller ?: return
        val id = ui.songId ?: return
        if (c.mediaItemCount == 0) return
        prefs.resume = ResumeSnapshot(if (ui.isDevice) "library" else "youtube", id, c.currentPosition.coerceAtLeast(0), c.playbackParameters.speed, System.currentTimeMillis()).encode()
        prefs.resumeTitle = ui.title; prefs.resumeArtist = ui.artist
    }

    private fun stationOf(mediaId: String?): RadioStation? = stations.firstOrNull { "radio:${it.id}" == mediaId }

    /** Rebuilds [ui] from the real player state (also when the app reconnects to a service that is already playing). */
    private fun sync() {
        val c = controller ?: return
        val id = c.currentMediaItem?.mediaId
        if (id == null) { if (ui.state != PlayState.ERROR) ui = PlayerUi(); return }
        if (sleepMode == "song" && !c.playWhenReady) sleepMode = "" // the song ended and the music paused: the timer did its job
        val st = stationOf(id)
        if (st != null && current == null) current = st
        val md = c.mediaMetadata
        val live = md.title?.toString().orEmpty()
        val name = st?.name(prefs.lang) ?: live
        val state = when {
            c.playbackState == Player.STATE_BUFFERING && c.playWhenReady -> PlayState.BUFFERING
            c.isPlaying -> PlayState.PLAYING
            c.playbackState == Player.STATE_IDLE && ui.state == PlayState.ERROR -> PlayState.ERROR
            else -> PlayState.PAUSED
        }
        val radioTag = ctx.getString(R.string.radio_artist)
        val fromStream = if (st != null && prefs.radioInfo) com.ohadsam.osmusic.core.radio.RadioNow.parse(live, md.artist?.toString()?.takeIf { it != radioTag }, name) else null
        val site = extra?.takeIf { st != null && prefs.radioInfo && extraFor == st.id }
        val now = fromStream ?: site?.song
        watchFallback(st?.id.takeIf { prefs.radioInfo }, state == PlayState.PLAYING || state == PlayState.BUFFERING)
        ui = PlayerUi(
            mediaId = id, title = name, nowPlaying = now?.line.orEmpty(), state = state,
            error = if (state == PlayState.ERROR) ui.error else null, artist = if (st == null) md.artist?.toString().orEmpty() else "",
            speed = c.playbackParameters.speed, shuffle = c.shuffleModeEnabled,
            repeat = when (c.repeatMode) { Player.REPEAT_MODE_ALL -> 1; Player.REPEAT_MODE_ONE -> 2; else -> 0 },
            hasNext = c.hasNextMediaItem(), hasPrevious = c.hasPreviousMediaItem(),
            liveArtist = now?.artist.orEmpty(), liveSong = now?.song.orEmpty(), liveProgram = site?.program.orEmpty(), radioInfo = prefs.radioInfo,
        )
    }
}

/** A song as a player item (also used by the library widget). */
fun trackItem(t: Track) = MediaItem.Builder().setMediaId(t.mediaId).setUri(t.fileUri ?: YouTubeLink.watchUrl(t.id))
    .setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).setIsPlayable(true)
        .also { b -> if (t.fileUri == null) b.setArtworkUri(android.net.Uri.parse("https://i.ytimg.com/vi/${t.id}/mqdefault.jpg")) } // the notification and lock screen show the song's picture
        .build()).build()
