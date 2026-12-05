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
}
