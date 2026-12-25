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

    /**
     * The cards for this moment: [count] of them (five by default), each with a score = a base for what it is (the moment, a favourite artist or style, a ready topic)
     * + what the person has shown they like ([taste]: sent-away cards are skipped, liked styles rise) + a small seeded chance so the list changes every few hours.
     * A card's chance depends only on its own id and the seed, so sending one away replaces it with the next one and the others stay where they are.
     * [listed] = ids of songs the person put in their own playlists (those artists count more).
     */
    fun build(songs: List<SongEntry>, now: LocalDateTime, seed: Long, hebrewUi: Boolean, count: Int = 5, taste: FeedTaste = FeedTaste(), listed: Set<String> = emptySet(), nowMs: Long = 0L): List<FeedCard> {
        val live = songs.filter { !it.archived }
        val cand = LinkedHashMap<String, Pair<FeedCard, Double>>()
        fun add(c: FeedCard?, base: Double) { if (c != null && c.id !in cand) cand[c.id] = c to base }
        fun topic(id: String, kind: FeedKind = FeedKind.PLAYLIST): FeedCard? = SmartTopics.byId(id)?.let { t ->
            FeedCard("t:$id", kind, t.he, t.en, listOf(t.phrase(hebrewUi), t.phrase(hebrewUi) + if (hebrewUi) " הכי טובים" else " best"))
        }
        // The moment first: a holiday, then Shabbat / night.
        Holidays.current(now)?.let { h -> Mixes.holidayTags(h).firstNotNullOfOrNull { holidayTopic[it] }?.let { add(topic(it), 5.0) } }
        when (ContextQueue.suggest(now)) {
            ContextQueue.Kind.SHABBAT -> add(topic("shabbat"), 5.0)
            ContextQueue.Kind.SLEEP -> add(topic("sleep"), 5.0)
            else -> {}
        }
        // The person's own taste: favourite artists (new songs by them, and songs like theirs) and favourite styles.
        val byArtist = live.filter { Suggestions.cleanArtist(it.artist).length >= 2 }.groupBy { Suggestions.cleanArtist(it.artist) }
        val artists = byArtist.entries.sortedByDescending { e -> e.value.sumOf { it.playCount + (if (it.favorite) 3 else 0) + (if (it.videoId in listed) 2 else 0) } }.take(8).map { it.key }
        artists.forEachIndexed { i, a ->
            add(FeedCard("a:$a", FeedKind.SONGS, "עוד מאת $a", "More by $a", listOf(a, if (hebrewUi) "$a להיטים" else "$a hits")), 2.2 - i * 0.15)
            add(FeedCard("s:$a", FeedKind.PLAYLIST, "בסגנון $a", "In the style of $a", listOf(if (hebrewUi) "אמנים דומים ל$a" else "artists like $a", if (hebrewUi) "שירים כמו של $a" else "songs like $a")), 2.0 - i * 0.15)
        }
        // Artists the person showed they like without owning their songs (kept in suggested lists, mixes imported): songs in their style.
        taste.scores.entries.filter { it.key.startsWith("ar:") && it.value >= 2.0 }.sortedByDescending { it.value }.take(4).forEach { e ->
            val name = e.key.removePrefix("ar:").split(' ').joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } }
            add(FeedCard("s:$name", FeedKind.PLAYLIST, "בסגנון $name", "In the style of $name", listOf(if (hebrewUi) "אמנים דומים ל$name" else "artists like $name", if (hebrewUi) "שירים כמו של $name" else "songs like $name")), 2.0)
        }
        val tags = live.flatMap { it.tags }.groupingBy { it }.eachCount().entries.filter { Taxonomy.group(it.key) in setOf("style", "mood", "holidays", "events") }.sortedByDescending { it.value }.take(5).map { it.key }
        tags.forEachIndexed { i, id -> Taxonomy.defaults.firstOrNull { it.id == id }?.let { d ->
            add(FeedCard("g:${d.id}", FeedKind.PLAYLIST, "מיקס ${d.he}", "${d.en} mix", listOf(if (hebrewUi) "שירי ${d.he}" else "${d.en} songs", if (hebrewUi) "שירי ${d.he} חדשים" else "new ${d.en} songs")), 2.6 - i * 0.2)
        } }
        // Surprises from the ready-made topics.
        SmartTopics.all.forEach { t -> add(topic(t.id, if (Random(seed xor t.id.hashCode().toLong()).nextBoolean()) FeedKind.PLAYLIST else FeedKind.SONGS), 0.8) }
        val ranked = cand.values.filter { (c, _) -> !taste.blocked(c.id, nowMs) }
            .map { (c, base) -> c to base + taste.affinity(c).coerceIn(-9.0, 6.0) * 0.5 + Random(seed * 31 + c.id.hashCode()).nextDouble() * 0.9 }
            .sortedByDescending { it.second }
        // Variety: no more than two cards about the same artist.
        val out = ArrayList<FeedCard>(); val perArtist = HashMap<String, Int>()
        for ((c, _) in ranked) {
            if (out.size >= count) break
            val ar = FeedTaste.facets(c).firstOrNull { it.startsWith("ar:") }
            if (ar != null && (perArtist[ar] ?: 0) >= 2) continue
            if (ar != null) perArtist[ar] = (perArtist[ar] ?: 0) + 1
            out += c
        }
        return out
    }
}
