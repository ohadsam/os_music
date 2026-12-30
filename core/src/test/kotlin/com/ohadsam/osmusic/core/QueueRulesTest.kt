package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.queue.QueueRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QueueRulesTest {
    @Test fun moveStaysInsideTheQueue() {
        assertEquals(2, QueueRules.moveTarget(1, 1, 5)); assertEquals(0, QueueRules.moveTarget(1, -1, 5))
        assertNull(QueueRules.moveTarget(0, -1, 5)); assertNull(QueueRules.moveTarget(4, 1, 5)); assertNull(QueueRules.moveTarget(7, 1, 5)); assertNull(QueueRules.moveTarget(2, 0, 5))
    }

    @Test fun clearingKeepsThePlayingSongAndEverythingBeforeIt() {
        assertEquals(3 until 6, QueueRules.clearRange(6, 2))              // all that comes next
        assertEquals(4 until 6, QueueRules.clearRange(6, 2, 4))           // from the 5th song on
        assertEquals(3 until 6, QueueRules.clearRange(6, 2, 0))           // a point before or at the playing song never removes it
        assertNull(QueueRules.clearRange(6, 5)); assertNull(QueueRules.clearRange(6, 2, 9)); assertNull(QueueRules.clearRange(0, 0)); assertNull(QueueRules.clearRange(6, -1))
    }
}
