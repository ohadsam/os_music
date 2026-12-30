package com.ohadsam.osmusic.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import com.ohadsam.osmusic.core.playback.Transition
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
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import android.media.AudioManager
import android.os.Bundle
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.ohadsam.osmusic.core.auto.AutoBrowse
import com.ohadsam.osmusic.core.auto.AutoNode
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.radio.RadioStations
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.sleep.SleepPlan
import com.ohadsam.osmusic.core.sleep.SleepTimer
import com.ohadsam.osmusic.core.widget.WidgetSnapshot
import com.ohadsam.osmusic.widget.updatePlayerWidget
import com.ohadsam.osmusic.widget.updateWidgets
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.os.PowerManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.youtube.YouTube
import java.io.IOException

/** Owns the ExoPlayer and the media session in a foreground service, so music keeps playing with the screen off and the app closed. */
@OptIn(UnstableApi::class)
/**
 * The one playback service: the phone's player/notification AND, through the media library part, what Android Auto (or any car / media browser) shows: a short tree of
 * folders and songs ([AutoBrowse]) and voice search. Songs from the car are turned into the same items the app plays.
 */
class PlaybackService : MediaLibraryService() {
    private var session: MediaLibrarySession? = null
    private val io = com.google.common.util.concurrent.MoreExecutors.listeningDecorator(Executors.newCachedThreadPool())
    private var stations: List<RadioStation> = emptyList()
    @Volatile private var lastNodes: List<AutoNode> = emptyList() // the songs of the list the car showed last (folder or search): picking one there queues the list from it
    /** Only the system, the car (Android Auto) and Google's own apps may browse the library; any other app that binds to this service gets nothing. */
    private fun allowed(session: MediaSession, c: MediaSession.ControllerInfo) = c.isTrusted || session.isAutoCompanionController(c) || session.isMediaNotificationController(c) || c.packageName == packageName || c.packageName.startsWith("com.google.android.")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** Tells the home-screen widgets what plays (one small line in preferences, then a redraw only when it changed). */
    private fun pushWidget(p: Player, forceStopped: Boolean = false) {
        val item = p.currentMediaItem
        val radio = item?.mediaId?.startsWith("radio:") == true
        val live = p.mediaMetadata.title?.toString().orEmpty()
        val title = if (radio) item?.mediaMetadata?.title?.toString().orEmpty() else live
        val sub = if (radio && !Prefs(applicationContext).radioInfo) "" else if (radio) com.ohadsam.osmusic.core.radio.RadioNow.parse(live, p.mediaMetadata.artist?.toString()?.takeIf { it != item?.mediaMetadata?.artist?.toString() }, title)?.line.orEmpty() else p.mediaMetadata.artist?.toString().orEmpty()
        val playing = !forceStopped && (p.isPlaying || (p.playWhenReady && p.playbackState == Player.STATE_BUFFERING))
        val nextTitle = if (radio || !p.hasNextMediaItem()) "" else p.getMediaItemAt(p.nextMediaItemIndex).mediaMetadata.title?.toString().orEmpty()
        val line = WidgetSnapshot(item?.mediaId.orEmpty(), title, sub, playing, nextTitle).encode()
        val prefs = Prefs(this)
        if (prefs.widgetSnap != line) { prefs.widgetSnap = line; scope.launch { runCatching { updateWidgets(applicationContext) }.onFailure { AppLog.w("widget", "redraw failed: ${it.message}") } } }
    }

    private var dancing: Job? = null

    /** While music plays and the screen is on, the widget dancer steps to its next frame every [WidgetSnapshot.FRAME_MS]; nothing runs otherwise. */
    private fun syncDancing(p: Player) {
        if (p.isPlaying && dancing == null) dancing = scope.launch {
            val pm = getSystemService(PowerManager::class.java)
            while (true) { delay(WidgetSnapshot.FRAME_MS); if (pm?.isInteractive == true) runCatching { updatePlayerWidget(applicationContext) } }
        } else if (!p.isPlaying) { dancing?.cancel(); dancing = null }
    }

    override fun onCreate() {
        super.onCreate()
        // A song's item points at its YouTube page; the real audio link is looked up only when ExoPlayer is about to load it (and cached).
        val resolver = ResolvingDataSource.Resolver { spec: DataSpec ->
            val host = spec.uri.host.orEmpty()
            val id = spec.uri.getQueryParameter("v")
            if ((host == "www.youtube.com" || host == "youtube.com") && id != null) {
                try { spec.withUri(Uri.parse((if (videoWanted) YouTube.videoUrl(id) else null) ?: YouTube.audioUrl(id))) }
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
                    .setAudioProcessors(arrayOf(BeatTap(), GainTap())).build()
        }
        val player = ExoPlayer.Builder(this, renderers, DefaultMediaSourceFactory(this).setDataSourceFactory(http))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        player.setPreloadConfiguration(ExoPlayer.PreloadConfiguration(5_000_000L)) // the next song is looked up and buffered early: shorter gaps
        player.showVideo(false) // audio app: no picture unless the person asks
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = AppLog.e("player", "error ${error.errorCodeName}: ${error.message}")
            override fun onIsPlayingChanged(isPlaying: Boolean) { AppLog.d("player", if (isPlaying) "playing" else "not playing"); com.ohadsam.osmusic.integration.NowPlaying.notifyChanged(this@PlaybackService) }
            override fun onPlaybackStateChanged(state: Int) = AppLog.d("player", "state $state")
            override fun onEvents(player: Player, events: Player.Events) { pushWidget(player); syncDancing(player) }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { GainBus.leveler.reset() }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) (player as? ExoPlayer)?.pauseAtEndOfMediaItems = false }
        })
        scope.launch { // fade between songs and loudness levelling: refreshed ten times a second while music plays
            val prefs = Prefs(applicationContext)
            while (true) {
                if (!player.isPlaying) { delay(500); continue }
                val dur = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
                GainBus.fade = Transition.gain(player.currentPosition, dur, Transition.clean(prefs.fadeSec) * 1000L, player.hasNextMediaItem() || player.repeatMode != Player.REPEAT_MODE_OFF)
                GainBus.leveling = prefs.leveling; GainBus.levelGain = GainBus.leveler.gain()
                delay(100)
            }
        }
        setMediaNotificationProvider(AppNotificationProvider(this))
        stations = RadioStations.load(this)
        session = MediaLibrarySession.Builder(this, player, object : MediaLibrarySession.Callback {
            override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
                val cmds = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon().also { b -> NotifCommands.all.forEach { b.add(it) } }.build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session).setAvailableSessionCommands(cmds).build()
            }
            override fun onCustomCommand(session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    NotifCommands.CLOSE -> { session.player.stop(); session.player.clearMediaItems(); stopSelf() }
                    NotifCommands.VOL_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
                    NotifCommands.VOL_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
                    NotifCommands.VIDEO -> setVideo(session.player, args.getBoolean("on", false))
                    NotifCommands.SCHEDULED -> startScheduled(session.player, args.getInt("fade", 0), args.getInt("stop", 0))
                    NotifCommands.SLEEP -> if (args.getString("mode").orEmpty().isNotEmpty()) sleepAtEnd(session.player, args.getString("mode").orEmpty()) else setSleep(session.player, args.getInt("min", 0).takeIf { it > 0 }?.let { SleepPlan(it, args.getInt("fade", 1), args.getInt("floor", 0), args.getBoolean("stop", true)).sane() })
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            // ---- the car screen (Android Auto): a short browse tree, playing from it, and voice search
            override fun onGetLibraryRoot(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, params: LibraryParams?): ListenableFuture<LibraryResult<MediaItem>> =
                if (!allowed(session, browser)) Futures.immediateFuture(LibraryResult.ofError(LibraryResult.RESULT_ERROR_PERMISSION_DENIED)) else Futures.immediateFuture(LibraryResult.ofItem(folderItem(AutoBrowse.ROOT, "SoundLikeIt", ""), params))
            override fun onGetItem(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String): ListenableFuture<LibraryResult<MediaItem>> =
                io.submit(Callable {
                    if (!allowed(session, browser)) return@Callable LibraryResult.ofError<MediaItem>(LibraryResult.RESULT_ERROR_PERMISSION_DENIED)
                    val lib = readLibrary()
                    AutoBrowse.item(mediaId, lib, stations, hebrew())?.let { LibraryResult.ofItem(nodeItem(it, lib), null) } ?: LibraryResult.ofError<MediaItem>(LibraryResult.RESULT_ERROR_BAD_VALUE)
                })
            override fun onGetChildren(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, parentId: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
                io.submit(Callable {
                    if (!allowed(session, browser)) return@Callable LibraryResult.ofError<ImmutableList<MediaItem>>(LibraryResult.RESULT_ERROR_PERMISSION_DENIED)
                    val lib = readLibrary()
                    val nodes = AutoBrowse.children(parentId, lib, stations, hebrew())
                    if (nodes == null) LibraryResult.ofError<ImmutableList<MediaItem>>(LibraryResult.RESULT_ERROR_BAD_VALUE)
                    else { if (nodes.any { it.kind == AutoNode.Kind.SONG }) lastNodes = nodes.filter { it.kind == AutoNode.Kind.SONG }
                        LibraryResult.ofItemList(ImmutableList.copyOf(nodes.drop(page * pageSize).take(pageSize.coerceAtLeast(1)).map { nodeItem(it, lib) }), params) }
                })
            override fun onSearch(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, params: LibraryParams?): ListenableFuture<LibraryResult<Void>> {
                session.notifySearchResultChanged(browser, query, AutoBrowse.search(query, readLibrary()).size, params)
                return Futures.immediateFuture(LibraryResult.ofVoid())
            }
            override fun onGetSearchResult(session: MediaLibrarySession, browser: MediaSession.ControllerInfo, query: String, page: Int, pageSize: Int, params: LibraryParams?): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
                io.submit(Callable { if (!allowed(session, browser)) return@Callable LibraryResult.ofError<ImmutableList<MediaItem>>(LibraryResult.RESULT_ERROR_PERMISSION_DENIED); val lib = readLibrary(); val hits = AutoBrowse.search(query, lib); lastNodes = hits; LibraryResult.ofItemList(ImmutableList.copyOf(hits.map { nodeItem(it, lib) }), params) })
            /** Items from a browser carry only an id (or a voice query): fill in what ExoPlayer needs. A single song picked from a list queues the whole list from there. */
            override fun onSetMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long): ListenableFuture<MediaSession.MediaItemsWithStartPosition> =
                io.submit(Callable {
                    val lib = readLibrary()
                    val ready = mediaItems.mapNotNull { resolve(it, lib) }
                    val single = mediaItems.singleOrNull()
                    val list = if (single != null && single.localConfiguration == null && ready.size == 1 && (single.mediaId.startsWith("yt:") || single.mediaId.startsWith("file:"))) {
                        val siblings = lastNodes
                        val at = siblings.indexOfFirst { it.id == single.mediaId }
                        if (at >= 0) MediaSession.MediaItemsWithStartPosition(siblings.map { nodeItem(it, lib) }, at, startPositionMs) else null
                    } else null
                    list ?: MediaSession.MediaItemsWithStartPosition(ready, if (startIndex == C.INDEX_UNSET) C.INDEX_UNSET else startIndex.coerceIn(0, (ready.size - 1).coerceAtLeast(0)), startPositionMs)
                })
            override fun onAddMediaItems(mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: MutableList<MediaItem>): ListenableFuture<MutableList<MediaItem>> =
                io.submit(Callable { val lib = readLibrary(); mediaItems.mapNotNull { resolve(it, lib) }.toMutableList() })
        }).setCustomLayout(NotifCommands.layout(this)).build()
        // other apps of the owner (ClockWise's music banner) get the session token through a permission-guarded provider
        com.ohadsam.osmusic.integration.NowPlaying.token = runCatching { session?.sessionCompatToken?.token as? android.os.Parcelable }.getOrNull()
        com.ohadsam.osmusic.integration.NowPlaying.notifyChanged(this)
        AppLog.i("player", "service created")
    }

    /** The phone's music volume (also shows the system volume panel), the same one the hardware keys change. */
    private var sleepJob: Job? = null
    private var sleepNormal: Float? = null // the volume before the fade began

    /** Starts (minutes > 0) or cancels the bedtime timer: every half second the volume follows the smooth fade; at the end playback stops (volume restored) or keeps playing quietly. */
    private fun setSleep(p: Player, plan: SleepPlan?, baseVolume: Float? = null) {
        sleepJob?.cancel()
        sleepNormal?.let { p.volume = it }; sleepNormal = null // an unfinished fade is undone first
        if (plan == null) return
        val start = System.currentTimeMillis(); val base = baseVolume ?: p.volume
        sleepJob = scope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val g = SleepTimer.gain(now, start, plan)
                if (g < 1f) { if (sleepNormal == null) sleepNormal = base; p.volume = base * g }
                if (SleepTimer.finished(now, start, plan)) {
                    if (plan.stopAtEnd) { p.pause(); p.volume = base; sleepNormal = null }
                    break
                }
                delay(500)
            }
        }
    }

    /** "Until this song ends" or "until the list ends": the music stops by itself there (no fade; the player just pauses at the end of the song). */
    private fun sleepAtEnd(p: Player, mode: String) {
        setSleep(p, null)
        (p as? ExoPlayer)?.pauseAtEndOfMediaItems = mode == "song"
        if (mode == "list") p.repeatMode = Player.REPEAT_MODE_OFF // the list ends by itself when it does not repeat
    }

    @Volatile private var videoWanted = false

    /** Video on/off: the song is loaded again from the same place, as a muxed video (on) or audio only (off); the picture is only decoded while on. */
    private fun setVideo(p: Player, on: Boolean) {
        if (on == videoWanted) return
        videoWanted = on
        p.showVideo(on)
        val item = p.currentMediaItem ?: return
        if (item.mediaId.startsWith("yt:")) { val i = p.currentMediaItemIndex; val pos = p.currentPosition; val was = p.playWhenReady; p.replaceMediaItem(i, item); p.seekTo(i, pos); p.playWhenReady = was }
    }

    private var fadeInJob: Job? = null

    /** A scheduled play: the volume rises from silence over [fadeMin] minutes (smooth ease), and after [stopMin] minutes it stops with a gentle fade. */
    private fun startScheduled(p: Player, fadeMin: Int, stopMin: Int) {
        fadeInJob?.cancel()
        val base = p.volume.takeIf { it > 0.05f } ?: 1f
        if (fadeMin > 0) {
            val start = System.currentTimeMillis(); p.volume = 0f
            fadeInJob = scope.launch {
                while (true) {
                    val g = com.ohadsam.osmusic.core.schedule.ScheduleMath.fadeInGain(System.currentTimeMillis() - start, fadeMin)
                    p.volume = base * g
                    if (g >= 1f) break
                    delay(500)
                }
            }
        } else p.volume = base
        if (stopMin > 0) setSleep(p, SleepPlan(stopMin, minOf(5, stopMin), 0, true).sane(), base)
    }

    private fun adjustVolume(direction: Int) = getSystemService(AudioManager::class.java)?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = session

    private fun hebrew() = Prefs(applicationContext).lang == "he"
    private fun readLibrary(): Library = LibraryCodec.decode(runCatching { File(filesDir, "library.txt").takeIf { it.exists() }?.readText() }.getOrNull())

    private fun folderItem(id: String, title: String, sub: String) = MediaItem.Builder().setMediaId(id)
        .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(title).setSubtitle(sub).setIsBrowsable(true).setIsPlayable(false).setMediaType(androidx.media3.common.MediaMetadata.MEDIA_TYPE_FOLDER_MIXED).build()).build()

    /** One line of the car screen as a media item: a folder, a song (the same item the app plays) or a radio station. */
    private fun nodeItem(n: AutoNode, lib: Library): MediaItem = when (n.kind) {
        AutoNode.Kind.FOLDER -> folderItem(n.id, n.title, n.subtitle)
        AutoNode.Kind.RADIO -> radioItem(n.id.removePrefix("radio:")) ?: folderItem(n.id, n.title, n.subtitle)
        AutoNode.Kind.SONG -> lib.song(n.videoId)?.let { trackItem(it.toTrack()) } ?: trackItem(com.ohadsam.osmusic.core.youtube.Track(n.videoId, n.title, n.subtitle, 0))
    }

    private fun radioItem(id: String): MediaItem? = stations.firstOrNull { it.id == id }?.let { st ->
        MediaItem.Builder().setMediaId("radio:${st.id}").setUri(st.urls.first())
            .setMediaMetadata(androidx.media3.common.MediaMetadata.Builder().setTitle(st.name(Prefs(applicationContext).lang)).setArtist(getString(R.string.radio_artist)).setIsPlayable(true).setIsBrowsable(false).build()).build()
    }

    /** An id from a browser, or a voice query ("play X"), into something playable; null when it means nothing we have (a folder, an unknown id). */
    private fun resolve(item: MediaItem, lib: Library): MediaItem? {
        if (item.localConfiguration != null) return item                // the app's own items are complete already
        val id = item.mediaId
        val q = item.requestMetadata.searchQuery
        return when {
            id.startsWith("radio:") -> radioItem(id.removePrefix("radio:"))
            id.startsWith("yt:") || id.startsWith("file:") -> AutoBrowse.item(id, lib, stations, hebrew())?.let { nodeItem(it, lib) }
                ?: if (id.startsWith("yt:")) trackItem(com.ohadsam.osmusic.core.youtube.Track(id.removePrefix("yt:"), item.mediaMetadata.title?.toString().orEmpty().ifEmpty { id }, item.mediaMetadata.artist?.toString().orEmpty(), 0)) else null
            !q.isNullOrBlank() -> AutoBrowse.search(q, lib, 1).firstOrNull()?.let { nodeItem(it, lib) }
                ?: runCatching { YouTube.search(q).firstOrNull() }.getOrNull()?.let { trackItem(it) } // nothing saved matches: the best YouTube result
            else -> null
        }
    }

    /** Swiping the app away keeps music playing; when nothing plays the service stops itself. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.player?.let { pushWidget(it, forceStopped = true) }
        com.ohadsam.osmusic.integration.NowPlaying.token = null
        com.ohadsam.osmusic.integration.NowPlaying.notifyChanged(this)
        scope.cancel()
        session?.run { player.release(); release() }
        session = null
        AppLog.i("player", "service destroyed")
        super.onDestroy()
    }
}

/** Decode the picture only while it is wanted (saves battery and data in the audio-only default). */
private fun Player.showVideo(on: Boolean) { trackSelectionParameters = trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !on).build() }
