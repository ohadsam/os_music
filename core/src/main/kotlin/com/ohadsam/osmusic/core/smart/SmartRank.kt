package com.ohadsam.osmusic.core.smart

import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.math.log10

/**
 * Merges the results of several searches into one list ordered by popularity. YouTube no longer shows star ratings, so
 * "rating" here = how many views a song has, plus a bonus when several different searches found it. Pure.
 */
object SmartRank {
    const val MIN_SEC = 60L
    const val MAX_SEC = 12 * 60L
    private val JUNK = Regex("""\b(mix|compilation|full album|hours?|1 hour|playlist|non ?stop|megamix)\b|מיקס|שעה של|שעות|רצף שירים""", RegexOption.IGNORE_CASE)
    private val NOISE = Regex("""[\(\[][^)\]]*[\)\]]|official( music)? video|official audio|lyrics|קליפ רשמי|קליפ|מילים|\bhd\b|\b4k\b""", RegexOption.IGNORE_CASE)

    /** Songs only: not too short or too long (unknown length is kept) and not a "1 hour mix" style upload. */
    fun isSong(t: Track): Boolean = (t.durationSec <= 0 || t.durationSec in MIN_SEC..MAX_SEC) && !JUNK.containsMatchIn(t.title)

    /** The same song uploaded twice (or with "(official video)" added) has the same key. */
    fun titleKey(t: Track): String = Norm.text(NOISE.replace(t.title, " ")).replace(Regex("\\s+"), " ").trim()

    fun merge(lists: List<List<Track>>, limit: Int): List<Track> {
        data class Acc(var best: Track, var hits: Int, var posSum: Double)
        val byKey = LinkedHashMap<String, Acc>()
        for (list in lists) list.forEachIndexed { i, t ->
            if (!isSong(t)) return@forEachIndexed
            val key = titleKey(t).ifEmpty { t.id }
            val pos = 1.0 - i.toDouble() / list.size.coerceAtLeast(1)
            val a = byKey[key]
            if (a == null) byKey[key] = Acc(t, 1, pos) else { a.hits++; a.posSum += pos; if (t.views > a.best.views) a.best = t }
        }
        fun score(a: Acc): Double = log10((a.best.views.takeIf { it >= 0 } ?: 1_000L).toDouble() + 1) + 0.4 * (a.hits - 1) + 0.3 * (a.posSum / a.hits)
        return byKey.values.sortedByDescending { score(it) }.map { it.best }.distinctBy { it.id }.take(limit)
    }
}
