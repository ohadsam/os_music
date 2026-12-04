package com.ohadsam.osmusic.core.sleep

/** Sleep timer rules. Pure: the clock is always a parameter. The volume fades down over the last [FADE_MS], then playback pauses. */
object SleepTimer {
    /** The choices the button cycles through; 0 = off. */
    val STEPS = listOf(0, 15, 30, 45, 60, 90)
    const val FADE_MS = 30_000L

    /** The step after [current] minutes (an unknown value goes to the first real step). */
    fun nextStep(current: Int): Int { val i = STEPS.indexOf(current); return if (i < 0) STEPS[1] else STEPS[(i + 1) % STEPS.size] }

    /** End moment for a timer started now, or 0 when off. */
    fun endAt(nowMs: Long, minutes: Int): Long = if (minutes <= 0) 0L else nowMs + minutes * 60_000L

    fun active(nowMs: Long, endAtMs: Long) = endAtMs > nowMs

    fun remainingMs(nowMs: Long, endAtMs: Long): Long = (endAtMs - nowMs).coerceAtLeast(0L)

    /** 1.0 until the fade starts, then linearly down to 0.0 at the end. */
    fun volumeFactor(nowMs: Long, endAtMs: Long, fadeMs: Long = FADE_MS): Float {
        val left = remainingMs(nowMs, endAtMs)
        return if (left >= fadeMs || fadeMs <= 0) 1f else (left.toFloat() / fadeMs).coerceIn(0f, 1f)
    }

    /** Whole minutes left, rounded up, for the label ("12"). */
    fun minutesLeft(nowMs: Long, endAtMs: Long): Int = ((remainingMs(nowMs, endAtMs) + 59_999L) / 60_000L).toInt()

    /** The minutes a reload of the screen should show as "chosen" (the nearest step that is not below what is left). */
    fun stepFor(nowMs: Long, endAtMs: Long): Int = if (!active(nowMs, endAtMs)) 0 else STEPS.drop(1).firstOrNull { it >= minutesLeft(nowMs, endAtMs) } ?: STEPS.last()
}
