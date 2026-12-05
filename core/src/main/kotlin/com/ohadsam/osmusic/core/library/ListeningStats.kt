package com.ohadsam.osmusic.core.library

/** What the person listened to, from the play counts the library already keeps (private, on the phone, nothing is sent). */
data class ListeningStats(
    val totalPlays: Int, val songsPlayed: Int, val playedThisWeek: Int, val topSongs: List<SongEntry>, val topArtists: List<Pair<String, Int>>,
) {
    companion object {
        const val WEEK_MS = 7L * 24 * 3_600_000

        fun of(songs: List<SongEntry>, nowMs: Long, top: Int = 5): ListeningStats {
            val played = songs.filter { it.playCount > 0 }
            val artists = played.filter { it.artist.isNotBlank() }.groupBy { it.artist.trim() }.map { (a, l) -> a to l.sumOf { it.playCount } }
                .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first }).take(top)
            return ListeningStats(
                totalPlays = played.sumOf { it.playCount }, songsPlayed = played.size,
                playedThisWeek = played.count { it.lastPlayedAt > 0 && nowMs - it.lastPlayedAt <= WEEK_MS },
                topSongs = played.sortedWith(compareByDescending<SongEntry> { it.playCount }.thenByDescending { it.lastPlayedAt }.thenBy { it.id }).take(top),
                topArtists = artists,
            )
        }
    }
}
