package com.ohadsam.osmusic.core.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** An in-place complex FFT of a power-of-two [n] (radix 2). [inverse] includes the 1/n scaling, so inverse(forward(x)) = x. Pure; one instance per thread (it keeps no per-call state, but the arrays you pass are changed). */
class Fft(val n: Int) {
    private val cosT = FloatArray(n / 2) { cos(2 * PI * it / n).toFloat() }
    private val sinT = FloatArray(n / 2) { -sin(2 * PI * it / n).toFloat() }
    private val rev = IntArray(n)

    init {
        require(n >= 2 && n and (n - 1) == 0) { "n must be a power of two" }
        val bits = Integer.numberOfTrailingZeros(n)
        for (i in 0 until n) rev[i] = Integer.reverse(i) ushr (32 - bits)
    }

    fun forward(re: FloatArray, im: FloatArray) = run(re, im, false)

    fun inverse(re: FloatArray, im: FloatArray) {
        run(re, im, true)
        val s = 1f / n
        for (i in 0 until n) { re[i] *= s; im[i] *= s }
    }

    private fun run(re: FloatArray, im: FloatArray, inv: Boolean) {
        for (i in 0 until n) { val j = rev[i]; if (j > i) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t } }
        var size = 2
        while (size <= n) {
            val half = size / 2; val step = n / size
            var start = 0
            while (start < n) {
                var k = 0
                for (j in start until start + half) {
                    val wr = cosT[k]; val wi = if (inv) -sinT[k] else sinT[k]
                    val xr = re[j + half] * wr - im[j + half] * wi
                    val xi = re[j + half] * wi + im[j + half] * wr
                    re[j + half] = re[j] - xr; im[j + half] = im[j] - xi
                    re[j] += xr; im[j] += xi
                    k += step
                }
                start += size
            }
            size *= 2
        }
    }
}
