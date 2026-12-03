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
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.log.AppLog

/** The UI's handle on the playback service: connects a MediaController, exposes [ui] as Compose state, tries a station's backup URLs on errors, saves "where I was". */
class PlayerController(private val ctx: Context, private val prefs: Prefs, private val stations: List<RadioStation>) {
    var ui by mutableStateOf(PlayerUi())
        private set

    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var current: RadioStation? = null
    private var urlIndex = 0
    private var onReady: (() -> Unit)? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync()
        override fun onPlayerError(error: PlaybackException) {
            val st = current
            if (st != null && urlIndex + 1 < st.urls.size) {
                urlIndex++
                AppLog.w("radio", "${st.id}: ${error.errorCodeName}, trying backup #$urlIndex")
                start()
            } else {
                AppLog.e("radio", "${st?.id}: ${error.errorCodeName}")
                ui = ui.copy(state = PlayState.ERROR, error = error.errorCodeName)
            }
        }
    }

    init {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).buildAsync()
        future = f
        f.addListener({
            try {
                val c = f.get()
                controller = c
                c.addListener(listener)
                sync()
                onReady?.invoke(); onReady = null
            } catch (e: Exception) {
                AppLog.e("player", "cannot connect to the playback service: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    fun playStation(st: RadioStation) {
        current = st; urlIndex = 0
        start()
    }

    private fun start() {
        val st = current ?: return
        val c = controller
        if (c == null) { onReady = { start() }; return }
        val item = MediaItem.Builder()
            .setMediaId("radio:${st.id}")
            .setUri(st.urls[urlIndex])
            .setMediaMetadata(MediaMetadata.Builder().setTitle(st.name(prefs.lang)).setArtist(ctx.getString(R.string.radio_artist)).setIsPlayable(true).build())
            .build()
        c.setMediaItem(item); c.prepare(); c.play()
        AppLog.i("radio", "play ${st.id} (url #$urlIndex)")
        prefs.resume = ResumeSnapshot("radio", st.id, savedAtMs = System.currentTimeMillis()).encode()
        ui = PlayerUi(mediaId = item.mediaId, title = st.name(prefs.lang), state = PlayState.BUFFERING)
    }

    fun toggle() {
        val c = controller ?: return
        when {
            c.isPlaying || c.playWhenReady && c.playbackState == Player.STATE_BUFFERING -> c.pause()
            c.playbackState == Player.STATE_IDLE || ui.state == PlayState.ERROR -> { urlIndex = 0; if (current == null) current = stationOf(ui.mediaId); start() }
            else -> c.play()
        }
    }

    fun stop() {
        controller?.run { stop(); clearMediaItems() }
        ui = PlayerUi()
    }

    fun release() {
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        controller = null
    }

    private fun stationOf(mediaId: String?): RadioStation? = stations.firstOrNull { "radio:${it.id}" == mediaId }

    /** Rebuilds [ui] from the real player state (also when the app reconnects to a service that is already playing). */
    private fun sync() {
        val c = controller ?: return
        val id = c.currentMediaItem?.mediaId
        if (id == null) { if (ui.state != PlayState.ERROR) ui = PlayerUi(); return }
        val st = stationOf(id)
        if (current == null) current = st
        val name = st?.name(prefs.lang) ?: c.mediaMetadata.title?.toString().orEmpty()
        val meta = c.mediaMetadata.title?.toString().orEmpty()
        val state = when {
            c.playbackState == Player.STATE_BUFFERING && c.playWhenReady -> PlayState.BUFFERING
            c.isPlaying -> PlayState.PLAYING
            c.playbackState == Player.STATE_IDLE && ui.state == PlayState.ERROR -> PlayState.ERROR
            else -> PlayState.PAUSED
        }
        ui = PlayerUi(mediaId = id, title = name, nowPlaying = if (meta != name) meta else "", state = state, error = if (state == PlayState.ERROR) ui.error else null)
    }
}
