package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.queue.NextLists
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NextListsTest {
    private fun s(id: String, artist: String, tags: Set<String> = emptySet(), played: Long = 0, count: Int = 0) =
        SongEntry(id, id, id, artist, 200, 1, lastPlayedAt = played, playCount = count, manualTags = tags)
    private val songs = listOf(s("a", "Queen", setOf("rock")), s("b", "Queen"), s("c", "Abba", setOf("rock")), s("d", "Other"), s("e", "Other"))
    private fun lib(vararg p: Playlist) = Library(songs = songs, playlists = p.toList())

    @Test fun artistAndTagMatchesComeFirst() {
        val l = lib(Playlist("p1", "Misc", listOf("d", "e"), 5), Playlist("p2", "Rock", listOf("b", "c", "d"), 1))
        val r = NextLists.suggest(l, "a", 12, "Mix")
        assertEquals(listOf("p2", "p1"), r.map { it.id })
        assertEquals(listOf("b", "c", "d"), r[0].songIds)
    }
    @Test fun currentSongIsNeverRepeatedAndTinyListsAreSkipped() {
        val l = lib(Playlist("p1", "Only", listOf("a", "d"), 1), Playlist("p2", "Two", listOf("a", "b", "c"), 1))
        val r = NextLists.suggest(l, "a", 12, "Mix")
        assertEquals(listOf("p2"), r.map { it.id }); assertTrue("a" !in r[0].songIds)
    }
    @Test fun noPlaylistsAndNoHistoryGivesNothing() { assertEquals(emptyList(), NextLists.suggest(lib(), "a", 12, "Mix")) }
}
