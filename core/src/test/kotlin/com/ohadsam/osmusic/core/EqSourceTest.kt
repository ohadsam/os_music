package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.dance.EqSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EqSourceTest {
    @Test fun unknownModeIsReal() { assertEquals("real", EqSource.clean(null)); assertEquals("real", EqSource.clean("x")); assertEquals("demo", EqSource.clean("demo")) }

    @Test fun realWhileMeasurementsArrive() { assertFalse(EqSource.useDemo("real", true, 100)) }

    @Test fun demoWhenAskedOrWhenTheSignalIsMissing() {
        assertTrue(EqSource.useDemo("demo", true, 0))
        assertTrue(EqSource.useDemo("real", true, EqSource.SILENT_MS + 1))
    }

    @Test fun nothingWhilePaused() { assertFalse(EqSource.useDemo("demo", false, 99_999)) }

    @Test fun demoBarsAreInRangeAndMove() {
        val a = EqSource.demo(0, 12); val b = EqSource.demo(700, 12)
        assertEquals(12, a.size)
        (a + b).forEach { assertTrue(it in 0f..1f) }
        assertTrue(a.indices.any { a[it] != b[it] })
    }
}
