package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.youtube.Track

/** Finding another version of a song that is gone from YouTube: what to search for and which result is the same song. Pure; the search itself is in :app. */
object Replacement {
    /** The words to search: the artist (when known) and the title with brackets like "(Official Video)" taken out. */
    private fun bare(title: String) = title.replace(Regex("[\\(\\[\\{][^\\)\\]\\}]*[\\)\\]\\}]"), " ").replace(Regex("\\s+"), " ").trim()

    fun query(s: SongEntry): String {
        val title = bare(s.title)
        return (listOf(s.artist.trim(), title).filter { it.isNotEmpty() }.joinToString(" ")).take(100)
    }

    private fun words(t: String) = Norm.text(t).split(' ').filter { it.length > 1 }.toSet()

    /**
     * The best candidate that is the same song: not the gone video itself, not one already in the library ([have]), a length within 15% (or 15 seconds) of the old
     * one when that is known, and at least 60% of the old title's words in its title or artist. Highest word match first, then most viewed. Null when nothing is convincing.
     */
    fun pick(old: SongEntry, candidates: List<Track>, have: Set<String>): Track? {
        val wanted = words(bare(old.title)).ifEmpty { return null }
        return candidates.filter { it.id != old.videoId && it.id !in have }
            .filter { c -> old.durationSec <= 0 || c.durationSec <= 0 || Math.abs(c.durationSec - old.durationSec) <= maxOf(15L, old.durationSec * 15 / 100) }
            .map { c -> c to (wanted.count { it in words(c.title) + words(c.artist) }.toDouble() / wanted.size) }
            .filter { it.second >= 0.6 }
            .sortedWith(compareByDescending<Pair<Track, Double>> { it.second }.thenByDescending { it.first.views })
            .firstOrNull()?.first
    }
}
