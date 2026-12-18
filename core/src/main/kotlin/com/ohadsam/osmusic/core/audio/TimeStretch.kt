package com.ohadsam.osmusic.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Changes the speed of a sound without changing its pitch (WSOLA: overlap-add of 46 ms pieces, each piece nudged by up to 10 ms to the place where it continues the previous one best,
 * so the waves line up and there is no flutter). [stretch] = output length / input length (2.0 = twice as slow, 0.5 = twice as fast). Reads the source on demand, so a long song needs little memory.
 */
object TimeStretch {
    const val N = 2048
    private const val HS = N / 2
    private const val TOL = 441          // how far a piece may move to find a better join
    private const val W = 512            // length compared when searching
    private const val DEC = 4            // compare every 4th sample (fast enough for a phone)

    private val hann = FloatArray(N) { (0.5 - 0.5 * cos(2 * PI * it / N)).toFloat() }

    fun outFrames(inFrames: Long, stretch: Double): Long = (inFrames * stretch).toLong()

    fun run(src: PcmSource, stretch: Double, stop: () -> Boolean = { false }, sink: (ShortArray, Int) -> Unit) {
        val s = stretch.coerceIn(0.25, 4.0)
        val total = src.frames; val outTotal = outFrames(total, s)
        if (total <= 0 || outTotal <= 0) return
        val seg = ShortArray(N * 2); val ref = ShortArray((W + 0) * 2 + 2); val cand = ShortArray((W + 2 * TOL) * 2)
        val acc = FloatArray(N * 2); val out = ShortArray(HS * 2)
        var prev = -1L; var emitted = 0L; var k = 0L
        fun mono(a: ShortArray, i: Int) = (a[i * 2] + a[i * 2 + 1]) * 0.5f
        while (emitted < outTotal) {
            if (stop()) return
            val nominal = (k * HS / s).toLong()
            var start = nominal.coerceIn(0, maxOf(0L, total - 1))
            if (prev >= 0) {
                // the natural continuation of the last piece, and the best place near the nominal one that matches it
                java.util.Arrays.fill(ref, 0); src.read(prev + HS, ref, W)
                val lo = (nominal - TOL).coerceAtLeast(0); val span = W + (nominal + TOL - lo).toInt()
                java.util.Arrays.fill(cand, 0); src.read(lo, cand, minOf(span, cand.size / 2))
                var best = Float.NEGATIVE_INFINITY; var bestD = (nominal - lo).toInt()
                var d = 0
                val maxD = (nominal + TOL - lo).toInt()
                while (d <= maxD) {
                    var c = 0f; var e = 1e-6f; var i = 0
                    while (i < W) { val a = mono(ref, i); val b = mono(cand, i + d); c += a * b; e += b * b; i += DEC }
                    val score = c / kotlin.math.sqrt(e)
                    if (score > best) { best = score; bestD = d }
                    d += 2
                }
                start = lo + bestD
            }
            java.util.Arrays.fill(seg, 0); src.read(start, seg, N)
            for (i in 0 until N) {
                val w = if (k == 0L && i < HS) 1f else hann[i]
                acc[i * 2] += seg[i * 2] * w; acc[i * 2 + 1] += seg[i * 2 + 1] * w
            }
            val n = minOf(HS.toLong(), outTotal - emitted).toInt()
            for (i in 0 until n * 2) out[i] = acc[i].toInt().coerceIn(-32768, 32767).toShort()
            sink(out, n); emitted += n
            System.arraycopy(acc, HS * 2, acc, 0, (N - HS) * 2); java.util.Arrays.fill(acc, (N - HS) * 2, N * 2, 0f)
            prev = start; k++
            if (abs(nominal) > total + N) break
        }
    }
}
