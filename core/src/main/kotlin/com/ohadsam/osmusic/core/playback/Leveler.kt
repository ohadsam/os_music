package com.ohadsam.osmusic.core.playback

import kotlin.math.sqrt

/**
 * "Even out the loudness": measures how loud the song is as it plays and, once it has heard enough, says how much to turn a loud song down (never up, so nothing can clip).
 * Pure: the player feeds it the sum of squares of the samples it plays (each sample -1..1).
 */
class Leveler(private val target: Double = TARGET_RMS, private val minSamples: Long = 176_400) {
    private var sumSq = 0.0
    private var n = 0L

    fun reset() { sumSq = 0.0; n = 0 }

    /** Adds a block; digital silence is left out so a quiet intro does not look like a quiet song. */
    fun addBlock(blockSumSq: Double, count: Long) {
        if (count <= 0) return
        if (blockSumSq / count < SILENCE) return
        sumSq += blockSumSq; n += count
    }

    /** 1 until enough sound was heard, then target / measured loudness, between 0.4 and 1. */
    fun gain(): Float {
        if (n < minSamples) return 1f
        val rms = sqrt(sumSq / n)
        if (rms <= 0.0) return 1f
        return (target / rms).coerceIn(0.4, 1.0).toFloat()
    }

    companion object { const val TARGET_RMS = 0.12; private const val SILENCE = 1e-6 }
}
