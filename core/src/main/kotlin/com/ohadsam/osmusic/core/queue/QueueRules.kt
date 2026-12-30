package com.ohadsam.osmusic.core.queue

/** Rules for the play queue editor: where a song goes when it is nudged up or down. Pure. */
object QueueRules {
    /** The new index after moving [index] by [delta] places in a queue of [size] songs; null when it would fall off either end (or the index is wrong). */
    /** How many places a dragged row moved: [offsetPx] of finger travel over a row height of [rowPx], rounded, never past either end of a queue of [size] songs. */
    fun dragDelta(offsetPx: Float, rowPx: Float, index: Int, size: Int): Int {
        if (rowPx <= 0f || index !in 0 until size) return 0
        return Math.round(offsetPx / rowPx).coerceIn(-index, size - 1 - index)
    }

    /**
     * The part of a queue to clear: from [from] to the end, but never the song playing or anything before it ([current]); [from] = null means "everything that comes next".
     * Null when there is nothing to clear. The range is [first, endExclusive).
     */
    fun clearRange(size: Int, current: Int, from: Int? = null): IntRange? {
        if (size <= 0 || current !in 0 until size) return null
        val start = maxOf(current + 1, from ?: (current + 1))
        return if (start < size) start until size else null
    }

    fun moveTarget(index: Int, delta: Int, size: Int): Int? {
        if (index !in 0 until size) return null
        val to = index + delta
        return if (to in 0 until size && to != index) to else null
    }

}
