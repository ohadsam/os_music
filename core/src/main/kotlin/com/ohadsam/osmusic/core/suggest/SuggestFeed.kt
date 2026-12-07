package com.ohadsam.osmusic.core.suggest

import com.ohadsam.osmusic.core.calendar.Holidays
import com.ohadsam.osmusic.core.library.Mixes
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.Taxonomy
import com.ohadsam.osmusic.core.queue.ContextQueue
import com.ohadsam.osmusic.core.smart.SmartTopics
import java.time.LocalDateTime
import kotlin.random.Random

/** What a feed card becomes: just some songs to hear, or a whole new playlist worth saving. */
enum class FeedKind { SONGS, PLAYLIST }

/** One card of the Suggestions menu: a title in both languages, what it is, and the YouTube searches that fill it. */
data class FeedCard(val id: String, val kind: FeedKind, val he: String, val en: String, val queries: List<String>) {
    fun title(hebrew: Boolean) = if (hebrew) he else en

    /** Searches for MORE songs in the same style: other helper words on every [round] (1, 2, 3...), plus a "similar style" search; never empty. */
    fun moreQueries(hebrewUi: Boolean, round: Int): List<String> {
        val base = queries.firstOrNull().orEmpty().ifBlank { return emptyList() }
        val more = com.ohadsam.osmusic.core.smart.SmartQuery.more(com.ohadsam.osmusic.core.smart.SmartCriteria(topic = base), hebrewUi, round)
        return (more + (base + if (hebrewUi) " בסגנון דומה" else " similar style")).distinct()
    }
}

/**
 * The Suggestions menu: new songs and automatic playlists chosen from what the person listens to (top artists, favourite tags),
 * the moment (holiday, Shabbat, night) and a few surprises from the ready-made topics. The same [seed] gives the same cards, so the menu is
 * stable for a few hours ([seedFor]) and a new seed (the refresh button) gives different ones. Pure; nothing leaves the phone until a card is opened.
 */
object SuggestFeed {
    const val HOURS = 6L

    /** The seed for this moment: changes every [HOURS] hours, plus [refresh] (how many times the person pressed refresh since). */
    fun seedFor(nowMs: Long, refresh: Int = 0): Long = nowMs / (HOURS * 3_600_000L) * 1000 + refresh

    private val holidayTopic = mapOf("roshhashana" to "rosh", "hanukkah" to "hanukkah", "purim" to "purim", "pesach" to "pesach", "shavuot" to "shavuot", "independence" to "independence", "lagbaomer" to "lagbaomer")

    fun build(songs: List<SongEntry>, now: LocalDateTime, seed: Long, hebrewUi: Boolean, count: Int = 6): List<FeedCard> {
        val rnd = Random(seed)
        val live = songs.filter { !it.archived }
        val cards = ArrayList<FeedCard>()
        fun topic(id: String, kind: FeedKind = FeedKind.PLAYLIST): FeedCard? = SmartTopics.byId(id)?.let { t ->
            FeedCard("t:$id", kind, t.he, t.en, listOf(t.phrase(hebrewUi), t.phrase(hebrewUi) + if (hebrewUi) " הכי טובים" else " best"))
        }
        // The moment first: a holiday, then Shabbat / night.
        Holidays.current(now)?.let { h -> Mixes.holidayTags(h).firstNotNullOfOrNull { holidayTopic[it] }?.let { topic(it) }?.let(cards::add) }
        when (ContextQueue.suggest(now)) {
            ContextQueue.Kind.SHABBAT -> topic("shabbat")?.let(cards::add)
            ContextQueue.Kind.SLEEP -> topic("sleep")?.let(cards::add)
            else -> {}
        }
        // The person's own taste: a favourite artist (new songs by them and like them) and a favourite tag.
        val artists = live.filter { Suggestions.cleanArtist(it.artist).length >= 2 }.groupBy { Suggestions.cleanArtist(it.artist) }
            .entries.sortedByDescending { e -> e.value.sumOf { it.playCount + if (it.favorite) 3 else 0 } }.take(4).map { it.key }.shuffled(rnd)
        artists.firstOrNull()?.let { a -> cards += FeedCard("a:$a", FeedKind.SONGS, "עוד מאת $a", "More by $a", listOf(a, if (hebrewUi) "$a להיטים" else "$a hits")) }
        artists.getOrNull(1)?.let { a -> cards += FeedCard("s:$a", FeedKind.PLAYLIST, "בסגנון $a", "In the style of $a", listOf(if (hebrewUi) "אמנים דומים ל$a" else "artists like $a", if (hebrewUi) "שירים כמו של $a" else "songs like $a")) }
        val tags = live.flatMap { it.tags }.groupingBy { it }.eachCount().entries.filter { Taxonomy.group(it.key) in setOf("style", "mood", "holidays", "events") }.sortedByDescending { it.value }.take(3).map { it.key }.shuffled(rnd)
        tags.firstOrNull()?.let { id -> Taxonomy.defaults.firstOrNull { it.id == id } }?.let { d ->
            cards += FeedCard("g:${d.id}", FeedKind.PLAYLIST, "מיקס ${d.he}", "${d.en} mix", listOf(if (hebrewUi) "שירי ${d.he}" else "${d.en} songs", if (hebrewUi) "שירי ${d.he} חדשים" else "new ${d.en} songs"))
        }
        // Surprises from the ready-made topics, never the same topic twice.
        val taken = cards.map { it.id }.toSet()
        SmartTopics.all.map { it.id }.filter { "t:$it" !in taken }.shuffled(rnd).forEach { id -> if (cards.size < count) topic(id, if (rnd.nextBoolean()) FeedKind.PLAYLIST else FeedKind.SONGS)?.let(cards::add) }
        return cards.distinctBy { it.id }.take(count)
    }
}
