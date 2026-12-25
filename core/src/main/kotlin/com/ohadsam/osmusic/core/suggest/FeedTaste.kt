package com.ohadsam.osmusic.core.suggest

import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.youtube.Track

/**
 * What the Suggestions menu has learned about the person, kept small and on the phone. Every key (a card, an artist, a style) has a score:
 * higher = show more of it, lower = show less. It learns from what the person DOES: a card sent away, a card saved as a playlist, songs unticked or removed
 * from a suggested list (and the ones left), a YouTube mix imported. Pure; [encode] / [decode] keep it in one preference string.
 */
data class FeedTaste(val scores: Map<String, Double> = emptyMap(), val dismissed: Map<String, Long> = emptyMap()) {
    fun score(key: String): Double = scores[key] ?: 0.0

    /** A card that was sent away is not offered again for [BLOCK_DAYS] days. */
    fun blocked(cardId: String, nowMs: Long): Boolean = dismissed[cardId]?.let { nowMs - it in 0 until BLOCK_DAYS * DAY } == true

    /** How much the person likes what a card is about: its own key plus its artist or style. */
    fun affinity(card: FeedCard): Double = facets(card).sumOf { score(it) }

    /** The card was sent away: block it for a while and lean away from its artist / style (and the same style in other cards). */
    fun dismiss(card: FeedCard, nowMs: Long): FeedTaste = copy(dismissed = (dismissed + (card.id to nowMs)).entries.sortedByDescending { it.value }.take(MAX_DISMISSED).associate { it.key to it.value }).bump(facets(card), -3.0)

    /** The card was saved as a playlist (all of it or a part): lean towards its style. */
    fun saved(card: FeedCard): FeedTaste = bump(facets(card), 3.0)

    /**
     * The person looked inside a card and kept some songs: the artists of the kept songs are liked a little, the artists of the songs left out are liked less.
     * Leaving out everything is a "no" to the card.
     */
    fun reviewed(card: FeedCard, kept: List<Track>, left: List<Track>, nowMs: Long): FeedTaste {
        if (kept.isEmpty() && left.isNotEmpty()) return dismiss(card, nowMs)
        return bump(kept.map { artistKey(it.artist) }.distinct(), 1.0).bump(left.map { artistKey(it.artist) }.distinct().filter { it !in kept.map { k -> artistKey(k.artist) } }, -1.0)
    }

    /** Artists of songs the person took out of a list the app made ([liked] = false) or put into one of their own ([liked] = true). */
    fun artists(names: Collection<String>, liked: Boolean): FeedTaste = bump(names.map { artistKey(it) }.distinct(), if (liked) 1.0 else -1.0)

    private fun bump(keys: Collection<String>, by: Double): FeedTaste {
        val k = keys.filter { it.isNotBlank() && it != "ar:" }; if (k.isEmpty()) return this
        val m = scores.toMutableMap(); for (key in k) m[key] = ((m[key] ?: 0.0) + by).coerceIn(-MAX, MAX)
        val trimmed = m.entries.filter { it.value != 0.0 }.sortedByDescending { kotlin.math.abs(it.value) }.take(MAX_KEYS).associate { it.key to it.value }
        return copy(scores = trimmed)
    }

    fun encode(): String = (scores.map { "S\t${it.key}\t${"%.2f".format(java.util.Locale.ROOT, it.value)}" } + dismissed.map { "D\t${it.key}\t${it.value}" }).joinToString("\n")

    companion object {
        const val BLOCK_DAYS = 14L
        private const val DAY = 86_400_000L
        private const val MAX = 12.0
        private const val MAX_KEYS = 150
        private const val MAX_DISMISSED = 60

        fun artistKey(name: String): String = "ar:" + Norm.text(Suggestions.cleanArtist(name))

        /** The keys a card stands for: itself, and its artist (cards "a:" and "s:") so liking or disliking an artist counts in every card about them. */
        fun facets(card: FeedCard): List<String> = when {
            card.id.startsWith("a:") || card.id.startsWith("s:") -> listOf(card.id, artistKey(card.id.substring(2)))
            else -> listOf(card.id)
        }

        fun decode(text: String): FeedTaste {
            val s = HashMap<String, Double>(); val d = HashMap<String, Long>()
            for (line in text.lineSequence()) {
                val p = line.split('\t'); if (p.size != 3) continue
                when (p[0]) { "S" -> p[2].toDoubleOrNull()?.let { s[p[1]] = it.coerceIn(-MAX, MAX) }; "D" -> p[2].toLongOrNull()?.let { d[p[1]] = it } }
            }
            return FeedTaste(s, d)
        }
    }
}
