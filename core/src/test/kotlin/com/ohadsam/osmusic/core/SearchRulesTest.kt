package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.youtube.SearchRules
import com.ohadsam.osmusic.core.youtube.SearchSort
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchRulesTest {
    private val a = Track("aaaaaaaaaaa", "Hatikva live", "Philharmonic", 187, uploadedMs = 1_600_000_000_000, views = 500)
    private val b = Track("bbbbbbbbbbb", "ירושלים של זהב", "נעמי שמר", 214, uploadedMs = 1_700_000_000_000, views = 2_500_000)
    private val c = Track("ccccccccccc", "Unknown", "x", 0)
    private val all = listOf(a, b, c)

    @Test fun filterNarrowsByWordsInTitleOrArtist() {
        assertEquals(listOf(a), SearchRules.filter(all, "hatikva philharm"))
        assertEquals(listOf(b), SearchRules.filter(all, "שמר זהב"))
        assertEquals(all, SearchRules.filter(all, "  "))
        assertEquals(emptyList(), SearchRules.filter(all, "nothing"))
    }
    @Test fun sortsPutUnknownLast() {
        assertEquals(listOf("bbbbbbbbbbb", "aaaaaaaaaaa", "ccccccccccc"), SearchRules.sort(all, SearchSort.NEWEST).map { it.id })
        assertEquals(listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc"), SearchRules.sort(all, SearchSort.OLDEST).map { it.id })
        assertEquals(listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc"), SearchRules.sort(all, SearchSort.SHORTEST).map { it.id })
        assertEquals(listOf("bbbbbbbbbbb", "aaaaaaaaaaa", "ccccccccccc"), SearchRules.sort(all, SearchSort.LONGEST).map { it.id })
        assertEquals(listOf("bbbbbbbbbbb", "aaaaaaaaaaa", "ccccccccccc"), SearchRules.sort(all, SearchSort.MOST_VIEWED).map { it.id })
        assertEquals(all, SearchRules.sort(all, SearchSort.RELEVANCE))
    }
    @Test fun formats() {
        assertEquals("13.9.2020", SearchRules.date(1_600_000_000_000)); assertEquals("", SearchRules.date(0))
        assertEquals("2.5M", SearchRules.views(2_500_000)); assertEquals("340K", SearchRules.views(340_999)); assertEquals("950", SearchRules.views(950)); assertEquals("", SearchRules.views(-1))
    }
    @Test fun perSongSettingsAndExtrasSurviveTheFile() {
        val l = Library().add(a.copy(thumb = "https://i.ytimg.com/vi/x/hq.jpg"), 5).setPlayback("aaaaaaaaaaa", 1.25f, 0.6f)
        val back = LibraryCodec.decode(LibraryCodec.encode(l)).song("aaaaaaaaaaa")!!
        assertEquals(1.25f, back.speed); assertEquals(0.6f, back.volume); assertEquals("https://i.ytimg.com/vi/x/hq.jpg", back.thumb); assertEquals(1_600_000_000_000, back.uploadedMs)
        assertEquals(2f, l.setPlayback("aaaaaaaaaaa", 9f, 5f).song("aaaaaaaaaaa")!!.speed); assertEquals(1f, l.setPlayback("aaaaaaaaaaa", 9f, 5f).song("aaaaaaaaaaa")!!.volume)
    }
    @Test fun olderFileWithoutExtrasStillLoads() {
        val old = "OSMLIB|3\nS|aaaaaaaaaaa|T|A||100|1|0|0|0||||||\n"
        val s = LibraryCodec.decode(old).song("aaaaaaaaaaa")
        assertEquals(1f, s?.speed)
    }

    @Test fun yearMergeAndFreshForVideosAndPaging() {
        assertEquals("2019", SearchRules.year(java.time.LocalDate.of(2019, 5, 3).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli())); assertEquals("", SearchRules.year(0))
        val song = Track("aaaaaaaaaaa", "S", "A", 100); val dup = Track("aaaaaaaaaaa", "S video", "A", 100); val vid = Track("bbbbbbbbbbb", "V", "B", 100); val more = Track("ccccccccccc", "M", "C", 100)
        assertEquals(listOf("aaaaaaaaaaa", "bbbbbbbbbbb"), SearchRules.merge(listOf(song), listOf(dup, vid)).map { it.id })      // videos show up after the songs, no repeats
        assertEquals(listOf("ccccccccccc"), SearchRules.fresh(listOf(song, vid), listOf(vid, more)).map { it.id })              // a later page adds only what is new
    }

    @Test fun yearFilterAndYearChips() {
        fun ms(y: Int) = java.time.LocalDate.of(y, 6, 1).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
        val a = Track("aaaaaaaaaaa", "A", "x", 1, uploadedMs = ms(2019)); val b = Track("bbbbbbbbbbb", "B", "x", 1, uploadedMs = ms(2021)); val c = Track("ccccccccccc", "C", "x", 1, uploadedMs = ms(2019)); val d = Track("ddddddddddd", "D", "x", 1)
        val all = listOf(a, b, c, d)
        assertEquals(listOf(2021, 2019), SearchRules.years(all))
        assertEquals(listOf(a, c), SearchRules.inYear(all, 2019)); assertEquals(all, SearchRules.inYear(all, 0)); assertEquals(emptyList(), SearchRules.inYear(all, 2000))
        assertEquals(listOf(c, a).map { it.id }.sorted(), SearchRules.apply(all, "", SearchSort.RELEVANCE, 2019).map { it.id }.sorted())
    }

    @Test fun popularityLevelsFlamesAndFilter() {
        assertEquals(0, SearchRules.level(-1)); assertEquals(1, SearchRules.level(5)); assertEquals(3, SearchRules.level(999_999)); assertEquals(5, SearchRules.level(50_000_000))
        assertEquals("", SearchRules.flames(900_000)); assertEquals("🔥", SearchRules.flames(2_000_000)); assertEquals("🔥🔥", SearchRules.flames(20_000_000))
        val a = Track("aaaaaaaaaaa", "A", "x", 1, views = 5_000_000); val b = Track("bbbbbbbbbbb", "B", "x", 1, views = 20_000); val c = Track("ccccccccccc", "C", "x", 1)
        assertEquals(listOf(a), SearchRules.popularEnough(listOf(a, b, c), 1_000_000)); assertEquals(listOf(a, b, c), SearchRules.popularEnough(listOf(a, b, c), 0))
        assertEquals(listOf("aaaaaaaaaaa", "bbbbbbbbbbb"), SearchRules.apply(listOf(b, a, c), "", SearchSort.MOST_VIEWED, 0, 10_000).map { it.id })   // popular enough, most viewed first
    }
}
