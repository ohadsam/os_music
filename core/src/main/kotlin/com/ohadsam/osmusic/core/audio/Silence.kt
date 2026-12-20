package com.ohadsam.osmusic.core.audio

import kotlin.math.abs
import kotlin.math.pow

/** Finds and removes the quiet stretches of an edited song ("remove silences", like the tools of Audacity and WavePad). Pure. */
object Silence {
    /** The stretches [start, end) of what the plan plays (fades, gain and effects ignored) where both sides stay under [thresholdDb] for at least [minFrames]. */
    fun ranges(plan: EditPlan, sources: List<PcmSource>, thresholdDb: Float = -45f, minFrames: Long = EditRenderer.PcmRate * 4L / 10): List<LongRange> {
        val th = (10.0.pow(thresholdDb / 20.0) * 32768).toInt()
        val out = ArrayList<LongRange>(); var runStart = -1L; var pos = 0L
        val flat = plan.copy(fadeInFrames = 0, fadeOutFrames = 0, gainDb = 0f, fx = Fx())
        EditRenderer.render(flat, sources) { b, n ->
            for (i in 0 until n) {
                val quiet = abs(b[i * 2].toInt()) < th && abs(b[i * 2 + 1].toInt()) < th
                if (quiet) { if (runStart < 0) runStart = pos + i } else if (runStart >= 0) { if (pos + i - runStart >= minFrames) out += runStart until (pos + i); runStart = -1 }
            }
            pos += n
        }
        if (runStart >= 0 && pos - runStart >= minFrames) out += runStart until pos
        return out
    }

    /** Cuts each range down to [keepFrames] of quiet (so a pause stays a pause but gets short). Works from the end so earlier positions stay valid. */
    fun shorten(plan: EditPlan, ranges: List<LongRange>, keepFrames: Long): EditPlan {
        var p = plan
        for (r in ranges.sortedByDescending { it.first }) {
            val s = r.first + keepFrames; val e = r.last + 1
            if (e > s) p = p.cut(s, e)
        }
        return p
    }
}
