package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.search.Duplicates
import com.ohadsam.osmusic.core.youtube.Track

/**
 * The smart song repository: one saved file per recording, any number of songs (and playlists) pointing at it.
 * A song is "linked" to another song's file when it is the same recording under another video id (a re-upload), or when the downloaded
 * bytes turn out identical (same SHA-256). Pure rules only; the files themselves are handled by `Saves` in the app.
 */
object SongRepo {
    /** The name part of a saved file's address ("file:///.../abc.m4a" -> "abc"): the id of the song that owns the real file. */
    fun fileKey(file: String?): String? = file?.substringAfterLast('/')?.substringBeforeLast('.', "")?.takeIf { it.isNotEmpty() }

    sealed interface Plan {
        data object Have : Plan                       // this song already has a saved copy
        data class Link(val ownerId: String) : Plan   // the same recording is saved under another id: only point at it
        data object Download : Plan
    }

    /** What saving [id] needs: nothing, a link to a copy we already hold, or a real download. Same title/artist and (when both are known) length within [LENGTH_SLACK] seconds count as the same recording. */
    fun plan(l: Library, id: String): Plan {
        val s = l.song(id) ?: return Plan.Download
        if (s.file != null || s.device) return Plan.Have
        val twin = Duplicates.find(l.copy(songs = l.songs.filter { it.videoId != id }), s.toTrack()).firstOrNull { o ->
            o.videoId != s.videoId && o.file != null && !o.device && !o.archived &&
                (s.durationSec <= 0 || o.durationSec <= 0 || kotlin.math.abs(s.durationSec - o.durationSec) <= LENGTH_SLACK)
        }
        val key = fileKey(twin?.file)
        return if (key != null) Plan.Link(key) else Plan.Download
    }
    const val LENGTH_SLACK = 6L

    /** Who holds what, by file key: `aliases` is holder id -> key of the real file it points at. */
    class Release(val deleteOwn: Boolean, val promoteTo: String?, val repoint: Set<String>, val dropAlias: Boolean)

    /**
     * The song [id] gives up its saved copy. If it only pointed at another file, just the pointer goes. If it owns the real file and nobody else points at it,
     * the file goes. If others point at it, the file is handed to one of them (renamed to that id) and the rest are re-pointed, so nothing they use is lost.
     */
    fun release(aliases: Map<String, String>, id: String): Release {
        if (id in aliases) return Release(false, null, emptySet(), true)
        val holders = aliases.filterValues { it == id }.keys.sorted()
        return if (holders.isEmpty()) Release(true, null, emptySet(), false) else Release(false, holders.first(), holders.drop(1).toSet(), false)
    }

    /** Songs that only this playlist holds on to (so they can go with it): in no other playlist and not favourites. */
    fun exclusive(l: Library, playlistId: String): List<SongEntry> {
        val p = l.playlist(playlistId) ?: return emptyList()
        val elsewhere = l.playlists.filter { it.id != playlistId }.flatMap { it.videoIds }.toSet()
        return p.videoIds.distinct().filter { it !in elsewhere }.mapNotNull { l.song(it) }.filter { !it.favorite }
    }

    /** Songs of a playlist that still need a real or linked copy on the phone. */
    fun missing(l: Library, playlistId: String): List<SongEntry> =
        l.playlistSongs(playlistId).filter { it.file == null && !it.device && !it.archived }

    /** After a whole-playlist download: every one of its songs is tagged by the automatic tagger and filed by the artist rule (a song already in a folder stays there). */
    fun classify(l: Library, ids: Collection<String>): Library {
        val set = ids.toSet()
        val tagged = l.autoTagAll()
        return tagged.copy(songs = tagged.songs.map { s ->
            if (s.videoId !in set || s.folderId != null) s
            else {
                val f = (l.rules.byArtist[Norm.text(NameSuggester.cleanArtist(s.artist))] ?: l.rules.defaultFolderId)?.takeIf { id -> l.folders.any { it.id == id } }
                if (f != null) s.copy(folderId = f) else s
            }
        })
    }
}
