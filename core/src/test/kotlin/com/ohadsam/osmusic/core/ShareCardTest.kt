package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.share.ShareCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ShareCardTest {
    @Test fun fitCutsOnASpaceWithAnEllipsis() {
        assertEquals("short", ShareCard.fit("short", 20))
        val f = ShareCard.fit("a very long song title that goes on", 20)
        assertTrue(f.length <= 20 && f.endsWith("…")); assertTrue(f.startsWith("a very long song"))
        assertTrue(ShareCard.fit("x".repeat(100), 10).length == 10)
    }
    @Test fun colorsAreStablePerSongAndOpaque() {
        val a = ShareCard.colors("abc"); assertEquals(a, ShareCard.colors("abc")); assertNotEquals(a, ShareCard.colors("abd"))
        assertEquals(0xFF, (a.first ushr 24) and 0xFF); assertEquals(0xFF, (a.second ushr 24) and 0xFF)
    }
    @Test fun captionHasTitleAndLinkAndSkipsEmpty() {
        val c = ShareCard.caption("Song", "https://youtu.be/x", false)
        assertEquals(listOf("🎵 My song of the day", "Song", "https://youtu.be/x"), c.lines()); assertEquals(2, ShareCard.caption("", "L", true).lines().size)
    }
}
