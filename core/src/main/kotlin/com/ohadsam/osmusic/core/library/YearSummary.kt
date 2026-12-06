package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.core.history.PlayLog
import java.time.Instant
import java.time.ZoneId

/**
 * "Your year": worked out on the phone from the library (when each song was added and last played, its tags) and the play log (the plays since it was introduced).
 * Honest about its limits: a song's play count is for all time, so the top songs are "most played among the songs you heard this year"; the plays number counts only the
 * log (the newest 500 plays). Pure; year and zone are parameters.
 */
data class YearSummary(
    val year: Int, val songsAdded: Int, val songsHeard: Int, val plays: Int,
    val topSongs: List<SongEntry>, val topGenres: List<Pair<String, Int>>, val favouriteDancer: String?,
) {
    companion object {
        fun of(songs: List<SongEntry>, log: PlayLog, year: Int, zone: ZoneId = ZoneId.systemDefault(), dancerSetting: String = "auto"): YearSummary {
            fun yearOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).year
            val logged = log.entries.filter { yearOf(it.atMs) == year }
            val heardIds = (logged.map { it.videoId } + songs.filter { it.lastPlayedAt > 0 && yearOf(it.lastPlayedAt) == year }.map { it.videoId }).toSet()
            val heard = songs.filter { it.videoId in heardIds && !it.archived }
            val genres = heard.flatMap { it.tags }.groupingBy { it }.eachCount().toList().sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }).take(3)
            val dancer = when {
                heard.isEmpty() -> null
                dancerSetting in Dancers.ids -> dancerSetting
                else -> heard.groupBy { Dancers.forSong(it.videoId) }.mapValues { (_, l) -> l.sumOf { maxOf(1, it.playCount) } }
                    .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { Dancers.ids.indexOf(it.key) }).first().key
            }
            return YearSummary(
                year, songs.count { it.addedAt > 0 && yearOf(it.addedAt) == year }, heard.size, logged.size,
                heard.sortedWith(compareByDescending<SongEntry> { it.playCount }.thenBy { it.id }).take(3), genres, dancer,
            )
        }
    }
    val isEmpty get() = songsHeard == 0 && songsAdded == 0
}
