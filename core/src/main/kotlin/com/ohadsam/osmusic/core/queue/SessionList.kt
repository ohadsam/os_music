package com.ohadsam.osmusic.core.queue

/**
 * "Save what played": which songs of the play queue go into a playlist. The queue holds what already played (before the current song), the current song and what
 * is coming; saving takes what played plus the current one (so far), never twice, and adding to an existing list later only brings the songs it does not have yet.
 */
object SessionList {
    data class Item(val mediaId: String, val title: String, val artist: String)

    /** The song id a queue entry stands for: the YouTube prefix is dropped; phone songs (file:) too; the library holds both kinds under that id. */
    fun idOf(mediaId: String) = mediaId.removePrefix("yt:").removePrefix("file:")

    /** What played so far (up to and including the current song, at [current]); with [withUpcoming] also what is queued next. No repeats, blanks skipped, radio streams skipped. */
    fun songs(items: List<Item>, current: Int, withUpcoming: Boolean = false): List<Item> {
        val end = if (withUpcoming) items.size else (current + 1).coerceIn(0, items.size)
        val seen = HashSet<String>()
        return items.take(end).filter { it.mediaId.isNotBlank() && !it.mediaId.startsWith("radio:") && seen.add(idOf(it.mediaId)) }
    }

    /** The songs of [songs] that [existing] (the ids already in the list) does not hold yet, in order. */
    fun fresh(songs: List<Item>, existing: Collection<String>): List<Item> { val have = existing.toSet(); return songs.filter { idOf(it.mediaId) !in have } }
}
