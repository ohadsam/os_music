package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.calendar.Holiday
import java.time.Instant
import java.time.ZoneId

/** Ready-made mixes worked out from the library alone (nothing is sent anywhere): for this time of day, for a holiday, and "more like this song". Pure; time and zone are parameters. */
object Mixes {
    enum class Daypart {
        MORNING, AFTERNOON, EVENING, NIGHT;
        companion object { fun of(hour: Int): Daypart = when (hour) { in 5..10 -> MORNING; in 11..16 -> AFTERNOON; in 17..21 -> EVENING; else -> NIGHT } }
    }

    const val MIN_DAYPART = 3

    /** The songs you tend to play at this time of day (judged by when each was last played), most played first; empty until there are at least three. */
    fun forDaypart(songs: List<SongEntry>, part: Daypart, zone: ZoneId = ZoneId.systemDefault(), limit: Int = 30): List<SongEntry> =
        songs.filter { !it.archived && it.lastPlayedAt > 0 && Daypart.of(Instant.ofEpochMilli(it.lastPlayedAt).atZone(zone).hour) == part }
            .sortedByDescending { it.playCount }.take(limit).let { if (it.size >= MIN_DAYPART) it else emptyList() }

    /** The tag ids that mean this holiday (a fast has none). */
    fun holidayTags(h: Holiday): Set<String> = when (h) {
        Holiday.ROSH_HASHANA -> setOf("roshhashana")
        Holiday.SUKKOT, Holiday.SIMCHAT_TORAH -> setOf("sukkot")
        Holiday.HANUKKAH -> setOf("hanukkah")
        Holiday.TU_BISHVAT -> setOf("tubishvat")
        Holiday.PURIM -> setOf("purim")
        Holiday.PESACH -> setOf("pesach")
        Holiday.YOM_HAATZMAUT -> setOf("independence")
        Holiday.LAG_BAOMER -> setOf("lagbaomer")
        Holiday.SHAVUOT -> setOf("shavuot")
        Holiday.YOM_KIPPUR -> emptySet()
    }

    /** The songs tagged for the holiday, favourites and most played first. */
    fun forHoliday(songs: List<SongEntry>, h: Holiday, limit: Int = 50): List<SongEntry> {
        val tags = holidayTags(h)
        if (tags.isEmpty()) return emptyList()
        return songs.filter { s -> !s.archived && s.tags.any { it in tags } }.sortedWith(compareByDescending<SongEntry> { it.favorite }.thenByDescending { it.playCount }).take(limit)
    }

    /** What kids mode shows: the songs tagged "kids", else the favourites, else the most played; at most [limit], archived never. */
    fun forKids(songs: List<SongEntry>, limit: Int = 12): List<SongEntry> {
        val live = songs.filter { !it.archived }
        val kids = live.filter { "kids" in it.tags }
        val pool = kids.ifEmpty { live.filter { it.favorite } }.ifEmpty { live }
        return pool.sortedWith(compareByDescending<SongEntry> { it.favorite }.thenByDescending { it.playCount }).take(limit)
    }

    /** Songs like [seed]: shared tags (2 points each), the same artist (3), the same folder (1); best first, the seed itself never. */
    fun similar(songs: List<SongEntry>, seed: SongEntry, limit: Int = 20): List<SongEntry> =
        songs.filter { !it.archived && it.videoId != seed.videoId }
            .map { s ->
                val score = 2 * s.tags.count { it in seed.tags } + (if (seed.artist.isNotBlank() && s.artist.equals(seed.artist, ignoreCase = true)) 3 else 0) + (if (seed.folderId != null && s.folderId == seed.folderId) 1 else 0)
                s to score
            }.filter { it.second > 0 }.sortedWith(compareByDescending<Pair<SongEntry, Int>> { it.second }.thenByDescending { it.first.playCount }).take(limit).map { it.first }
}
