package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.CoverArt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CoverArtTest {
    @Test fun hebrewAndEnglishNamesFindTheirCover() {
        assertEquals("kids", CoverArt.forName("שירים לילדים"))
        assertEquals("kids", CoverArt.forName("Kids songs"))
        assertEquals("sleep", CoverArt.forName("Sleep mix"))
        assertEquals("road-trip", CoverArt.forName("Road trip 2026"))
        assertEquals("hebrew-songs", CoverArt.forName("שירים עבריים"))
        assertEquals("workout", CoverArt.forName("אימון בוקר"))
    }

    @Test fun otherNamesGetNoCover() {
        assertNull(CoverArt.forName("")); assertNull(CoverArt.forName("   ")); assertNull(CoverArt.forName("Mix 7"))
    }

    @Test fun everyMappedIdIsOneOfTheSixteen() {
        for (n in listOf("kids", "drive", "party", "calm", "gym", "sleep", "family", "trip", "morning", "night", "love", "dance", "classic", "rock", "hebrew", "favorite"))
            assertTrue(CoverArt.forName(n) in CoverArt.ids, n)
    }
}
