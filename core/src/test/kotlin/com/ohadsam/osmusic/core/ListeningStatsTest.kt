package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.ListeningStats
import com.ohadsam.osmusic.core.library.SongEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class ListeningStatsTest {
    private fun s(id: String, artist: String, plays: Int, last: Long = 0) = SongEntry(id, id, id, artist, 100, 0, playCount = plays, lastPlayedAt = last)
    private val day = 24L * 3_600_000

    @Test fun emptyLibraryGivesZeros() {
        val st = ListeningStats.of(emptyList(), 1000)
        assertEquals(0, st.totalPlays); assertEquals(0, st.songsPlayed); assertEquals(0, st.playedThisWeek); assertEquals(emptyList(), st.topSongs)
    }

    @Test fun countsTotalsAndTheWeek() {
        val now = 100 * day
        val st = ListeningStats.of(listOf(s("a", "X", 5, now - day), s("b", "X", 3, now - 10 * day), s("c", "Y", 0), s("d", "Y", 1, now)), now)
        assertEquals(9, st.totalPlays); assertEquals(3, st.songsPlayed); assertEquals(2, st.playedThisWeek)
        assertEquals(listOf("a", "b", "d"), st.topSongs.map { it.id })
    }

    @Test fun topArtistsAddTheirSongsAndSkipBlankNames() {
        val st = ListeningStats.of(listOf(s("a", "X", 2), s("b", "X", 3), s("c", "Y", 4), s("d", "", 9)), 0)
        assertEquals(listOf("X" to 5, "Y" to 4), st.topArtists)
    }

    @Test fun topListIsLimited() {
        val st = ListeningStats.of((1..10).map { s("s$it", "A$it", it) }, 0, top = 3)
        assertEquals(listOf("s10", "s9", "s8"), st.topSongs.map { it.id }); assertEquals(3, st.topArtists.size)
    }
}
