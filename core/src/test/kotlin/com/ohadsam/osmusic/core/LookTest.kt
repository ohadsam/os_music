package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.share.LyricsLink
import com.ohadsam.osmusic.core.theme.ThemeRule
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LookTest {
    private fun ch(c: Long, s: Int) = ((c shr s) and 0xFF).toInt()

    @Test fun backdropsFallBackToViolet() { assertEquals("violet", ThemeRule.cleanBackdrop(null)); assertEquals("violet", ThemeRule.cleanBackdrop("x")); assertEquals("ocean", ThemeRule.cleanBackdrop("ocean")) }

    @Test fun dayTintHitsTheKeyColoursAndGlidesBetween() {
        assertEquals(0xFFF59E0BL, ThemeRule.dayTint(330))
        assertEquals(0xFF38BDF8L, ThemeRule.dayTint(540))
        val mid = ThemeRule.dayTint(435) // halfway between dawn amber and morning sky
        assertTrue(ch(mid, 16) in ch(0xFF38BDF8L, 16)..ch(0xFFF59E0BL, 16))
        assertEquals(0xFF, ch(mid, 24))
    }

    @Test fun dayTintHasNoJumpAtMidnightOrAnywhere() {
        assertEquals(ThemeRule.dayTint(0), ThemeRule.dayTint(1440))
        var prev = ThemeRule.dayTint(0)
        for (m in 1..1440) {
            val c = ThemeRule.dayTint(m)
            listOf(24, 16, 8, 0).forEach { assertTrue(abs(ch(c, it) - ch(prev, it)) <= 4, "jump at minute $m") }
            prev = c
        }
    }

    @Test fun lyricsLinkDropsBracketsAndEncodes() {
        val u = LyricsLink.url("Hatikva (Official Video)", "Choir", true)
        assertEquals("https://www.google.com/search?q=Hatikva+Choir+%D7%9E%D7%99%D7%9C%D7%99%D7%9D", u)
        assertTrue(LyricsLink.url("A & B", "", false).endsWith("A+%26+B+lyrics"))
    }
}
