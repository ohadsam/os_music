package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Replacement
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReplacementTest {
    private val old = SongEntry("1", "gone", "Hallelujah (Official Video)", "Leonard Cohen", 280, 0, favorite = true, playCount = 7, manualTags = setOf("calm"))
    private fun t(id: String, title: String, artist: String = "", sec: Long = 280, views: Long = 0) = Track(id, title, artist, sec, views = views)

    @Test fun queryDropsBrackets() { assertEquals("Leonard Cohen Hallelujah", Replacement.query(old)) }

    @Test fun picksTheSameSongNotTheOtherOnes() {
        val c = listOf(t("gone", "Hallelujah", "Leonard Cohen"), t("a", "Hallelujah live 1985", "Leonard Cohen", 600), t("b", "Hallelujah", "Leonard Cohen", 285, 5), t("c", "Hallelujah", "Leonard Cohen", 281, 50), t("d", "Something else", "Leonard Cohen", 280))
        assertEquals("c", Replacement.pick(old, c, emptySet())?.id)
        assertEquals("b", Replacement.pick(old, c, setOf("c"))?.id)
        assertNull(Replacement.pick(old, c.filter { it.id in setOf("d", "gone") }, emptySet()))
    }

    @Test fun replacingKeepsEverythingThePersonSet() {
        val lib = Library(songs = listOf(old), playlists = listOf(Playlist("p", "P", listOf("gone", "other"))))
        val r = lib.replaceVideo("gone", t("new", "Hallelujah", "Leonard Cohen", 283))
        val s = r.songs.single(); assertEquals("new", s.videoId); assertEquals(true, s.favorite); assertEquals(7, s.playCount); assertEquals(setOf("calm"), s.tags); assertEquals(283, s.durationSec)
        assertEquals(listOf("new", "other"), r.playlists.single().videoIds)
        assertEquals(r, r.replaceVideo("new", t("new", "x"))) // an id already in the library is never doubled
    }
}
