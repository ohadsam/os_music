package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.calendar.Holiday
import com.ohadsam.osmusic.core.library.Mixes
import com.ohadsam.osmusic.core.library.SongEntry
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MixesTest {
    private val utc = ZoneId.of("UTC")
    private fun at(hour: Int) = ZonedDateTime.of(2026, 12, 5, hour, 0, 0, 0, utc).toInstant().toEpochMilli()
    private fun song(id: String, artist: String = "", tags: Set<String> = emptySet(), plays: Int = 0, last: Long = 0, fav: Boolean = false, folder: String? = null) =
        SongEntry(id, id, "t$id", artist, 100, 0, lastPlayedAt = last, playCount = plays, favorite = fav, folderId = folder, manualTags = tags)

    @Test fun daypartsCoverTheDay() {
        assertEquals(Mixes.Daypart.MORNING, Mixes.Daypart.of(7)); assertEquals(Mixes.Daypart.AFTERNOON, Mixes.Daypart.of(13))
        assertEquals(Mixes.Daypart.EVENING, Mixes.Daypart.of(20)); assertEquals(Mixes.Daypart.NIGHT, Mixes.Daypart.of(2)); assertEquals(Mixes.Daypart.NIGHT, Mixes.Daypart.of(23))
    }

    @Test fun daypartMixNeedsThreeSongsAndSortsByPlays() {
        val two = listOf(song("a", last = at(8), plays = 1), song("b", last = at(9)))
        assertTrue(Mixes.forDaypart(two, Mixes.Daypart.MORNING, utc).isEmpty())
        val three = two + song("c", last = at(10), plays = 5) + song("d", last = at(20), plays = 9)
        assertEquals(listOf("c", "a", "b"), Mixes.forDaypart(three, Mixes.Daypart.MORNING, utc).map { it.id })
    }

    @Test fun holidayMixUsesTheHolidaysTagAndFastsHaveNone() {
        val l = listOf(song("a", tags = setOf("hanukkah"), plays = 1), song("b", tags = setOf("hanukkah"), fav = true), song("c", tags = setOf("purim")))
        assertEquals(listOf("b", "a"), Mixes.forHoliday(l, Holiday.HANUKKAH).map { it.id })
        assertTrue(Mixes.forHoliday(l, Holiday.YOM_KIPPUR).isEmpty())
        Holiday.entries.filter { it != Holiday.YOM_KIPPUR }.forEach { assertTrue(Mixes.holidayTags(it).isNotEmpty(), it.name) }
    }

    @Test fun kidsModeShowsKidsTaggedThenFavouritesThenAnything() {
        val a = song("a", tags = setOf("kids")); val b = song("b", fav = true); val c = song("c", plays = 4)
        assertEquals(listOf("a"), Mixes.forKids(listOf(a, b, c)).map { it.id })
        assertEquals(listOf("b"), Mixes.forKids(listOf(b, c)).map { it.id })
        assertEquals(listOf("c", "d"), Mixes.forKids(listOf(song("d"), c)).map { it.id })
        assertEquals(2, Mixes.forKids((1..30).map { song("s$it") }, limit = 2).size)
    }

    @Test fun similarRanksArtistAndTagsAndSkipsTheSeed() {
        val seed = song("s", "Naomi", setOf("israeli", "calm"), folder = "f")
        val l = listOf(seed, song("a", "Naomi"), song("b", "Other", setOf("israeli", "calm")), song("c", "Other", setOf("rock")), song("d", "Other", folder = "f"))
        assertEquals(listOf("b", "a", "d"), Mixes.similar(l, seed).map { it.id })
    }
}
