package com.ohadsam.osmusic.core.widget

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryPicksTest {
    private fun lib(n: Int) = (1..n).fold(Library()) { l, i -> l.add(Track("v$i", "Song $i", "A", 200), i.toLong()) }

    @Test fun emptyLibraryOffersNothing() = assertTrue(LibraryPicks.picks(Library()).isEmpty())

    @Test fun builtInsAppearOnlyWhenTheyHaveSongs() {
        val l = lib(3)
        assertEquals(listOf(LibraryPicks.ALL), LibraryPicks.picks(l).map { it.key })
        val l2 = l.toggleFavorite("v1").recordPlay("v2", 9)
        assertEquals(listOf("all", "fav", "top"), LibraryPicks.picks(l2).map { it.key })
        assertEquals(3, LibraryPicks.picks(l2).first().count)
    }

    @Test fun foldersComeAfterBuiltInsAndAreCapped() {
        var l = lib(4).toggleFavorite("v1").recordPlay("v1", 5).addFolder("f1", "Kids").move("v2", "f1").addFolder("f2", "Army").move("v3", "f2")
        val keys = LibraryPicks.picks(l).map { it.key }
        assertEquals(listOf("all", "fav", "top", "fo:f1"), keys)
        assertEquals("Kids", LibraryPicks.picks(l).last().label)
    }

    @Test fun queueIsStableForASeedAndHoldsTheRightSongs() {
        val l = lib(8)
        val a = LibraryPicks.queue(l, LibraryPicks.ALL, 7).map { it.videoId }
        assertEquals(a, LibraryPicks.queue(l, LibraryPicks.ALL, 7).map { it.videoId })
        assertEquals(8, a.toSet().size)
        assertTrue(a != LibraryPicks.queue(l, LibraryPicks.ALL, 8).map { it.videoId })
    }

    @Test fun mostPlayedKeepsItsRanking() {
        val l = lib(3).recordPlay("v1", 1).recordPlay("v2", 1).recordPlay("v2", 2)
        assertEquals(listOf("v2", "v1"), LibraryPicks.queue(l, LibraryPicks.TOP, 1).map { it.videoId })
    }

    @Test fun unknownKeyGivesNothing() = assertTrue(LibraryPicks.queue(lib(2), "zzz", 1).isEmpty())
}
