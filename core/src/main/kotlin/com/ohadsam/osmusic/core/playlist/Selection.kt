package com.ohadsam.osmusic.core.playlist

/** Which songs are ticked on a screen (multi-select). Immutable; "select all" takes the ids that are visible now. */
data class Selection(val ids: Set<String> = emptySet(), val active: Boolean = false) {
    val count get() = ids.size
    fun start(id: String) = Selection(setOf(id), true)
    fun toggle(id: String): Selection { val n = if (id in ids) ids - id else ids + id; return Selection(n, active = true) }
    fun selectAll(visible: Collection<String>) = Selection(visible.toSet(), true)
    fun clearAll() = Selection(emptySet(), active)
    /** Leaves selection mode. */
    fun exit() = Selection()
    fun allSelected(visible: Collection<String>) = visible.isNotEmpty() && ids.containsAll(visible)
    /** After the list changed (filter, delete) only visible ticks stay. */
    fun keepVisible(visible: Collection<String>) = if (!active) this else Selection(ids intersect visible.toSet(), true)
}
