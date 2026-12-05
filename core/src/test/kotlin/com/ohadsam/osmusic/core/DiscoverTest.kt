package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Discover
import com.ohadsam.osmusic.core.library.SongEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscoverTest {
    private fun song(id: String, title: String, artist: String = "A", added: Long = 0, fav: Boolean = false, plays: Int = 0, file: String? = null, archived: Boolean = false) =
        SongEntry(id, id, title, artist, 100, added, favorite = fav, playCount = plays, file = file, archived = archived)

    @Test fun songOfTheDayIsStableForADayAndEmptyWhenNoSongs() {
        val l = listOf(song("a", "x"), song("b", "y"), song("c", "z"))
        assertNull(Discover.songOfTheDay(emptyList(), 5))
        assertEquals(Discover.songOfTheDay(l, 20000), Discover.songOfTheDay(l.reversed(), 20000)) // the order of the list does not matter
        assertTrue((0L..30L).map { Discover.songOfTheDay(l, 20000 + it)!!.id }.toSet().size > 1) // it changes from day to day
    }

    @Test fun archivedSongsAreNeverPicked() {
        val l = listOf(song("a", "x", archived = true), song("b", "y"))
        assertTrue((0L..20L).all { Discover.songOfTheDay(l, it)!!.id == "b" })
    }

    @Test fun duplicatesIgnoreCaseSpacesAndPunctuation() {
        val l = listOf(song("a", "Hatikva!", "Choir"), song("b", "hatikva", "choir ", added = 1), song("c", "Other"))
        val g = Discover.duplicateGroups(l)
        assertEquals(1, g.size); assertEquals(listOf("a", "b"), g[0].map { it.id })
    }

    @Test fun keeperPrefersSavedFileThenFavouriteThenPlaysThenOldest() {
        assertEquals("b", Discover.keeper(listOf(song("a", "t"), song("b", "t", file = "f.m4a"))).id)
        assertEquals("b", Discover.keeper(listOf(song("a", "t", plays = 9), song("b", "t", fav = true))).id)
        assertEquals("b", Discover.keeper(listOf(song("a", "t", plays = 1), song("b", "t", plays = 2))).id)
        assertEquals("a", Discover.keeper(listOf(song("a", "t", added = 1), song("b", "t", added = 2))).id)
    }

    @Test fun extrasKeepExactlyOneCopyPerGroup() {
        val g = Discover.duplicateGroups(listOf(song("a", "t"), song("b", "t", plays = 3), song("c", "t"), song("d", "u"), song("e", "u")))
        val extra = Discover.extras(g)
        assertEquals(3, extra.size)
        assertTrue("b" !in extra)
    }

    @Test fun sameRecordingUploadsAreDuplicatesEvenWithOfficialVideoWords() {
        val g = Discover.duplicateGroups(listOf(song("a", "Hatikva (Official Video)", "Choir"), song("b", "Hatikva - Lyrics [HD]", "Choir", added = 1), song("c", "Hatikva (Live)", "Choir", added = 2)))
        assertEquals(1, g.size); assertEquals(listOf("a", "b"), g[0].map { it.id }) // the live show is a different recording
    }

    @Test fun liveAndStudioAreVersionsOfTheSameSong() {
        val g = Discover.versionGroups(listOf(song("a", "Hatikva", "Choir"), song("b", "Hatikva (Live)", "Choir", added = 1), song("c", "Other", "Choir")))
        assertEquals(1, g.size); assertEquals(listOf("a", "b"), g[0].map { it.id })
        assertTrue(Discover.versionGroups(listOf(song("a", "t"), song("b", "t", added = 1))).isEmpty()) // plain duplicates are not versions
    }
}
