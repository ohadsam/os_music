package com.ohadsam.osmusic.core.dance

/** What the visuals need right now: bar heights, overall level, tempo (0 = unknown) and a running beat counter (a change means "a beat just happened"). */
class BeatFrame(val bands: FloatArray, val level: Float, val bpm: Int, val beats: Int) {
    companion object { val EMPTY = BeatFrame(FloatArray(12), 0f, 0, 0) }
}

/** Finds beats in the bass of the band stream (one call per audio block) and estimates the tempo from the gaps between beats. Pure and deterministic. */
class BeatDetector(private val bassBands: Int = 3) {
    private val history = ArrayDeque<Float>()
    private val gaps = ArrayDeque<Long>()
    private var lastBeatMs = -10_000L
    private var prevBass = 0f
    private var smooth = 0f
    private var beats = 0
    private var bpm = 0

    fun push(bands: FloatArray, tMs: Long): BeatFrame {
        val bass = (0 until minOf(bassBands, bands.size)).map { bands[it] }.average().toFloat()
        val mean = bands.average().toFloat()
        smooth = if (mean > smooth) mean else smooth * 0.92f + mean * 0.08f
        history.addLast(bass); if (history.size > 43) history.removeFirst() // about one second
        val avg = history.average().toFloat()
        val since = tMs - lastBeatMs
        if (since > 5_000) gaps.clear() // silence or a new song: forget the old tempo
        if (bass > 0.12f && bass > avg * 1.3f + 0.02f && bass > prevBass && since >= 280) {
            if (since < 2_000) { gaps.addLast(since); if (gaps.size > 12) gaps.removeFirst() }
            lastBeatMs = tMs; beats++
            bpm = estimate()
        }
        prevBass = bass
        return BeatFrame(bands, smooth.coerceIn(0f, 1f), if (since > 5_000 && lastBeatMs != tMs) 0 else bpm, beats)
    }

    private fun estimate(): Int {
        if (gaps.size < 3) return 0
        var b = 60_000.0 / gaps.sorted()[gaps.size / 2]
        while (b < 70) b *= 2
        while (b > 170) b /= 2
        return b.toInt()
    }
}
