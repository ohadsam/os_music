package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.queue.PlaybackRules
import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackRulesTest {
    @Test fun speedCycles() { assertEquals(1.25f, PlaybackRules.nextSpeed(1f)); assertEquals(0.75f, PlaybackRules.nextSpeed(2f)); assertEquals(0.5f, PlaybackRules.clampSpeed(0.1f)); assertEquals(2f, PlaybackRules.clampSpeed(9f)) }
    @Test fun seek() {
        assertEquals(0, PlaybackRules.seekBy(5000, -10000, 100000)); assertEquals(100000, PlaybackRules.seekBy(95000, 30000, 100000))
        assertEquals(0, PlaybackRules.seekBy(5000, -10000, 0)); assertEquals(35000, PlaybackRules.seekBy(5000, 30000, 0))
    }
}
