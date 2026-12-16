package com.ohadsam.osmusic.core.queue

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Mixes

/**
 * "Keep the music going": playlists worth queueing after the song that plays now, worked out from the library alone (nothing is sent anywhere).
 * Your playlists that share the artist or tags of the current song come first, then the mix for this time of day. Pure.
 */
object NextLists {
    /** [songIds] = video ids in play order, without the current song. [mix] = made on the fly (not one of your playlists). */
    data class Pick(val id: String, val name: String, val songIds: List<String>, val mix: Boolean = false)

    fun suggest(lib: Library, currentId: String?, hour: Int, mixName: String, limit: Int = 4): List<Pick> {
        val cur = currentId?.let { lib.song(it) }
        val tags = cur?.tags.orEmpty(); val artist = cur?.artist?.trim()?.lowercase().orEmpty()
        val scored = lib.playlists.mapNotNull { p ->
            val ids = p.videoIds.filter { it != currentId && lib.contains(it) }
            if (ids.size < 2) return@mapNotNull null
            val songs = ids.mapNotNull { lib.song(it) }
            val sameArtist = artist.isNotEmpty() && songs.any { it.artist.trim().lowercase() == artist }
            val shared = songs.flatMap { it.tags }.toSet().intersect(tags).size
            val score = (if (sameArtist) 3 else 0) + shared.coerceAtMost(3) + (if (p.temp) -1 else 0)
            Triple(p, ids, score)
        }.sortedWith(compareByDescending<Triple<com.ohadsam.osmusic.core.playlist.Playlist, List<String>, Int>> { it.third }.thenByDescending { it.first.createdAt })
        val out = ArrayList<Pick>()
        scored.take(2).forEach { (p, ids, _) -> out += Pick(p.id, p.name, ids) }
        val mix = Mixes.forDaypart(lib.songs, Mixes.Daypart.of(hour)).map { it.videoId }.filter { it != currentId }
        if (mix.size >= Mixes.MIN_DAYPART) out += Pick("mix:daypart", mixName, mix, mix = true)
        scored.drop(2).forEach { (p, ids, _) -> out += Pick(p.id, p.name, ids) }
        return out.take(limit)
    }
}
