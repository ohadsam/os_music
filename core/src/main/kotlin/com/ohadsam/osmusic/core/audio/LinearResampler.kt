package com.ohadsam.osmusic.core.audio

/**
 * Streaming sample-rate change for interleaved stereo 16-bit (linear interpolation: good enough to bring a second song or a recording to the project's rate, never used on the
 * main song unless it has to be). Feed blocks with [process]; the output of each call is handed to [sink]. Equal rates pass through unchanged.
 */
class LinearResampler(private val fromRate: Int, private val toRate: Int) {
    private val step = fromRate.toDouble() / toRate
    private var phase = 0.0          // position of the next output sample, in input samples, relative to [prevL]
    private var prevL = 0f; private var prevR = 0f; private var have = false

    fun process(input: ShortArray, frames: Int, sink: (ShortArray, Int) -> Unit) {
        if (fromRate == toRate) { sink(input, frames); return }
        val out = ShortArray(((frames / step) + 4).toInt() * 2); var n = 0
        for (i in 0 until frames) {
            val l = input[i * 2].toFloat(); val r = input[i * 2 + 1].toFloat()
            if (!have) { prevL = l; prevR = r; have = true; continue }
            // the segment prev -> current covers phase 0..1
            while (phase < 1.0) {
                val f = phase.toFloat()
                out[n * 2] = (prevL + (l - prevL) * f).toInt().toShort(); out[n * 2 + 1] = (prevR + (r - prevR) * f).toInt().toShort()
                n++; phase += step
                if (n * 2 + 2 > out.size) break
            }
            phase -= 1.0; prevL = l; prevR = r
            if (n * 2 + 2 > out.size) break
        }
        if (n > 0) sink(out, n)
    }
}
