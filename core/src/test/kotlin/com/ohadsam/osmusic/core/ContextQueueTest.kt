package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.queue.ContextQueue
import com.ohadsam.osmusic.core.queue.ContextQueue.Kind
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContextQueueTest {
    private fun song(id: String, tags: Set<String>, fav: Boolean = false, plays: Int = 0, archived: Boolean = false) = SongEntry(id, id, "t$id", "", 1, 0, playCount = plays, favorite = fav, manualTags = tags, archived = archived)
    private val lib = listOf(song("a", setOf("sleep")), song("b", setOf("calm"), fav = true), song("c", setOf("dance")), song("d", setOf("shabbat", "calm")), song("e", setOf("calm"), archived = true), song("f", emptySet()))

    @Test fun picksBySleepDrivingShabbat() {
        assertEquals(setOf("a", "b", "d"), ContextQueue.pick(lib, Kind.SLEEP, 1).map { it.id }.toSet())
        assertEquals(listOf("c"), ContextQueue.pick(lib, Kind.DRIVING, 1).map { it.id })
        assertEquals(listOf("d"), ContextQueue.pick(lib, Kind.SHABBAT, 1).map { it.id })
    }
    @Test fun sleepStartsWithTheSleepTaggedSongs() { assertEquals("a", ContextQueue.pick(lib, Kind.SLEEP, 7).first().id) }
    @Test fun nothingTaggedGivesNothingAndLimitHolds() {
        assertTrue(ContextQueue.pick(listOf(song("x", emptySet())), Kind.DRIVING, 1).isEmpty())
        assertEquals(2, ContextQueue.pick(List(10) { song("s$it", setOf("dance")) }, Kind.DRIVING, 3, limit = 2).size)
    }
    @Test fun suggestFollowsTheClock() {
        fun at(d: Int, h: Int) = LocalDateTime.of(2026, 12, d, h, 0) // 2026-12-04 is a Friday
        assertEquals(Kind.SHABBAT, ContextQueue.suggest(at(4, 16))); assertNull(ContextQueue.suggest(at(4, 10))); assertEquals(Kind.SHABBAT, ContextQueue.suggest(at(5, 11)))
        assertEquals(Kind.SLEEP, ContextQueue.suggest(at(8, 23))); assertEquals(Kind.SLEEP, ContextQueue.suggest(at(9, 3))); assertNull(ContextQueue.suggest(at(8, 12)))
    }
}
