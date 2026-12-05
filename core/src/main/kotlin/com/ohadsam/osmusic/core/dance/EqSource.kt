package com.ohadsam.osmusic.core.dance

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Where the player's equalizer bars come from. "real" = the music itself (the player already measures the sound it plays; no microphone and no permission are involved),
 * "demo" = our own animated bars. In "real" the bars switch to the demo by themselves when the player gives no measurements while music plays (a sound format it cannot read).
 * Pure: time and the age of the last real frame are parameters.
 */
object EqSource {
    val MODES = listOf("real", "demo")
    const val SILENT_MS = 1500L

    fun clean(mode: String?): String = if (mode in MODES) mode!! else "real"

    /** True when the bars should be drawn from our demo animation. */
    fun useDemo(mode: String, playing: Boolean, msSinceRealFrame: Long): Boolean = playing && (mode == "demo" || msSinceRealFrame > SILENT_MS)

    /** Smooth, lively, never silent: [n] bar heights 0..1 at time [tMs] (each bar its own slow wave, with a gentle pulse every half second). */
    fun demo(tMs: Long, n: Int): FloatArray {
        val t = tMs / 1000.0
        val pulse = 0.5 + 0.5 * abs(sin(t * PI * 2 * 1.0))
        return FloatArray(n) { i ->
            val wave = 0.5 + 0.5 * sin(t * (1.3 + i * 0.37) + i * 1.7)
            (0.18 + 0.62 * wave * (0.6 + 0.4 * pulse)).toFloat().coerceIn(0f, 1f)
        }
    }
}
