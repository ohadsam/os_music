package com.ohadsam.osmusic.core.dance

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Splits a block of mono samples into [bands] log-spaced loudness values 0..1 (40 Hz..12 kHz) with a radix-2 FFT. Pure; the app only feeds it samples. */
class Spectrum(private val sampleRate: Int, val size: Int = 1024, val bands: Int = 12) {
    private val window = FloatArray(size) { (0.5 - 0.5 * cos(2 * PI * it / (size - 1))).toFloat() }
    private val re = FloatArray(size)
    private val im = FloatArray(size)
    private val edges: IntArray = IntArray(bands + 1) { k ->
        val f = 40.0 * (12000.0 / 40.0).pow(k.toDouble() / bands)
        (f * size / sampleRate).toInt().coerceIn(1, size / 2)
    }.also { for (i in 1..bands) if (it[i] <= it[i - 1]) it[i] = min(it[i - 1] + 1, size / 2) }

    /** [mono] holds exactly [size] samples in -1..1. */
    fun analyze(mono: FloatArray): FloatArray {
        for (i in 0 until size) { re[i] = mono[i] * window[i]; im[i] = 0f }
        fft(re, im)
        val out = FloatArray(bands)
        for (b in 0 until bands) {
            val lo = edges[b]; val hi = max(edges[b + 1], lo + 1)
            var sum = 0f
            for (k in lo until hi) sum += sqrt(re[k] * re[k] + im[k] * im[k])
            val level = (sum / (hi - lo)) / (size / 4f) // a full-scale sine is ~1
            out[b] = (log10(1.0 + 99.0 * level.coerceIn(0f, 1f)) / 2.0).toFloat() // compress: quiet music still moves the bars
        }
        return out
    }

    companion object {
        fun fft(re: FloatArray, im: FloatArray) {
            val n = re.size
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
                j = j xor bit
                if (i < j) { val tr = re[i]; re[i] = re[j]; re[j] = tr; val ti = im[i]; im[i] = im[j]; im[j] = ti }
            }
            var len = 2
            while (len <= n) {
                val ang = -2 * PI / len
                val wr = cos(ang).toFloat(); val wi = sin(ang).toFloat()
                var i = 0
                while (i < n) {
                    var cr = 1f; var ci = 0f
                    for (k in 0 until len / 2) {
                        val a = i + k; val b = a + len / 2
                        val xr = re[b] * cr - im[b] * ci; val xi = re[b] * ci + im[b] * cr
                        re[b] = re[a] - xr; im[b] = im[a] - xi; re[a] += xr; im[a] += xi
                        val nr = cr * wr - ci * wi; ci = cr * wi + ci * wr; cr = nr
                    }
                    i += len
                }
                len = len shl 1
            }
        }
    }
}
