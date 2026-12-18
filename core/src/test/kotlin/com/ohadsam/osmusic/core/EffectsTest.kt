package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.audio.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.*

class EffectsTest {
    private val rate = 44100
    private fun burst(n: Int, len: Int) = FloatArray(n * 2) { i -> if (i / 2 < len) 0.5f else 0f }
    private fun run(fx: Fx, input: FloatArray, block: Int): FloatArray {
        val p = FxProcessor(rate, fx); val out = input.copyOf(); var at = 0
        while (at < out.size / 2) { val n = minOf(block, out.size / 2 - at); val tmp = out.copyOfRange(at * 2, (at + n) * 2); p.process(tmp, n); System.arraycopy(tmp, 0, out, at * 2, n * 2); at += n }
        return out
    }
    @Test fun offChangesNothing() { val x = burst(5000, 100); assertContentEquals(x, run(Fx(), x, 1000)) }
    @Test fun echoRepeatsAfterTheDelay() {
        val out = run(Fx(echoMix = 1f, echoMs = 100, echoFeedback = 0.5f), burst(30000, 50), 4096)
        val d = rate / 10
        assertEquals(0.5f, out[(d + 10) * 2], 0.01f)        // first repeat
        assertEquals(0.25f, out[(2 * d + 10) * 2], 0.01f)   // second, quieter
        assertEquals(0f, out[(d / 2) * 2], 0.001f)          // nothing between
    }
    @Test fun effectsGiveTheSameSoundForAnyBlockSize() {
        val x = FloatArray(40000 * 2) { sin(it / 2 * 2 * PI * 440 / rate).toFloat() * 0.3f }
        val fx = Fx(echoMix = 0.4f, reverbMix = 0.5f, bassDb = 6f, trebleDb = -4f)
        val a = run(fx, x, 4096); val b = run(fx, x, 777)
        for (i in a.indices) assertEquals(a[i], b[i], 1e-4f)
    }
    @Test fun reverbAddsAFadingTailAndStaysStable() {
        val out = run(Fx(reverbMix = 1f, reverbRoom = 1f), burst(rate * 4, 200), 4096)
        val early = (rate / 5 until rate / 2).maxOf { abs(out[it * 2]) }
        val late = (rate * 3 until rate * 4).maxOf { abs(out[it * 2]) }
        assertTrue(early > 0.001f, "tail after the sound ends: $early"); assertTrue(late < early, "fades: $late < $early"); assertTrue(out.all { abs(it) < 2f })
    }
    @Test fun bassBoostRaisesLowToneAndLeavesHighAlone() {
        fun level(freq: Double, fx: Fx): Float { val x = FloatArray(rate * 2) { sin(it / 2 * 2 * PI * freq / rate).toFloat() * 0.2f }; val o = run(fx, x, 4096); return (rate / 2 until rate).maxOf { abs(o[it * 2]) } }
        assertTrue(level(60.0, Fx(bassDb = 9f)) > level(60.0, Fx()) * 1.8f, "bass ${level(60.0, Fx(bassDb = 9f))} vs ${level(60.0, Fx())}")
        assertEquals(level(8000.0, Fx()), level(8000.0, Fx(bassDb = 9f)), 0.03f)
        assertTrue(level(10000.0, Fx(trebleDb = -9f)) < level(10000.0, Fx()) * 0.7f, "treble ${level(10000.0, Fx(trebleDb = -9f))} vs ${level(10000.0, Fx())}")
    }
    @Test fun planWithEffectsRendersAndClampsValues() {
        val src = ArrayPcmSource(ShortArray(20000) { 8000 })
        val p = EditPlan.of(0, 10000).withFx(Fx(echoMix = 5f, bassDb = 99f))
        assertEquals(1f, p.fx.echoMix); assertEquals(12f, p.fx.bassDb)
        var n = 0; EditRenderer.render(p, listOf(src)) { _, c -> n += c }; assertEquals(10000, n)
    }
    private fun crossings(o: FloatArray, from: Int, to: Int): Int { var c = 0; for (i in from + 1 until to) if (o[(i - 1) * 2] < 0f && o[i * 2] >= 0f) c++; return c }
    @Test fun pitchMovesTheNoteAndKeepsTheLength() {
        val x = FloatArray(rate * 2 * 2) { sin(it / 2 * 2 * PI * 440 / rate).toFloat() * 0.5f }
        val base = crossings(x, rate / 2, rate * 3 / 2)
        val up = crossings(run(Fx(pitchSemis = 12f), x, 4096), rate / 2, rate * 3 / 2)
        val down = crossings(run(Fx(pitchSemis = -12f), x, 4096), rate / 2, rate * 3 / 2)
        assertEquals(base * 2.0, up.toDouble(), base * 0.06); assertEquals(base / 2.0, down.toDouble(), base * 0.06)
        assertEquals(x.size, run(Fx(pitchSemis = 5f), x, 4096).size)
    }
    @Test fun pitchStaysLoudAndSameForAnyBlockSize() {
        val x = FloatArray(rate * 2) { sin(it / 2 * 2 * PI * 300 / rate).toFloat() * 0.5f }
        val a = run(Fx(pitchSemis = 3f, echoMix = 0.3f), x, 4096); val b = run(Fx(pitchSemis = 3f, echoMix = 0.3f), x, 513)
        for (i in a.indices) assertEquals(a[i], b[i], 1e-4f)
        val peak = (rate / 2 until rate).maxOf { abs(a[it * 2]) }; assertTrue(peak in 0.35f..0.8f, "peak $peak")
    }
}

class TimeStretchTest {
    private val rate = 44100
    private fun near(e: Int, a: Int, tol: Int) = assertTrue(abs(e - a) <= tol, "expected about $e got $a")
    private fun tone(freq: Double, sec: Double, amp: Double = 0.5) = ArrayPcmSource(ShortArray((rate * sec).toInt() * 2) { (sin(it / 2 * 2 * PI * freq / rate) * amp * 32767).toInt().toShort() })
    private fun stretched(src: PcmSource, s: Double): ShortArray { val o = ArrayList<Short>(); TimeStretch.run(src, s) { b, n -> for (i in 0 until n * 2) o += b[i] }; return o.toShortArray() }
    private fun crossings(o: ShortArray, from: Int, to: Int): Int { var c = 0; for (i in from + 1 until to) if (o[(i - 1) * 2] < 0 && o[i * 2] >= 0) c++; return c }
    @Test fun slowerKeepsThePitchAndLengthensTheSong() {
        val o = stretched(tone(440.0, 2.0), 2.0)
        near(4 * rate, o.size / 2, 1)
        assertEquals(440.0, crossings(o, rate, rate * 2).toDouble(), 6.0)   // 440 crossings per second
        assertTrue((rate until rate * 3).maxOf { abs(o[it * 2].toInt()) } > 12000, "stays loud")
    }
    @Test fun fasterKeepsThePitchAndShortensTheSong() {
        val o = stretched(tone(300.0, 4.0), 0.5)
        near(2 * rate, o.size / 2, 1)
        assertEquals(300.0, crossings(o, rate / 2, rate * 3 / 2).toDouble(), 6.0)
    }
    @Test fun noStretchGivesBackTheSameSound() {
        val src = tone(500.0, 1.0); val o = stretched(src, 1.0)
        near(src.frames.toInt(), o.size / 2, 1)
        val buf = ShortArray(rate * 2); src.read(0, buf, rate)
        var maxDiff = 0; for (i in 3000 until 40000) maxDiff = maxOf(maxDiff, abs(buf[i * 2] - o[i * 2]))
        assertTrue(maxDiff < 1500, "diff $maxDiff")
    }
    @Test fun silenceAndEmptyAreFine() {
        near(rate, stretched(ArrayPcmSource(ShortArray(rate)), 2.0).size / 2, 1)
        assertEquals(0, stretched(ArrayPcmSource(ShortArray(0)), 2.0).size)
    }
}
