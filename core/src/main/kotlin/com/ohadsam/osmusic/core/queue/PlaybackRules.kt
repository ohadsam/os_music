package com.ohadsam.osmusic.core.queue

/** Pure rules for speed and seeking (the queue itself is ExoPlayer's playlist, so notification and Bluetooth buttons work). */
object PlaybackRules {
    val SPEEDS = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    const val BACK_MS = 10_000L
    const val FORWARD_MS = 30_000L

    fun clampSpeed(s: Float) = s.coerceIn(0.5f, 2f)
    fun nextSpeed(current: Float) = SPEEDS.firstOrNull { it > current + 0.001f } ?: SPEEDS.first()

    /** Seek target for a relative move; an unknown duration only limits going below 0. */
    fun seekBy(positionMs: Long, deltaMs: Long, durationMs: Long): Long {
        val t = positionMs + deltaMs
        return if (durationMs > 0) t.coerceIn(0, durationMs) else maxOf(0, t)
    }
}
