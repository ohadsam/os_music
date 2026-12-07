package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.queue.QueueRules
import com.ohadsam.osmusic.core.queue.ResumeList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResumeListTest {
    @Test fun resumesInsideThePlaylist() {
        val p = ResumeList.plan(listOf("a", "b", "c", "d"), { it != "c" }, "b")
        assertEquals(listOf("a", "b", "d"), p?.first); assertEquals(1, p?.second)
    }
    @Test fun songOutsideThePlaylistOrAloneGivesNull() {
        assertNull(ResumeList.plan(listOf("a", "b"), { true }, "z")); assertNull(ResumeList.plan(listOf("a"), { true }, "a")); assertNull(ResumeList.plan(listOf("a", "b"), { false }, "a"))
    }
    @Test fun dragMovesByWholeRowsAndStopsAtTheEnds() {
        assertEquals(2, QueueRules.dragDelta(110f, 50f, 0, 5)); assertEquals(-1, QueueRules.dragDelta(-30f, 50f, 3, 5)); assertEquals(0, QueueRules.dragDelta(20f, 50f, 2, 5))
        assertEquals(1, QueueRules.dragDelta(500f, 50f, 3, 5)); assertEquals(-3, QueueRules.dragDelta(-500f, 50f, 3, 5)); assertEquals(0, QueueRules.dragDelta(100f, 0f, 1, 5))
    }
}
