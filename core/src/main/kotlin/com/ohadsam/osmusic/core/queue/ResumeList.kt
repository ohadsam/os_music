package com.ohadsam.osmusic.core.queue

/** "Continue the whole playlist": when the song to resume belongs to the playlist that was playing, the queue is that playlist (songs still in the library) starting at the song. Pure. */
object ResumeList {
    /** The ids to queue and the index to start at, or null when the song is not in the playlist (then only the song resumes). */
    fun plan(playlistIds: List<String>, inLibrary: (String) -> Boolean, resumeId: String): Pair<List<String>, Int>? {
        if (resumeId !in playlistIds) return null
        val ids = playlistIds.filter { it == resumeId || inLibrary(it) }.distinct()
        val at = ids.indexOf(resumeId)
        return if (at >= 0 && ids.size > 1) ids to at else null
    }
}
