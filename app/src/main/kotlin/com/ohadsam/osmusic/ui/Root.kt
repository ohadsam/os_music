package com.ohadsam.osmusic.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.update.UpdateMath
import com.ohadsam.osmusic.core.queue.PlaybackRules
import com.ohadsam.osmusic.core.share.ShareText
import com.ohadsam.osmusic.core.youtube.SearchSort
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.YouTubeLink
import com.ohadsam.osmusic.library.LibraryStore
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.player.PlayState
import com.ohadsam.osmusic.youtube.YouTube
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.ohadsam.osmusic.player.PlayerController
import com.ohadsam.osmusic.update.Updater

private enum class Sub { Radio, Logs, YouTube, Now, Library }

private fun copyText(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("OS Music", text))
    Toast.makeText(ctx, R.string.logs_copied, Toast.LENGTH_SHORT).show()
}

private enum class Tab(val label: Int, val glyph: String) {
    Home(R.string.nav_home, "⌂"), Settings(R.string.nav_settings, "⚙"), Guide(R.string.nav_guide, "?"), About(R.string.nav_about, "i")
}

/** Bottom navigation (+ radio and logs sub-screens, the mini player, keep-screen-on) + the daily automatic update check + the one-time What's New after an update. */
@Composable
fun AppRoot(prefs: Prefs, library: LibraryStore, player: PlayerController, stations: List<RadioStation>, onPickFiles: () -> Unit, permissions: List<PermRow>, onThemeChange: (String) -> Unit, onLanguageChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val updater = remember { Updater(ctx) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var sub by rememberSaveable { mutableStateOf<Sub?>(null) }
    var logLevel by remember { mutableStateOf(Level.DEBUG) }
    var logQuery by remember { mutableStateOf("") }
    var logTick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var libView by rememberSaveable { mutableStateOf("recent") }
    var libQuery by rememberSaveable { mutableStateOf("") }
    var libTags by rememberSaveable { mutableStateOf("") }          // tag ids joined by ","
    var libMatchAll by rememberSaveable { mutableStateOf(true) }
    var tagsDialog by rememberSaveable { mutableStateOf(false) }
    var songDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var foldersDialog by rememberSaveable { mutableStateOf(false) }
    var ytQuery by rememberSaveable { mutableStateOf("") }
    var ytSort by rememberSaveable { mutableStateOf(SearchSort.RELEVANCE.name) }
    var ytNarrow by rememberSaveable { mutableStateOf("") }
    var trackMenu by remember { mutableStateOf<Track?>(null) }
    var ytResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var ytLoading by remember { mutableStateOf(false) }
    var ytMessage by remember { mutableStateOf<Int?>(null) }
    val search = {
        val q = ytQuery.trim()
        if (q.isNotEmpty() && !ytLoading) {
            ytLoading = true; ytMessage = null
            scope.launch {
                val r = withContext(Dispatchers.IO) {
                    runCatching {
                        val id = if (YouTubeLink.looksLikeLink(q)) YouTubeLink.videoId(q) else null
                        if (YouTubeLink.looksLikeLink(q) && id == null) emptyList() else if (id != null) listOf(YouTube.trackInfo(id)) else YouTube.search(q)
                    }.onFailure { AppLog.e("youtube", "search failed: ${it.javaClass.simpleName}: ${it.message}") }
                }
                ytLoading = false
                ytResults = r.getOrDefault(emptyList()); ytNarrow = ""
                ytMessage = if (r.isFailure) R.string.yt_failed else if (ytResults.isEmpty()) R.string.yt_none else null
            }
        }
    }
    var pending by remember { mutableStateOf<Updater.Check.Available?>(null) }
    var showWhatsNew by remember { mutableStateOf(prefs.lastSeenVersion.isNotEmpty() && prefs.lastSeenVersion != BuildConfig.VERSION_NAME) }

    LaunchedEffect(Unit) {
        if (prefs.lastSeenVersion.isEmpty()) prefs.lastSeenVersion = BuildConfig.VERSION_NAME // fresh install: nothing "new" to show
        if (prefs.autoUpdateCheck && UpdateMath.checkDue(prefs.lastUpdateCheck, System.currentTimeMillis())) {
            val r = updater.check()
            prefs.lastUpdateCheck = System.currentTimeMillis()
            if (r is Updater.Check.Available) pending = r
        }
    }
    BackHandler(enabled = sub != null || tab != Tab.Home) { if (sub != null) sub = null else tab = Tab.Home }
    // Optional: keep the screen on only while something plays.
    val view = LocalView.current
    val ui = player.ui
    // Songs in the library remember their own speed and volume; the player asks here when a song starts.
    SideEffect { player.playbackFor = { id -> library.lib.song(id)?.let { it.speed to it.volume } } }
    val persistPlayback = { ui.songId?.let { id -> if (library.lib.contains(id)) library.update { it.setPlayback(id, player.ui.speed, player.volume) } }; Unit }
    SideEffect { view.keepScreenOn = prefs.keepScreenOn && ui.isPlaying }
    val resume = remember(prefs.resume, ui.active) { ResumeSnapshot.decode(prefs.resume)?.takeIf { it.shouldOffer(System.currentTimeMillis()) && it.source in setOf("radio", "youtube", "library") } }
    val resumeStation = resume?.takeIf { it.source == "radio" }?.let { r -> stations.firstOrNull { it.id == r.id } }
    val resumeLabel = when {
        ui.active -> null
        resumeStation != null -> resumeStation.name(prefs.lang)
        resume != null && resume.source != "radio" && library.lib.song(resume.id) != null -> library.lib.song(resume.id)!!.title
        resume?.source == "youtube" && prefs.resumeTitle.isNotEmpty() -> prefs.resumeTitle
        else -> null
    }
    var pos by remember { mutableStateOf(0L to 0L) }
    LaunchedEffect(sub, ui.mediaId) { while (sub == Sub.Now) { pos = player.positionMs() to player.durationMs(); delay(500) } }
    // A play counts once per song start (not on every pause/resume).
    var counted by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ui.songId, ui.state) {
        val id = ui.songId
        if (id != null && ui.state == PlayState.PLAYING && id != counted) { counted = id; library.update { it.recordPlay(id, System.currentTimeMillis()) } }
        if (id == null) counted = null
    }
    val saveCurrent = {
        val id = ui.videoId // only YouTube songs can be saved; phone files are already in the library
        if (id != null) library.update { if (it.contains(id)) it.remove(id) else it.add(Track(id, ui.title, ui.artist, pos.second / 1000), System.currentTimeMillis()) }
    }
    val openYt = { ui.videoId?.let { openOnYouTube(ctx, it) }; Unit }
    val shareSong = { shareChooser(ctx, ShareText.song(1, ui.title, ui.videoId?.let { YouTubeLink.watchUrl(it) } ?: "")) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
          Column {
            if (ui.active) MiniPlayer(ui, onToggle = player::toggle, onStop = player::stop, onOpen = { sub = Sub.Now })
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t; sub = null }, icon = { Text(t.glyph) }, label = { Text(stringResource(t.label)) })
                }
            }
          }
        },
    ) { pad ->
        Box(Modifier.padding(pad).statusBarsPadding()) {
            when {
                sub == Sub.YouTube -> YouTubeScreen(ytQuery, { ytQuery = it }, ytResults, ytLoading, ytMessage, ui, savedIds = library.lib.songs.map { it.videoId }.toSet(),
                    sort = SearchSort.valueOf(ytSort), onSort = { ytSort = it.name }, narrow = ytNarrow, onNarrow = { ytNarrow = it }, onSearch = search,
                    onPlay = { list, i -> player.playTracks(list, i); sub = Sub.Now }, onMenu = { trackMenu = it }, onBack = { sub = null })
                sub == Sub.Library -> LibraryScreen(library.lib, LibraryFilter(libView, libQuery, libTags.split(',').filter { it.isNotEmpty() }.toSet(), libMatchAll), System.currentTimeMillis(), ui.songId, prefs.lang,
                    LibraryActions(
                        onFilter = { f -> libView = f.viewKey; libQuery = f.query; libTags = f.tags.joinToString(","); libMatchAll = f.matchAll },
                        onPlay = { list, i -> player.playTracks(list.map { it.toTrack() }, i); sub = Sub.Now },
                        onFavorite = { s -> library.update { it.toggleFavorite(s.videoId) } }, onMenu = { songDialog = it.videoId },
                        onFolders = { foldersDialog = true }, onTags = { tagsDialog = true }, onImport = onPickFiles, onBack = { sub = null }))
                sub == Sub.Now -> NowPlayingScreen(ui, pos.first, pos.second, player.volume, saved = ui.songId?.let { library.lib.contains(it) } == true,
                    PlayerActions(player::toggle, player::next, player::previous, { player.seekBy(-PlaybackRules.BACK_MS) }, { player.seekBy(PlaybackRules.FORWARD_MS) },
                        player::seekTo, { player.cycleSpeed(); persistPlayback() }, player::toggleShuffle, player::cycleRepeat, { player.volume = it }, openYt, shareSong, { player.stop(); sub = null }, saveCurrent, volumeDone = { persistPlayback() }), onBack = { sub = null },
                    stage = { PlayerStage(if (prefs.dancer == "auto") Dancers.forSong(ui.mediaId) else prefs.dancer, prefs.visualizer, ui.state == PlayState.PLAYING) })
                sub == Sub.Radio -> RadioScreen(stations, prefs.lang, ui, onPlay = player::playStation, onBack = { sub = null })
                sub == Sub.Logs -> {
                    val entries = remember(logLevel, logQuery, logTick) { AppLog.snapshot(logLevel, logQuery) }
                    LogsScreen(entries, logLevel, logQuery, { logLevel = it }, { logQuery = it },
                        onCopy = { copyText(ctx, AppLog.exportText()) },
                        onShare = { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, AppLog.exportText()), null)) },
                        onClear = { AppLog.clear(); logTick++ }, onBack = { sub = null })
                }
                else -> when (tab) {
                Tab.Home -> HomeScreen(pending?.let { ctx.getString(R.string.update_banner, it.version) }, onUpdate = { tab = Tab.Settings },
                    resumeLabel = resumeLabel,
                    onResume = {
                        if (resumeStation != null) player.playStation(resumeStation)
                        else if (resume != null) player.playTracks(listOf(library.lib.song(resume.id)?.toTrack() ?: Track(resume.id, prefs.resumeTitle, prefs.resumeArtist, 0)), 0, resume.positionMs)
                    }, onRadio = { sub = Sub.Radio }, onYouTube = { sub = Sub.YouTube }, onLibrary = { sub = Sub.Library })
                Tab.Settings -> SettingsScreen(prefs, updater, pending, permissions, onLanguageChange, onThemeChange, onOpenLogs = { sub = Sub.Logs })
                Tab.Guide -> GuideScreen()
                Tab.About -> AboutScreen()
                }
            }
        }
    }
    trackMenu?.let { t ->
        TrackMenuDialog(t, inLibrary = library.lib.contains(t.id), folders = library.lib.folders,
            onPlay = { player.playTracks(listOf(t), 0); sub = Sub.Now }, onQueue = { player.addToQueue(t) },
            onSave = { f -> library.update { l -> l.add(t, System.currentTimeMillis()).let { if (f != null) it.move(t.id, f) else it } } },
            onMore = { library.update { it.add(t, System.currentTimeMillis()) }; songDialog = t.id },
            onShare = { shareChooser(ctx, ShareText.song(1, t.title, YouTubeLink.watchUrl(t.id))) }, onOpenYt = { openOnYouTube(ctx, t.id) }, onClose = { trackMenu = null })
    }
    songDialog?.let { vid ->
        val song = library.lib.song(vid)
        if (song == null) songDialog = null else SongDialog(song, library.lib.folders, library.lib.tagDefs, prefs.lang, onTagToggle = { t, on -> library.update { if (on) it.addSongTag(vid, t) else it.removeSongTag(vid, t) } },
            onRename = { n -> library.update { it.rename(vid, n) } }, onRestore = { library.update { it.restoreName(vid) } },
            onMove = { f -> library.update { it.move(vid, f) } }, onOpenYt = { openOnYouTube(ctx, vid) },
            onShare = { shareChooser(ctx, ShareText.song(1, song.title, if (song.device) "" else YouTubeLink.watchUrl(vid))) },
            onRemove = { library.update { it.remove(vid) }; songDialog = null }, onClose = { songDialog = null },
            onPlayback = { s, v -> library.update { it.setPlayback(vid, s, v) }; if (ui.songId == vid) { player.setSpeedVolume(s, v) } })
    }
    if (tagsDialog) TagsDialog(library.lib, prefs.lang,
        onAdd = { he, en -> library.update { it.addTag(library.newFolderId(), he, en) } }, onEdit = { id, he, en -> library.update { it.editTag(id, he, en) } },
        onHide = { id, h -> library.update { it.hideTag(id, h) } }, onMerge = { f, i -> library.update { it.mergeTags(f, i) }; libTags = libTags.split(',').filter { it != f }.joinToString(",") },
        onDelete = { id -> library.update { it.deleteTag(id) }; libTags = libTags.split(',').filter { it != id }.joinToString(",") },
        onReset = { library.update { it.resetTags() } }, onClose = { tagsDialog = false })
    if (foldersDialog) FoldersDialog(library.lib,
        onAdd = { n -> library.update { it.addFolder(library.newFolderId(), n) } }, onRename = { id, n -> library.update { it.renameFolder(id, n) } },
        onDelete = { id -> if (libView == "f:$id") libView = "recent"; library.update { it.deleteFolder(id) } },
        onDefault = { id -> library.update { it.setDefaultFolder(id) } }, onLearn = { on -> library.update { it.setLearn(on) } }, onClose = { foldersDialog = false })
    if (showWhatsNew) {
        AlertDialog(
            onDismissRequest = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME },
            title = { Text(stringResource(R.string.whatsnew_title, BuildConfig.VERSION_NAME)) },
            text = { Text(stringResource(R.string.whatsnew_body)) },
            confirmButton = { TextButton(onClick = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
        )
    }
}
