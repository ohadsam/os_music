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

    // ---- Bedtime plan: a slow, smooth fade (new in 0.15.0). The simple functions above stay for the old one-tap timer rules.

    /** Smooth ease in and out (no sudden start or stop of the descent). p in 0..1. */
    fun smooth(p: Float): Float { val x = p.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }

    /** Volume multiplier (0..1) at [nowMs] for a plan that started at [startMs]: 1 until the fade begins, then eases down to the floor, which it keeps. */
    fun gain(nowMs: Long, startMs: Long, plan: SleepPlan): Float {
        val p = plan.sane()
        val fadeMs = p.fadeMinutes * 60_000L
        val fadeStart = startMs + p.minutes * 60_000L - fadeMs
        if (nowMs <= fadeStart) return 1f
        val floor = p.floorPct / 100f
        return 1f - (1f - floor) * smooth(((nowMs - fadeStart).toFloat() / fadeMs))
    }

    /** True once the plan's time is over. */
    fun finished(nowMs: Long, startMs: Long, plan: SleepPlan) = nowMs >= startMs + plan.sane().minutes * 60_000L
}

/**
 * Bedtime settings: after [minutes] the music ends; the volume falls over the last [fadeMinutes] (the whole time if equal to [minutes]) down to
 * [floorPct] percent (0 = silence). With [stopAtEnd] the music then stops and the volume is restored; otherwise it keeps playing quietly at the floor.
 */
data class SleepPlan(val minutes: Int = 30, val fadeMinutes: Int = 10, val floorPct: Int = 0, val stopAtEnd: Boolean = true) {
    fun sane(): SleepPlan { val m = minutes.coerceIn(1, 240); return SleepPlan(m, fadeMinutes.coerceIn(1, m), floorPct.coerceIn(0, 80), stopAtEnd) }
    companion object {
        val MINUTES = listOf(15, 30, 45, 60, 90, 120)
        val FADES = listOf(1, 5, 10, 20, 30)
        val FLOORS = listOf(0, 10, 25, 50)
    }
}
