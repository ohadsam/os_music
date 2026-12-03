package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.log.*
import java.time.ZoneOffset
import kotlin.test.*

class LogBufferTest {
    private fun e(t: Long, l: Level = Level.INFO, tag: String = "player", m: String = "hello") = LogEntry(t, l, tag, m)
    @Test fun lineFormat() {
        assertEquals("1970-01-01 00:00:01.500 W radio: down", LogFormat.line(e(1500, Level.WARN, "radio", "down"), ZoneOffset.UTC))
    }
    @Test fun ringKeepsNewestAndBoundsSize() {
        val b = LogBuffer(3); (1..5).forEach { b.add(e(it.toLong(), m = "m$it")) }
        assertEquals(listOf("m5", "m4", "m3"), b.snapshot().map { it.message })
    }
    @Test fun filterByLevelAndText() {
        val b = LogBuffer(); b.add(e(1, Level.DEBUG, m = "a")); b.add(e(2, Level.ERROR, "radio", "boom")); b.add(e(3, Level.WARN, m = "slow net"))
        assertEquals(2, b.snapshot(Level.WARN).size)
        assertEquals(listOf("boom"), b.snapshot(query = "RADIO").map { it.message })
        assertEquals(listOf("slow net"), b.snapshot(query = "slow").map { it.message })
    }
    @Test fun hostileTextCannotForgeLines() {
        val b = LogBuffer(); b.add(e(1, m = "ok\n2026-01-01 E fake: x‮\u0000"))
        val m = b.snapshot().single().message
        assertFalse(m.contains('\n')); assertFalse(m.contains('‮')); assertFalse(m.contains('\u0000'))
        assertEquals(LogFormat.MAX_MESSAGE, LogFormat.clean("x".repeat(2000)).length)
    }
    @Test fun clearEmpties() { val b = LogBuffer(); b.add(e(1)); b.clear(); assertEquals(0, b.size()) }
}
