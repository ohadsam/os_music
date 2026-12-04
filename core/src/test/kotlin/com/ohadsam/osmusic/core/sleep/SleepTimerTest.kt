package com.ohadsam.osmusic.core.sleep

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SleepTimerTest {
    @Test fun stepsCycleAndWrapToOff() {
        assertEquals(15, SleepTimer.nextStep(0)); assertEquals(30, SleepTimer.nextStep(15)); assertEquals(0, SleepTimer.nextStep(90))
        assertEquals(15, SleepTimer.nextStep(7)) // unknown value
    }
    @Test fun endAtAndActive() {
        assertEquals(0L, SleepTimer.endAt(1000, 0))
        val end = SleepTimer.endAt(1000, 15)
        assertEquals(1000 + 900_000L, end)
        assertTrue(SleepTimer.active(1000, end)); assertFalse(SleepTimer.active(end, end)); assertFalse(SleepTimer.active(1000, 0))
    }
    @Test fun volumeFadesOnlyInTheLastThirtySeconds() {
        val end = 10_000_000L
        assertEquals(1f, SleepTimer.volumeFactor(end - 60_000, end))
        assertEquals(1f, SleepTimer.volumeFactor(end - 30_000, end))
        assertEquals(0.5f, SleepTimer.volumeFactor(end - 15_000, end), 0.001f)
        assertEquals(0f, SleepTimer.volumeFactor(end, end)); assertEquals(0f, SleepTimer.volumeFactor(end + 5, end))
    }
    @Test fun minutesLeftRoundsUp() {
        assertEquals(1, SleepTimer.minutesLeft(0, 1)); assertEquals(1, SleepTimer.minutesLeft(0, 60_000)); assertEquals(2, SleepTimer.minutesLeft(0, 60_001)); assertEquals(0, SleepTimer.minutesLeft(5, 5))
    }
    @Test fun stepForMatchesWhatIsLeft() {
        assertEquals(0, SleepTimer.stepFor(0, 0)); assertEquals(15, SleepTimer.stepFor(0, 14 * 60_000L)); assertEquals(30, SleepTimer.stepFor(0, 20 * 60_000L)); assertEquals(90, SleepTimer.stepFor(0, 500 * 60_000L))
    }
}
