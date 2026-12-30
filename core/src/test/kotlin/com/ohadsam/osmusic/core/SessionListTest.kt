package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.autoplay.AutoNext
import com.ohadsam.osmusic.core.queue.SessionList
import com.ohadsam.osmusic.core.queue.SessionList.Item
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SessionListTest {
    private val q = listOf(Item("yt:a", "A", "x"), Item("yt:b", "B", "y"), Item("yt:a", "A again", "x"), Item("yt:c", "C", "z"), Item("", "blank", ""), Item("radio:kan", "Kan", ""), Item("local1", "Mine", "m"))

    @Test fun savesWhatPlayedUpToTheCurrentSongWithoutRepeats() {
        assertEquals(listOf("yt:a", "yt:b"), SessionList.songs(q, 2).map { it.mediaId }) // index 2 is a repeat of a: still two songs
        assertEquals(listOf("yt:a", "yt:b", "yt:c", "local1"), SessionList.songs(q, 3, withUpcoming = true).map { it.mediaId })
        assertEquals(emptyList(), SessionList.songs(emptyList(), 0))
        assertEquals(0, SessionList.songs(q, -5).size) // a bad index never throws
    }

    @Test fun addingLaterBringsOnlyTheNewSongs() {
        val played = SessionList.songs(q, 3)
        assertEquals(listOf("yt:c"), SessionList.fresh(played, listOf("a", "b")).map { it.mediaId })
        assertEquals(emptyList(), SessionList.fresh(played, listOf("a", "b", "c")))
        assertEquals("c", SessionList.idOf("yt:c")); assertEquals("local1", SessionList.idOf("local1"))
    }

    @Test fun tasteComesFromTheMostPlayedArtistsExceptTheCurrentOne() {
        val recent = listOf("Eyal Golan", "Omer Adam", "Omer Adam", "Eyal Golan", "Omer Adam", "Queen", "", "Static")
        assertEquals(listOf("Omer Adam", "Eyal Golan"), AutoNext.favoriteArtists(recent, "Static", 2))
        assertEquals(listOf("Eyal Golan", "Queen", "Static"), AutoNext.favoriteArtists(recent, "omer adam", 3).sortedBy { listOf("Eyal Golan", "Queen", "Static").indexOf(it) })
        assertEquals(emptyList(), AutoNext.favoriteArtists(emptyList(), "x"))
    }

    @Test fun seedsMixTheSongsOwnPhrasesWithItsTagsAndYourFavourites() {
        val s = AutoNext.seeds("Bohemian Rhapsody", "Queen", false, listOf("rock"), listOf("Omer Adam"))
        assertTrue(s.contains("rock Queen")); assertTrue(s.contains("Omer Adam")); assertEquals(s.size, s.distinct().size)
        assertTrue(s.indexOf("rock Queen") < s.size && s.isNotEmpty())
        assertEquals(AutoNext.phrases("Bohemian Rhapsody", "Queen", false), AutoNext.seeds("Bohemian Rhapsody", "Queen", false, emptyList(), emptyList()))
    }

    @Test fun phoneSongsAreIdentifiedByTheirOwnIdWithoutThePrefix() {
        assertEquals("abc", SessionList.idOf("file:abc")); assertEquals("abc", SessionList.idOf("yt:abc"))
        val items = listOf(SessionList.Item("file:abc", "Phone", "A"), SessionList.Item("yt:abc", "Same id", "A"))
        assertEquals(1, SessionList.songs(items, 1).size) // the same id is one song
        assertEquals(emptyList(), SessionList.fresh(SessionList.songs(items, 1), listOf("abc")))
    }
}
