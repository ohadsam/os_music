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

    @Test fun gainFallsSmoothlyToTheFloor() {
        val plan = SleepPlan(minutes = 30, fadeMinutes = 10, floorPct = 0)
        val start = 0L; val min = 60_000L
        assertEquals(1f, SleepTimer.gain(5 * min, start, plan)); assertEquals(1f, SleepTimer.gain(20 * min, start, plan))
        assertEquals(0.5f, SleepTimer.gain(25 * min, start, plan), 0.001f) // halfway through the fade
        assertEquals(0f, SleepTimer.gain(30 * min, start, plan), 0.001f); assertEquals(0f, SleepTimer.gain(40 * min, start, plan), 0.001f)
        var last = 1f
        for (m in 20..30) { val g = SleepTimer.gain(m * min, start, plan); assertTrue(g <= last + 1e-6f); last = g }
        // gentle at both ends: the first minute of the fade drops much less than the middle minutes
        assertTrue(1f - SleepTimer.gain(21 * min, start, plan) < SleepTimer.gain(24 * min, start, plan) - SleepTimer.gain(25 * min, start, plan))
    }
    @Test fun floorKeepsSomeVolume() {
        val plan = SleepPlan(30, 30, 25, stopAtEnd = false)
        assertEquals(0.25f, SleepTimer.gain(60 * 60_000L, 0, plan), 0.001f)
        assertEquals(1f, SleepTimer.gain(0, 0, plan), 0.001f)
    }
    @Test fun planIsMadeSane() {
        assertEquals(SleepPlan(1, 1, 0, true), SleepPlan(0, 0, -5).sane())
        assertEquals(SleepPlan(240, 240, 80, true), SleepPlan(999, 999, 99).sane())
        assertEquals(10, SleepPlan(10, 50, 0).sane().fadeMinutes) // the fade cannot be longer than the timer
    }
    @Test fun finishedWhenTimeIsUp() {
        val plan = SleepPlan(15, 5, 0)
        assertFalse(SleepTimer.finished(14 * 60_000L, 0, plan)); assertTrue(SleepTimer.finished(15 * 60_000L, 0, plan))
    }
}
