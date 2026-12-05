package com.ohadsam.osmusic.core.queue

/** Rules for the play queue editor: where a song goes when it is nudged up or down. Pure. */
object QueueRules {
    /** The new index after moving [index] by [delta] places in a queue of [size] songs; null when it would fall off either end (or the index is wrong). */
    fun moveTarget(index: Int, delta: Int, size: Int): Int? {
        if (index !in 0 until size) return null
        val to = index + delta
        return if (to in 0 until size && to != index) to else null
    }

}
