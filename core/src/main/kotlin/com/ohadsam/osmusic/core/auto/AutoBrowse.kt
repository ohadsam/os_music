package com.ohadsam.osmusic.core.auto

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.radio.RadioStation

/** One line of the car screen: a folder to open or something to play. */
data class AutoNode(val id: String, val title: String, val subtitle: String = "", val browsable: Boolean = false, val kind: Kind = Kind.FOLDER, val videoId: String = "") {
    enum class Kind { FOLDER, SONG, RADIO }
}

/**
 * What Android Auto (and any other media browser) shows: a short tree with big, simple folders: recently played, favourites, playlists, all my songs, radio.
 * Pure and tested; the service turns the nodes into media items. Car screens must stay short, so every list is capped at [CAP].
 */
object AutoBrowse {
    const val ROOT = "auto:root"
    const val RECENT = "auto:recent"
    const val FAV = "auto:fav"
    const val ALL = "auto:all"
    const val PLAYLISTS = "auto:pls"
    const val RADIO = "auto:radio"
    const val PLAYLIST = "auto:pl:"
    const val CAP = 100

    private fun song(s: SongEntry) = AutoNode(if (s.device) "file:${s.videoId}" else "yt:${s.videoId}", s.title, s.artist, kind = AutoNode.Kind.SONG, videoId = s.videoId)
    private fun folder(id: String, he: String, en: String, hebrew: Boolean, sub: String = "") = AutoNode(id, if (hebrew) he else en, sub, browsable = true)

    private fun plural(n: Int, hebrew: Boolean) = if (hebrew) "$n שירים" else if (n == 1) "1 song" else "$n songs"

    /** The folders at the top; empty ones are left out. */
    fun root(lib: Library, stations: List<RadioStation>, hebrew: Boolean): List<AutoNode> {
        val live = lib.songs.filter { !it.archived }
        return listOfNotNull(
            if (live.any { it.lastPlayedAt > 0 }) folder(RECENT, "הושמעו לאחרונה", "Recently played", hebrew) else null,
            if (live.any { it.favorite }) folder(FAV, "המועדפים שלי", "My favourites", hebrew) else null,
            if (lib.playlists.isNotEmpty()) folder(PLAYLISTS, "רשימות השמעה", "Playlists", hebrew, plural(lib.playlists.size, hebrew).replace("שירים", "רשימות").replace("songs", "lists").replace("1 song", "1 list")) else null,
            if (live.isNotEmpty()) folder(ALL, "כל השירים שלי", "All my songs", hebrew, plural(live.size, hebrew)) else null,
            if (stations.isNotEmpty()) folder(RADIO, "רדיו", "Radio", hebrew) else null,
        )
    }

    /** What is inside [parent]; null when the folder does not exist (so the car shows an error instead of an empty list). */
    fun children(parent: String, lib: Library, stations: List<RadioStation>, hebrew: Boolean): List<AutoNode>? {
        val live = lib.songs.filter { !it.archived }
        return when {
            parent == ROOT -> root(lib, stations, hebrew)
            parent == RECENT -> live.filter { it.lastPlayedAt > 0 }.sortedByDescending { it.lastPlayedAt }.take(CAP).map(::song)
            parent == FAV -> live.filter { it.favorite }.sortedBy { Norm.text(it.title) }.take(CAP).map(::song)
            parent == ALL -> live.sortedBy { Norm.text(it.title) }.take(CAP).map(::song)
            parent == PLAYLISTS -> lib.playlists.sortedByDescending { it.createdAt }.take(CAP).map { AutoNode(PLAYLIST + it.id, it.name, plural(it.videoIds.size, hebrew), browsable = true) }
            parent.startsWith(PLAYLIST) -> lib.playlist(parent.removePrefix(PLAYLIST))?.let { lib.playlistSongs(it.id).take(CAP).map(::song) }
            parent == RADIO -> stations.take(CAP).map { AutoNode("radio:${it.id}", it.name(if (hebrew) "he" else "en"), kind = AutoNode.Kind.RADIO) }
            else -> null
        }
    }

    /** The node with this id (a folder or a song), for "open this item". */
    fun item(id: String, lib: Library, stations: List<RadioStation>, hebrew: Boolean): AutoNode? = when {
        id == ROOT -> AutoNode(ROOT, if (hebrew) "SoundLikeIt" else "SoundLikeIt", browsable = true)
        id.startsWith("yt:") || id.startsWith("file:") -> lib.songs.firstOrNull { (if (it.device) "file:" else "yt:") + it.videoId == id }?.let(::song)
        id.startsWith("radio:") -> stations.firstOrNull { "radio:${it.id}" == id }?.let { AutoNode(id, it.name(if (hebrew) "he" else "en"), kind = AutoNode.Kind.RADIO) }
        else -> root(lib, stations, hebrew).firstOrNull { it.id == id } ?: children(id, lib, stations, hebrew)?.let { AutoNode(id, id, browsable = true) }
    }

    /** Voice or typed search on the car screen: songs whose title, artist or tags contain every word. */
    fun search(query: String, lib: Library, max: Int = 20): List<AutoNode> {
        val words = Norm.text(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return lib.songs.filter { !it.archived }.filter { s -> val hay = Norm.text(s.title + " " + s.artist + " " + lib.tagNames(s).joinToString(" ")); words.all { it in hay } }
            .sortedByDescending { it.playCount }.take(max).map(::song)
    }
}
