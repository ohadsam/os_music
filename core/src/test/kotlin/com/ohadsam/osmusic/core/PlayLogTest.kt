package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.history.PlayEntry
import com.ohadsam.osmusic.core.history.PlayLog
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayLogTest {
    private val utc = ZoneId.of("UTC")
    private fun ms(d: Int, h: Int) = ZonedDateTime.of(2026, 12, d, h, 0, 0, 0, utc).toInstant().toEpochMilli()
    private fun e(id: String, at: Long) = PlayEntry(id, "T $id", "A", at)

    @Test fun newestFirstAndTheSameSongTwiceInAMomentCountsOnce() {
        val l = PlayLog().record(e("a", 1000)).record(e("a", 5000)).record(e("b", 6000)).record(e("a", 100_000))
        assertEquals(listOf("a", "b", "a"), l.entries.map { it.videoId })
    }
    @Test fun keepsOnlyTheNewestMax() {
        var l = PlayLog(); for (i in 1..10) l = l.record(e("s$i", i * 100_000L), max = 4)
        assertEquals(listOf("s10", "s9", "s8", "s7"), l.entries.map { it.videoId })
    }
    @Test fun groupsByDayNewestDayFirst() {
        val l = PlayLog().record(e("a", ms(4, 9))).record(e("b", ms(5, 8))).record(e("c", ms(5, 20)))
        val g = l.byDay(utc)
        assertEquals(listOf(5, 4), g.map { it.first.dayOfMonth }); assertEquals(listOf("c", "b"), g[0].second.map { it.videoId })
    }
    @Test fun encodeDecodeKeepsOddCharacters() {
        val l = PlayLog(listOf(PlayEntry("x", "a|b%c\nd", "Ar|t", 42)))
        assertEquals(l, PlayLog.decode(l.encode())); assertEquals(PlayLog(), PlayLog.decode("junk\n|||1\nx|t|a|nope"))
    }
    @Test fun removeAndClear() {
        val a = e("a", 1); val l = PlayLog(listOf(a, e("b", 2)))
        assertEquals(listOf("b"), l.remove(a).entries.map { it.videoId }); assertEquals(0, l.clear().entries.size)
        assertEquals(listOf("b"), l.clearOlderThan(2).entries.map { it.videoId })
    }
}
