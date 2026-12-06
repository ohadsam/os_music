package com.ohadsam.osmusic.core.queue

import com.ohadsam.osmusic.core.library.SongEntry
import java.time.DayOfWeek
import java.time.LocalDateTime
import kotlin.random.Random

/** A queue that fits the moment: for sleeping (quiet songs), for driving (lively songs) and for Shabbat (Shabbat songs). Worked out from the song tags only; pure. */
object ContextQueue {
    enum class Kind { SLEEP, DRIVING, SHABBAT }

    private fun weights(k: Kind): Map<String, Int> = when (k) {
        Kind.SLEEP -> mapOf("sleep" to 3, "calm" to 2)
        Kind.DRIVING -> mapOf("dance" to 2, "party" to 2, "run" to 2, "workout" to 2)
        Kind.SHABBAT -> mapOf("shabbat" to 3)
    }

    /** Up to [limit] fitting songs, best fit first (tag fit, then favourites, then most played), then lightly shuffled so each fill differs ([seed]). Empty when nothing is tagged. */
    fun pick(songs: List<SongEntry>, kind: Kind, seed: Long, limit: Int = 25): List<SongEntry> {
        val w = weights(kind)
        val ranked = songs.filter { !it.archived && it.tags.any { t -> t in w } }
            .sortedWith(compareByDescending<SongEntry> { s -> s.tags.maxOf { w[it] ?: 0 } }.thenByDescending { it.favorite }.thenByDescending { it.playCount }.thenBy { it.id }).take(limit * 2)
        return ranked.take(limit).shuffled(Random(seed)).let { top -> if (kind == Kind.SLEEP) top.sortedByDescending { s -> s.tags.maxOf { w[it] ?: 0 } } else top }
    }

    /** What the moment suggests: Shabbat from Friday afternoon until Saturday evening, sleep late at night, else nothing. */
    fun suggest(now: LocalDateTime): Kind? = when {
        now.dayOfWeek == DayOfWeek.FRIDAY && now.hour >= 14 -> Kind.SHABBAT
        now.dayOfWeek == DayOfWeek.SATURDAY && now.hour < 20 -> Kind.SHABBAT
        now.hour >= 22 || now.hour < 5 -> Kind.SLEEP
        else -> null
    }
}
