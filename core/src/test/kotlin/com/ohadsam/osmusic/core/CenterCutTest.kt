package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.audio.CenterCut
import com.ohadsam.osmusic.core.audio.Fft
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.*

class CenterCutTest {
    private val rate = 44_100
    private val secs = 4

    /** Left, right of a made-up song: a "voice" (440 Hz + 880 Hz) and a bass (80 Hz) in the centre, a "guitar" (1500 Hz) hard left and a "synth" (2500 Hz) hard right. */
    private fun song(): Pair<FloatArray, FloatArray> {
        val n = rate * secs
        val l = FloatArray(n); val r = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / rate
            val voice = 0.25 * sin(2 * PI * 440 * t) + 0.15 * sin(2 * PI * 880 * t)
            val bass = 0.30 * sin(2 * PI * 80 * t)
            l[i] = (voice + bass + 0.20 * sin(2 * PI * 1500 * t)).toFloat()
            r[i] = (voice + bass + 0.20 * sin(2 * PI * 2500 * t)).toFloat()
        }
        return l to r
    }

    private fun run(l: FloatArray, r: FloatArray, strength: Float = 1f, block: Int = 3000): Triple<FloatArray, FloatArray, CenterCut> {
        val cc = CenterCut(rate, strength)
        val ol = FloatArray(l.size); val or = FloatArray(l.size); var at = 0
        val sink: (FloatArray, FloatArray, Int) -> Unit = { a, b, c -> System.arraycopy(a, 0, ol, at, c); System.arraycopy(b, 0, or, at, c); at += c }
        var i = 0
        while (i < l.size) { val n = minOf(block, l.size - i); cc.process(l.copyOfRange(i, i + n), r.copyOfRange(i, i + n), n, sink); i += n }
        cc.flush(sink)
        assertEquals(l.size, at, "the output is as long as the input")
        return Triple(ol, or, cc)
    }

    /** Amplitude of a tone in the middle two seconds (Goertzel), so the edges of the song do not matter. */
    private fun amp(x: FloatArray, hz: Double): Double {
        val from = rate; val to = rate * 3
        var re = 0.0; var im = 0.0
        for (i in from until to) { val a = 2 * PI * hz * i / rate; re += x[i] * kotlin.math.cos(a); im += x[i] * sin(a) }
        return 2 * sqrt(re * re + im * im) / (to - from)
    }
    private fun db(a: Double, b: Double) = 20 * log10(a / b)

    @Test fun theCentredVoiceGoesAndEverythingElseStays() {
        val (l, r) = song(); val (ol, or, _) = run(l, r)
        assertTrue(db(amp(ol, 440.0), amp(l, 440.0)) < -20, "voice (440 Hz) is down by 20 dB or more")
        assertTrue(db(amp(ol, 880.0), amp(l, 880.0)) < -20, "voice harmonic (880 Hz) is down by 20 dB or more")
        assertTrue(abs(db(amp(ol, 1500.0), amp(l, 1500.0))) < 1.5, "the left-only guitar stays")
        assertTrue(abs(db(amp(or, 2500.0), amp(r, 2500.0))) < 1.5, "the right-only synth stays")
        assertTrue(abs(db(amp(ol, 80.0), amp(l, 80.0))) < 1.0, "the centred bass below the voice range stays")
        assertTrue(amp(ol, 2500.0) < 0.02 && amp(or, 1500.0) < 0.02, "the sides do not leak into each other")
    }

    @Test fun strengthZeroLeavesTheSongAsItWas() {
        val (l, r) = song(); val (ol, or, _) = run(l, r, strength = 0f)
        for (i in rate until rate * 3 step 997) { assertEquals(l[i], ol[i], 0.01f); assertEquals(r[i], or[i], 0.01f) }
    }

    @Test fun halfStrengthRemovesLessThanFull() {
        val (l, r) = song()
        val half = amp(run(l, r, 0.5f).first, 440.0); val full = amp(run(l, r, 1f).first, 440.0)
        assertTrue(half > full * 2 && half < amp(l, 440.0), "half strength sits between none and full")
    }

    @Test fun blockSizesDoNotChangeTheSound() {
        val (l, r) = song()
        val a = run(l, r, block = 4096).first; val b = run(l, r, block = 777).first
        for (i in rate until rate * 3 step 501) assertEquals(a[i], b[i], 1e-3f)
    }

    @Test fun aMonoSongIsRecognisedAndAStereoSongIsNot() {
        val n = rate * 2
        val mono = FloatArray(n) { (0.4 * sin(2 * PI * 440 * it / rate)).toFloat() }
        assertTrue(run(mono, mono.copyOf()).third.isNearlyMono)
        val (l, r) = song()
        assertFalse(run(l, r).third.isNearlyMono)
        assertTrue(run(l, r).third.keptEnergy in 0.05..0.9)
    }

    @Test fun silenceAndTinyInputsAreSafe() {
        val z = FloatArray(10)
        val (ol, _, cc) = run(z, z.copyOf())
        assertEquals(10, ol.size); assertTrue(ol.all { it == 0f }); assertFalse(cc.isNearlyMono)
        assertEquals(0, run(FloatArray(0), FloatArray(0)).first.size)
    }

    @Test fun fftRoundTripAndKnownTone() {
        val f = Fft(64); val re = FloatArray(64) { sin(2 * PI * 5 * it / 64).toFloat() }; val im = FloatArray(64); val orig = re.copyOf()
        f.forward(re, im)
        assertTrue(abs(re[5]) < 1e-3f && abs(im[5] + 32f) < 1e-2f, "a sine of 5 cycles puts -i*N/2 in bin 5")
        f.inverse(re, im)
        for (i in 0 until 64) assertEquals(orig[i], re[i], 1e-4f)
    }

    @Test fun bandWeightIsZeroForBassAndCymbalsAndOneInTheVoiceRange() {
        assertEquals(0f, CenterCut.bandWeight(60.0)); assertEquals(1f, CenterCut.bandWeight(1000.0)); assertEquals(0f, CenterCut.bandWeight(12000.0))
        assertTrue(CenterCut.bandWeight(150.0) in 0.2f..0.8f)
    }
}
