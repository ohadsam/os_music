package com.ohadsam.osmusic.core.nav

/** One step of the trail the person walked: a screen and a short label (e.g. "Songs from YouTube > Shalom Hanoch > Other versions"). */
data class Crumb(val screen: String, val label: String, val arg: String = "")

/** The trail as an immutable stack: going somewhere pushes; going back to a crumb drops everything after it. Same screen+arg again moves back to it instead of piling up. */
data class Trail(val crumbs: List<Crumb> = emptyList()) {
    fun push(c: Crumb): Trail {
        val i = crumbs.indexOfFirst { it.screen == c.screen && it.arg == c.arg }
        return if (i >= 0) Trail(crumbs.take(i) + c) else Trail((crumbs + c).takeLast(MAX))
    }
    /** Back to crumb [index] (it stays, the rest goes). */
    fun backTo(index: Int) = if (index in crumbs.indices) Trail(crumbs.take(index + 1)) else this
    fun back() = Trail(crumbs.dropLast(1))
    val current get() = crumbs.lastOrNull()
    /** What the bar shows: when long, the start, "...", and the last ones. */
    fun visible(max: Int = 3): List<Crumb?> = if (crumbs.size <= max) crumbs else listOf(crumbs.first(), null) + crumbs.takeLast(max - 2)
    companion object { const val MAX = 8 }
}
