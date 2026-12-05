package com.ohadsam.osmusic.core.playback

/** A gentle fade at the end of a song and the start of the next (Settings: off, 2, 4, 6 or 8 seconds). Pure: position and length are parameters. */
object Transition {
    val FADES = listOf(0, 2, 4, 6, 8)

    fun clean(sec: Int): Int = if (sec in FADES) sec else 0

    private fun smooth(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }

    /**
     * The volume factor 0..1 at [posMs] of a song [durMs] long: it rises over the first [fadeMs] and, when something follows ([hasNext]), falls over the last [fadeMs].
     * 1 when there is no fade, or the length is not known (a radio stream). A short song never fades for more than a third of its length each way.
     */
    fun gain(posMs: Long, durMs: Long, fadeMs: Long, hasNext: Boolean): Float {
        if (fadeMs <= 0 || durMs <= 0 || posMs < 0) return 1f
        val f = minOf(fadeMs, durMs / 3).coerceAtLeast(1)
        val up = if (posMs < f) smooth(posMs.toFloat() / f) else 1f
        val left = durMs - posMs
        val down = if (hasNext && left < f) smooth(left.coerceAtLeast(0).toFloat() / f) else 1f
        return minOf(up, down)
    }
}
