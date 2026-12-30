package com.ohadsam.osmusic.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.*
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongRepo
import com.ohadsam.osmusic.schedule.ScheduleStore
import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.update.UpdateMath
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.ohadsam.osmusic.core.library.Cleanup
import com.ohadsam.osmusic.core.dance.Crew
import com.ohadsam.osmusic.core.library.Mixes
import com.ohadsam.osmusic.core.library.MoodCard
import com.ohadsam.osmusic.core.dance.DanceStyle
import com.ohadsam.osmusic.core.library.Discover
import com.ohadsam.osmusic.core.playlist.PlaylistShare
import com.ohadsam.osmusic.files.Saves
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.View
import com.ohadsam.osmusic.core.nav.Crumb
import com.ohadsam.osmusic.core.nav.Trail
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.playlist.Surprise
import com.ohadsam.osmusic.core.search.Duplicates
import com.ohadsam.osmusic.core.search.GlobalAction
import com.ohadsam.osmusic.core.search.GlobalSearch
import com.ohadsam.osmusic.core.search.QuickList
import com.ohadsam.osmusic.core.search.SearchHistory
import com.ohadsam.osmusic.core.search.Versions
import com.ohadsam.osmusic.core.queue.PlaybackRules
import com.ohadsam.osmusic.core.share.ShareText
import com.ohadsam.osmusic.core.youtube.SearchSort
import com.ohadsam.osmusic.core.youtube.SearchRules
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText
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

private enum class Sub { History, Stats, Radio, Logs, YouTube, Now, Library, Playlists, Playlist, Search, Storage, Smart, Schedule, Driving, Kids, Dark, Feed, Sing, Import, Artist, Words, Editor, Remix, Studio, Video, Mix }

/** A song from search that we already have in another form: ask which one to play. */
private class DupAsk(val list: List<Track>, val index: Int, val have: SongEntry)

/** What the global search can open: id, name, and words in both languages. */
private val GACTIONS = listOf(
    Triple("radio", R.string.ga_radio, R.string.ga_radio_kw), Triple("youtube", R.string.ga_youtube, R.string.ga_youtube_kw), Triple("library", R.string.ga_library, R.string.ga_library_kw),
    Triple("playlists", R.string.ga_playlists, R.string.ga_playlists_kw), Triple("settings", R.string.ga_settings, R.string.ga_settings_kw), Triple("guide", R.string.ga_guide, R.string.ga_guide_kw),
    Triple("about", R.string.ga_about, R.string.ga_about_kw), Triple("logs", R.string.ga_logs, R.string.ga_logs_kw), Triple("surprise", R.string.ga_surprise, R.string.ga_surprise_kw),
    Triple("newlist", R.string.ga_newlist, R.string.ga_newlist_kw), Triple("tags", R.string.ga_tags, R.string.ga_tags_kw), Triple("folders", R.string.ga_folders, R.string.ga_folders_kw),
    Triple("clearhistory", R.string.ga_clearhistory, R.string.ga_clearhistory_kw), Triple("storage", R.string.ga_storage, R.string.ga_storage_kw),
)

private fun copyText(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SoundLikeIt", text))
    Toast.makeText(ctx, R.string.logs_copied, Toast.LENGTH_SHORT).show()
}

private enum class Tab(val label: Int, val glyph: String) {
    Home(R.string.nav_home, "⌂"), Settings(R.string.nav_settings, "⚙"), Guide(R.string.nav_guide, "?"), About(R.string.nav_about, "i")
}

/** Bottom navigation (+ radio and logs sub-screens, the mini player, keep-screen-on) + the daily automatic update check + the one-time What's New after an update. */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun AppRoot(prefs: Prefs, library: LibraryStore, player: PlayerController, stations: List<RadioStation>, onPickFiles: () -> Unit, permissions: List<PermRow>, onThemeChange: (String) -> Unit, onLanguageChange: (String) -> Unit, onBackup: () -> Unit = {}, onRestore: () -> Unit = {}, onMigrate: () -> Unit = {}, autoBackupLabel: String = "", autoBackupLast: Long = 0, onAutoBackupPick: () -> Unit = {}, onAutoBackupOff: () -> Unit = {}, incoming: String? = null, onIncomingHandled: () -> Unit = {}, onReceive: () -> Unit = {}, importFile: Pair<String, String>? = null, onImportHandled: () -> Unit = {}, onImportPick: () -> Unit = {}) {
    val ctx = LocalContext.current
    val updater = remember { Updater(ctx) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var sub by rememberSaveable { mutableStateOf<Sub?>(null) }
    var logLevel by remember { mutableStateOf(Level.DEBUG) }
    var logQuery by remember { mutableStateOf("") }
    var logTick by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    var trail by remember { mutableStateOf(Trail()) }
    var playlistId by rememberSaveable { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(SearchHistory.decode(prefs.searchHistory)) }
    val setHistory = { h: SearchHistory -> history = h; prefs.searchHistory = h.encode() }
    var lyricsOn by remember { mutableStateOf(prefs.syncedLyrics) }
    var lrc by remember { mutableStateOf<List<com.ohadsam.osmusic.core.lyrics.LrcLine>?>(null) }
    var lrcLoading by remember { mutableStateOf(false) }
    // The words screen: only the words of the song, from lrclib.net after the person agrees once (same switch as the synced lyrics).
    var wordsState by remember { mutableStateOf(if (prefs.syncedLyrics) WordsState.LOADING else WordsState.ASK) }
    var wordsText by remember { mutableStateOf("") }
    var wordsQuery by remember { mutableStateOf("") }
    // Karaoke version of a saved song: runs on the phone, cancellable, ends as a new song in the library.
    var karaokeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var karaoke by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var wordsGen by remember { mutableIntStateOf(0) }       // bumped to search again
    var wordsManual by remember { mutableStateOf<String?>(null) }
    var playLog by remember { mutableStateOf(com.ohadsam.osmusic.core.history.PlayLog.decode(prefs.playLog)) }
    val setPlayLog = { l: com.ohadsam.osmusic.core.history.PlayLog -> playLog = l; prefs.playLog = l.encode() }
    var ytSel by remember { mutableStateOf(Selection()) }
    var libSel by remember { mutableStateOf(Selection()) }
    var plSel by remember { mutableStateOf(Selection()) }
    var versionsOf by remember { mutableStateOf<Track?>(null) }
    var ytLocal by remember { mutableStateOf<List<SongEntry>?>(null) }
    var dupAsk by remember { mutableStateOf<DupAsk?>(null) }
    var bulk by remember { mutableStateOf<Pair<String, List<String>>?>(null) }   // kind to video ids (already in the library)
    var newListDialog by remember { mutableStateOf(false) }
    var tagListDialog by remember { mutableStateOf(false) }
    var clearHistoryAsk by remember { mutableStateOf(false) }
    var shareAsk by remember { mutableStateOf<String?>(null) }
    var gQuery by rememberSaveable { mutableStateOf("") }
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
    var ytSession by remember { mutableStateOf<YouTube.SearchSession?>(null) }
    var ytMore by remember { mutableStateOf(false) }
    var ytYear by rememberSaveable { mutableIntStateOf(0) }
    var ytDates by remember { mutableStateOf(false) }
    var ytPop by rememberSaveable { mutableStateOf(0L) }
    var popularFirst by remember { mutableStateOf(prefs.searchPopularFirst) }
    var videosFirst by remember { mutableStateOf(prefs.searchVideosFirst) }
    var ytMoreLoading by remember { mutableStateOf(false) }
    var ytDating by remember { mutableStateOf(false) }
    fun runSearch(force: Boolean, vOf: Track? = null, said: String? = null) {
        if (said != null) ytQuery = said
        val q = (said ?: ytQuery).trim()
        if (q.isEmpty() || ytLoading) return
        versionsOf = vOf
        // Before asking YouTube: do we already have it? (a typed search, not a pasted link)
        if (!force && !YouTubeLink.looksLikeLink(q)) {
            val have = Duplicates.findForQuery(library.lib, q)
            if (have.isNotEmpty()) { ytLocal = have; ytResults = emptyList(); ytMessage = null; return }
        }
        ytLocal = null
        setHistory(history.record(q, System.currentTimeMillis(), "yt"))
        ytLoading = true; ytMessage = null; ytSel = Selection()
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val id = if (YouTubeLink.looksLikeLink(q)) YouTubeLink.videoId(q) else null
                    if (YouTubeLink.looksLikeLink(q) && id == null) emptyList() else if (id != null) listOf(YouTube.trackInfo(id)) else YouTube.SearchSession(q, videosFirst).also { ytSession = it }.first()
                }.onFailure { AppLog.e("youtube", "search failed: ${it.javaClass.simpleName}: ${it.message}") }
            }
            ytLoading = false
            ytMore = ytSession != null && !YouTubeLink.looksLikeLink(q) // the "more" button stays after every search
            ytResults = r.getOrDefault(emptyList()).let { l -> if (vOf != null) Versions.others(l, vOf) else l }; ytNarrow = ""; ytYear = 0; ytPop = 0L; ytDates = false; if (popularFirst) ytSort = SearchSort.MOST_VIEWED.name
            ytMessage = if (r.isFailure) R.string.yt_failed else if (ytResults.isEmpty()) R.string.yt_none else null
        }
    }
    val search = { runSearch(false) }
    /** A YouTube link in the clipboard (checked when the app comes back to the screen, not on every redraw); null when there is none. */
    fun clipboardLink(): String? = runCatching { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim() }
        .getOrNull()?.takeIf { YouTubeLink.videoId(it) != null }
    /** "Paste a YouTube link": the copied link becomes the search, shown as one song with play, queue and the song menu. */
    fun pasteLink() {
        val link = clipboardLink()
        if (link == null) { Toast.makeText(ctx, R.string.yt_paste_none, Toast.LENGTH_SHORT).show(); return }
        ytQuery = link; runSearch(true)
    }
    /** "Show more results": the next page of songs and videos, added below (nothing repeated). */
    fun moreResults() {
        val s = ytSession ?: return
        if (ytMoreLoading) return
        ytMoreLoading = true
        scope.launch {
            val more = withContext(Dispatchers.IO) { runCatching { s.more() }.getOrDefault(emptyList()) }
            val vOf = versionsOf
            val added = SearchRules.fresh(ytResults, if (vOf != null) Versions.others(more, vOf) else more)
            ytResults = ytResults + added
            ytMoreLoading = false
            if (added.isEmpty()) Toast.makeText(ctx, if (s.hasMore) R.string.yt_none_new else R.string.yt_no_more, Toast.LENGTH_SHORT).show() // the button stays: pressing again keeps trying
        }
    }
    // Sorting by the year added needs the dates; music-song results come without one, so they are read from the video pages (a few at a time).
    LaunchedEffect(ytSort, ytResults.size, ytYear, ytDates, ytPop) {
        if (SearchSort.valueOf(ytSort) !in setOf(SearchSort.NEWEST, SearchSort.OLDEST, SearchSort.MOST_VIEWED) && ytYear == 0 && ytPop == 0L && !ytDates) return@LaunchedEffect
        val missing = ytResults.filter { it.uploadedMs <= 0 || it.views < 0 }.map { it.id }.take(60)
        if (missing.isEmpty()) return@LaunchedEffect
        ytDating = true
        try {
            missing.chunked(4).forEach { group ->
                val info = withContext(Dispatchers.IO) { group.map { id -> async { id to YouTube.details(id) } }.awaitAll() }.toMap()
                ytResults = ytResults.map { t -> info[t.id]?.let { (d, v) -> t.copy(uploadedMs = if (t.uploadedMs <= 0 && d > 0) d else t.uploadedMs, views = if (t.views < 0 && v >= 0) v else t.views) } ?: t }
            }
        } finally { ytDating = false }
    }
    var pending by remember { mutableStateOf<Updater.Check.Available?>(null) }
    var showWelcome by remember { mutableStateOf(prefs.lastSeenVersion.isEmpty() && !prefs.welcomed) } // read before the effect below marks the install as seen
    val holidayNow = if (prefs.holidayLook) com.ohadsam.osmusic.core.calendar.Holidays.current(java.time.LocalDateTime.now()) else null
    val holidayMix = remember(library.lib, holidayNow) { holidayNow?.let { Mixes.forHoliday(library.lib.songs, it) } }
    val dayMix = remember(library.lib) {
        MoodCard.of(library.lib.songs, java.time.LocalTime.now().hour)?.let { c ->
            c.songs to ctx.getString(when (c.part) {
                Mixes.Daypart.MORNING -> if (c.fromHistory) R.string.mix_morning else R.string.mood_morning
                Mixes.Daypart.AFTERNOON -> if (c.fromHistory) R.string.mix_afternoon else R.string.mood_afternoon
                Mixes.Daypart.EVENING -> if (c.fromHistory) R.string.mix_evening else R.string.mood_evening
                Mixes.Daypart.NIGHT -> if (c.fromHistory) R.string.mix_night else R.string.mood_night
            })
        }
    }
    val songOfDay = remember(library.lib) { Discover.songOfTheDay(library.lib.songs, java.time.LocalDate.now().toEpochDay()) }
    var showWhatsNew by remember { mutableStateOf(prefs.lastSeenVersion.isNotEmpty() && prefs.lastSeenVersion != BuildConfig.VERSION_NAME) }

    fun label(x: Sub, arg: String): String = when (x) {
        Sub.Radio -> ctx.getString(R.string.src_radio)
        Sub.YouTube -> ctx.getString(if (arg.startsWith("v:")) R.string.crumb_versions else R.string.src_youtube)
        Sub.Now -> ctx.getString(R.string.crumb_now); Sub.Library -> ctx.getString(R.string.src_library)
        Sub.Playlists -> ctx.getString(R.string.playlists_title); Sub.Playlist -> library.lib.playlist(arg)?.name ?: ctx.getString(R.string.playlists_title)
        Sub.Studio -> ctx.getString(R.string.studio_title); Sub.Search -> ctx.getString(R.string.crumb_search); Sub.Storage -> ctx.getString(R.string.crumb_storage); Sub.Smart -> ctx.getString(R.string.smart_title); Sub.Import -> ctx.getString(R.string.imp_title); Sub.Feed -> ctx.getString(R.string.feed_title); Sub.Sing -> ctx.getString(R.string.sing_btn); Sub.Schedule -> ctx.getString(R.string.sched_title); Sub.Driving -> ctx.getString(R.string.drive_title); Sub.Kids -> ctx.getString(R.string.kids_title); Sub.Dark -> ctx.getString(R.string.dark_title); Sub.Logs -> ctx.getString(R.string.crumb_logs); Sub.Stats -> ctx.getString(R.string.stats_title); Sub.History -> ctx.getString(R.string.history_title); Sub.Artist -> arg.ifBlank { ctx.getString(R.string.art_btn) }; Sub.Words -> ctx.getString(R.string.words_title); Sub.Editor -> ctx.getString(R.string.ed_title); Sub.Remix -> ctx.getString(R.string.rx_title); Sub.Video -> ctx.getString(R.string.vid_title); Sub.Mix -> ctx.getString(R.string.mix_title)
    }
    fun applyTrail() { val c = trail.current; sub = c?.let { Sub.valueOf(it.screen) }; if (c != null && c.screen == Sub.Playlist.name) playlistId = c.arg }
    var budgetMb by remember { mutableStateOf(prefs.storageBudgetMb) }
    var schedules by remember { mutableStateOf(ScheduleStore.load(ctx)) }
    fun open(x: Sub, arg: String = "") { trail = trail.push(Crumb(x.name, label(x, arg), arg)); sub = x; if (x == Sub.Playlist) playlistId = arg }
    fun back() { trail = trail.back(); applyTrail() }
    fun goTo(i: Int) { if (i <= 0) { trail = Trail(); sub = null } else { trail = trail.backTo(i - 1); applyTrail() } }
    val say = { r: Int -> Toast.makeText(ctx, r, Toast.LENGTH_SHORT).show() }
    LaunchedEffect(Unit) { library.update { Playlists.pruneTemp(it, System.currentTimeMillis()) } }
    LaunchedEffect(Unit) { kotlinx.coroutines.withContext(Dispatchers.IO) { val used = library.lib.songs.mapNotNull { it.fileUri }.toSet(); com.ohadsam.osmusic.library.KaraokeMaker.sweep(ctx, used); com.ohadsam.osmusic.edit.EditExporter.sweep(ctx, used); com.ohadsam.osmusic.edit.PcmDecoder.sweep(ctx); com.ohadsam.osmusic.edit.VideoExporter.sweep(ctx) } } // karaoke files of songs that were removed
    // Saving songs on the phone: progress labels from the background work, and the library always agrees with the files on disk.
    val infos by remember { WorkManager.getInstance(ctx).getWorkInfosByTagFlow(Saves.TAG) }.collectAsState(emptyList())
    val saveLabels = remember(infos, library.lib) {
        infos.mapNotNull { wi ->
            val id = wi.tags.firstOrNull { it.startsWith("save:") }?.removePrefix("save:") ?: return@mapNotNull null
            when (wi.state) {
                WorkInfo.State.RUNNING -> id to "⬇ ${wi.progress.getInt("p", 0)}%"
                WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> id to ctx.getString(R.string.save_waiting)
                WorkInfo.State.FAILED -> if (library.lib.song(id)?.file == null) id to ctx.getString(R.string.save_failed) else null
                else -> null
            }
        }.toMap()
    }
    val doneCount = infos.count { it.state == WorkInfo.State.SUCCEEDED }
    LaunchedEffect(doneCount) { val disk = Saves.scan(ctx, library.lib.songs.map { it.videoId }.toSet()); library.update { Cleanup.reconcile(it, disk, System.currentTimeMillis()) } }
    fun rescan() { scope.launch { val disk = Saves.scan(ctx, library.lib.songs.map { it.videoId }.toSet()); library.update { Cleanup.reconcile(it, disk, System.currentTimeMillis()) } } }
    /** The smart repository: a song whose recording is already on the phone (same file, or the same title, artist and length under another link) is only linked; everything else downloads once. */
    fun saveToPhone(id: String, quiet: Boolean = false) {
        if (library.lib.song(id)?.device == true) return
        when (val plan = SongRepo.plan(library.lib, id)) {
            SongRepo.Plan.Have -> {}
            is SongRepo.Plan.Link -> { Saves.link(ctx, id, plan.ownerId); rescan(); if (!quiet) say(R.string.save_linked) }
            SongRepo.Plan.Download -> { Saves.enqueue(ctx, id, prefs.saveWifiOnly); if (!quiet) say(if (prefs.saveWifiOnly) R.string.save_started_wifi else R.string.save_started) }
        }
    }
    /** Saves every missing song of a playlist, then tags and files them (the list itself keeps them as members). */
    fun downloadList(listId: String) {
        val miss = SongRepo.missing(library.lib, listId).map { it.videoId }
        if (miss.isEmpty()) return
        miss.forEach { saveToPhone(it, quiet = true) }
        library.update { SongRepo.classify(it, miss) }
        Toast.makeText(ctx, ctx.getString(R.string.save_list_started, miss.size), Toast.LENGTH_LONG).show()
    }
    val snack = remember { SnackbarHostState() }
    /** Does [op] now and offers "Undo" for a few seconds (puts the whole library back as it was; a saved copy already deleted from the phone stays deleted). */
    fun undoable(msg: Int, op: () -> Unit) {
        val before = library.lib; op()
        scope.launch { snack.currentSnackbarData?.dismiss(); if (snack.showSnackbar(ctx.getString(msg), ctx.getString(R.string.undo), duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) library.update { before } }
    }
    fun removeSongs(ids: Collection<String>) = undoable(R.string.undo_removed) { ids.forEach { Saves.release(ctx, it) }; library.update { l -> ids.fold(l) { a, v -> a.remove(v) } }; rescan() }

    fun makeKaraoke(vid: String) {
        val song = library.lib.song(vid) ?: return
        val source = song.fileUri ?: song.file ?: return
        songDialog = null
        karaoke = song.title to 0
        karaokeJob = scope.launch {
            val r = com.ohadsam.osmusic.library.KaraokeMaker.make(ctx, source, "k-" + vid) { p -> karaoke = karaoke?.copy(second = p) }
            karaoke = null; karaokeJob = null
            when (r) {
                is com.ohadsam.osmusic.library.KaraokeResult.Done -> {
                    val uri = android.net.Uri.fromFile(r.file).toString()
                    val t = Track(com.ohadsam.osmusic.core.library.DeviceSong.idFor(uri), song.title + " " + ctx.getString(R.string.karaoke_suffix), song.artist, r.durationSec, uri, device = true)
                    library.update { it.add(t, System.currentTimeMillis()) }
                    AppLog.i("karaoke", "made ${t.id} from $vid, kept energy %.2f".format(r.keptEnergy))
                    say(R.string.karaoke_done)
                }
                com.ohadsam.osmusic.library.KaraokeResult.Mono -> say(R.string.karaoke_mono)
                com.ohadsam.osmusic.library.KaraokeResult.Unreadable -> say(R.string.karaoke_unreadable)
                is com.ohadsam.osmusic.library.KaraokeResult.Failed -> say(R.string.karaoke_failed)
            }
        }
    }
    var promptUpdate by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    val resumes = remember { mutableStateOf(0) }
    val clipLink = remember(resumes.value, ytResults.isEmpty()) { if (ytQuery.isBlank() && ytResults.isEmpty()) clipboardLink() else null }
    val lifeOwner = ctx as? androidx.lifecycle.LifecycleOwner
    DisposableEffect(lifeOwner) { // each return to the app re-checks (once a day at most)
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumes.value++ }
        lifeOwner?.lifecycle?.addObserver(obs); onDispose { lifeOwner?.lifecycle?.removeObserver(obs) }
    }
    LaunchedEffect(resumes.value) {
        if (prefs.lastSeenVersion.isEmpty()) prefs.lastSeenVersion = BuildConfig.VERSION_NAME // fresh install: nothing "new" to show
        if (prefs.autoUpdateCheck && UpdateMath.checkDue(prefs.lastUpdateCheck, System.currentTimeMillis(), 6)) {
            val r = updater.check()
            prefs.lastUpdateCheck = System.currentTimeMillis()
            if (r is Updater.Check.Available) pending = r
        }
        val p = pending
        if (p != null && prefs.autoUpdateCheck && p.version != prefs.updateLater && UpdateMath.isNewer(BuildConfig.VERSION_NAME, p.version)) promptUpdate = true
    }
    BackHandler(enabled = sub != null || tab != Tab.Home) { if (sub != null) back() else tab = Tab.Home }
    BackHandler(enabled = sub == Sub.Kids) { } // kids mode: Back does nothing; the lock needs a long press
    BackHandler(enabled = ytSel.active || libSel.active || plSel.active) { ytSel = ytSel.exit(); libSel = libSel.exit(); plSel = plSel.exit() }
    // Optional: keep the screen on only while something plays.
    val view = LocalView.current
    val ui = player.ui
    // "Pick the next song for me": when the song that plays is the last in the queue, one similar song is found and added, so the music never stops.
    var autoNext by remember { mutableStateOf(prefs.autoNext) }
    val recentIds = remember { ArrayDeque<String>() }; val recentTitles = remember { ArrayDeque<String>() }; val recentArtists = remember { ArrayDeque<String>() }
    var queueRev by remember { mutableIntStateOf(0) } // bumped whenever the queue is changed, so the list under the player redraws
    var suggested by remember { mutableStateOf<List<Track>>(emptyList()) }
    var sugLoading by remember { mutableStateOf(false) }
    var sessionFirst by remember { mutableStateOf<String?>(null) } // the first song of the queue the saved list belongs to
    var sessionList by remember { mutableStateOf<String?>(null) } // the playlist that already got this listening session's songs
    var saveSessionAsk by remember { mutableStateOf(false) }
    var pickSessionList by remember { mutableStateOf(false) }
    /** Up to [n] songs that fit the one playing (its own style and tags, and the artists you play most), none played lately or already queued. Null-safe: offline gives an empty list. */
    suspend fun suggestMore(n: Int): List<Track> {
        val queued = player.queue()
        val ids = ArrayDeque(recentIds); queued.forEach { ids.addLast(com.ohadsam.osmusic.core.queue.SessionList.idOf(it.mediaId)) }
        val titles = ArrayDeque(recentTitles); queued.forEach { titles.addLast(it.title) }
        val artists = ArrayDeque(recentArtists)
        val tagNames = library.lib.song(ui.songId.orEmpty())?.tags.orEmpty().mapNotNull { id -> library.lib.tagDefs.firstOrNull { it.id == id && !it.hidden }?.name(prefs.lang) }.take(3)
        val favs = com.ohadsam.osmusic.core.autoplay.AutoNext.favoriteArtists(playLog.entries.map { it.artist }, ui.artist)
        val out = ArrayList<Track>()
        for (q in com.ohadsam.osmusic.core.autoplay.AutoNext.seeds(ui.title, ui.artist, prefs.lang == "he", tagNames, favs).shuffled().take(6)) {
            if (out.size >= n) break
            val found = smartFind(listOf(q), 15) ?: break // offline or blocked: try again at the next song
            repeat(3) { if (out.size < n) com.ohadsam.osmusic.core.autoplay.AutoNext.pick(found, ids, titles, kotlin.random.Random(System.nanoTime()), artists.takeLast(2))?.let { t -> out += t; ids.addLast(t.id); titles.addLast(t.title); artists.addLast(t.artist) } }
        }
        return out
    }
    val refreshSuggestions: () -> Unit = { scope.launch { sugLoading = true; suggested = suggestMore(6); sugLoading = false } }
    // The queue always shows what comes next: with the switch on, five songs are kept ready (one is added as each song starts); with it off, suggested songs are listed to add with a tap.
    LaunchedEffect(ui.songId, autoNext, if (autoNext) queueRev else 0) { // with the switch on, an emptied queue (cleared, last song removed) is filled again
        val id = ui.songId ?: return@LaunchedEffect
        if (recentIds.lastOrNull() != id) { recentIds.addLast(id); recentTitles.addLast(ui.title); recentArtists.addLast(ui.artist); while (recentArtists.size > 3) recentArtists.removeFirst(); while (recentIds.size > com.ohadsam.osmusic.core.autoplay.AutoNext.REMEMBER) { recentIds.removeFirst(); recentTitles.removeFirst() } }
        if (autoNext) {
            suggested = emptyList(); sugLoading = false
            delay(600) // the songs a button just added (song radio) must be in the queue before we count what is missing
            val q = player.queue(); val cur = q.indexOfFirst { it.current }; val upcoming = if (cur < 0) 0 else q.size - cur - 1
            if (upcoming < com.ohadsam.osmusic.core.autoplay.AutoNext.BUFFER) {
                val more = suggestMore(com.ohadsam.osmusic.core.autoplay.AutoNext.BUFFER - upcoming)
                more.forEach { t -> AppLog.i("autonext", "adding ${t.id} for $id"); player.addToQueue(t) }
                if (more.isNotEmpty()) queueRev++
            }
        } else { sugLoading = true; try { suggested = suggestMore(6) } finally { sugLoading = false } }
    }
    // "Song radio": one tap turns the switch on and fills the queue with eight songs like this one; the switch then keeps it going.
    val songRadio: () -> Unit = {
        autoNext = true; prefs.autoNext = true
        scope.launch {
            say(R.string.song_radio_started)
            val more = suggestMore(8)
            more.forEach { t -> player.addToQueue(t) }
            if (more.isEmpty()) say(R.string.similar_none) else queueRev++
        }
    }
    /** Puts what played so far (and the current song) into a playlist: a new one named [name], or the existing one [id]; the songs it already has are not added twice. The person stays on the player. */
    fun saveSession(id: String?, name: String) {
        val q = player.queue()
        val tr = com.ohadsam.osmusic.core.queue.SessionList.songs(q.map { com.ohadsam.osmusic.core.queue.SessionList.Item(it.mediaId, it.title, it.artist) }, q.indexOfFirst { it.current }.coerceAtLeast(0))
            .mapNotNull { if (it.mediaId.startsWith("file:")) library.lib.song(com.ohadsam.osmusic.core.queue.SessionList.idOf(it.mediaId))?.toTrack() else Track(com.ohadsam.osmusic.core.queue.SessionList.idOf(it.mediaId), it.title, it.artist, 0) }
        if (tr.isEmpty()) { say(R.string.nearby_none); return }
        val t0 = System.currentTimeMillis()
        val withSongs = { l: com.ohadsam.osmusic.core.library.Library -> tr.fold(l) { a, t -> if (a.contains(t.id)) a else a.add(t, t0) } }
        if (id == null) {
            val nid = library.newFolderId(); library.update { l -> Playlists.create(withSongs(l), nid, name, tr.map { it.id }, t0, origin = "smart") }; sessionList = nid
            Toast.makeText(ctx, ctx.getString(R.string.upn_saved, name, tr.size), Toast.LENGTH_SHORT).show()
        } else {
            val have = library.lib.playlist(id)?.videoIds.orEmpty(); val fresh = tr.filter { it.id !in have }
            if (fresh.isEmpty()) { say(R.string.upn_none_new); sessionList = id; return }
            library.update { l -> Playlists.add(withSongs(l), id, fresh.map { it.id }) }; sessionList = id
            Toast.makeText(ctx, ctx.getString(R.string.upn_added, fresh.size, library.lib.playlist(id)?.name.orEmpty()), Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(sub, ui.songId, lyricsOn, wordsGen) {
        if (sub != Sub.Words) return@LaunchedEffect
        val id = ui.songId ?: return@LaunchedEffect
        if (wordsGen == 0) wordsQuery = com.ohadsam.osmusic.core.lyrics.LyricsLookup.display(ui.title, ui.artist)
        if (!lyricsOn) { wordsState = WordsState.ASK; return@LaunchedEffect }
        wordsState = WordsState.LOADING
        val manual = wordsManual.also { wordsManual = null }
        val r = com.ohadsam.osmusic.lyrics.PlainLyrics.load(ctx, id, ui.title, ui.artist, player.durationMs() / 1000, manual)
        wordsText = r.text
        wordsState = when { r.text.isNotBlank() -> WordsState.FOUND; r.offline -> WordsState.OFFLINE; else -> WordsState.NONE }
    }
    // Songs in the library remember their own speed and volume; the player asks here when a song starts.
    SideEffect { player.playbackFor = { id -> library.lib.song(id)?.let { it.speed to it.volume } } }
    val persistPlayback = { ui.songId?.let { id -> if (library.lib.contains(id)) library.update { it.setPlayback(id, player.ui.speed, player.volume) } }; Unit }
    SideEffect { view.keepScreenOn = prefs.keepScreenOn && ui.isPlaying }
    var resumeGen by remember { mutableIntStateOf(0) } // bumped when the person removes the Continue card
    val resume = remember(prefs.resume, ui.active, resumeGen) { ResumeSnapshot.decode(prefs.resume)?.takeIf { it.shouldOffer(System.currentTimeMillis()) && it.source in setOf("radio", "youtube", "library") } }
    val resumeStation = resume?.takeIf { it.source == "radio" }?.let { r -> stations.firstOrNull { it.id == r.id } }
    val resumeListPlan = resume?.takeIf { it.source != "radio" }?.let { r -> prefs.resumeList.takeIf { it.isNotEmpty() }?.let { library.lib.playlist(it) }?.let { pl -> com.ohadsam.osmusic.core.queue.ResumeList.plan(pl.videoIds, { library.lib.contains(it) }, r.id)?.let { plan -> Triple(pl, plan.first, plan.second) } } }
    fun at(ms: Long) = if (ms >= 10_000) "  ·  " + TrackText.duration(ms / 1000) else ""
    val resumeLabel = when {
        ui.active -> null
        resumeStation != null -> resumeStation.name(prefs.lang)
        resume != null && resume.source != "radio" && library.lib.song(resume.id) != null -> library.lib.song(resume.id)!!.title + at(resume.positionMs) + (resumeListPlan?.let { "  ·  🗂 " + it.first.name } ?: "")
        resume?.source == "youtube" && prefs.resumeTitle.isNotEmpty() -> prefs.resumeTitle + at(resume.positionMs)
        else -> null
    }
    var pos by remember { mutableStateOf(0L to 0L) }
    LaunchedEffect(ui.songId, lyricsOn) {
        lrc = null
        val id = ui.songId
        if (lyricsOn && id != null) { lrcLoading = true; lrc = com.ohadsam.osmusic.lyrics.SyncedLyrics.load(ctx, id, ui.title, ui.artist, player.durationMs() / 1000); lrcLoading = false }
    }
    LaunchedEffect(sub, ui.mediaId, ui.isPlaying) { while (sub == Sub.Now || sub == Sub.Sing || (player.ui.isSong && player.ui.isPlaying)) { pos = player.positionMs() to player.durationMs(); delay(if (sub == Sub.Now || sub == Sub.Sing) 500 else 1000) } } // the mini player draws a thin progress line too
    // A play counts once per song start (not on every pause/resume).
    var counted by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(ui.songId, ui.state) {
        val id = ui.songId
        if (id != null && ui.state == PlayState.PLAYING && id != counted) { counted = id; library.update { it.recordPlay(id, System.currentTimeMillis()) }; setPlayLog(playLog.record(com.ohadsam.osmusic.core.history.PlayEntry(id, ui.title.ifBlank { library.lib.songs.firstOrNull { it.videoId == id }?.title.orEmpty() }, ui.artist, System.currentTimeMillis()))) }
        if (id == null) counted = null
    }
    val saveCurrent = {
        val id = ui.videoId // only YouTube songs can be saved; phone files are already in the library
        if (id != null) library.update { if (it.contains(id)) it.remove(id) else it.add(Track(id, ui.title, ui.artist, pos.second / 1000), System.currentTimeMillis()) }
    }
    val openYt = { ui.videoId?.let { openOnYouTube(ctx, it) }; Unit }
    // "More like this": from your library when the song is saved there, else a search for the artist (or the title) on YouTube.
    val moreLikeThis: () -> Unit = {
        val seed = library.lib.song(ui.songId.orEmpty())
        if (seed != null) Mixes.similar(library.lib.songs, seed).let { l -> if (l.isEmpty()) say(R.string.similar_none) else player.playTracks(listOf(seed.toTrack()) + l.map { it.toTrack() }, 0) }
        else { val q = ui.artist.ifBlank { ui.title }.trim(); if (q.isEmpty()) say(R.string.similar_none) else { tab = Tab.Home; ytQuery = q; ytLocal = null; open(Sub.YouTube); runSearch(false) } }
    }
    val runSuggest: (com.ohadsam.osmusic.core.suggest.Suggestion) -> Unit = { s -> tab = Tab.Home; ytQuery = s.query; ytLocal = null; open(Sub.YouTube); runSearch(false) }
    var feedRefresh by remember { mutableIntStateOf(0) }
    var feedSeed by remember { mutableIntStateOf(0) }
    // What the Suggestions menu learned (FeedTaste): kept on the phone, changed by dismissing, saving or editing suggested lists.
    var taste by remember { mutableStateOf(com.ohadsam.osmusic.core.suggest.FeedTaste.decode(prefs.feedTaste)) }
    fun learn(refresh: Boolean = false, f: (com.ohadsam.osmusic.core.suggest.FeedTaste) -> com.ohadsam.osmusic.core.suggest.FeedTaste) { taste = f(taste); prefs.feedTaste = taste.encode(); if (refresh) feedRefresh++ } // only a sent-away card redraws the menu at once: saving or editing just teaches
    // A YouTube Mix link read into a list the person can tick, play and save as a playlist of their own.
    var mixState by remember { mutableStateOf<MixState>(MixState.Loading) }
    var mixLink by remember { mutableStateOf("") }
    fun loadMix(link: String) {
        val url = YouTubeLink.listUrl(link) ?: return
        mixLink = link; mixState = MixState.Loading
        scope.launch {
            mixState = withContext(Dispatchers.IO) { runCatching { YouTube.playlist(url) }.fold({ MixState.Ready(it.name, it.tracks) }, { MixState.Failed(YouTube.isBlocked(it)) }) }
        }
    }
    // Home shelves: recently played, top of the week, and daily mixes from the person's biggest tags (a tap plays).
    val homeShelves = remember(library.lib, playLog, ui.songId) {
        val now = System.currentTimeMillis(); val lib = library.lib
        fun play(l: List<SongEntry>, i: Int = 0) { player.playTracks(l.map { it.toTrack() }, i); open(Sub.Now) }
        val rec = com.ohadsam.osmusic.core.library.HomeShelves.recent(lib.songs)
        val top = com.ohadsam.osmusic.core.library.HomeShelves.topThisWeek(playLog, lib.songs, now)
        val mixes = com.ohadsam.osmusic.core.library.HomeShelves.daily(lib.songs, now)
        listOf(
            Shelf(ctx.getString(R.string.shelf_recent), rec.mapIndexed { i, s -> ShelfItem(s.title, s.artist) { play(rec, i) } }),
            Shelf(ctx.getString(R.string.shelf_top), top.mapIndexed { i, s -> ShelfItem(s.title, s.artist) { play(top, i) } }),
            Shelf(ctx.getString(R.string.shelf_daily), mixes.map { m -> val name = lib.tagDef(m.tagId)?.name(prefs.lang) ?: m.tagId; ShelfItem(ctx.getString(R.string.shelf_mix_name, name), ctx.getString(R.string.art_count, m.songs.size)) { play(m.songs.shuffled()) } }),
        )
    }
    var spoken by remember { mutableStateOf<String?>(null) }
    val listen = rememberVoiceListener { said ->
        when (com.ohadsam.osmusic.core.playback.VoiceCommand.parse(said)) {
            com.ohadsam.osmusic.core.playback.VoiceCommand.Kind.NEXT -> player.next()
            com.ohadsam.osmusic.core.playback.VoiceCommand.Kind.PREVIOUS -> player.previous()
            com.ohadsam.osmusic.core.playback.VoiceCommand.Kind.PAUSE -> if (ui.state == PlayState.PLAYING) player.toggle()
            com.ohadsam.osmusic.core.playback.VoiceCommand.Kind.RESUME -> if (ui.state != PlayState.PLAYING) player.toggle()
            com.ohadsam.osmusic.core.playback.VoiceCommand.Kind.MORE_LIKE_THIS -> moreLikeThis()
            null -> spoken = "osm:voice:$said"
        }
    }
    val shareCard: () -> Unit = {
        val dancer = Crew.pick(prefs.dancer, 1, false, ui.mediaId).firstOrNull() ?: "mochi"
        val link = ui.videoId?.let { YouTubeLink.watchUrl(it) } ?: ""
        scope.launch {
            val f = com.ohadsam.osmusic.share.ShareCardRender.render(ctx, ui.videoId, ui.title, ui.artist, dancer)
            if (f == null) say(R.string.share_card_failed) else {
                val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("image/png").putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    .putExtra(android.content.Intent.EXTRA_TEXT, com.ohadsam.osmusic.core.share.ShareCard.caption(ui.title, link, prefs.lang == "he")).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION))
            }
        }
    }
    val nearbySong = { if (ui.videoId == null || !com.ohadsam.osmusic.share.NearbyShare.send(ctx, ui.title, listOf(Track(ui.videoId!!, ui.title, ui.artist, pos.second / 1000)))) say(R.string.nearby_none) }
    val shareSong = { shareChooser(ctx, ShareText.song(1, ui.title, ui.videoId?.let { YouTubeLink.watchUrl(it) } ?: "")) }

    val now = { System.currentTimeMillis() }
    fun playList(id: String, shuffle: Boolean, start: String?) {
        val l = library.lib; val p = l.playlist(id) ?: return
        val order = Playlists.playOrder(p.videoIds.filter { l.contains(it) }, shuffle, System.nanoTime(), start)
        val tracks = order.mapNotNull { l.song(it)?.toTrack() }
        if (tracks.isEmpty()) return
        val idx = if (!shuffle && start != null) tracks.indexOfFirst { it.id == start }.coerceAtLeast(0) else 0
        prefs.resumeList = id
        player.playTracks(tracks, idx); open(Sub.Now)
    }
    fun madeList(id: String, name: String) { Toast.makeText(ctx, ctx.getString(R.string.pl_made, name), Toast.LENGTH_SHORT).show(); open(Sub.Playlist, id) }
    /** Smart search / wizard result: the songs join the library (so the playlist can hold them) and become a normal playlist. */
    fun makeSmartFrom(name: String, tracks: List<Track>, origin: String) {
        if (tracks.isEmpty()) return
        val id = library.newFolderId(); val t0 = now()
        library.update { l -> Playlists.create(tracks.fold(l) { a, t -> if (a.contains(t.id)) a else a.add(t, t0) }, id, name, tracks.map { it.id }, t0, origin = origin) }
        madeList(id, name)
    }
    fun makeSmart(name: String, tracks: List<Track>) = makeSmartFrom(name, tracks, "smart")
    val queueSave: (String) -> Unit = { name -> val tr = player.queue().filter { it.mediaId.startsWith("yt:") }.map { Track(it.mediaId.removePrefix("yt:"), it.title, it.artist, 0) }; if (tr.isEmpty()) say(R.string.nearby_none) else makeSmart(name, tr) }
    /** Text shared to the app: a playlist from another phone becomes a playlist here; a YouTube link opens the search with it; anything else is politely ignored. */
    LaunchedEffect(incoming, spoken) {
        val text = incoming ?: spoken ?: return@LaunchedEffect
        if (incoming != null) onIncomingHandled() else spoken = null
        if (text.startsWith("osm:go:")) {
            when (text.removePrefix("osm:go:")) {
                "radio" -> if (resumeStation != null) player.playStation(resumeStation) else open(Sub.Radio)
                "stats" -> open(Sub.Stats); "driving" -> open(Sub.Driving); "kids" -> open(Sub.Kids); "playlists" -> open(Sub.Playlists)
            }
            return@LaunchedEffect
        }
        if (text.startsWith("osm:voice:")) { // "play X": a song or artist from the library, else the search; an empty request plays the most played songs
            val q = text.removePrefix("osm:voice:").trim(); val ql = q.lowercase()
            val songs = library.lib.songs.filter { !it.archived }
            val hits = if (ql.isEmpty()) songs.sortedByDescending { it.playCount }.take(20) else songs.filter { it.title.lowercase().contains(ql) || it.artist.lowercase().contains(ql) }.sortedByDescending { it.playCount }.take(20)
            if (hits.isNotEmpty()) { player.playTracks(hits.map { it.toTrack() }, 0); open(Sub.Now) }
            else if (q.isNotEmpty()) { tab = Tab.Home; ytQuery = q; ytLocal = null; open(Sub.YouTube); runSearch(false) }
            else open(Sub.Radio)
            return@LaunchedEffect
        }
        val shared = PlaylistShare.decode(text)
        if (shared != null) { makeSmart(shared.name, shared.tracks); say(R.string.share_in_playlist) }
        else if (YouTubeLink.looksLikeLink(text.trim())) { tab = Tab.Home; ytQuery = text.trim(); ytLocal = null; open(Sub.YouTube); runSearch(false) }
        else say(R.string.share_in_unknown)
    }
    fun addSmart(listId: String, tracks: List<Track>) {
        val t0 = now()
        library.update { l -> Playlists.add(tracks.fold(l) { a, t -> if (a.contains(t.id)) a else a.add(t, t0) }, listId, tracks.map { it.id }) }
        madeList(listId, library.lib.playlist(listId)?.name.orEmpty())
    }
    /** "Listen later": one tap puts the song in a playlist of that name (made on the first use), and in the library too. */
    fun listenLater(t: Track) {
        val name = ctx.getString(R.string.later_name); val t0 = now()
        library.update { l ->
            val l2 = if (l.contains(t.id)) l else l.add(t, t0)
            val list = l2.playlist("later")
            if (list == null) Playlists.create(l2, "later", name, listOf(t.id), t0) else if (t.id in list.videoIds) l2 else Playlists.add(l2, "later", listOf(t.id))
        }
        say(R.string.later_added)
    }
    fun surprise() {
        val l = library.lib
        val avoid = l.playlists.filter { it.origin == "surprise" }.maxByOrNull { it.createdAt }?.videoIds?.toSet().orEmpty()
        val mix = Surprise.build(l, now(), 15, avoid)
        if (mix.isEmpty()) { say(R.string.pl_none_surprise); return }
        val id = library.newFolderId()
        library.update { Playlists.create(it, id, ctx.getString(R.string.pl_surprise_name), mix.map { m -> m.videoId }, now(), temp = true, origin = "surprise") }
        madeList(id, ctx.getString(R.string.pl_surprise_name))
    }
    fun fromSearches() {
        val songs = QuickList.fromSearches(library.lib, history)
        if (songs.isEmpty()) { say(R.string.pl_none_searches); return }
        val id = library.newFolderId()
        library.update { Playlists.create(it, id, ctx.getString(R.string.pl_searches_name), songs.map { m -> m.videoId }, now(), temp = true, origin = "searches") }
        madeList(id, ctx.getString(R.string.pl_searches_name))
    }
    fun playFromSearch(list: List<Track>, i: Int) {
        val t = list[i]
        val have = if (library.lib.contains(t.id)) null else Duplicates.find(library.lib, t).firstOrNull()
        if (have != null) dupAsk = DupAsk(list, i, have) else { player.playTracks(list, i); open(Sub.Now) }
    }
    fun bulkYt(kind: String, ids: Set<String>) {
        val tracks = ytResults.filter { it.id in ids }
        if (kind == Bulk.QUEUE) { tracks.forEach { player.addToQueue(it) }; ytSel = ytSel.exit(); say(R.string.bulk_queued) }
        else { library.update { l -> tracks.fold(l) { a, t -> a.add(t, now()) } }; bulk = kind to tracks.map { it.id } }
    }
    fun bulkLib(kind: String, chosen: Set<String>) {
        val ids = chosen.toList()
        if (kind == Bulk.QUEUE) { ids.mapNotNull { library.lib.song(it)?.toTrack() }.forEach { player.addToQueue(it) }; libSel = libSel.exit(); say(R.string.bulk_queued) }
        else bulk = kind to ids
    }
    val gActions = remember(prefs.lang) { GACTIONS.map { (id, n, kw) -> GlobalAction(id, ctx.getString(n), ctx.getString(n), ctx.getString(kw)) } }
    fun onHit(h: com.ohadsam.osmusic.core.search.Hit) {
        when (h.kind) {
            "song" -> library.lib.song(h.id)?.let { player.playTracks(listOf(it.toTrack()), 0); open(Sub.Now) }
            "playlist" -> open(Sub.Playlist, h.id)
            "folder" -> { libView = "f:" + h.id; libQuery = ""; libTags = ""; open(Sub.Library) }
            "tag" -> { libView = "all"; libQuery = ""; libTags = h.id; open(Sub.Library) }
            "history" -> { ytQuery = h.title; open(Sub.YouTube); runSearch(false) }
            else -> when (h.id) {
                "radio" -> open(Sub.Radio); "youtube" -> open(Sub.YouTube); "library" -> open(Sub.Library); "playlists" -> open(Sub.Playlists); "logs" -> open(Sub.Logs)
                "settings" -> { tab = Tab.Settings; sub = null; trail = Trail() }; "guide" -> { tab = Tab.Guide; sub = null; trail = Trail() }; "about" -> { tab = Tab.About; sub = null; trail = Trail() }
                "surprise" -> surprise(); "newlist" -> { open(Sub.Playlists); newListDialog = true }
                "tags" -> { open(Sub.Library); tagsDialog = true }; "folders" -> { open(Sub.Library); foldersDialog = true }
                "clearhistory" -> clearHistoryAsk = true; "storage" -> open(Sub.Storage)
                else -> {}
            }
        }
    }

    val stillTop = reduceMotion()
    Box(Modifier.fillMaxSize()) {
    if (sub == Sub.Dark) Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) // the screen-off look covers the glow too
    androidx.compose.animation.SharedTransitionLayout {
    val sts = this
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent, snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
          Column {
            // The mini player and the player's card share one shape: opening the player grows the card out of the bar (and back). Hidden on the player itself, where the same controls are big.
            androidx.compose.animation.AnimatedVisibility(ui.active && sub != Sub.Driving && sub != Sub.Sing && sub != Sub.Kids && sub != Sub.Dark && sub != Sub.Now,
                enter = if (stillTop) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(),
                exit = if (stillTop) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically()) {
                val share = if (stillTop) Modifier else with(sts) { Modifier.sharedBounds(rememberSharedContentState("player-card"), this@AnimatedVisibility, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(), resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.ScaleToBounds()) }
                MiniPlayer(ui, onToggle = player::toggle, onStop = player::stop, onOpen = { open(Sub.Now) }, modifier = share, onNext = player::next, onPrevious = player::previous, progress = if (ui.isSong && pos.second > 0) (pos.first.toFloat() / pos.second).coerceIn(0f, 1f) else -1f)
            }
            if (sub != Sub.Driving && sub != Sub.Sing && sub != Sub.Kids && sub != Sub.Dark) NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
                // Like YouTube Music / Spotify: the main places are one tap away. Settings, Guide and About live under "More".
                fun goMain(target: Sub?) { tab = Tab.Home; sub = null; trail = Trail(); if (target != null) open(target) }
                val main = listOf(
                    Triple("⌂" to R.string.nav_home, tab == Tab.Home && sub == null) { goMain(null) },
                    Triple("🔎" to R.string.nav_search, tab == Tab.Home && sub == Sub.YouTube) { if (sub != Sub.YouTube) goMain(Sub.YouTube) },
                    Triple("🎵" to R.string.nav_library, tab == Tab.Home && sub == Sub.Library) { if (sub != Sub.Library) goMain(Sub.Library) },
                    Triple("🗂" to R.string.nav_playlists, tab == Tab.Home && (sub == Sub.Playlists || sub == Sub.Playlist)) { if (sub != Sub.Playlists) goMain(Sub.Playlists) },
                    Triple("⋯" to R.string.nav_more, tab != Tab.Home || moreOpen) { moreOpen = true },
                )
                main.forEach { (gl, on, go) -> NavigationBarItem(selected = on, onClick = go, icon = { Text(gl.first) }, label = { androidx.compose.animation.AnimatedVisibility(LiveLook.labels, enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandVertically(), exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkVertically()) { Text(stringResource(gl.second), maxLines = 1) } }, modifier = Modifier.semantics { contentDescription = ctx.getString(gl.second) }) }
            }
          }
        },
    ) { pad ->
        val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
        val still = reduceMotion()
        Column(Modifier.padding(pad).statusBarsPadding()) {
          LaunchedEffect(LiveLook.peek) { if (LiveLook.peek) { kotlinx.coroutines.delay(4000); LiveLook.peek = false } } // the names go away again by themselves
          val chrome = sub != Sub.Driving && sub != Sub.Sing && sub != Sub.Kids && sub != Sub.Dark
          if (chrome && (sub != null || LiveLook.compact)) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
              if (sub != null) CrumbBar(listOf(stringResource(R.string.crumb_home)) + trail.crumbs.map { c -> if (c.screen == Sub.Playlist.name) library.lib.playlist(c.arg)?.name ?: c.label else c.label }.ifEmpty { listOf(label(sub!!, "")) }, ::goTo, Modifier.weight(1f))
              else Spacer(Modifier.weight(1f))
              PeekButton()
          }
          Box(Modifier.weight(1f)) {
            val dest = Dest(tab, sub, if (sub == Sub.Playlist) playlistId.orEmpty() else trail.current?.arg.orEmpty(), trail.crumbs.size)
            // Real navigation: the arriving screen slides in while the leaving one slides out. Every screen reads shared state (never `sub`), so the leaving copy never shows another screen's data.
            AnimatedContent(dest, Modifier.fillMaxSize(), transitionSpec = { navTransition(initialState, targetState, rtl, still) }, label = "nav", contentKey = { it.key }) { d ->
            when {
                d.sub == Sub.YouTube -> YouTubeScreen(ytQuery, { ytQuery = it; ytLocal = null }, ytResults, ytLoading, ytMessage, ui, savedIds = library.lib.songs.map { it.videoId }.toSet(),
                    sort = SearchSort.valueOf(ytSort), onSort = { ytSort = it.name }, videosFirst = videosFirst, onVideosFirst = { videosFirst = it; prefs.searchVideosFirst = it; if (ytResults.isNotEmpty() && ytQuery.isNotBlank()) runSearch(true) }, year = ytYear, onYear = { ytYear = it }, minViews = ytPop, onMinViews = { ytPop = it }, popularFirst = popularFirst, onPopularFirst = { popularFirst = it; prefs.searchPopularFirst = it; ytSort = (if (it) SearchSort.MOST_VIEWED else SearchSort.RELEVANCE).name }, onReadYears = { ytDates = true }, clipLink = clipLink, onPasteLink = ::pasteLink, canQueue = ui.isSong, onQueue = { t -> player.addToQueue(t); say(R.string.bulk_queued) }, canMore = ytMore, moreLoading = ytMoreLoading, onMore = ::moreResults, dating = ytDating, narrow = ytNarrow, onNarrow = { ytNarrow = it }, onSearch = search, onVoice = { runSearch(false, null, it) },
                    onPlay = { list, i -> playFromSearch(list, i) }, onMenu = { trackMenu = it }, onBack = { back() },
                    sel = ytSel, onSel = { ytSel = it }, onBulk = ::bulkYt,
                    recent = history.recent("yt"), often = history.frequent("yt"), suggest = history.suggest(ytQuery, "yt"),
                    onPickHistory = { q -> ytQuery = q; ytLocal = null; runSearch(false) }, onRemoveHistory = { q -> setHistory(history.remove(q, "yt")) }, onClearHistory = { clearHistoryAsk = true },
                    local = ytLocal, onPlayLocal = { song -> player.playTracks(listOf(song.toTrack()), 0); open(Sub.Now) }, onSearchAnyway = { runSearch(true) }, versionsOf = versionsOf,
                    suggestions = remember(ytQuery, ytResults.isEmpty(), prefs.lang) { com.ohadsam.osmusic.core.suggest.Suggestions.forQuery(ytQuery, prefs.lang == "he", 6) }, hebrew = prefs.lang == "he", onSuggest = runSuggest)
                d.sub == Sub.Storage -> StorageScreen(library.lib, now(), saveLabels, StorageActions(
                    onRemoveExtras = { ids -> removeSongs(ids) }, onReplace = { pairs -> library.update { l -> pairs.fold(l) { a, (o, t) -> a.replaceVideo(o, t) } } },
                    onDeleteFile = { id -> Saves.release(ctx, id); library.update { Cleanup.deleteFile(it, id) }; rescan() },
                    onArchive = { id -> Saves.release(ctx, id); library.update { Cleanup.archive(it, id) }; rescan() },
                    onDeleteAll = { id -> removeSongs(listOf(id)) }, onShare = { id -> shareAsk = library.lib.song(id)?.file },
                    onOpenArchive = { libView = "archive"; libQuery = ""; libTags = ""; open(Sub.Library) }, onBack = { back() }), budgetMb = budgetMb, onBudget = { budgetMb = it; prefs.storageBudgetMb = it })
                d.sub == Sub.Library -> LibraryScreen(library.lib, LibraryFilter(libView, libQuery, libTags.split(',').filter { it.isNotEmpty() }.toSet(), libMatchAll), System.currentTimeMillis(), ui.songId, prefs.lang,
                    LibraryActions(
                        onFilter = { f -> libView = f.viewKey; libQuery = f.query; libTags = f.tags.joinToString(","); libMatchAll = f.matchAll },
                        onPlay = { list, i -> player.playTracks(list.map { it.toTrack() }, i); open(Sub.Now) },
                        onFavorite = { s -> library.update { it.toggleFavorite(s.videoId) } }, onMenu = { songDialog = it.videoId }, sel = libSel, onSel = { libSel = it }, onBulk = ::bulkLib,
                        onFolders = { foldersDialog = true }, onTags = { tagsDialog = true }, onImport = onPickFiles, onBack = { back() },
                        onQueue = { s -> player.addToQueue(s.toTrack()); queueRev++; say(R.string.bulk_queued) }), labels = saveLabels)
                d.sub == Sub.Now -> NowPlayingScreen(ui, pos.first, pos.second, player.volume, saved = ui.songId?.let { library.lib.contains(it) } == true,
                    PlayerActions(player::toggle, player::next, player::previous, { player.seekBy(-PlaybackRules.BACK_MS) }, { player.seekBy(PlaybackRules.FORWARD_MS) },
                        player::seekTo, { player.cycleSpeed(); persistPlayback() }, player::toggleShuffle, player::cycleRepeat, { player.volume = it }, openYt, shareSong, { player.stop(); back() }, saveCurrent, volumeDone = { persistPlayback() }, shareCard = shareCard, addSongs = { tab = Tab.Home; open(Sub.YouTube) }, queueFill = { k ->
                        val tracks = com.ohadsam.osmusic.core.queue.ContextQueue.pick(library.lib.songs, com.ohadsam.osmusic.core.queue.ContextQueue.Kind.valueOf(k), System.nanoTime()).map { s -> s.toTrack() }
                        if (tracks.isEmpty()) say(R.string.queue_fill_none) else { tracks.forEach { t -> player.addToQueue(t) }; say(R.string.queue_fill_done) }
                    }, driving = { open(Sub.Driving) }, video = player::setVideo, videoSurface = player::setVideoSurface, queue = player::queue, queueMove = player::moveInQueue, queueRemove = player::removeFromQueue, queueJump = player::jumpInQueue, lyrics = { wordsGen = 0; open(Sub.Words) }, dark = { open(Sub.Dark) }, similar = moreLikeThis, voice = listen, nearby = nearbySong, queueSave = queueSave, sing = { open(Sub.Sing) }, autoNext = autoNext, onAutoNext = { autoNext = it; prefs.autoNext = it; say(if (it) R.string.auto_next_on else R.string.auto_next_off) }, sleepStart = player::startSleep, sleepAtEnd = player::sleepAtEnd, sleepCancel = player::cancelSleep, songRadio = songRadio, artistPage = { open(Sub.Artist, ui.artist) }), onBack = { back() }, sleepEndAt = player.sleepEndAt, sleepPlan = player.sleepPlan(), sleepMode = player.sleepMode,
                    showArt = prefs.songBackground, liveGlow = prefs.liveBackdrop,
                    cardModifier = if (still) Modifier else with(sts) { Modifier.sharedBounds(rememberSharedContentState("player-card"), this@AnimatedContent, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut(), resizeMode = androidx.compose.animation.SharedTransitionScope.ResizeMode.ScaleToBounds()) },
                    stage = { PlayerStage(Crew.pick(prefs.dancer, prefs.dancerCount, prefs.dancerMix, ui.mediaId), prefs.visualizer, ui.state == PlayState.PLAYING, prefs.eqMode, DanceStyle.of(library.lib.songs.firstOrNull { it.videoId == ui.mediaId }?.tags.orEmpty())) },
                    nextSlot = {
                        val picks = remember(ui.songId, library.lib.playlists, library.lib.songs.size) { com.ohadsam.osmusic.core.queue.NextLists.suggest(library.lib, ui.songId, java.time.LocalDateTime.now().hour, ctx.getString(R.string.next_mix_name)) }
                        NextListsRow(picks) { pk -> val tr = pk.songIds.mapNotNull { library.lib.song(it)?.toTrack() }; tr.forEach { t -> player.addToQueue(t) }; Toast.makeText(ctx, ctx.getString(R.string.next_added, tr.size), Toast.LENGTH_SHORT).show() }
                    },
                    suggestSlot = { SuggestRow(remember(ui.title, ui.artist, prefs.lang) { com.ohadsam.osmusic.core.suggest.Suggestions.forSong(ui.title, ui.artist, prefs.lang == "he") }, prefs.lang == "he", runSuggest) },
                    lyricsSlot = { p -> LiveLyricsCard(lyricsOn, { prefs.syncedLyrics = true; lyricsOn = true }, lrcLoading, lrc, p) },
                    upNextSlot = {
                        val q = remember(ui.mediaId, ui.hasNext, queueRev) { player.queue() }
                        val played = remember(q) { com.ohadsam.osmusic.core.queue.SessionList.songs(q.map { com.ohadsam.osmusic.core.queue.SessionList.Item(it.mediaId, it.title, it.artist) }, q.indexOfFirst { it.current }.coerceAtLeast(0)).size }
                        LaunchedEffect(q.firstOrNull()?.mediaId) { if (sessionFirst != null && sessionFirst != q.firstOrNull()?.mediaId) sessionList = null; sessionFirst = q.firstOrNull()?.mediaId } // a new queue is a new listening session (coming back to the player keeps it)
                        UpNextPanel(q, suggested, sugLoading, played, sessionList?.let { library.lib.playlist(it)?.name }, UpNextActions(
                            jump = { player.jumpInQueue(it) }, move = { i, d -> player.moveInQueue(i, d); queueRev++ }, remove = { player.removeFromQueue(it); queueRev++ },
                            reroll = { i -> scope.launch { val t = suggestMore(1).firstOrNull(); if (t != null) { player.replaceInQueue(i, t); queueRev++ } else say(R.string.similar_none) } },
                            autoNext = autoNext, onAutoNext = { autoNext = it; prefs.autoNext = it; say(if (it) R.string.auto_next_on else R.string.auto_next_off) },
                            addSuggestion = { t -> player.addToQueue(t); suggested = suggested - t; queueRev++; say(R.string.bulk_queued) },
                            addAllSuggestions = { suggested.forEach { t -> player.addToQueue(t) }; suggested = emptyList(); queueRev++ }, refreshSuggestions = refreshSuggestions,
                            save = { saveSessionAsk = true }, addNew = { saveSession(sessionList, "") }, pickList = { pickSessionList = true },
                            search = { tab = Tab.Home; ytQuery = ""; ytLocal = null; open(Sub.YouTube) },
                            clearAll = { val n = player.clearUpcoming(); queueRev++; Toast.makeText(ctx, ctx.getString(R.string.upn_cleared, n), Toast.LENGTH_SHORT).show() },
                            clearFrom = { i -> val n = player.clearUpcoming(i); queueRev++; Toast.makeText(ctx, ctx.getString(R.string.upn_cleared, n), Toast.LENGTH_SHORT).show() }))
                    })
                d.sub == Sub.Dark -> DarkScreen(ui, PlayerActions(toggle = player::toggle, next = player::next, previous = player::previous), onExit = { back() })
                d.sub == Sub.Kids -> KidsScreen(remember(library.lib) { Mixes.forKids(library.lib.songs) }, ui.songId, ui.isPlaying, onPlay = { s -> player.playTracks(listOf(s.toTrack()), 0) }, onToggle = player::toggle, onExit = { player.stop(); back() })
                d.sub == Sub.Driving -> { var awake by remember { mutableStateOf(prefs.driveAwake) }; var dim by remember { mutableStateOf(prefs.driveDim) }
                    DrivingScreen(ui, player.volume, PlayerActions(toggle = player::toggle, next = player::next, previous = player::previous, volume = { player.volume = it }, volumeDone = { persistPlayback() },
                        back10 = { player.seekBy(-PlaybackRules.BACK_MS) }, forward30 = { player.seekBy(PlaybackRules.FORWARD_MS) }, shuffle = player::toggleShuffle, save = saveCurrent), onExit = { back() },
                        saved = ui.songId?.let { library.lib.contains(it) } == true, awake = awake, onAwake = { awake = it; prefs.driveAwake = it }, dim = dim, onDim = { dim = it; prefs.driveDim = it }) }
                d.sub == Sub.Import -> ImportScreen(importFile, onImportHandled, onImportPick, ::makeSmart, { back() })
                d.sub == Sub.Smart -> SmartScreen(prefs.lang == "he", d.arg == "wizard", ::makeSmart, library.lib.playlists, ::addSmart,
                    { list, i -> player.playTracks(list, i); open(Sub.Now) }, { open(Sub.Smart, "wizard") }, { back() })
                d.sub == Sub.Sing -> SingAlongScreen(ui.title, ui.artist, lyricsOn, lrcLoading, lrc, pos.first, { prefs.syncedLyrics = true; lyricsOn = true },
                    { val q = (if (prefs.lang == "he") "קריוקי " else "") + ui.title + (if (prefs.lang == "he") "" else " karaoke"); tab = Tab.Home; ytQuery = q; ytLocal = null; open(Sub.YouTube); runSearch(false) }, { back() })
                d.sub == Sub.Feed -> SuggestFeedScreen(remember(feedRefresh, prefs.lang, library.lib.songs.size) { com.ohadsam.osmusic.core.suggest.SuggestFeed.build(library.lib.songs, java.time.LocalDateTime.now(), com.ohadsam.osmusic.core.suggest.SuggestFeed.seedFor(System.currentTimeMillis(), feedSeed), prefs.lang == "he", taste = taste, listed = library.lib.playlists.flatMap { it.videoIds }.toSet(), nowMs = System.currentTimeMillis()) },
                    prefs.lang == "he", library.lib.playlists, { feedSeed++; feedRefresh++ }, { list -> player.playTracks(list, 0); open(Sub.Now) }, ::addSmart, ::makeSmart, { back() }, onPlayFrom = { l, i -> player.playTracks(l, i); open(Sub.Now) },
                    onDismiss = { c -> learn(true) { it.dismiss(c, System.currentTimeMillis()) } }, onSavedCard = { c -> learn { it.saved(c) } },
                    onReviewed = { c, kept, left -> learn { it.reviewed(c, kept, left, System.currentTimeMillis()) } },
                    onMixLink = { link -> loadMix(link); open(Sub.Mix) }, clip = clipboardLink())
                d.sub == Sub.Mix -> MixImportScreen(mixState, onPlay = { l, i -> player.playTracks(l, i); open(Sub.Now) },
                    onCreate = { n, tr -> learn { it.artists(tr.map { t -> t.artist }, true) }; makeSmartFrom(n, tr, "yt-mix") }, onRetry = { loadMix(mixLink) }, onBack = { back() })
                d.sub == Sub.Artist -> d.arg.let { who ->
                    val list = remember(library.lib, who) { com.ohadsam.osmusic.core.library.HomeShelves.songsBy(library.lib.songs, who) }
                    ArtistScreen(who, list, remember(who, prefs.lang) { com.ohadsam.osmusic.core.suggest.Suggestions.forSong("", who, prefs.lang == "he", 10).filter { it.kind != com.ohadsam.osmusic.core.suggest.SuggestKind.VERSION } }, prefs.lang == "he",
                        onPlay = { l, i -> player.playTracks(l.map { it.toTrack() }, i); open(Sub.Now) }, onShuffle = { l -> player.playTracks(l.shuffled().map { it.toTrack() }, 0); open(Sub.Now) },
                        onMore = { tab = Tab.Home; ytQuery = who; ytLocal = null; open(Sub.YouTube); runSearch(false) }, onSimilar = runSuggest, onBack = { back() })
                }
                d.sub == Sub.Studio -> {
                    var studioId by remember(d.arg) { mutableStateOf(d.arg) }
                    val ss = library.lib.song(studioId)
                    StudioScreen(ss, library.lib.songs, onPick = { studioId = it.id },
                        onEditor = { open(Sub.Editor, studioId) }, onRemix = { open(Sub.Remix, studioId) },
                        onKaraoke = if (ss == null || (ss.device && com.ohadsam.osmusic.library.KaraokeMaker.isKaraokeFile(ctx, ss.fileUri))) null else { { makeKaraoke(studioId) } },
                        onBack = { back() }, onVideo = { open(Sub.Video) })
                }
                d.sub == Sub.Video -> VideoScreen(library.lib.songs, onFailedToast = { say(it) }, onBack = { back() })
                d.sub == Sub.Editor -> library.lib.song(d.arg)?.let { es ->
                    EditorScreen(es, library.lib.songs, onSaved = { parts, split ->
                        val now = System.currentTimeMillis()
                        library.update { l -> parts.foldIndexed(l) { i, a, p ->
                            val uri = android.net.Uri.fromFile(p.file).toString()
                            val suffix = ctx.getString(if (split) (if (i == 0) R.string.ed_part1 else R.string.ed_part2) else R.string.ed_suffix)
                            a.add(Track(com.ohadsam.osmusic.core.library.DeviceSong.idFor(uri), es.title + " " + suffix, es.artist, p.seconds, uri, device = true), now)
                        } }
                        AppLog.i("edit", "saved ${parts.size} from ${es.id}")
                        say(if (split) R.string.ed_done_split else R.string.ed_done); back()
                    }, onFailedToast = { say(it) }, onBack = { back() }, showEffects = prefs.editorEffects)
                }
                d.sub == Sub.Remix -> library.lib.song(d.arg)?.let { rs ->
                    RemixScreen(rs, library.lib.songs, onSaved = { part ->
                        val uri = android.net.Uri.fromFile(part.file).toString()
                        library.update { it.add(Track(com.ohadsam.osmusic.core.library.DeviceSong.idFor(uri), rs.title + " " + ctx.getString(R.string.rx_suffix), rs.artist, part.seconds, uri, device = true), System.currentTimeMillis()) }
                        AppLog.i("edit", "remix saved from ${rs.id}")
                        say(R.string.rx_done); back()
                    }, onFailedToast = { say(it) }, onBack = { back() })
                }
                d.sub == Sub.Words -> WordsScreen(ui.title, ui.artist, wordsState, wordsText, wordsQuery, { wordsQuery = it }, onEnable = { prefs.syncedLyrics = true; lyricsOn = true },
                    onSearch = { wordsManual = wordsQuery.trim(); wordsGen++ }, onWeb = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(com.ohadsam.osmusic.core.share.LyricsLink.url(ui.title, ui.artist, prefs.lang == "he")))) } }, onBack = { back() })
                d.sub == Sub.History -> HistoryScreen(
                    playLog, history.entries.sortedByDescending { it.lastMs },
                    onPlay = { e -> val s = library.lib.songs.firstOrNull { it.videoId == e.videoId }; player.playTracks(listOf(s?.toTrack() ?: Track(e.videoId, e.title, e.artist, 0)), 0); open(Sub.Now) },
                    onSearch = { e -> ytQuery = e.query; ytLocal = null; open(Sub.YouTube); runSearch(false) },
                    onPlayNext = { e -> player.playNext(library.lib.song(e.videoId)?.toTrack() ?: Track(e.videoId, e.title, e.artist, 0)); queueRev++; say(R.string.play_next_done) },
                    onAddToQueue = { e -> player.addToQueue(library.lib.song(e.videoId)?.toTrack() ?: Track(e.videoId, e.title, e.artist, 0)); queueRev++; say(R.string.hist_m_queued) },
                    onAddToList = { e -> if (!library.lib.contains(e.videoId)) library.update { it.add(Track(e.videoId, e.title, e.artist, 0), now()) }; bulk = Bulk.PLAYLIST to listOf(e.videoId) },
                    onSaveSong = { e -> library.update { if (it.contains(e.videoId)) it else it.add(Track(e.videoId, e.title, e.artist, 0), now()) }; say(R.string.hist_m_saved) },
                    isSaved = { e -> library.lib.contains(e.videoId) },
                    onRemovePlay = { setPlayLog(playLog.remove(it)) }, onRemoveSearch = { setHistory(history.remove(it.query, it.scope)) },
                    onClearPlays = { setPlayLog(playLog.clear()); say(R.string.history_cleared) }, onClearSearches = { setHistory(history.clear()); say(R.string.hist_cleared) }, onBack = { back() })
                d.sub == Sub.Stats -> ListeningScreen(library.lib.songs, now(), onPlay = { s -> player.playTracks(listOf(s.toTrack()), 0); open(Sub.Now) }, onBack = { back() },
                    year = remember(library.lib, playLog) { com.ohadsam.osmusic.core.library.YearSummary.of(library.lib.songs, playLog, java.time.LocalDate.now().year, dancerSetting = prefs.dancer) },
                    tagName = { id -> library.lib.tagDefs.firstOrNull { it.id == id }?.let { if (prefs.lang == "he") it.he else it.en } ?: id }, onShareYear = { shareChooser(ctx, it) })
                d.sub == Sub.Schedule -> {
                    val sources = stations.map { ScheduleSource("radio:" + it.id, "📻 " + it.name(prefs.lang)) } +
                        listOf(ScheduleSource("mix:all", ctx.getString(R.string.sched_mix_all)), ScheduleSource("mix:fav", ctx.getString(R.string.sched_mix_fav)), ScheduleSource("mix:top", ctx.getString(R.string.sched_mix_top))) +
                        library.lib.playlists.map { ScheduleSource("list:" + it.id, "🎵 " + it.name) } +
                        (com.ohadsam.osmusic.core.schedule.ScheduleSongs.picks(library.lib.songs, true, 6) + com.ohadsam.osmusic.core.schedule.ScheduleSongs.picks(library.lib.songs, false)).distinctBy { it.videoId }.map { ScheduleSource(com.ohadsam.osmusic.core.schedule.ScheduleSongs.key(it.videoId), "🎶 " + it.title) }
                    ScheduleScreen(schedules, sources, java.util.Locale(prefs.lang), ScheduleActions(onChange = { list, removed -> schedules = list; ScheduleStore.save(ctx, list, removed) }, onBack = { back() }), shabbatSongKey = com.ohadsam.osmusic.core.schedule.ScheduleSongs.picks(library.lib.songs, true, 1).firstOrNull()?.let { com.ohadsam.osmusic.core.schedule.ScheduleSongs.key(it.videoId) })
                }
                d.sub == Sub.Playlists -> PlaylistsScreen(library.lib, PlaylistsActions(onOpen = { open(Sub.Playlist, it) }, onNew = { newListDialog = true }, onSurprise = ::surprise,
                    onFromTags = { tagListDialog = true }, onFromSearches = ::fromSearches, onSmart = { open(Sub.Smart) }, onWizard = { open(Sub.Smart, "wizard") }, onBack = { back() }, onReceive = onReceive, onShuffle = { id -> playList(id, true, null) }, onImport = { open(Sub.Import) }))
                d.sub == Sub.Playlist -> {
                    val p = d.arg.takeIf { it.isNotEmpty() }?.let { library.lib.playlist(it) }
                    if (p == null) { if (sub == Sub.Playlist) LaunchedEffect(Unit) { back() } } else PlaylistScreen(library.lib, p, ui.songId, plSel, { plSel = it }, PlaylistActions(
                        onPlay = { shuffle, start -> playList(p.id, shuffle, start) }, onRename = { n -> library.update { Playlists.rename(it, p.id, n) } },
                        onDuplicate = { val nid = library.newFolderId(); library.update { Playlists.duplicate(it, p.id, nid, now()) }; say(R.string.pl_duplicated) },
                        onDelete = { undoable(R.string.undo_deleted) { library.update { Playlists.delete(it, p.id) } }; back() },
                        onDownloadAll = { downloadList(p.id) },
                        onDeleteWithSongs = { val gone = SongRepo.exclusive(library.lib, p.id).map { it.videoId }; library.update { Playlists.delete(it, p.id) }; removeSongs(gone); back() }, onKeep = { library.update { Playlists.keep(it, p.id) } },
                        onSort = { by -> library.update { Playlists.sorted(it, p.id, by) } }, onReverse = { library.update { Playlists.reversed(it, p.id) } },
                        onRemove = { ids -> if (p.origin == "smart" || p.origin == "yt-mix") { val gone = ids.mapNotNull { library.lib.song(it)?.artist }; val stay = library.lib.playlistSongs(p.id).filter { it.videoId !in ids }.map { it.artist }; learn { t -> t.artists(gone, false).artists(stay.take(30), true) } }; undoable(R.string.undo_removed) { library.update { Playlists.remove(it, p.id, ids) } } }, onMove = { f, t -> library.update { Playlists.move(it, p.id, f, t) } },
                        onExtract = { ids, n -> val nid = library.newFolderId(); library.update { Playlists.extractChosen(it, p.id, nid, n, ids, now()) }; madeList(nid, n) },
                        onAddToOther = { ids -> bulk = Bulk.PLAYLIST to ids.toList() }, onTag = { ids -> bulk = Bulk.TAG to ids.toList() },
                        onQueue = { id -> library.lib.song(id)?.let { s -> player.addToQueue(s.toTrack()); queueRev++; say(R.string.bulk_queued) } }, onShare = { shareChooser(ctx, ctx.getString(R.string.share_pl_head, p.name) + "\n" + PlaylistShare.encode(p.name, library.lib.playlistSongs(p.id).map { it.toTrack() })) }, onBack = { back() }, onSuggest = runSuggest, onNearby = { if (!com.ohadsam.osmusic.share.NearbyShare.send(ctx, p.name, library.lib.playlistSongs(p.id).map { it.toTrack() })) say(R.string.nearby_none) }), hebrew = prefs.lang == "he")
                }
                d.sub == Sub.Search -> GlobalSearchScreen(gQuery, { gQuery = it }, remember(gQuery, library.lib, history, prefs.lang) { GlobalSearch.run(library.lib, history, gActions, gQuery, prefs.lang) },
                    history.recent("yt", 6), onHit = ::onHit, onBack = { back() },
                    onYouTube = { q -> tab = Tab.Home; ytQuery = q; ytLocal = null; open(Sub.YouTube); runSearch(false) }, suggestions = remember(gQuery, prefs.lang) { com.ohadsam.osmusic.core.suggest.Suggestions.forQuery(gQuery, prefs.lang == "he", 5) }, hebrew = prefs.lang == "he", onSuggest = runSuggest)
                d.sub == Sub.Radio -> RadioScreen(stations, prefs.lang, ui, onPlay = player::playStation, onBack = { back() })
                d.sub == Sub.Logs -> {
                    val entries = remember(logLevel, logQuery, logTick) { AppLog.snapshot(logLevel, logQuery) }
                    LogsScreen(entries, logLevel, logQuery, { logLevel = it }, { logQuery = it },
                        onCopy = { copyText(ctx, AppLog.exportText()) },
                        onShare = { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, AppLog.exportText()), null)) },
                        onClear = { AppLog.clear(); logTick++ }, onBack = { back() },
                        onWhatsApp = { shareWhatsApp(ctx, ctx.getString(R.string.logs_wa_intro) + "\n\n" + AppLog.exportText().takeLast(6000)) })
                }
                else -> when (d.tab) {
                Tab.Home -> HomeScreen(pending?.let { ctx.getString(R.string.update_banner, it.version) }, onUpdate = { tab = Tab.Settings },
                    dayMix = dayMix?.second, onDayMix = { dayMix?.first?.let { player.playTracks(it.map { s -> s.toTrack() }, 0); open(Sub.Now) } }, onKids = { open(Sub.Kids) }, onHistory = { open(Sub.History) }, onSuggest = { open(Sub.Feed) }, onDriving = { open(Sub.Driving) }, onStudio = { open(Sub.Studio) }, easy = LiveLook.easy, shelves = homeShelves,
                    onHoliday = holidayMix?.takeIf { it.isNotEmpty() }?.let { l -> { player.playTracks(l.map { s -> s.toTrack() }, 0); open(Sub.Now) } },
                    holiday = if (prefs.holidayLook) remember(d.tab, d.sub) { com.ohadsam.osmusic.core.calendar.Holidays.current(java.time.LocalDateTime.now()) } else null, hebrew = prefs.lang == "he",
                    resumeLabel = resumeLabel,
                    onClearResume = { prefs.resume = ""; prefs.resumeTitle = ""; prefs.resumeArtist = ""; prefs.resumeList = ""; resumeGen++ },
                    onClearHistory = { setPlayLog(playLog.clear()); setHistory(history.clear()); say(R.string.history_cleared) },
                    dayLabel = songOfDay?.title, onDay = { songOfDay?.let { player.playTracks(listOf(it.toTrack()), 0); open(Sub.Now) } },
                    onResume = {
                        if (resumeStation != null) player.playStation(resumeStation)
                        else if (resume != null && resumeListPlan != null) { val l = library.lib; player.playTracks(resumeListPlan.second.mapNotNull { l.song(it)?.toTrack() ?: if (it == resume.id) Track(resume.id, prefs.resumeTitle, prefs.resumeArtist, 0) else null }, resumeListPlan.third, resume.positionMs) }
                        else if (resume != null) player.playTracks(listOf(library.lib.song(resume.id)?.toTrack() ?: Track(resume.id, prefs.resumeTitle, prefs.resumeArtist, 0)), 0, resume.positionMs)
                    }, onRadio = { open(Sub.Radio) }, onYouTube = { open(Sub.YouTube) }, onLibrary = { open(Sub.Library) }, onPlaylists = { open(Sub.Playlists) }, onSchedule = { open(Sub.Schedule) }, onStats = { open(Sub.Stats) }, onSearch = { gQuery = ""; open(Sub.Search) })
                Tab.Settings -> SettingsScreen(prefs, updater, pending, permissions, onLanguageChange, onThemeChange, onOpenLogs = { open(Sub.Logs) }, onClearHistory = { clearHistoryAsk = true }, onOpenStorage = { open(Sub.Storage) }, onBackup = onBackup, onRestore = onRestore, onMigrate = onMigrate, autoBackupLabel = autoBackupLabel, autoBackupLast = autoBackupLast, onAutoBackupPick = onAutoBackupPick, onAutoBackupOff = onAutoBackupOff, onRadioInfo = { player.refreshRadioInfo() }, onGuide = { tab = Tab.Guide }, onAbout = { tab = Tab.About })
                Tab.Guide -> GuideScreen()
                Tab.About -> AboutScreen()
                }
            }
            }
          }
        }
    }
    }
    }
    trackMenu?.let { t ->
        TrackMenuDialog(t, inLibrary = library.lib.contains(t.id), folders = library.lib.folders,
            onPlay = { player.playTracks(listOf(t), 0); open(Sub.Now) }, onQueue = { player.addToQueue(t) },
            onSave = { f -> library.update { l -> l.add(t, System.currentTimeMillis()).let { if (f != null) it.move(t.id, f) else it } } },
            onMore = { library.update { it.add(t, System.currentTimeMillis()) }; songDialog = t.id },
            onShare = { shareChooser(ctx, ShareText.song(1, t.title, YouTubeLink.watchUrl(t.id))) }, onNearby = { if (!com.ohadsam.osmusic.share.NearbyShare.send(ctx, t.title, listOf(t))) say(R.string.nearby_none) }, onOpenYt = { openOnYouTube(ctx, t.id) }, onClose = { trackMenu = null },
            onSaveFile = { library.update { it.add(t, now()) }; saveToPhone(t.id) },
            onPlaylist = { library.update { it.add(t, now()) }; bulk = Bulk.PLAYLIST to listOf(t.id) }, onLater = { listenLater(t) },
            onVersions = { ytQuery = Versions.query(t); ytLocal = null; open(Sub.YouTube, "v:" + t.id); runSearch(true, t) }, onSelect = { ytSel = Selection().start(t.id) },
            suggestions = remember(t.id, prefs.lang) { com.ohadsam.osmusic.core.suggest.Suggestions.forSong(t.title, t.artist, prefs.lang == "he", 5) }, hebrew = prefs.lang == "he", onSuggest = runSuggest)
    }
    songDialog?.let { vid ->
        val song = library.lib.song(vid)
        if (song == null) songDialog = null else SongDialog(song, library.lib.folders, library.lib.tagDefs, prefs.lang, onTagToggle = { t, on -> library.update { if (on) it.addSongTag(vid, t) else it.removeSongTag(vid, t) } },
            onRename = { n -> library.update { it.rename(vid, n) } }, onRestore = { library.update { it.restoreName(vid) } },
            onMove = { f -> library.update { it.move(vid, f) } }, onOpenYt = { openOnYouTube(ctx, vid) },
            onShare = { shareChooser(ctx, ShareText.song(1, song.title, if (song.device) "" else YouTubeLink.watchUrl(vid))) },
            onRemove = { removeSongs(listOf(vid)); songDialog = null }, onClose = { songDialog = null },
            onPlayback = { s, v -> library.update { it.setPlayback(vid, s, v) }; if (ui.songId == vid) { player.setSpeedVolume(s, v) } },
            onPlaylist = { bulk = Bulk.PLAYLIST to listOf(vid); songDialog = null },
            onPlayNext = { player.playNext(song.toTrack()); say(R.string.play_next_done); songDialog = null },
            onSaveFile = { saveToPhone(vid) }, onShareFile = { shareAsk = song.file ?: song.fileUri },
            onDeleteFile = { Saves.release(ctx, vid); library.update { Cleanup.deleteFile(it, vid) }; rescan() }, onUnarchive = { library.update { Cleanup.unarchive(it, vid) } },
            onStudio = { songDialog = null; if (ui.isPlaying) player.toggle(); open(Sub.Studio, vid) })
    }
    karaoke?.let { (name, pct) -> KaraokeProgressDialog(name, pct, onCancel = { karaokeJob?.cancel(); karaokeJob = null; karaoke = null }) }
    if (tagsDialog) TagsDialog(library.lib, prefs.lang,
        onAdd = { he, en -> library.update { it.addTag(library.newFolderId(), he, en) } }, onEdit = { id, he, en -> library.update { it.editTag(id, he, en) } },
        onHide = { id, h -> library.update { it.hideTag(id, h) } }, onMerge = { f, i -> library.update { it.mergeTags(f, i) }; libTags = libTags.split(',').filter { it != f }.joinToString(",") },
        onDelete = { id -> library.update { it.deleteTag(id) }; libTags = libTags.split(',').filter { it != id }.joinToString(",") },
        onReset = { library.update { it.resetTags() } }, onClose = { tagsDialog = false })
    if (foldersDialog) FoldersDialog(library.lib,
        onAdd = { n -> library.update { it.addFolder(library.newFolderId(), n) } }, onRename = { id, n -> library.update { it.renameFolder(id, n) } },
        onDelete = { id -> if (libView == "f:$id") libView = "recent"; library.update { it.deleteFolder(id) } },
        onDefault = { id -> library.update { it.setDefaultFolder(id) } }, onLearn = { on -> library.update { it.setLearn(on) } }, onClose = { foldersDialog = false })
    dupAsk?.let { d ->
        AlertDialog(onDismissRequest = { dupAsk = null }, title = { Text(stringResource(R.string.dup_title)) },
            text = { Text(stringResource(R.string.dup_body, d.have.title) + "\n" + stringResource(if (d.have.device || d.have.file != null) R.string.dup_file else R.string.dup_link)) },
            confirmButton = { TextButton(onClick = { player.playTracks(listOf(d.have.toTrack()), 0); dupAsk = null; open(Sub.Now) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dup_use)) } },
            dismissButton = { TextButton(onClick = { player.playTracks(d.list, d.index); dupAsk = null; open(Sub.Now) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dup_anyway)) } })
    }
    bulk?.let { (kind, ids) ->
        val done = { Toast.makeText(ctx, ctx.getString(R.string.bulk_done, ids.size), Toast.LENGTH_SHORT).show(); bulk = null; ytSel = ytSel.exit(); libSel = libSel.exit(); plSel = plSel.exit() }
        val close = { bulk = null }
        when (kind) {
            Bulk.PLAYLIST -> PickPlaylistDialog(library.lib.playlists, ctx.getString(R.string.bulk_saved_note),
                onPick = { id -> library.update { Playlists.add(it, id, ids) }; done() },
                onNew = { n -> val nid = library.newFolderId(); library.update { Playlists.create(it, nid, n, ids, now()) }; done() }, onClose = close)
            Bulk.UNTAG -> ChooseDialog(stringResource(R.string.pick_untag_title), library.lib.tagDefs.filter { !it.hidden }.map { it.id to it.name(prefs.lang) }, { t -> library.update { l -> ids.fold(l) { a, v -> if (t in (a.song(v)?.tags ?: emptySet())) a.removeSongTag(v, t) else a } }; done() }, close)
            Bulk.TAG -> ChooseDialog(stringResource(R.string.pick_tag_title), library.lib.tagDefs.filter { !it.hidden }.map { it.id to it.name(prefs.lang) }, { t -> library.update { it.addTagToSongs(ids.toSet(), t) }; done() }, close)
            Bulk.FOLDER -> ChooseDialog(stringResource(R.string.pick_folder_title), listOf("" to ctx.getString(R.string.folder_none)) + library.lib.folders.map { it.id to "📁 " + it.name },
                { f -> library.update { l -> ids.fold(l) { a, v -> a.move(v, f.ifEmpty { null }) } }; done() }, close)
            Bulk.DELETE -> ConfirmDialog(stringResource(R.string.bulk_delete_confirm, ids.size), stringResource(R.string.bulk_delete), { removeSongs(ids); done() }, close)
            else -> {}
        }
    }
    if (newListDialog) NameDialog(stringResource(R.string.pl_new), stringResource(R.string.pl_new_name_hint), "", stringResource(R.string.pl_create), { n -> val id = library.newFolderId(); library.update { Playlists.create(it, id, n, emptyList(), now()) }; madeList(id, n) }) { newListDialog = false }
    if (tagListDialog) TagPlaylistDialog(library.lib.tagDefs, prefs.lang, { tags, all -> library.lib.list(View.All, "", now(), tagFilter = tags, matchAll = all).size },
        { n, tags, all -> val id = library.newFolderId(); library.update { l -> Playlists.create(l, id, n, l.list(View.All, "", now(), tagFilter = tags, matchAll = all).map { it.videoId }, now(), origin = "tags") }; madeList(id, n) }) { tagListDialog = false }
    if (clearHistoryAsk) ConfirmDialog(stringResource(R.string.hist_clear_confirm), stringResource(R.string.hist_clear), { setHistory(history.clear()); say(R.string.hist_cleared) }) { clearHistoryAsk = false }
    if (moreOpen) AlertDialog(onDismissRequest = { moreOpen = false }, title = { Text(stringResource(R.string.nav_more)) },
        text = { Column {
            listOf(Triple("⚙", R.string.nav_settings) { tab = Tab.Settings; sub = null; trail = Trail() }, Triple("🎛", R.string.studio_title) { tab = Tab.Home; sub = null; trail = Trail(); open(Sub.Studio) },
                Triple("?", R.string.nav_guide) { tab = Tab.Guide; sub = null; trail = Trail() }, Triple("i", R.string.nav_about) { tab = Tab.About; sub = null; trail = Trail() }).forEach { (g, label, go) ->
                TextButton(onClick = { moreOpen = false; go() }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(g + "  " + stringResource(label), Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium) }
            }
        } }, confirmButton = {}, dismissButton = { TextButton(onClick = { moreOpen = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.close)) } })
    if (saveSessionAsk) NameDialog(stringResource(R.string.queue_save), stringResource(R.string.pl_new_name_hint), stringResource(R.string.queue_save_name), stringResource(R.string.pl_create), { n -> saveSessionAsk = false; saveSession(null, n) }) { saveSessionAsk = false }
    if (pickSessionList) PickPlaylistDialog(library.lib.playlists, null, onPick = { id -> pickSessionList = false; saveSession(id, "") },
        onNew = { n -> pickSessionList = false; saveSession(null, n) }, onClose = { pickSessionList = false })
    shareAsk?.let { f -> ConfirmDialog(stringResource(R.string.share_file_note), stringResource(R.string.share_file_ok), { runCatching { Saves.share(ctx, f) } }) { shareAsk = null } }
    pending?.let { f ->
        if (promptUpdate && !showWelcome) UpdatePrompt(updater, f, onLater = { prefs.updateLater = f.version; promptUpdate = false }, onDone = { promptUpdate = false })
    }
    if (showWelcome) WelcomeTour(onDone = { showWelcome = false; prefs.welcomed = true })
    if (showWhatsNew) {
        AlertDialog(
            onDismissRequest = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME },
            title = { Text(stringResource(R.string.whatsnew_title, BuildConfig.VERSION_NAME)) },
            text = { Text(stringResource(R.string.whatsnew_body)) },
            confirmButton = { TextButton(onClick = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
        )
    }
}

/** Where the person is: the tab (or the opened screen with its argument) and how deep the trail is. Two places are the same screen when [key] matches (the depth alone never restarts a transition). */
private data class Dest(val tab: Tab, val sub: Sub?, val arg: String, val depth: Int) {
    val key: Any get() = if (sub != null) sub to arg else tab
}

/**
 * The transition between two places. Deeper: the new screen slides in from the end side while the old one drifts away; back: the reverse (the old one on top);
 * the player rises from the bottom and sinks back; a tab change cross-fades. Mirrored for right-to-left; none at all when the phone has animations off.
 */
private fun navTransition(from: Dest, to: Dest, rtl: Boolean, still: Boolean): androidx.compose.animation.ContentTransform {
    val none = androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
    if (still) return none
    val ms = 300; val ease = androidx.compose.animation.core.FastOutSlowInEasing; val k = if (rtl) -1 else 1
    fun shift(w: Int, f: Float) = (w * 0.25f * f).toInt() * k
    return when {
        to.sub == Sub.Now && from.sub != Sub.Now ->
            (androidx.compose.animation.slideInVertically(tween(ms + 60, easing = ease)) { it / 12 } + androidx.compose.animation.fadeIn(tween(ms))) togetherWith androidx.compose.animation.fadeOut(tween(ms)) // the card itself grows out of the mini player (shared bounds)
        from.sub == Sub.Now && to.sub != Sub.Now ->
            (androidx.compose.animation.fadeIn(tween(ms)) togetherWith (androidx.compose.animation.slideOutVertically(tween(ms + 60, easing = ease)) { it / 12 } + androidx.compose.animation.fadeOut(tween(ms)))).apply { targetContentZIndex = -1f }
        to.depth > from.depth ->
            (androidx.compose.animation.slideInHorizontally(tween(ms, easing = ease)) { shift(it, 1f) } + androidx.compose.animation.fadeIn(tween(ms))) togetherWith
                (androidx.compose.animation.slideOutHorizontally(tween(ms, easing = ease)) { shift(it, -1f) } + androidx.compose.animation.fadeOut(tween(ms / 2)))
        to.depth < from.depth ->
            (androidx.compose.animation.slideInHorizontally(tween(ms, easing = ease)) { shift(it, -1f) } + androidx.compose.animation.fadeIn(tween(ms))) togetherWith
                (androidx.compose.animation.slideOutHorizontally(tween(ms, easing = ease)) { shift(it, 1f) } + androidx.compose.animation.fadeOut(tween(ms / 2)))
        else -> androidx.compose.animation.fadeIn(tween(220, delayMillis = 60)) togetherWith androidx.compose.animation.fadeOut(tween(120))
    }.also { if (to.depth < from.depth && from.sub != Sub.Now) it.targetContentZIndex = -1f }
}
