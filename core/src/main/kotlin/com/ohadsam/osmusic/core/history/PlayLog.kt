package com.ohadsam.osmusic.core.history

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One play: which song, and when. Title and artist are kept as they were, so the line still reads well if the song is later deleted from the library. */
data class PlayEntry(val videoId: String, val title: String, val artist: String, val atMs: Long)

/** The timeline of what was played (newest first), private on the phone. Immutable; one encoded text in the preferences. */
data class PlayLog(val entries: List<PlayEntry> = emptyList()) {
    /** Adds a play; the same song twice within [DUP_MS] (a restart, a re-announce) counts once. The log keeps the newest [max]. */
    fun record(e: PlayEntry, max: Int = MAX): PlayLog {
        if (e.videoId.isBlank()) return this
        val last = entries.firstOrNull()
        if (last != null && last.videoId == e.videoId && e.atMs - last.atMs in 0..DUP_MS) return this
        return PlayLog((listOf(e) + entries).take(max))
    }
    fun remove(e: PlayEntry) = PlayLog(entries.filterNot { it == e })
    fun clear() = PlayLog()
    fun clearOlderThan(ms: Long) = PlayLog(entries.filter { it.atMs >= ms })

    /** The plays grouped by local day, newest day first. */
    fun byDay(zone: ZoneId = ZoneId.systemDefault()): List<Pair<LocalDate, List<PlayEntry>>> =
        entries.groupBy { Instant.ofEpochMilli(it.atMs).atZone(zone).toLocalDate() }.toList().sortedByDescending { it.first }

    fun encode(): String = entries.joinToString("\n") { "${esc(it.videoId)}|${esc(it.title)}|${esc(it.artist)}|${it.atMs}" }

    companion object {
        const val MAX = 500
        const val DUP_MS = 30_000L
        private fun esc(s: String) = s.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A")
        private fun unesc(s: String) = s.replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")
        fun decode(t: String?): PlayLog = PlayLog(t.orEmpty().lines().mapNotNull { l ->
            val p = l.split('|'); if (p.size != 4) return@mapNotNull null
            val at = p[3].toLongOrNull() ?: return@mapNotNull null
            if (p[0].isEmpty()) null else PlayEntry(unesc(p[0]), unesc(p[1]), unesc(p[2]), at)
        })
    }
}
