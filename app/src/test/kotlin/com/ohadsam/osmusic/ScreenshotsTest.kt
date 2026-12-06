package com.ohadsam.osmusic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.ohadsam.osmusic.ui.AboutScreen
import com.ohadsam.osmusic.ui.GuideScreen
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.log.LogEntry
import com.ohadsam.osmusic.core.perm.PermState
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.player.PlayState
import com.ohadsam.osmusic.player.PlayerUi
import com.ohadsam.osmusic.ui.HomeScreen
import com.ohadsam.osmusic.ui.LogsScreen
import com.ohadsam.osmusic.ui.MiniPlayer
import com.ohadsam.osmusic.ui.PermRow
import com.ohadsam.osmusic.ui.RadioScreen
import com.ohadsam.osmusic.ui.NowPlayingScreen
import com.ohadsam.osmusic.core.youtube.SearchSort
import com.ohadsam.osmusic.ui.DancerSprite
import com.ohadsam.osmusic.ui.EqualizerBars
import com.ohadsam.osmusic.core.dance.Anim
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.ui.PlayerActions
import com.ohadsam.osmusic.ui.YouTubeScreen
import com.ohadsam.osmusic.ui.LibraryScreen
import com.ohadsam.osmusic.ui.LibraryFilter
import com.ohadsam.osmusic.ui.LibraryActions
import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.ui.OsMusicTheme
import com.ohadsam.osmusic.ui.SettingsScreen
import com.ohadsam.osmusic.update.UpdateSource
import com.ohadsam.osmusic.update.Updater
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.search.GlobalAction
import com.ohadsam.osmusic.core.search.GlobalSearch
import com.ohadsam.osmusic.core.search.SearchHistory
import com.ohadsam.osmusic.ui.GlobalSearchScreen
import com.ohadsam.osmusic.ui.PlaylistActions
import com.ohadsam.osmusic.ui.PlaylistScreen
import com.ohadsam.osmusic.ui.PlaylistsActions
import com.ohadsam.osmusic.ui.PlaylistsScreen
import com.ohadsam.osmusic.core.library.Cleanup
import com.ohadsam.osmusic.ui.StorageActions
import com.ohadsam.osmusic.ui.StorageScreen
import org.junit.Rule
import org.junit.Test

/**
 * Screenshots of every screen in Hebrew + English x dark + light. CI records them (`recordPaparazziDebug`) and uploads them as the
 * "screenshots" artifact: they are the pictures for the guide and the store (never drawn by hand), and the proof that every screen renders.
 */
class ScreenshotsTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val store = object : SettingsStore {
        override var lang = "he"; override var theme = "dark"; override var autoUpdateCheck = true; override var lastUpdateCheck = 0L; override var keepScreenOn = false; override var dancer = "auto"; override var visualizer = true; override var dancerCount = 1; override var dancerMix = true; override var songBackground = true; override var holidayLook = true; override var backdrop = "violet"; override var liveBackdrop = true; override var fadeSec = 0; override var leveling = false; override var eqMode = "real"; override var saveWifiOnly = true
    }
    private val updater = object : UpdateSource {
        override suspend fun check() = Updater.Check.UpToDate
        override suspend fun downloadAndInstall(a: Updater.Check.Available, onProgress: (Int) -> Unit, onVerifying: () -> Unit): String? = null
        override fun canInstall() = true
    }

    private fun shoot(screen: String, stress: Boolean = false, content: @Composable () -> Unit) {
        if (stress) { // the hard case: a 320 dp wide phone with the largest font (200 percent), Hebrew, both themes
            for (theme in listOf("dark", "light")) {
                paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(locale = "he", screenWidth = 880, screenHeight = 2200, fontScale = 2f))
                store.lang = "he"; store.theme = theme
                paparazzi.snapshot("stress_${screen}_he_$theme") {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { OsMusicTheme(theme) { com.ohadsam.osmusic.ui.AppBackdrop { content() } } }
                }
            }
        }
        for (lang in listOf("he", "en")) for (theme in listOf("dark", "light")) {
            paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(locale = lang))
            store.lang = lang; store.theme = theme
            paparazzi.snapshot("${screen}_${lang}_$theme") {
                CompositionLocalProvider(LocalLayoutDirection provides if (lang == "he") LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    OsMusicTheme(theme) { com.ohadsam.osmusic.ui.AppBackdrop { content() } }
                }
            }
        }
    }

    @Test fun home() = shoot("home", stress = true) { HomeScreen(updateBanner = null, onUpdate = {}) }
    @Test fun homeWithUpdate() = shoot("home-update") { HomeScreen(updateBanner = "0.2.0", onUpdate = {}) }
    @Test fun guide() = shoot("guide") { GuideScreen() }
    @Test fun homeHoliday() = shoot("home-holiday") { HomeScreen(updateBanner = null, onUpdate = {}, holiday = com.ohadsam.osmusic.core.calendar.Holiday.HANUKKAH, hebrew = store.lang == "he", onHoliday = {}, dayMix = if (store.lang == "he") "שירי הערב שלך" else "Your evening songs") }
    @Test fun kids() = shoot("kids", stress = true) { com.ohadsam.osmusic.ui.KidsScreen(sampleLibrary().songs, sampleLibrary().songs.firstOrNull()?.videoId, true, {}, {}, {}) }
    @Test fun dancerCrew() = shoot("dancer-crew") {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (n in 1..3) com.ohadsam.osmusic.ui.PlayerStage(com.ohadsam.osmusic.core.dance.Crew.pick("beanie", n, true, "k"), visualizer = true, playing = false)
        }
    }
    @Test fun listening() = shoot("listening", stress = true) { com.ohadsam.osmusic.ui.ListeningScreen(sampleLibrary().songs, 1_767_000_000_000L, onPlay = {}, onBack = {}, year = com.ohadsam.osmusic.core.library.YearSummary.of(sampleLibrary().songs, com.ohadsam.osmusic.core.history.PlayLog(), 2025, java.time.ZoneId.of("UTC"), "mochi").let { if (it.isEmpty) com.ohadsam.osmusic.core.library.YearSummary(2025, 12, 40, 80, sampleLibrary().songs.take(1), listOf("calm" to 5, "dance" to 3), "mochi") else it }) }
    @Test fun history() = shoot("history", stress = true) {
        val now = 1_767_000_000_000L
        val log = com.ohadsam.osmusic.core.history.PlayLog().record(com.ohadsam.osmusic.core.history.PlayEntry("a", if (store.lang == "he") "שיר ראשון" else "First song", "Artist", now - 90_000_000L)).record(com.ohadsam.osmusic.core.history.PlayEntry("b", if (store.lang == "he") "שיר שני" else "Second song", "Artist", now))
        com.ohadsam.osmusic.ui.HistoryScreen(log, SearchHistory().record("queen", now, "yt").entries, {}, {}, {}, {}, {}, {}, {})
    }
    @Test fun about() = shoot("about") { AboutScreen() }
    @Test fun homeResume() = shoot("home-resume") { HomeScreen(updateBanner = null, onUpdate = {}, resumeLabel = if (store.lang == "he") "גלגלצ" else "Galgalatz") }
    @Test fun settings() = shoot("settings", stress = true) { SettingsScreen(store, updater, null, perms, {}, {}, {}) }

    private val perms = listOf(
        PermRow(R.string.perm_notifications, R.string.perm_notifications_why, PermState.GRANTED) {},
        PermRow(R.string.perm_battery, R.string.perm_battery_why, PermState.ASK) {},
        PermRow(R.string.perm_install, R.string.perm_install_why, PermState.BLOCKED) {},
    )
    private val stations = listOf(
        RadioStation("galgalatz", "גלגלצ", "Galgalatz", listOf("https://example.com/a")),
        RadioStation("reshet-gimmel", "רשת ג'", "Reshet Gimmel", listOf("https://example.com/b")),
        RadioStation("galei-tzahal", "גלי צה\"ל", "Galei Tzahal", listOf("https://example.com/c")),
        RadioStation("99fm", "99FM", "99FM", listOf("https://example.com/d")),
    )

    @Test fun radio() = shoot("radio", stress = true) {
        Column { RadioScreen(stations, store.lang, PlayerUi("radio:galgalatz", stations[0].name(store.lang), "", PlayState.PLAYING), {}, {}) }
    }
    @Test fun miniPlayer() = shoot("mini-player") {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) { MiniPlayer(PlayerUi("radio:galgalatz", stations[0].name(store.lang), "", PlayState.PLAYING), {}, {}) }
    }
    @Test fun logs() = shoot("logs") {
        val t = 1_767_000_000_000L
        val entries = listOf(LogEntry(t + 5000, Level.ERROR, "radio", "galgalatz: ERROR_CODE_IO_NETWORK_CONNECTION_FAILED"),
            LogEntry(t + 3000, Level.INFO, "radio", "play galgalatz (url #0)"), LogEntry(t, Level.INFO, "app", "start 0.2.0"))
        LogsScreen(entries, Level.DEBUG, "", {}, {}, {}, {}, {}, {})
    }

    private val tracks = listOf(
        Track("dQw4w9WgXcQ", "Yerushalayim Shel Zahav", "Naomi Shemer", 214, uploadedMs = 1_600_000_000_000, views = 2_500_000), Track("aaaaaaaaaaa", "Hatikva", "Israel Philharmonic", 187, uploadedMs = 1_700_000_000_000, views = 340_000),
        Track("bbbbbbbbbbb", "Ani Ve'ata", "Arik Einstein", 232),
    )
    @Test fun youtube() = shoot("youtube", stress = true) {
        YouTubeScreen("naomi shemer", {}, tracks, false, null, PlayerUi("yt:dQw4w9WgXcQ", "", "", PlayState.PLAYING), setOf("aaaaaaaaaaa"), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {})
    }
    @Test fun youtubeEmpty() = shoot("youtube-empty") { YouTubeScreen("", {}, emptyList(), false, null, PlayerUi(), emptySet(), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {}) }
    @Test fun nowPlayingSong() = shoot("now-song", stress = true) {
        NowPlayingScreen(PlayerUi("yt:dQw4w9WgXcQ", tracks[0].title, "", PlayState.PLAYING, artist = tracks[0].artist, speed = 1.25f, shuffle = true, repeat = 1, hasNext = true, hasPrevious = true), 83_000, 214_000, 0.7f, saved = false, actions = PlayerActions(), onBack = {}, stage = { stillStage("noodle") })
    }
    @Test fun nowPlayingRepeatOne() = shoot("now-repeat-one") {
        NowPlayingScreen(PlayerUi("yt:aaaaaaaaaaa", tracks[1].title, "", PlayState.PAUSED, artist = tracks[1].artist, repeat = 2, hasNext = true), 20_000, 187_000, 0.7f, saved = true, actions = PlayerActions(), onBack = {}, stage = { stillStage("pip", Anim.IDLE, 0) })
    }
    @Test fun nowPlayingBlocked() = shoot("now-blocked") {
        NowPlayingScreen(PlayerUi("yt:dQw4w9WgXcQ", tracks[0].title, "", PlayState.ERROR, error = "YT_BLOCKED", artist = tracks[0].artist), 0, 0, 0.7f, saved = false, actions = PlayerActions(), onBack = {})
    }
    @Test fun youtubeNone() = shoot("youtube-none") { YouTubeScreen("qqqq", {}, emptyList(), false, R.string.yt_none, PlayerUi(), emptySet(), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {}) }
    @Test fun youtubeOffline() = shoot("youtube-offline") { YouTubeScreen("naomi", {}, emptyList(), false, R.string.yt_failed, PlayerUi(), emptySet(), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {}) }
    /** All six dancers in their groove loop (frames 1-4): the proof that every sprite sheet loads and stands on the same line. */
    @Test fun dancers() = shoot("dancers") {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (d in com.ohadsam.osmusic.core.dance.Dancers.ids) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) { for (f in 0..3) DancerSprite(d, Anim.GROOVE, f, 64.dp) }
        }
    }
    /** The splash at its busiest moment: base symbol with six bars bouncing (proves all seven layers stack exactly). */
    @Test fun logoSplash() = shoot("logo-splash") {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { com.ohadsam.osmusic.ui.LogoFrame(0.45f, 240.dp) }
    }
    /** Every illustrated playlist cover and holiday symbol on one sheet. */
    @Test fun artSheet() = shoot("art") {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in com.ohadsam.osmusic.core.library.CoverArt.ids.chunked(4)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (c in row) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.ohadsam.osmusic.ui.ArtRes.cover(c)!!), null, Modifier.size(72.dp))
            }
            for (row in com.ohadsam.osmusic.core.calendar.Holiday.values().toList().chunked(4)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (h in row) androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.ohadsam.osmusic.ui.ArtRes.holiday(h)), null, Modifier.size(72.dp))
            }
        }
    }
    private val bars = floatArrayOf(0.35f, 0.6f, 0.85f, 0.7f, 0.5f, 0.65f, 0.4f, 0.55f, 0.3f, 0.45f, 0.25f, 0.15f)
    @androidx.compose.runtime.Composable private fun stillStage(dancer: String, anim: Anim = Anim.GROOVE, frame: Int = 2) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DancerSprite(dancer, anim, frame, 200.dp); EqualizerBars(bars, Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 32.dp))
        }
    }
    @Test fun nowPlayingRadio() = shoot("now-radio") {
        NowPlayingScreen(PlayerUi("radio:galgalatz", stations[0].name(store.lang), "", PlayState.PLAYING), 0, 0, 0.7f, saved = false, actions = PlayerActions(), onBack = {})
    }

    private fun sampleLibrary() = Library().addFolder("f1", if (store.lang == "he") "לילדים" else "Kids").addFolder("f2", if (store.lang == "he") "חגים" else "Holidays")
        .add(tracks[0], 1_767_000_000_000L).add(tracks[1], 1_767_000_100_000L).add(tracks[2], 1_767_000_200_000L).add(Track("fa1b2c3d4e5", if (store.lang == "he") "שיר ליום הולדת (מהטלפון)" else "Birthday song (from the phone)", "", 95, "content://x/1", device = true), 1_767_000_300_000L)
        .addSongTag("aaaaaaaaaaa", "independence").addSongTag("dQw4w9WgXcQ", "kids").toggleFavorite("dQw4w9WgXcQ").move("aaaaaaaaaaa", "f2").recordPlay("dQw4w9WgXcQ", 1_767_000_300_000L)
    @Test fun library() = shoot("library", stress = true) {
        LibraryScreen(sampleLibrary(), LibraryFilter(), 1_767_100_000_000L, "dQw4w9WgXcQ", store.lang, LibraryActions())
    }
    @Test fun libraryEmpty() = shoot("library-empty") { LibraryScreen(Library(), LibraryFilter(), 0L, null, store.lang, LibraryActions()) }
    @Test fun libraryByTag() = shoot("library-tags") {
        LibraryScreen(sampleLibrary(), LibraryFilter(tags = setOf("independence", "hebrew"), matchAll = false), 1_767_100_000_000L, null, store.lang, LibraryActions())
    }
    private fun listLib() = sampleLibrary().let { l -> Playlists.create(Playlists.create(l, "p1", if (store.lang == "he") "נסיעה ארוכה" else "Road trip", l.songs.map { it.videoId }, 1_767_000_400_000L), "p2", if (store.lang == "he") "מיקס הפתעה" else "Surprise mix", l.songs.take(2).map { it.videoId }, 1_767_000_500_000L, temp = true, origin = "surprise") }
    @Test fun playlists() = shoot("playlists", stress = true) { PlaylistsScreen(listLib(), PlaylistsActions()) }
    @Test fun playlistsEmpty() = shoot("playlists-empty") { PlaylistsScreen(Library(), PlaylistsActions()) }
    @Test fun playlistDetail() = shoot("playlist", stress = true) { val l = listLib(); PlaylistScreen(l, l.playlist("p1")!!, "dQw4w9WgXcQ", Selection(), {}, PlaylistActions()) }
    @Test fun playlistSelecting() = shoot("playlist-select") { val l = listLib(); PlaylistScreen(l, l.playlist("p1")!!, null, Selection(setOf("dQw4w9WgXcQ", "aaaaaaaaaaa"), true), {}, PlaylistActions()) }
    @Test fun playlistTemp() = shoot("playlist-temp") { val l = listLib(); PlaylistScreen(l, l.playlist("p2")!!, null, Selection(), {}, PlaylistActions()) }
    @Test fun globalSearch() = shoot("global-search", stress = true) {
        val l = listLib(); val h = SearchHistory().record("שלום חנוך", 1, "yt")
        val acts = listOf(GlobalAction("settings", if (store.lang == "he") "הגדרות" else "Settings", if (store.lang == "he") "הגדרות" else "Settings", "settings הגדרות"))
        val q = if (store.lang == "he") "ה" else "s"
        GlobalSearchScreen(q, {}, GlobalSearch.run(l, h, acts, q, store.lang), h.recent("yt"), {}, {})
    }
    @Test fun globalSearchEmpty() = shoot("global-search-empty") { GlobalSearchScreen("", {}, emptyList(), SearchHistory().record("שלום חנוך", 1, "yt").record("queen", 2, "yt").recent("yt"), {}, {}) }
    @Test fun youtubeHistory() = shoot("youtube-history") {
        val h = SearchHistory().record("שלום חנוך", 1, "yt").record("queen", 2, "yt").record("queen", 3, "yt")
        YouTubeScreen("", {}, emptyList(), false, null, PlayerUi(), emptySet(), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {}, recent = h.recent("yt"), often = h.frequent("yt"))
    }
    @Test fun youtubeLocal() = shoot("youtube-local") {
        YouTubeScreen(if (store.lang == "he") "יום הולדת" else "birthday", {}, emptyList(), false, null, PlayerUi(), emptySet(), SearchSort.NEWEST, {}, "", {}, {}, { _, _ -> }, {}, {}, local = sampleLibrary().songs.takeLast(2))
    }
    @Test fun libraryFilter() = shoot("library-select") {
        val l = sampleLibrary()
        LibraryScreen(l, LibraryFilter(), 1_767_100_000_000L, null, store.lang, LibraryActions(sel = Selection(setOf(l.songs[0].videoId, l.songs[1].videoId), true)))
    }
    private fun savedLib() = sampleLibrary().let { l -> Cleanup.markSaved(Cleanup.markSaved(Cleanup.markSaved(l, "aaaaaaaaaaa", "file:///a", 4_200_000, 1_000_000_000_000L), "dQw4w9WgXcQ", "file:///b", 3_100_000, 1_767_000_000_000L), "fa1b2c3d4e5", "file:///c", 900_000, 1_767_000_000_000L) }
    @Test fun storage() = shoot("storage", stress = true) { StorageScreen(savedLib(), 1_767_000_000_000L + 100 * Cleanup.DAY, emptyMap(), StorageActions()) }
    @Test fun storageBudget() = shoot("storage-budget") { StorageScreen(savedLib(), 1_767_000_000_000L + 100 * Cleanup.DAY, emptyMap(), StorageActions(), budgetMb = 500) }
    @Test fun storageEmpty() = shoot("storage-empty") { StorageScreen(Library(), 0L, emptyMap(), StorageActions()) }
    @Test fun smartSearch() = shoot("smart", stress = true) { com.ohadsam.osmusic.ui.SmartScreen(store.lang == "he", false, { _, _ -> }, emptyList(), { _, _ -> }, { _, _ -> }, {}, {}) }
    @Test fun schedule() = shoot("schedule", stress = true) {
        val sources = listOf(com.ohadsam.osmusic.ui.ScheduleSource("radio:galgalatz", "📻 " + stations[0].name(store.lang)), com.ohadsam.osmusic.ui.ScheduleSource("mix:fav", "🔀 Favorites"))
        com.ohadsam.osmusic.ui.ScheduleScreen(
            listOf(com.ohadsam.osmusic.core.schedule.Schedule("a", "Wake up", 6, 45, com.ohadsam.osmusic.core.schedule.Schedule.WEEKDAYS, "radio:galgalatz", 10, 60), com.ohadsam.osmusic.core.schedule.Schedule("b", "", 22, 0, 0, "mix:fav", 0, 30, false)),
            sources, java.util.Locale(store.lang), com.ohadsam.osmusic.ui.ScheduleActions(), now = 1_796_000_000_000L)
    }

    @Test fun driving() = shoot("driving", stress = true) {
        com.ohadsam.osmusic.ui.DrivingScreen(PlayerUi("yt:dQw4w9WgXcQ", tracks[0].title, "", PlayState.PLAYING, artist = tracks[0].artist, hasNext = true, hasPrevious = true), 0.7f, PlayerActions(), {})
    }

    @Test fun smartWizard() = shoot("smart-wizard", stress = true) { com.ohadsam.osmusic.ui.SmartScreen(store.lang == "he", true, { _, _ -> }, emptyList(), { _, _ -> }, { _, _ -> }, {}, {}) }
}
