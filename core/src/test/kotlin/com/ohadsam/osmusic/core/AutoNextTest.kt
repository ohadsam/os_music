package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.autoplay.AutoNext
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.random.Random
import kotlin.test.*

class AutoNextTest {
    private fun t(id: String, title: String, sec: Long = 200) = Track(id, title, "A", sec)

    @Test fun phrasesDescribeSimilarSongsAndNeverVersions() {
        val p = AutoNext.phrases("שמור על זהב", "אריק איינשטיין", true)
        assertTrue(p.isNotEmpty()); assertTrue(p.none { "קריוקי" in it || "ללא מילים" in it })
        assertTrue(AutoNext.phrases("Hello", "Adele", false).none { "karaoke" in it || "instrumental" in it })
        assertTrue(AutoNext.phrases("", "", true).isNotEmpty())    // never empty: there is always a fallback
    }

    @Test fun pickSkipsRecentIdsRecentTitlesAndOddLengths() {
        val found = listOf(t("aaaaaaaaaaa", "Played"), t("bbbbbbbbbbb", "Re-upload (Official)"), t("ccccccccccc", "Intro", 20), t("ddddddddddd", "Eight hour mix", 30_000), t("eeeeeeeeeee", "Fresh"))
        repeat(20) { seed ->
            val p = AutoNext.pick(found, listOf("aaaaaaaaaaa"), listOf("Re-upload"), Random(seed))
            assertEquals("eeeeeeeeeee", p?.id)
        }
        assertNull(AutoNext.pick(found, found.map { it.id }, emptyList(), Random(1)))
        assertNull(AutoNext.pick(emptyList(), emptyList(), emptyList(), Random(1)))
    }

    @Test fun pickPrefersAnArtistOtherThanTheRecentOnes() {
        val found = listOf(Track("aaaaaaaaaaa", "One", "Same Artist", 200), Track("bbbbbbbbbbb", "Two", "Same Artist", 200), Track("ccccccccccc", "Three", "Someone Else", 200))
        repeat(20) { assertEquals("ccccccccccc", AutoNext.pick(found, emptyList(), emptyList(), Random(it), listOf("same artist"))?.id) }
        // when every result is by the recent artist, something still plays
        val onlySame = found.take(2)
        assertNotNull(AutoNext.pick(onlySame, emptyList(), emptyList(), Random(1), listOf("Same Artist")))
    }

    @Test fun pickVariesBetweenTheFirstFew() {
        val found = (1..10).map { t("id%09d".format(it), "Song $it") }
        val chosen = (0..40).mapNotNull { AutoNext.pick(found, emptyList(), emptyList(), Random(it))?.id }.toSet()
        assertTrue(chosen.size in 2..6)
    }
}
