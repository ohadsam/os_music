package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.playback.Leveler
import com.ohadsam.osmusic.core.playback.Transition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlaybackMathTest {
    private val dur = 200_000L

    @Test fun noFadeIsFullVolume() { assertEquals(1f, Transition.gain(0, dur, 0, true)); assertEquals(1f, Transition.gain(5, 0, 4000, true)) }

    @Test fun risesAtTheStartAndFallsAtTheEnd() {
        assertEquals(0f, Transition.gain(0, dur, 4000, true), 0.001f)
        assertTrue(Transition.gain(2000, dur, 4000, true) in 0.4f..0.6f)
        assertEquals(1f, Transition.gain(100_000, dur, 4000, true))
        assertTrue(Transition.gain(dur - 1000, dur, 4000, true) < 0.2f)
    }

    @Test fun lastSongOfTheListDoesNotFadeOut() { assertEquals(1f, Transition.gain(dur - 1000, dur, 4000, false)) }

    @Test fun shortSongFadesAtMostAThird() { assertEquals(1f, Transition.gain(10_000, 30_000, 8000, true)); assertTrue(Transition.gain(1000, 30_000, 8000, true) < 1f) }

    @Test fun cleanFades() { assertEquals(0, Transition.clean(3)); assertEquals(6, Transition.clean(6)) }

    @Test fun levelerWaitsThenTurnsLoudSongsDown() {
        val l = Leveler()
        l.addBlock(0.25 * 1000, 1000) // rms 0.5, far too little heard so far
        assertEquals(1f, l.gain())
        l.addBlock(0.25 * 200_000, 200_000)
        assertEquals(0.4f, l.gain(), 0.001f) // 0.12 / 0.5 = 0.24, never below 0.4
    }

    @Test fun levelerNeverTurnsUp() {
        val l = Leveler(); l.addBlock(0.0025 * 200_000, 200_000) // rms 0.05
        assertEquals(1f, l.gain())
    }

    @Test fun levelerIgnoresSilenceAndResets() {
        val l = Leveler(); l.addBlock(0.0, 500_000); assertEquals(1f, l.gain())
        l.addBlock(0.04 * 200_000, 200_000) // rms 0.2
        assertEquals(0.6f, l.gain(), 0.001f)
        l.reset(); assertEquals(1f, l.gain())
    }
}
