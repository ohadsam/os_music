package com.ohadsam.osmusic.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.youtube.YouTube
import java.io.IOException

/** Owns the ExoPlayer and the media session in a foreground service, so music keeps playing with the screen off and the app closed. */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        // A song's item points at its YouTube page; the real audio link is looked up only when ExoPlayer is about to load it (and cached).
        val resolver = ResolvingDataSource.Resolver { spec: DataSpec ->
            val host = spec.uri.host.orEmpty()
            val id = spec.uri.getQueryParameter("v")
            if ((host == "www.youtube.com" || host == "youtube.com") && id != null) {
                try { spec.withUri(Uri.parse(YouTube.audioUrl(id))) }
                catch (e: Exception) {
                    AppLog.e("youtube", "cannot resolve $id: ${e.javaClass.simpleName}: ${e.message}")
                    throw IOException(if (YouTube.isBlocked(e)) "yt_blocked" else "youtube resolve failed", e)
                }
            } else spec
        }
        val http = ResolvingDataSource.Factory(DefaultDataSource.Factory(this, DefaultHttpDataSource.Factory()), resolver)
        // The beat tap sits in the audio chain and only analyses while a visualiser is on screen.
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                DefaultAudioSink.Builder(context).setEnableFloatOutput(enableFloatOutput).setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(BeatTap())).build()
        }
        val player = ExoPlayer.Builder(this, renderers, DefaultMediaSourceFactory(this).setDataSourceFactory(http))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = AppLog.e("player", "error ${error.errorCodeName}: ${error.message}")
            override fun onIsPlayingChanged(isPlaying: Boolean) = AppLog.d("player", if (isPlaying) "playing" else "not playing")
            override fun onPlaybackStateChanged(state: Int) = AppLog.d("player", "state $state")
        })
        setMediaNotificationProvider(DefaultMediaNotificationProvider(this).apply { setSmallIcon(R.drawable.ic_notification) })
        session = MediaSession.Builder(this, player).build()
        AppLog.i("player", "service created")
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Swiping the app away keeps music playing; when nothing plays the service stops itself. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run { player.release(); release() }
        session = null
        AppLog.i("player", "service destroyed")
        super.onDestroy()
    }
}
