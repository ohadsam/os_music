package com.ohadsam.osmusic.core.auto

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.radio.RadioStation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoBrowseTest {
    private fun song(i: Int, title: String, artist: String = "A", played: Long = 0, fav: Boolean = false, device: Boolean = false, archived: Boolean = false) =
        SongEntry("s$i", "v$i", title, artist, 100, 0, lastPlayedAt = played, favorite = fav, device = device, archived = archived)
    private val st = listOf(RadioStation("glz", "גלגלצ", "Galgalatz", listOf("https://x/y")))
    private val lib = Library(songs = listOf(song(1, "Zebra", played = 5, fav = true), song(2, "Apple", played = 9), song(3, "Moon", artist = "Queen"), song(4, "Old", archived = true), song(5, "Phone song", device = true)),
        playlists = listOf(Playlist("p1", "Drive", listOf("v1", "v3"), createdAt = 1)))

    @Test fun rootHasOnlyFoldersThatHaveSomethingInThem() {
        val ids = AutoBrowse.root(lib, st, false).map { it.id }
        assertEquals(listOf(AutoBrowse.RECENT, AutoBrowse.FAV, AutoBrowse.PLAYLISTS, AutoBrowse.ALL, AutoBrowse.RADIO), ids)
        assertEquals(listOf(AutoBrowse.ALL, AutoBrowse.RADIO).filter { false }, emptyList())
        assertTrue(AutoBrowse.root(Library(), emptyList(), true).isEmpty())
    }

    @Test fun recentIsNewestFirstAndFavouritesAndAllSkipArchived() {
        assertEquals(listOf("Apple", "Zebra"), AutoBrowse.children(AutoBrowse.RECENT, lib, st, false)!!.map { it.title })
        assertEquals(listOf("Zebra"), AutoBrowse.children(AutoBrowse.FAV, lib, st, false)!!.map { it.title })
        assertEquals(listOf("Apple", "Moon", "Phone song", "Zebra"), AutoBrowse.children(AutoBrowse.ALL, lib, st, false)!!.map { it.title })
    }

    @Test fun playlistsOpenIntoTheirSongsInOrder() {
        val pls = AutoBrowse.children(AutoBrowse.PLAYLISTS, lib, st, true)!!
        assertEquals("auto:pl:p1", pls.single().id); assertTrue(pls.single().browsable)
        assertEquals(listOf("Zebra", "Moon"), AutoBrowse.children("auto:pl:p1", lib, st, true)!!.map { it.title })
        assertNull(AutoBrowse.children("auto:pl:nope", lib, st, true)); assertNull(AutoBrowse.children("auto:what", lib, st, true))
    }

    @Test fun songsAndStationsCarryTheIdsThePlayerUnderstands() {
        val all = AutoBrowse.children(AutoBrowse.ALL, lib, st, false)!!
        assertEquals("yt:v2", all.first { it.title == "Apple" }.id); assertEquals("file:v5", all.first { it.title == "Phone song" }.id)
        val radio = AutoBrowse.children(AutoBrowse.RADIO, lib, st, true)!!.single()
        assertEquals("radio:glz", radio.id); assertEquals("גלגלצ", radio.title); assertEquals(AutoNode.Kind.RADIO, radio.kind)
        assertEquals("Apple", AutoBrowse.item("yt:v2", lib, st, false)?.title); assertEquals("radio:glz", AutoBrowse.item("radio:glz", lib, st, false)?.id)
    }

    @Test fun searchFindsEveryWordInTitleOrArtistAndNothingForBlank() {
        assertEquals(listOf("Moon"), AutoBrowse.search("queen moon", lib).map { it.title })
        assertTrue(AutoBrowse.search("old", lib).isEmpty()) // archived songs are not offered
        assertTrue(AutoBrowse.search("  ", lib).isEmpty())
    }

    @Test fun listsAreCappedForTheCarScreen() {
        val big = Library(songs = (1..300).map { song(it, "S$it") })
        assertEquals(AutoBrowse.CAP, AutoBrowse.children(AutoBrowse.ALL, big, emptyList(), false)!!.size)
    }
}
