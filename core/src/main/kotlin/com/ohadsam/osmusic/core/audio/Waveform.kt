package com.ohadsam.osmusic.core.audio

import kotlin.math.abs

/** The picture of a sound: for each of [bins] equal slices the loudest sample (0..1), cheap to draw and to scroll. */
object Waveform {
    fun peaks(source: PcmSource, bins: Int): FloatArray {
        val total = source.frames
        if (bins <= 0 || total <= 0) return FloatArray(maxOf(bins, 0))
        val out = FloatArray(bins)
        val buf = ShortArray(8192 * 2)
        var pos = 0L
        while (pos < total) {
            val got = source.read(pos, buf, 8192)
            if (got <= 0) break
            for (i in 0 until got) {
                val bin = ((pos + i) * bins / total).toInt().coerceIn(0, bins - 1)
                val v = maxOf(abs(buf[i * 2].toInt()), abs(buf[i * 2 + 1].toInt())) / 32768f
                if (v > out[bin]) out[bin] = v
            }
            pos += got
        }
        return out
    }

    /** Peaks of what the plan will sound like (after trim, cut, join, fades, volume and layers), so the picture follows every edit. */
    fun peaks(plan: EditPlan, sources: List<PcmSource>, bins: Int, stop: () -> Boolean = { false }): FloatArray {
        val total = plan.frames
        if (bins <= 0 || total <= 0) return FloatArray(maxOf(bins, 0))
        val out = FloatArray(bins); var pos = 0L
        EditRenderer.render(plan, sources, 0, stop) { b, n ->
            for (i in 0 until n) {
                val bin = ((pos + i) * bins / total).toInt().coerceIn(0, bins - 1)
                val v = maxOf(abs(b[i * 2].toInt()), abs(b[i * 2 + 1].toInt())) / 32768f
                if (v > out[bin]) out[bin] = v
            }
            pos += n
        }
        return out
    }

}
