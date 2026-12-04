package com.ohadsam.osmusic.core.backup

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.schedule.ScheduleCodec

/** Everything worth keeping when changing phones: the library (songs, tags, folders, playlists), the schedules, the search history and a few settings. Never songs' audio files. */
data class BackupData(val library: String, val schedules: String, val history: String, val settings: Map<String, String>, val createdAt: Long, val appVersion: String)

/** What a backup holds, for the "this will replace..." message. */
data class BackupSummary(val songs: Int, val playlists: Int, val folders: Int, val schedules: Int, val settings: Int)

/** One plain text file: `OSMBAK|1|createdAt|appVersion`, then sections `@@name|length` + that many characters + newline. Length-prefixed, so any text (even newlines) is safe. */
object BackupCodec {
    private const val HEAD = "OSMBAK|1"
    const val MAX_CHARS = 20_000_000
    /** Only these settings travel (and only with sane values); nothing about permissions, updates or the player's live state. */
    val SETTING_KEYS = setOf("lang", "theme", "dancer", "visualizer", "keep_screen_on", "save_wifi_only", "auto_update")

    fun encode(d: BackupData): String = buildString {
        append(HEAD).append('|').append(d.createdAt).append('|').append(d.appVersion.replace('|', '/').replace('\n', ' ')).append('\n')
        fun section(name: String, body: String) { append("@@").append(name).append('|').append(body.length).append('\n').append(body).append('\n') }
        section("library", d.library); section("schedules", d.schedules); section("history", d.history)
        section("settings", d.settings.filterKeys { it in SETTING_KEYS }.entries.joinToString("\n") { "${it.key}=${it.value.replace('\n', ' ')}" })
    }

    /** Null when the text is not a backup of ours (or is damaged/too big). */
    fun decode(text: String?): BackupData? {
        if (text == null || text.length > MAX_CHARS) return null
        val nl = text.indexOf('\n'); if (nl < 0) return null
        val head = text.substring(0, nl).split('|')
        if (head.size < 4 || head[0] + "|" + head[1] != HEAD) return null
        val created = head[2].toLongOrNull() ?: return null
        val sections = mutableMapOf<String, String>()
        var i = nl + 1
        while (i < text.length) {
            if (!text.startsWith("@@", i)) return null
            val lineEnd = text.indexOf('\n', i); if (lineEnd < 0) return null
            val (name, lenText) = text.substring(i + 2, lineEnd).split('|').let { if (it.size != 2) return null else it[0] to it[1] }
            val len = lenText.toIntOrNull()?.takeIf { it >= 0 } ?: return null
            val start = lineEnd + 1; val end = start + len
            if (end > text.length) return null
            sections[name] = text.substring(start, end)
            i = end + 1
        }
        val lib = sections["library"] ?: return null
        if (!lib.startsWith("OSMLIB|")) return null
        val settings = sections["settings"].orEmpty().lines().mapNotNull { l -> l.split('=', limit = 2).takeIf { it.size == 2 && it[0] in SETTING_KEYS }?.let { it[0] to it[1] } }.toMap()
        return BackupData(lib, sections["schedules"].orEmpty(), sections["history"].orEmpty(), settings, created, head[3])
    }

    fun summary(d: BackupData): BackupSummary {
        val l = LibraryCodec.decode(d.library)
        return BackupSummary(l.songs.size, l.playlists.size, l.folders.size, ScheduleCodec.decode(d.schedules).size, d.settings.size)
    }

    /** After restoring on another phone the saved audio copies are gone: those songs stream again (the entry stays). Songs added from phone files cannot play until added again, so [deviceUsable] decides which stay. */
    fun cleanForNewPhone(lib: Library, savedFileExists: (String) -> Boolean, deviceUsable: (String) -> Boolean): Library = lib.copy(songs = lib.songs.mapNotNull { s ->
        when {
            s.device -> if (s.fileUri != null && deviceUsable(s.fileUri!!)) s else null
            s.file != null && !savedFileExists(s.file!!) -> s.copy(file = null, fileBytes = 0, savedAt = 0)
            else -> s
        }
    }).let { l -> l.copy(playlists = l.playlists.map { p -> p.copy(videoIds = p.videoIds.filter { v -> l.songs.any { it.videoId == v } }) }) }
}
