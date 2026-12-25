package com.ohadsam.osmusic.core.suggest

import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.youtube.Track
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedTasteTest {
    private val tue = LocalDateTime.of(2026, 3, 3, 12, 0)
    private val day = 86_400_000L
    private fun song(i: Int, artist: String, plays: Int = 1) = SongEntry("s$i", "v$i", "t$i", artist, 100, 0, playCount = plays)
    private fun card(id: String) = FeedCard(id, FeedKind.PLAYLIST, id, id, listOf(id))
    private fun track(artist: String) = Track("aaaaaaaaaaa", "T", artist, 100)

    @Test fun aSentAwayCardIsReplacedByAnotherAndTheRestStayPut() {
        val lib = (1..4).map { song(it, "Queen", 9) } + (5..8).map { song(it, "ABBA", 5) } + (9..11).map { song(it, "Eyal Golan", 3) }
        val before = SuggestFeed.build(lib, tue, 7, true, 5, nowMs = 1000)
        assertEquals(5, before.size)
        val gone = before[2]
        val after = SuggestFeed.build(lib, tue, 7, true, 5, FeedTaste().dismiss(gone, 1000), nowMs = 1000 + day)
        assertEquals(5, after.size); assertFalse(after.any { it.id == gone.id })
        // cards about other artists stay (the sent-away artist also loses its other card: that is the learning)
        val goneArtist = FeedTaste.facets(gone).firstOrNull { it.startsWith("ar:") }
        val others = before.filter { it.id != gone.id && (goneArtist == null || goneArtist !in FeedTaste.facets(it)) }.map { it.id }
        assertTrue(after.map { it.id }.containsAll(others), "the other cards are kept")
    }

    @Test fun aSentAwayCardComesBackAfterTwoWeeks() {
        val t = FeedTaste().dismiss(card("t:rock"), 1000)
        assertTrue(t.blocked("t:rock", 1000 + 13 * day)); assertFalse(t.blocked("t:rock", 1000 + 15 * day)); assertFalse(t.blocked("t:pop", 1000))
    }

    @Test fun savingAStyleLeansTowardsItAndDismissingLeansAway() {
        val up = FeedTaste().saved(card("a:Queen")); val down = FeedTaste().dismiss(card("a:Queen"), 0)
        assertTrue(up.affinity(card("s:Queen")) > 0); assertTrue(down.affinity(card("s:Queen")) < 0) // the same artist in another kind of card
        assertEquals(0.0, up.affinity(card("a:ABBA")))
    }

    @Test fun keepingSomeSongsLikesTheirArtistsAndLeavingAllOutIsANo() {
        val c = card("g:rock")
        val mixed = FeedTaste().reviewed(c, listOf(track("Queen")), listOf(track("ABBA")), 0)
        assertTrue(mixed.score(FeedTaste.artistKey("Queen")) > 0 && mixed.score(FeedTaste.artistKey("ABBA")) < 0)
        val none = FeedTaste().reviewed(c, emptyList(), listOf(track("ABBA")), 5)
        assertTrue(none.blocked("g:rock", 6))
        assertEquals(FeedTaste(), FeedTaste().reviewed(c, emptyList(), emptyList(), 0))
    }

    @Test fun anArtistTheyKeepLikingGetsACardEvenWithoutOwningTheirSongs() {
        var t = FeedTaste(); repeat(3) { t = t.artists(listOf("Omer Adam"), true) }
        val cards = SuggestFeed.build(emptyList(), tue, 3, false, 5, t)
        assertTrue(cards.any { it.id.startsWith("s:") && it.id.lowercase().contains("omer adam") })
    }

    @Test fun theTasteSurvivesBeingSavedAsText() {
        val t = FeedTaste().saved(card("t:rock")).dismiss(card("t:pop"), 123).artists(listOf("Queen"), false)
        val back = FeedTaste.decode(t.encode())
        assertEquals(t.scores.keys, back.scores.keys); assertEquals(t.dismissed, back.dismissed); assertEquals(t.score("t:rock"), back.score("t:rock"), 0.01)
        assertEquals(FeedTaste(), FeedTaste.decode("")); assertEquals(FeedTaste(), FeedTaste.decode("junk\nS\tx\tnan\nD\ty"))
    }

    @Test fun scoresStayInRangeAndTheMemoryStaysSmall() {
        var t = FeedTaste(); repeat(40) { t = t.saved(card("t:x")) }
        assertTrue(t.score("t:x") <= 12.0)
        repeat(400) { i -> t = t.saved(card("t:k$i")) }
        assertTrue(t.scores.size <= 150)
    }
}
