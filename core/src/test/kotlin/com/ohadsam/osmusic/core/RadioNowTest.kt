package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.radio.LiveSong
import com.ohadsam.osmusic.core.radio.RadioNow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RadioNowTest {
    @Test fun splitsArtistAndSong() {
        assertEquals(LiveSong("Queen", "Bohemian Rhapsody"), RadioNow.parse("Queen - Bohemian Rhapsody", null, "Galgalatz"))
        assertEquals("Queen – Bohemian Rhapsody", RadioNow.parse("StreamTitle='Queen – Bohemian Rhapsody';", "", "Galgalatz")!!.line)
        assertEquals(LiveSong("עומר אדם", "תן לי סימן"), RadioNow.parse("עומר אדם - תן לי סימן", null, "גלגלצ"))
    }
    @Test fun keepsAHyphenInsideAWord() {
        assertEquals(LiveSong("", "Hit-Parade"), RadioNow.parse("Hit-Parade", null, "Kan"))
    }
    @Test fun usesTheArtistOfTimedData() {
        assertEquals(LiveSong("Adele", "Hello"), RadioNow.parse("Hello", "Adele", "Kan"))
    }
    @Test fun ignoresStationNameAdvertsAndEmpty() {
        assertNull(RadioNow.parse("Kan Bet", null, "Kan Bet"))
        assertNull(RadioNow.parse("", null, "Kan"))
        assertNull(RadioNow.parse(null, null, "Kan"))
        assertNull(RadioNow.parse("Advertisement", null, "Kan"))
        assertNull(RadioNow.parse("unknown - unknown", null, "Kan"))
        assertNull(RadioNow.parse("http://station.example/stream", null, "Kan"))
        assertEquals(LiveSong("", "Song"), RadioNow.parse("Kan - Song", null, "Kan"))
    }
}
