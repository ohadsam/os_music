package com.ohadsam.osmusic.core.suggest

import com.ohadsam.osmusic.core.library.SongEntry
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SuggestFeedTest {
    private val tue = LocalDateTime.of(2026, 3, 3, 12, 0)
    private fun song(i: Int, artist: String, plays: Int = 1, tags: Set<String> = emptySet()) = SongEntry("s$i", "v$i", "t$i", artist, 100, 0, playCount = plays, manualTags = tags)

    @Test fun emptyLibraryStillGivesCards() {
        val c = SuggestFeed.build(emptyList(), tue, 1, true)
        assertEquals(6, c.size); assertEquals(c.size, c.map { it.id }.distinct().size); assertTrue(c.all { it.queries.isNotEmpty() })
    }
    @Test fun sameSeedSameCardsNewSeedDifferent() {
        val a = SuggestFeed.build(emptyList(), tue, 5, false); val b = SuggestFeed.build(emptyList(), tue, 5, false); val c = SuggestFeed.build(emptyList(), tue, 6, false)
        assertEquals(a, b); assertNotEquals(a.map { it.id }, c.map { it.id })
    }
    @Test fun topArtistGetsACard() {
        val lib = (1..4).map { song(it, "Queen", plays = 9) } + song(9, "ABBA", 1)
        val c = SuggestFeed.build(lib, tue, 3, false)
        assertTrue(c.any { it.id == "a:Queen" && it.kind == FeedKind.SONGS })
    }
    @Test fun favouriteTagGetsAMix() {
        val lib = (1..4).map { song(it, "X$it", tags = setOf("rock")) }
        assertTrue(SuggestFeed.build(lib, tue, 3, false).any { it.id == "g:rock" })
    }
    @Test fun fridayAfternoonOffersShabbat() {
        val fri = LocalDateTime.of(2026, 3, 6, 16, 0)
        assertTrue(SuggestFeed.build(emptyList(), fri, 3, true).any { it.id == "t:shabbat" })
    }
    @Test fun seedChangesEverySixHours() {
        val h = 3_600_000L
        assertEquals(SuggestFeed.seedFor(10 * h), SuggestFeed.seedFor(11 * h)); assertNotEquals(SuggestFeed.seedFor(5 * h), SuggestFeed.seedFor(7 * h))
        assertNotEquals(SuggestFeed.seedFor(5 * h, 0), SuggestFeed.seedFor(5 * h, 1))
    }
    @Test fun moreQueriesChangeEveryRoundAndKeepTheStyle() {
        val c = FeedCard("t:rock", FeedKind.PLAYLIST, "רוק", "Rock", listOf("Israeli rock", "Israeli rock best"))
        val a = c.moreQueries(false, 1); val b = c.moreQueries(false, 2)
        assertTrue(a.isNotEmpty() && a.all { it.startsWith("Israeli rock") }); assertTrue(a.any { it.endsWith("similar style") })
        assertNotEquals(a, b)
        assertTrue(FeedCard("x", FeedKind.SONGS, "", "", emptyList()).moreQueries(false, 1).isEmpty())
    }
}
