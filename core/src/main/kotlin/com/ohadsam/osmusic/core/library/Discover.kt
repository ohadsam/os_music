package com.ohadsam.osmusic.core.library

/** "Song of the day" and duplicate finding: small pure rules over the library (no Android, time is a parameter). */
object Discover {
    /** One song for this day, the same all day and different tomorrow; favourites count double. Archived songs never. Null when the library is empty. */
    fun songOfTheDay(songs: List<SongEntry>, epochDay: Long): SongEntry? {
        val pool = songs.filter { !it.archived }.sortedBy { it.id }.flatMap { if (it.favorite) listOf(it, it) else listOf(it) }
        if (pool.isEmpty()) return null
        return pool[Math.floorMod(epochDay * 2654435761L, pool.size.toLong()).toInt()]
    }

    /** Songs that look like the same recording: equal title and artist once case, spaces and punctuation are ignored. Groups of two or more only. */
    fun duplicateGroups(songs: List<SongEntry>): List<List<SongEntry>> =
        songs.filter { !it.archived }.groupBy { key(it) }.filterKeys { it.isNotEmpty() }.values.filter { it.size > 1 }.map { g -> g.sortedBy { it.addedAt } }

    /** The copy to keep: a saved file first, then a favourite, then the most played, then the oldest. */
    fun keeper(group: List<SongEntry>): SongEntry =
        group.sortedWith(compareByDescending<SongEntry> { it.file != null }.thenByDescending { it.favorite }.thenByDescending { it.playCount }.thenBy { it.addedAt }).first()

    /** Ids to remove so that one copy of each group stays. */
    fun extras(groups: List<List<SongEntry>>): List<String> = groups.flatMap { g -> val k = keeper(g); g.filter { it !== k }.map { it.id } }

    private fun key(s: SongEntry): String = (s.customTitle ?: s.originalTitle).lowercase().filter { it.isLetterOrDigit() } + "|" + s.artist.lowercase().filter { it.isLetterOrDigit() }
}
