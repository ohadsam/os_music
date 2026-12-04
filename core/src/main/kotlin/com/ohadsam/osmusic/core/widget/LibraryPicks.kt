package com.ohadsam.osmusic.core.widget

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.library.View
import java.util.Random

/** One big button of the library widget: [key] is what a tap carries, [label] is null for the built-in ones (the app picks the translated word). */
data class LibraryPick(val key: String, val label: String?, val count: Int)

/** What the library widget offers and what a tap plays. Pure, so it is tested without a phone. */
object LibraryPicks {
    const val ALL = "all"; const val FAV = "fav"; const val TOP = "top"
    private const val FOLDER = "fo:"; private const val LIST = "pl:"

    /** Up to [max] buttons: the whole library, favourites, most played, then the person's folders and playlists. Empty ones are left out. */
    fun picks(lib: Library, max: Int = 4): List<LibraryPick> {
        val out = mutableListOf<LibraryPick>()
        fun add(key: String, label: String?, count: Int) { if (count > 0) out += LibraryPick(key, label, count) }
        add(ALL, null, lib.list(View.All).size)
        add(FAV, null, lib.list(View.Favorites).size)
        add(TOP, null, lib.list(View.MostPlayed).size)
        lib.folders.forEach { add(FOLDER + it.id, it.name, lib.list(View.OfFolder(it.id)).size) }
        lib.playlists.forEach { add(LIST + it.id, it.name, lib.playlistSongs(it.id).count { s -> !s.archived }) }
        return out.take(max)
    }

    /** The queue for a tap: everything in a fair shuffle (same seed = same order), except "most played" which keeps its ranking. */
    fun queue(lib: Library, key: String, seed: Long): List<SongEntry> {
        val songs = when {
            key == ALL -> lib.list(View.All)
            key == FAV -> lib.list(View.Favorites)
            key == TOP -> return lib.list(View.MostPlayed)
            key.startsWith(FOLDER) -> lib.list(View.OfFolder(key.removePrefix(FOLDER)))
            key.startsWith(LIST) -> lib.playlistSongs(key.removePrefix(LIST)).filter { !it.archived }
            else -> emptyList()
        }
        return songs.toMutableList().also { java.util.Collections.shuffle(it, Random(seed)) }
    }
}
