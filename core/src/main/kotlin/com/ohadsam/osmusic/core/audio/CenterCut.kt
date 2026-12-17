package com.ohadsam.osmusic.core.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Vocal reduction for a stereo song ("make a karaoke version"). Lead vocals are almost always mixed to the centre, so the sound that is the same in both channels, in the
 * range of the human voice, is turned down; everything panned to one side, the bass and kick below the voice range and the cymbals above it stay. It works on short slices of
 * the sound (a 2048-sample Fourier transform with 50 % overlap), compares the two channels bin by bin and applies a smooth mask: a bin where left and right agree is removed,
 * a bin where they differ is kept. No model or download is needed and it runs in streaming fashion, so a whole song never has to sit in memory.
 *
 * Honest limits: it cannot remove a voice that is mixed on one side or in mono, reverb of the voice (which is wide) stays as a faint echo, and a centred snare or lead guitar in the voice
 * range goes too. [strength] 1 = as much as possible. Feed samples with [process] (any block sizes), then call [flush]; the output has exactly as many samples as the input.
 */
class CenterCut(private val sampleRate: Int, strength: Float = 1f) {
    companion object {
        const val N = 2048
        const val HOP = N / 2
        private fun smooth(x: Float, a: Float, b: Float): Float { val t = ((x - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3 - 2 * t) }
        /** How much of the voice range [hz] is worked on: nothing below 100 Hz (bass, kick), full from 200 Hz to 6.5 kHz, none above 9.5 kHz (cymbals, air). */
        fun bandWeight(hz: Double): Float = (smooth(hz.toFloat(), 100f, 200f) * (1f - smooth(hz.toFloat(), 6500f, 9500f)))
    }

    private val strength = strength.coerceIn(0f, 1f)
    private val win = FloatArray(N) { sqrt(0.5 - 0.5 * cos(2 * PI * it / N)).toFloat() }
    private val fft = Fft(N)
    private val re = FloatArray(N); private val im = FloatArray(N)
    private val inL = FloatArray(N); private val inR = FloatArray(N); private var fill = 0
    private val accL = FloatArray(N); private val accR = FloatArray(N)
    private val outL = FloatArray(HOP); private val outR = FloatArray(HOP)
    private val raw = FloatArray(N / 2 + 1); private val mask = FloatArray(N / 2 + 1); private val prev = FloatArray(N / 2 + 1) { 1f }
    private val band = FloatArray(N / 2 + 1) { bandWeight(it * sampleRate.toDouble() / N) * this.strength }
    private var skip = HOP          // the first block is the (silent) lead-in before the song
    private var fed = 0L; private var emitted = 0L
    private var midE = 0.0; private var sideE = 0.0; private var inE = 0.0; private var outE = 0.0

    /** How much of the song's energy is "side" (different in the two channels): near 0 means the song is really mono and nothing can be separated. */
    val sideRatio: Double get() = if (midE + sideE <= 0.0) 0.0 else sideE / (midE + sideE)
    val isNearlyMono: Boolean get() = fed > sampleRate && sideRatio < 0.002
    /** Output energy over input energy: 1 = unchanged; about 0.2-0.7 is normal for a song with a centred voice. */
    val keptEnergy: Double get() = if (inE <= 0.0) 1.0 else outE / inE

    /** Takes [n] samples (left and right, -1..1); [out] is called with finished blocks `(left, right, count)` (the arrays are reused, copy what you keep). */
    fun process(l: FloatArray, r: FloatArray, n: Int, out: (FloatArray, FloatArray, Int) -> Unit) {
        for (i in 0 until n) { val a = l[i]; val b = r[i]; val m = a + b; val s = a - b; midE += m.toDouble() * m; sideE += s.toDouble() * s; inE += a.toDouble() * a + b.toDouble() * b }
        fed += n
        push(l, r, n, out)
    }

    /** Ends the song: the last samples come out (so the output length equals the input length). */
    fun flush(out: (FloatArray, FloatArray, Int) -> Unit) {
        val z = FloatArray(HOP)
        while (emitted < fed) push(z, z, HOP, out)
    }

    private fun push(l: FloatArray, r: FloatArray, n: Int, out: (FloatArray, FloatArray, Int) -> Unit) {
        var i = 0
        while (i < n) {
            inL[HOP + fill] = l[i]; inR[HOP + fill] = r[i]; fill++; i++
            if (fill == HOP) { frame(out); System.arraycopy(inL, HOP, inL, 0, HOP); System.arraycopy(inR, HOP, inR, 0, HOP); fill = 0 }
        }
    }

    private fun frame(out: (FloatArray, FloatArray, Int) -> Unit) {
        for (i in 0 until N) { re[i] = inL[i] * win[i]; im[i] = inR[i] * win[i] }
        fft.forward(re, im)
        // z = L + iR was transformed: the two channels come apart again with the conjugate-symmetric trick.
        for (k in 0..N / 2) {
            val k2 = (N - k) % N
            val zr = re[k]; val zi = im[k]; val yr = re[k2]; val yi = im[k2]
            val lr = (zr + yr) / 2; val li = (zi - yi) / 2
            val rr = (zi + yi) / 2; val ri = -(zr - yr) / 2
            val a = lr * lr + li * li + rr * rr + ri * ri
            val dr = lr - rr; val di = li - ri
            raw[k] = if (a < 1e-12f) 1f else smooth(((dr * dr + di * di) / a).coerceAtMost(1f), 0.04f, 0.55f)   // 0 = the same in both channels (remove), 1 = different (keep)
        }
        for (k in 0..N / 2) {
            val s = (raw[maxOf(k - 1, 0)] + 2 * raw[k] + raw[minOf(k + 1, N / 2)]) / 4
            val m = 1f - band[k] * (1f - s)
            mask[k] = 0.7f * m + 0.3f * prev[k]; prev[k] = mask[k]
        }
        for (k in 0..N / 2) {
            val k2 = (N - k) % N; val m = mask[k]
            re[k] *= m; im[k] *= m
            if (k2 != k) { re[k2] *= m; im[k2] *= m }
        }
        fft.inverse(re, im)
        for (i in 0 until N) { accL[i] += re[i] * win[i]; accR[i] += im[i] * win[i] }
        // the first HOP samples are complete now
        if (skip > 0) skip -= HOP
        else {
            val room = (fed - emitted).coerceAtMost(HOP.toLong()).toInt()
            if (room > 0) {
                for (i in 0 until room) { outL[i] = accL[i].coerceIn(-1f, 1f); outR[i] = accR[i].coerceIn(-1f, 1f); outE += outL[i].toDouble() * outL[i] + outR[i].toDouble() * outR[i] }
                emitted += room
                out(outL, outR, room)
            }
        }
        System.arraycopy(accL, HOP, accL, 0, HOP); System.arraycopy(accR, HOP, accR, 0, HOP)
        java.util.Arrays.fill(accL, HOP, N, 0f); java.util.Arrays.fill(accR, HOP, N, 0f)
    }
}
