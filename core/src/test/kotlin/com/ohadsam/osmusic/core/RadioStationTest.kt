package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.radio.StationRules
import kotlin.test.*

class RadioStationTest {
    private val ok = listOf("https://glzwizzlv.bynetcdn.com/glglz_mp3")
    @Test fun goodStationPasses() {
        val s = StationRules.sanitize("galgalatz", "גלגלצ", "Galgalatz", ok)!!
        assertEquals("גלגלצ", s.name("he")); assertEquals("Galgalatz", s.name("en"))
    }
    @Test fun httpAndGarbageUrlsAreDropped() {
        assertNull(StationRules.sanitize("a", "x", "y", listOf("http://insecure.example/stream")))
        assertNull(StationRules.sanitize("a", "x", "y", listOf("javascript:alert(1)", "https://bad host/x")))
        assertEquals(1, StationRules.sanitize("a", "x", "y", listOf("http://x.y/a", "https://ok.example/s"))!!.urls.size)
    }
    @Test fun badIdsOrEmptyNamesRejected() {
        assertNull(StationRules.sanitize("Bad Id", "x", "y", ok)); assertNull(StationRules.sanitize("../x", "x", "y", ok))
        assertNull(StationRules.sanitize("a", " ", "y", ok)); assertNull(StationRules.sanitize("a", "x", "", ok))
    }
    @Test fun namesStripControlAndBidiAndAreCapped() {
        val s = StationRules.sanitize("a", "ab‮cd\u0007", "y".repeat(100), ok)!!
        assertEquals("abcd", s.nameHe); assertEquals(40, s.nameEn.length)
    }
    @Test fun atMostFourDistinctUrls() {
        val urls = (1..9).map { "https://h$it.example/s" } + "https://h1.example/s"
        assertEquals(4, StationRules.sanitize("a", "x", "y", urls)!!.urls.size)
    }
}
