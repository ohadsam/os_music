package com.ohadsam.osmusic.core.access

/** The text sizes the person can pick in Settings (on top of the phone's own font size). Pure. */
object TextScale {
    val STEPS = listOf(1.0f, 1.15f, 1.3f, 1.5f)

    /** The nearest allowed step; anything unreadable (NaN, negative, huge) gives normal size. */
    fun clean(v: Float): Float = if (v.isNaN() || v < 0.5f || v > 3f) 1.0f else STEPS.minBy { kotlin.math.abs(it - v) }

    /** The next bigger step, wrapping back to normal after the biggest (for a single "bigger text" button). */
    fun next(v: Float): Float = STEPS[(STEPS.indexOf(clean(v)) + 1) % STEPS.size]
}
