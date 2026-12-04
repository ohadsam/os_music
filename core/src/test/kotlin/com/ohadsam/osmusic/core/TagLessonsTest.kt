package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TagLessonsTest {
    private fun id(n: Int) = "abcdefghij" + n
    private fun lib() = Library()
        .add(Track(id(1), "Happy Birthday to you", "Band X", 100), 1)
        .add(Track(id(2), "Happy Birthday again", "Band X", 100), 2)

    @Test fun oneCorrectionTeachesNothing() {
        val l = lib().removeSongTag(id(1), "birthday")
        assertTrue("birthday" in l.song(id(2))!!.autoTags)
        val added = l.add(Track(id(3), "Happy Birthday third", "Band X", 100), 3)
        assertTrue("birthday" in added.song(id(3))!!.tags)
    }

    @Test fun twoRemovalsTeachThatArtistDoesNotGetThatTag() {
        val l = lib().removeSongTag(id(1), "birthday").removeSongTag(id(2), "birthday")
        assertTrue("birthday" in l.lessonsFor("Band X").off)
        val added = l.add(Track(id(3), "Happy Birthday third", "Band X", 100), 3)
        assertFalse("birthday" in added.song(id(3))!!.tags)
        val other = l.add(Track(id(4), "Happy Birthday fourth", "Someone Else", 100), 4)
        assertTrue("birthday" in other.song(id(4))!!.tags) // only that artist
    }

    @Test fun twoManualAddsTeachThatArtistGetsThatTag() {
        val l = lib().addSongTag(id(1), "kids").addSongTag(id(2), "kids")
        assertTrue("kids" in l.lessonsFor("band x").on)
        val added = l.add(Track(id(3), "Plain title", "Band X", 100), 3)
        assertTrue("kids" in added.song(id(3))!!.tags)
    }

    @Test fun noArtistNoLessons() = assertEquals(Library.Lessons(), lib().lessonsFor(""))
}
