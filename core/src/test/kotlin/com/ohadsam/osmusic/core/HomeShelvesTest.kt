package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.history.PlayEntry
import com.ohadsam.osmusic.core.history.PlayLog
import com.ohadsam.osmusic.core.library.HomeShelves
import com.ohadsam.osmusic.core.library.SongEntry
import java.time.ZoneOffset
import kotlin.test.*

class HomeShelvesTest {
    private val now = 1_800_000_000_000L
    private fun s(id: String, artist: String = "A", last: Long = 0, plays: Int = 0, tags: Set<String> = emptySet(), archived: Boolean = false) =
        SongEntry(id, id, "Song $id", artist, 200, 0, lastPlayedAt = last, playCount = plays, manualTags = tags, archived = archived)

    @Test fun recentIsNewestFirstAndSkipsNeverPlayedAndArchived() {
        val r = HomeShelves.recent(listOf(s("a", last = 10), s("b", last = 30), s("c"), s("d", last = 20, archived = true)))
        assertEquals(listOf("b", "a"), r.map { it.videoId })
    }

    @Test fun topThisWeekCountsOnlyTheLastSevenDaysAndNeedsTwoPlays() {
        val day = 24L * 3600 * 1000
        val log = PlayLog(listOf(
            PlayEntry("a", "a", "A", now - day), PlayEntry("a", "a", "A", now - 2 * day), PlayEntry("a", "a", "A", now - 3 * day),
            PlayEntry("b", "b", "A", now - day), PlayEntry("b", "b", "A", now - 2 * day),
            PlayEntry("c", "c", "A", now - day),
            PlayEntry("d", "d", "A", now - 9 * day), PlayEntry("d", "d", "A", now - 10 * day),
            PlayEntry("zz", "zz", "A", now - day), PlayEntry("zz", "zz", "A", now - 2 * day)))
        val top = HomeShelves.topThisWeek(log, listOf(s("a"), s("b"), s("c"), s("d")), now)
        assertEquals(listOf("a", "b"), top.map { it.videoId })   // c has one play, d is too old, zz is not in the library
    }

    @Test fun dailyMixesUseTheBiggestTagsAndKeepTheSameOrderWithinADay() {
        val songs = (1..8).map { s("k$it", tags = setOf("kids")) } + (1..6).map { s("c$it", tags = setOf("calm")) } + (1..3).map { s("r$it", tags = setOf("rock")) }
        val m1 = HomeShelves.daily(songs, now, ZoneOffset.UTC); val m2 = HomeShelves.daily(songs, now + 3600_000, ZoneOffset.UTC)
        assertEquals(listOf("kids", "calm"), m1.map { it.tagId })   // rock has fewer than five songs
        assertEquals(m1.map { m -> m.songs.map { it.videoId } }, m2.map { m -> m.songs.map { it.videoId } })
        val tomorrow = HomeShelves.daily(songs, now + 24L * 3600 * 1000, ZoneOffset.UTC)
        assertEquals(m1.map { it.tagId }, tomorrow.map { it.tagId })
        assertEquals(8, m1.first().songs.size)
    }

    @Test fun songsByMatchesTheArtistLooselyMostPlayedFirst() {
        val l = listOf(s("a", artist = "Arik Einstein", plays = 1), s("b", artist = " arik  einstein ", plays = 5), s("c", artist = "Other"), s("d", artist = "Arik Einstein", archived = true))
        assertEquals(listOf("b", "a"), HomeShelves.songsBy(l, "ARIK EINSTEIN").map { it.videoId })
        assertTrue(HomeShelves.songsBy(l, "").isEmpty())
    }
}
