package com.ohadsam.osmusic

import android.content.Context

/** What the Settings screen needs from storage (an interface so screenshot tests can pass a fake). */
interface SettingsStore {
    var lang: String
    var theme: String
    var autoUpdateCheck: Boolean
    var lastUpdateCheck: Long
    var keepScreenOn: Boolean
    /** "auto" (a dancer per song) | beanie | noodle | pip | boxy | mochi | cloudy | "off" */
    var dancer: String
    var visualizer: Boolean
    /** 1-3 dancers, different characters or the same, and the blurred song picture behind the player. */
    var dancerCount: Int
    var dancerMix: Boolean
    var songBackground: Boolean
    /** The colour family of the glow (violet, ocean, sunset, forest) and whether the player's glow pulses with the music. */
    var backdrop: String
    var liveBackdrop: Boolean
    /** Seconds of fade between songs (0 = off) and whether loud songs are turned down to an even level. */
    var fadeSec: Int
    var leveling: Boolean
    /** Dress the Home screen up on holidays (default on). */
    var holidayLook: Boolean
    /** "real" (the music's own sound, default) or "demo" (our animated bars). */
    var eqMode: String
    /** Saving songs on the phone waits for Wi-Fi (default on: protects the mobile data). */
    var saveWifiOnly: Boolean
    /** Radio: show the song, artist and programme now on air, and ask the station's own site for them (default on). Off = nothing is asked and nothing is shown. */
    var radioInfo: Boolean get() = true; set(_) {}
    /** Bigger text (a step from `TextScale`), stronger contrast, and the driving screen's choices (stay awake, dimmed). Defaults let test fakes ignore them. */
    var textScale: Float get() = 1f; set(_) {}
    var highContrast: Boolean get() = false; set(_) {}
    var driveAwake: Boolean get() = true; set(_) {}
    var driveDim: Boolean get() = false; set(_) {}
    /** Easy mode: Home shows only six big buttons. */
    var easyMode: Boolean get() = false; set(_) {}
    /** "full" (icons and names, default) or "compact" (icons only, with a peek button). */
    var density: String get() = "full"; set(_) {}
    /** Show the sound-effects section (echo, reverb, bass, treble) in the song editor. */
    var editorEffects: Boolean get() = true; set(_) {}
}

/** Per-device preferences (language, theme, update bookkeeping). The only thing stored in P0; never leaves the phone. */
class Prefs(context: Context) : SettingsStore {
    private val sp = context.applicationContext.getSharedPreferences("os_music_prefs", Context.MODE_PRIVATE)

    init { // the look that is shown everywhere starts from what was saved
        com.ohadsam.osmusic.ui.LiveLook.backdrop = com.ohadsam.osmusic.core.theme.ThemeRule.cleanBackdrop(sp.getString("backdrop", "violet"))
        com.ohadsam.osmusic.ui.LiveLook.holidays = sp.getBoolean("holiday_look", true)
        com.ohadsam.osmusic.ui.LiveLook.timeGlow = sp.getString("theme", "dark") == "time"
        com.ohadsam.osmusic.ui.LiveLook.textScale = com.ohadsam.osmusic.core.access.TextScale.clean(sp.getFloat("text_scale", 1f))
        com.ohadsam.osmusic.ui.LiveLook.contrast = sp.getBoolean("high_contrast", false)
        com.ohadsam.osmusic.ui.LiveLook.compact = sp.getString("density", "full") == "compact"
        com.ohadsam.osmusic.ui.LiveLook.easy = sp.getBoolean("easy_mode", false)
    }

    override var lang: String
        get() = sp.getString("lang", "he").let { if (it == "en") "en" else "he" } // Hebrew is the default
        set(v) { sp.edit().putString("lang", if (v == "en") "en" else "he").apply() }

    /** "dark" (default) | "light" | "system" */
    override var theme: String
        get() = com.ohadsam.osmusic.core.theme.ThemeRule.clean(sp.getString("theme", "dark"))
        set(v) { sp.edit().putString("theme", v).apply(); com.ohadsam.osmusic.ui.LiveLook.timeGlow = v == "time" }

    override var autoUpdateCheck: Boolean
        get() = sp.getBoolean("auto_update", true)
        set(v) { sp.edit().putBoolean("auto_update", v).apply() }

    override var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0L)
        set(v) { sp.edit().putLong("last_update_check", v).apply() }

    override var keepScreenOn: Boolean
        get() = sp.getBoolean("keep_screen_on", false)
        set(v) { sp.edit().putBoolean("keep_screen_on", v).apply() }

    override var dancer: String
        get() = sp.getString("dancer", "auto").let { if (it == "off" || it in com.ohadsam.osmusic.core.dance.Dancers.ids) it!! else "auto" }
        set(v) { sp.edit().putString("dancer", v).apply() }

    /** How many dancers (1-3), whether they are different characters, and whether the song's own picture is shown (blurred) behind the player. */
    override var dancerCount: Int
        get() = com.ohadsam.osmusic.core.dance.Crew.clampCount(sp.getInt("dancer_count", 1))
        set(v) { sp.edit().putInt("dancer_count", com.ohadsam.osmusic.core.dance.Crew.clampCount(v)).apply() }
    override var dancerMix: Boolean
        get() = sp.getBoolean("dancer_mix", true)
        set(v) { sp.edit().putBoolean("dancer_mix", v).apply() }
    override var songBackground: Boolean
        get() = sp.getBoolean("song_background", true)
        set(v) { sp.edit().putBoolean("song_background", v).apply() }
    override var fadeSec: Int
        get() = com.ohadsam.osmusic.core.playback.Transition.clean(sp.getInt("fade_sec", 0))
        set(v) { sp.edit().putInt("fade_sec", com.ohadsam.osmusic.core.playback.Transition.clean(v)).apply() }
    override var leveling: Boolean
        get() = sp.getBoolean("leveling", false)
        set(v) { sp.edit().putBoolean("leveling", v).apply() }
    override var backdrop: String
        get() = com.ohadsam.osmusic.core.theme.ThemeRule.cleanBackdrop(sp.getString("backdrop", "violet"))
        set(v) { val c = com.ohadsam.osmusic.core.theme.ThemeRule.cleanBackdrop(v); sp.edit().putString("backdrop", c).apply(); com.ohadsam.osmusic.ui.LiveLook.backdrop = c }
    override var textScale: Float
        get() = com.ohadsam.osmusic.core.access.TextScale.clean(sp.getFloat("text_scale", 1f))
        set(v) { val c = com.ohadsam.osmusic.core.access.TextScale.clean(v); sp.edit().putFloat("text_scale", c).apply(); com.ohadsam.osmusic.ui.LiveLook.textScale = c }
    override var highContrast: Boolean
        get() = sp.getBoolean("high_contrast", false)
        set(v) { sp.edit().putBoolean("high_contrast", v).apply(); com.ohadsam.osmusic.ui.LiveLook.contrast = v }
    override var density: String
        get() = if (sp.getString("density", "full") == "compact") "compact" else "full"
        set(v) { val c = if (v == "compact") "compact" else "full"; sp.edit().putString("density", c).apply(); com.ohadsam.osmusic.ui.LiveLook.compact = c == "compact" }
    override var easyMode: Boolean
        get() = sp.getBoolean("easy_mode", false)
        set(v) { sp.edit().putBoolean("easy_mode", v).apply(); com.ohadsam.osmusic.ui.LiveLook.easy = v }
    override var driveAwake: Boolean
        get() = sp.getBoolean("drive_awake", true)
        set(v) { sp.edit().putBoolean("drive_awake", v).apply() }
    override var driveDim: Boolean
        get() = sp.getBoolean("drive_dim", false)
        set(v) { sp.edit().putBoolean("drive_dim", v).apply() }
    override var liveBackdrop: Boolean
        get() = sp.getBoolean("live_backdrop", true)
        set(v) { sp.edit().putBoolean("live_backdrop", v).apply() }
    override var holidayLook: Boolean
        get() = sp.getBoolean("holiday_look", true)
        set(v) { sp.edit().putBoolean("holiday_look", v).apply(); com.ohadsam.osmusic.ui.LiveLook.holidays = v }
    override var eqMode: String
        get() = com.ohadsam.osmusic.core.dance.EqSource.clean(sp.getString("eq_mode", "real"))
        set(v) { sp.edit().putString("eq_mode", com.ohadsam.osmusic.core.dance.EqSource.clean(v)).apply() }

    override var visualizer: Boolean
        get() = sp.getBoolean("visualizer", true)
        set(v) { sp.edit().putBoolean("visualizer", v).apply() }

    override var radioInfo: Boolean
        get() = sp.getBoolean("radio_info", true)
        set(v) { sp.edit().putBoolean("radio_info", v).apply() }

    override var saveWifiOnly: Boolean
        get() = sp.getBoolean("save_wifi_only", true)
        set(v) { sp.edit().putBoolean("save_wifi_only", v).apply() }

    /** How much the saved songs may take, in MB (0 = no limit): above it the Storage screen suggests which songs to clean. */
    var storageBudgetMb: Int
        get() = sp.getInt("storage_budget_mb", 0).let { if (it in listOf(500, 1000, 2000, 5000)) it else 0 }
        set(v) { sp.edit().putInt("storage_budget_mb", v).apply() }

    /** The widgets view of the player (rules in :core WidgetSnapshot), written by the playback service. */
    var widgetSnap: String
        get() = sp.getString("widget_snap", "") ?: ""
        set(v) { sp.edit().putString("widget_snap", v).apply() }

    /** "Remember where I was": one encoded line (rules in :core ResumeSnapshot). */
    var resume: String
        get() = sp.getString("resume", "") ?: ""
        set(v) { sp.edit().putString("resume", v).apply() }

    /** Title and artist of the song in [resume] (a song's id alone cannot be shown on Home). */
    /** The playlist that was playing when the app last played one (to continue the whole list). */
    var resumeList: String
        get() = sp.getString("resume_list", "") ?: ""
        set(v) { sp.edit().putString("resume_list", v.take(60)).apply() }
    /** What the Suggestions menu learned about the person (see FeedTaste); stays on the phone. */
    var feedTaste: String
        get() = sp.getString("feed_taste", "") ?: ""
        set(v) { sp.edit().putString("feed_taste", v.take(12_000)).apply() }
    /** The version a background check already told the person about (one notification per version). */
    var updateNotified: String
        get() = sp.getString("update_notified", "") ?: ""
        set(v) { sp.edit().putString("update_notified", v.take(20)).apply() }
    /** The version the person said "later" to in the update prompt (asked again only for a newer one). */
    var updateLater: String
        get() = sp.getString("update_later", "") ?: ""
        set(v) { sp.edit().putString("update_later", v.take(20)).apply() }
    /** "Pick the next song for me": keeps adding a similar song while the queue runs out. */
    var autoNext: Boolean
        get() = sp.getBoolean("auto_next", false)
        set(v) { sp.edit().putBoolean("auto_next", v).apply() }
    /** Search order in the YouTube screen: videos before songs (default: songs first). */
    var searchVideosFirst: Boolean
        get() = sp.getBoolean("search_videos_first", false)
        set(v) { sp.edit().putBoolean("search_videos_first", v).apply() }
    /** New searches start sorted by popularity (views). */
    var searchPopularFirst: Boolean
        get() = sp.getBoolean("search_popular_first", false)
        set(v) { sp.edit().putBoolean("search_popular_first", v).apply() }
    var resumeTitle: String
        get() = sp.getString("resume_title", "") ?: ""
        set(v) { sp.edit().putString("resume_title", v.take(120)).apply() }
    var resumeArtist: String
        get() = sp.getString("resume_artist", "") ?: ""
        set(v) { sp.edit().putString("resume_artist", v.take(60)).apply() }

    /** The folder (system folder-picker address) for the weekly automatic backup, empty = off, and when the last one was written. */
    var autoBackupUri: String
        get() = sp.getString("auto_backup_uri", "") ?: ""
        set(v) { sp.edit().putString("auto_backup_uri", v).apply() }
    var lastAutoBackup: Long
        get() = sp.getLong("auto_backup_last", 0L)
        set(v) { sp.edit().putLong("auto_backup_last", v).apply() }

    override var editorEffects: Boolean
        get() = sp.getBoolean("editor_effects", true)
        set(v) { sp.edit().putBoolean("editor_effects", v).apply() }

    /** Live lyrics from lrclib.net: off until the person switches it on from the player (the lookup sends the song's name). */
    var syncedLyrics: Boolean
        get() = sp.getBoolean("synced_lyrics", false)
        set(v) { sp.edit().putBoolean("synced_lyrics", v).apply() }

    /** What was played and when (rules in :core PlayLog), one encoded text. */
    var playLog: String
        get() = sp.getString("play_log", "") ?: ""
        set(v) { sp.edit().putString("play_log", v).apply() }

    /** What was searched (rules in :core SearchHistory), one encoded text. */
    var searchHistory: String
        get() = sp.getString("search_history", "") ?: ""
        set(v) { sp.edit().putString("search_history", v).apply() }

    /** True once the system notification dialog was shown (needed to tell "not asked yet" from "blocked"). */
    var askedNotifications: Boolean
        get() = sp.getBoolean("asked_notifications", false)
        set(v) { sp.edit().putBoolean("asked_notifications", v).apply() }

    /** The short first-run welcome has been shown (it is only ever shown on a fresh install). */
    var welcomed: Boolean
        get() = sp.getBoolean("welcomed", false)
        set(v) { sp.edit().putBoolean("welcomed", v).apply() }

    /** Version whose What's New the person has seen; empty on a fresh install (then nothing is shown). */
    var lastSeenVersion: String
        get() = sp.getString("last_seen_version", "") ?: ""
        set(v) { sp.edit().putString("last_seen_version", v).apply() }
}
