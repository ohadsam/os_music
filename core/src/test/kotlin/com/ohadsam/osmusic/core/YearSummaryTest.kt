package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.history.PlayEntry
import com.ohadsam.osmusic.core.history.PlayLog
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.YearSummary
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YearSummaryTest {
    private val utc = ZoneId.of("UTC")
    private fun ms(y: Int, m: Int) = ZonedDateTime.of(y, m, 10, 12, 0, 0, 0, utc).toInstant().toEpochMilli()
    private fun song(id: String, added: Long = 0, last: Long = 0, plays: Int = 0, tags: Set<String> = emptySet(), archived: Boolean = false) =
        SongEntry(id, id, "t$id", "", 1, added, lastPlayedAt = last, playCount = plays, manualTags = tags, archived = archived)

    @Test fun countsOnlyThisYear() {
        val l = listOf(song("a", ms(2026, 2), ms(2026, 5), 9, setOf("calm")), song("b", ms(2025, 3), ms(2026, 6), 4, setOf("calm", "dance")), song("c", ms(2025, 3), ms(2025, 4), 20), song("d", ms(2026, 1), 0, 0))
        val log = PlayLog(listOf(PlayEntry("a", "t", "", ms(2026, 7)), PlayEntry("c", "t", "", ms(2025, 7))))
        val y = YearSummary.of(l, log, 2026, utc)
        assertEquals(2, y.songsAdded); assertEquals(2, y.songsHeard); assertEquals(1, y.plays)
        assertEquals(listOf("a", "b"), y.topSongs.map { it.id }); assertEquals("calm", y.topGenres.first().first); assertEquals(2, y.topGenres.first().second)
    }
    @Test fun archivedAndEmptyYear() {
        val y = YearSummary.of(listOf(song("a", 0, ms(2026, 1), 3, archived = true)), PlayLog(), 2026, utc)
        assertEquals(0, y.songsHeard); assertNull(y.favouriteDancer); assertTrue(y.isEmpty.not() || y.songsAdded == 0)
    }
    @Test fun favouriteDancerIsTheChosenOneOrTheMostHeard() {
        val l = listOf(song("a", 0, ms(2026, 1), 1), song("b", 0, ms(2026, 2), 1))
        assertEquals("pip", YearSummary.of(l, PlayLog(), 2026, utc, "pip").favouriteDancer)
        val auto = YearSummary.of(l, PlayLog(), 2026, utc).favouriteDancer
        assertTrue(auto in com.ohadsam.osmusic.core.dance.Dancers.ids)
    }
}
