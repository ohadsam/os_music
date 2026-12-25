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

    /** How many upcoming songs are kept ready while "pick the next song for me" is on. */
    const val BUFFER = 5

    /** Search phrases for songs like this one (same artist, similar artists, style, mood, topic, language); karaoke and instrumental versions are never "similar". */
    fun phrases(title: String, artist: String, hebrewUi: Boolean): List<String> =
        Suggestions.forSong(title, artist, hebrewUi, 12).filter { it.kind != SuggestKind.VERSION }.map { it.query }.distinct()

    /** The artists played most in [recentArtists] (newest plays of the history), without [skip] (the song that plays now): the taste the next songs lean on. */
    fun favoriteArtists(recentArtists: List<String>, skip: String, max: Int = 3): List<String> {
        val no = Norm.text(skip)
        return recentArtists.filter { it.isNotBlank() && Norm.text(it) != no }.groupingBy { Norm.text(it) }.eachCount().entries.sortedByDescending { it.value }.take(max)
            .mapNotNull { e -> recentArtists.firstOrNull { Norm.text(it) == e.key } }
    }

    /**
     * Search phrases for the next songs: those of the song itself ([phrases]), plus its own tags ([tagNames]: style, mood, topic you gave it) and the artists you
     * listen to most ([favorites]), so the music follows your taste as well as the song. Order: the song's own first, then one of each of the others.
     */
    fun seeds(title: String, artist: String, hebrewUi: Boolean, tagNames: List<String>, favorites: List<String>): List<String> {
        val own = phrases(title, artist, hebrewUi)
        val tags = tagNames.filter { it.isNotBlank() }.map { if (artist.isBlank()) it else "$it $artist" }
        val favs = favorites.filter { it.isNotBlank() }
        val out = ArrayList<String>(); val n = maxOf(own.size, tags.size, favs.size)
        for (i in 0 until n) { own.getOrNull(i)?.let { out += it }; tags.getOrNull(i)?.let { out += it }; favs.getOrNull(i)?.let { out += it } }
        return out.distinct()
    }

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
