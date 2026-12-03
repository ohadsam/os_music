package com.ohadsam.osmusic.core.playlist

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.Taxonomy
import java.util.Random

/** "Surprise me": a new mix from the library with musical sense, different every time. Pure; the same [seed] gives the same mix. */
object Surprise {
    /** Taste of a song: favourites, plays, and how many of the person's own playlists hold it. */
    internal fun taste(l: Library, s: SongEntry): Double =
        (if (s.favorite) 2.0 else 0.0) + minOf(s.playCount, 10) * 0.2 + l.playlists.count { s.videoId in it.videoIds } * 0.7

    private fun styles(s: SongEntry) = s.tags.filter { Taxonomy.group(it) == "style" }.toSet()

    /** How well [b] follows [a]: same style/tags are good, the same artist twice in a row is not. */
    internal fun fit(a: SongEntry, b: SongEntry): Double {
        var v = 0.0
        val sa = styles(a); val sb = styles(b)
        if (sa.isNotEmpty() && sb.isNotEmpty()) v += if ((sa intersect sb).isNotEmpty()) 3.0 else -1.0
        v += (a.tags intersect b.tags).size.coerceAtMost(3) * 0.8
        if (Norm.text(a.artist).isNotEmpty() && Norm.text(a.artist) == Norm.text(b.artist)) v -= 4.0
        if (a.durationSec > 0 && b.durationSec > 0 && kotlin.math.abs(a.durationSec - b.durationSec) > 240) v -= 0.5
        return v
    }

    /** [avoid]: songs of the last mix (they come back only if nothing else is left). */
    fun build(l: Library, seed: Long, size: Int = 15, avoid: Set<String> = emptySet(), within: List<SongEntry>? = null): List<SongEntry> {
        val pool = (within ?: l.songs).filter { !it.archived }
        if (pool.isEmpty()) return emptyList()
        val r = Random(seed); val left = pool.toMutableList(); val out = ArrayList<SongEntry>()
        fun pick(prev: SongEntry?): SongEntry {
            val best = left.maxByOrNull { s ->
                var v = taste(l, s) * 0.5 + r.nextDouble() * 2.5
                if (s.videoId in avoid) v -= 4.0
                if (prev != null) v += fit(prev, s)
                if (out.size >= 2 && out[out.size - 2].artist.isNotEmpty() && Norm.text(out[out.size - 2].artist) == Norm.text(s.artist)) v -= 1.5
                v
            }!!
            left.remove(best); return best
        }
        var prev: SongEntry? = null
        while (out.size < size && left.isNotEmpty()) { val n = pick(prev); out += n; prev = n }
        return out
    }
}
