package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.history.PlayLog
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

/** One automatic mix: the id of the tag it is built around and its songs. */
data class DailyMix(val tagId: String, val songs: List<SongEntry>)

/**
 * The shelves on Home and the artist page, as pure rules over the library: recently played, top of the week, daily mixes (one per favourite tag,
 * shuffled by the day so they change every day but not every time the screen opens) and the songs of one artist.
 */
object HomeShelves {
    private val WEEK_MS = 7L * 24 * 3600 * 1000
    private fun live(songs: List<SongEntry>) = songs.filter { !it.archived }

    fun recent(songs: List<SongEntry>, limit: Int = 10): List<SongEntry> =
        live(songs).filter { it.lastPlayedAt > 0 }.sortedByDescending { it.lastPlayedAt }.take(limit)

    /** The songs of the library played most in the last seven days (from the play log); fewer than [minPlays] plays do not make a "top". */
    fun topThisWeek(log: PlayLog, songs: List<SongEntry>, nowMs: Long, limit: Int = 10, minPlays: Int = 2): List<SongEntry> {
        val byId = live(songs).associateBy { it.videoId }
        val counts = log.entries.filter { it.atMs >= nowMs - WEEK_MS && it.videoId in byId }.groupingBy { it.videoId }.eachCount()
        return counts.entries.filter { it.value >= minPlays }.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(limit).mapNotNull { byId[it.key] }
    }

    /** Up to [mixes] mixes, each from one of the person's most used tags that has at least [minSongs] songs; the day decides the order inside a mix. */
    fun daily(songs: List<SongEntry>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault(), mixes: Int = 3, minSongs: Int = 5, size: Int = 25): List<DailyMix> {
        val pool = live(songs)
        val day = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()
        val byTag = pool.flatMap { s -> s.tags.map { it to s } }.groupBy({ it.first }, { it.second })
        return byTag.entries.filter { it.value.size >= minSongs }
            .sortedWith(compareByDescending<Map.Entry<String, List<SongEntry>>> { it.value.size }.thenBy { it.key }).take(mixes)
            .map { (tag, list) -> DailyMix(tag, list.shuffled(Random(day * 31 + tag.hashCode())).take(size)) }
    }

    /** The songs of one artist (same name ignoring case, spaces and marks), the most played first. */
    fun songsBy(songs: List<SongEntry>, artist: String): List<SongEntry> {
        val a = Norm.text(artist); if (a.isEmpty()) return emptyList()
        return live(songs).filter { Norm.text(it.artist) == a }.sortedWith(compareByDescending<SongEntry> { it.playCount }.thenBy { it.title })
    }
}
