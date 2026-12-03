package com.ohadsam.osmusic.core.dance

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DanceTest {
    private fun tone(freq: Double, rate: Int, n: Int, amp: Float = 0.8f) = FloatArray(n) { (amp * sin(2 * PI * freq * it / rate)).toFloat() }

    @Test fun fftPutsAToneInTheRightBand() {
        val sp = Spectrum(44100)
        val low = sp.analyze(tone(100.0, 44100, 1024)); val high = sp.analyze(tone(5000.0, 44100, 1024))
        assertEquals(low.indices.maxBy { low[it] }, 0.coerceAtLeast(low.indices.maxBy { low[it] }))
        assertTrue(low.indices.maxBy { low[it] } < 3, "100 Hz is a bass band")
        assertTrue(high.indices.maxBy { high[it] } >= 7, "5 kHz is a high band")
        assertTrue(low.all { it in 0f..1f })
    }

    @Test fun silenceIsFlat() { assertTrue(Spectrum(44100).analyze(FloatArray(1024)).all { it < 0.01f }) }

    @Test fun findsTheTempoOfASteadyKick() {
        val det = BeatDetector(); val sp = Spectrum(44100)
        val hop = 1024 * 1000 / 44100.0 // ms per block
        var frame = BeatFrame.EMPTY; var t = 0.0; var nextKick = 0.0
        repeat(600) { // about 14 s at 120 bpm: a kick every 500 ms
            val kick = t >= nextKick
            if (kick) nextKick += 500.0
            val block = if (kick) tone(80.0, 44100, 1024, 0.9f) else tone(3000.0, 44100, 1024, 0.05f)
            frame = det.push(sp.analyze(block), t.toLong()); t += hop
        }
        assertTrue(frame.bpm in 112..128, "bpm was ${frame.bpm}")
        assertTrue(frame.beats > 20)
    }

    @Test fun forgetsTheTempoAfterSilence() {
        val det = BeatDetector(); val sp = Spectrum(44100)
        var t = 0L
        repeat(60) { det.push(sp.analyze(if (it % 12 == 0) tone(80.0, 44100, 1024, 0.9f) else FloatArray(1024)), t); t += 23 }
        val f = det.push(sp.analyze(FloatArray(1024)), t + 8_000)
        assertEquals(0, f.bpm)
    }

    @Test fun loopFollowsTempoWithHysteresis() {
        assertEquals(Anim.IDLE, Choreography.pick(Anim.GROOVE, false, 120, 0.5f, 0))
        assertEquals(Anim.SWAY, Choreography.pick(Anim.IDLE, true, 70, 0.5f, 0))
        assertEquals(Anim.BOUNCE, Choreography.pick(Anim.IDLE, true, 100, 0.5f, 0))
        assertEquals(Anim.GROOVE, Choreography.pick(Anim.SWAY, true, 120, 0.5f, 5_000))
        assertEquals(Anim.SWAY, Choreography.pick(Anim.SWAY, true, 120, 0.5f, 1_000), "too soon to change")
        assertEquals(Anim.HYPE, Choreography.pick(Anim.GROOVE, true, 150, 0.9f, 5_000))
        assertEquals(Anim.SWAY, Choreography.pick(Anim.IDLE, true, 0, 0.1f, 0), "no tempo: use loudness")
    }

    @Test fun clockStepsAtHalfBeatAndSnapsToBeats() {
        val c = DanceClock()
        // 120 bpm = 4 frames a second but capped at 8: after 1 s about 4 frames
        var f = 0; repeat(10) { f = c.tick(100, false, 120) }
        assertEquals(4, f)
        val before = c.frame
        c.tick(10, false, 120) // phase just past an integer: a beat must not skip
        val after = c.tick(10, true, 120)
        assertTrue(after == before || after == (before + 1) % 8)
        repeat(200) { assertTrue(c.tick(37, it % 3 == 0, 200) in 0..7) }
    }

    @Test fun surprisePickIsStable() {
        assertEquals(Dancers.forSong("abc"), Dancers.forSong("abc"))
        assertTrue(Dancers.forSong(null) in Dancers.ids)
        assertEquals("dancers/pip-hype.webp", Dancers.sprite("pip", Anim.HYPE))
    }
}
