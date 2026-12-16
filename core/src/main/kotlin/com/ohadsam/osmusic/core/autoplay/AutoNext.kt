package com.ohadsam.osmusic.core.autoplay

import com.ohadsam.osmusic.core.library.NameSuggester
import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.suggest.SuggestKind
import com.ohadsam.osmusic.core.suggest.Suggestions
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.random.Random

/**
 * "Pick the next song for me": while the switch is on and the queue is about to run out, one similar song is searched and added.
 * Pure rules: which phrases describe "similar" for the song that plays, and which result to take (never one played lately).
 */
object AutoNext {
    const val MIN_SEC = 60L
    const val MAX_SEC = 1_200L
    const val REMEMBER = 40

    /** Search phrases for songs like this one (same artist, similar artists, style, mood, topic, language); karaoke and instrumental versions are never "similar". */
    fun phrases(title: String, artist: String, hebrewUi: Boolean): List<String> =
        Suggestions.forSong(title, artist, hebrewUi, 12).filter { it.kind != SuggestKind.VERSION }.map { it.query }.distinct()

    private fun key(title: String) = Norm.text(NameSuggester.clean(title))

    /**
     * One song from [found] to play next: not played lately ([recentIds]), not the same title as a recent one ([recentTitles], so a re-upload is skipped),
     * and of a normal song length. The choice is random among the first few results (the most popular ones), so it does not always repeat itself.
     */
    fun pick(found: List<Track>, recentIds: Collection<String>, recentTitles: Collection<String>, random: Random, recentArtists: Collection<String> = emptyList()): Track? {
        val ids = recentIds.toSet(); val titles = recentTitles.map { key(it) }.toSet()
        val ok = found.filter { t -> t.id !in ids && key(t.title) !in titles && (t.durationSec <= 0 || t.durationSec in MIN_SEC..MAX_SEC) }
        if (ok.isEmpty()) return null
        // Variety: prefer a song by an artist other than the last few, but never leave the music with nothing to play.
        val artists = recentArtists.map { Norm.text(it) }.filter { it.isNotEmpty() }.toSet()
        val pool = ok.filter { Norm.text(it.artist) !in artists }.ifEmpty { ok }
        return pool.take(6)[random.nextInt(minOf(6, pool.size))]
    }
}
