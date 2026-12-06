package com.ohadsam.osmusic.core.widget

import com.ohadsam.osmusic.core.dance.Anim
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WidgetSnapshotTest {
    @Test fun roundTrips() {
        val s = WidgetSnapshot("radio:galgalatz", "גלגלצ", "Now: Song", true)
        assertEquals(s, WidgetSnapshot.decode(s.encode()))
        assertTrue(s.isRadio); assertEquals("galgalatz", s.stationId)
    }
    @Test fun songIsNotRadio() { val s = WidgetSnapshot("yt:abc", "T", "A", false); assertFalse(s.isRadio); assertNull(s.stationId); assertTrue(s.active) }
    @Test fun untrustedTextIsCleaned() {
        val s = WidgetSnapshot("yt:x", "Evil|\u0007Title\n" + "x".repeat(200), "a|b", true)
        val back = WidgetSnapshot.decode(s.encode())
        assertTrue(back.title.length <= 80 && '|' !in back.title && back.title.none { it.isISOControl() })
        assertEquals("ab", back.subtitle)
    }
    @Test fun garbageGivesEmpty() {
        for (g in listOf(null, "", "x", "OSMW|1", "OTHER|1|1|a|b|c")) assertFalse(WidgetSnapshot.decode(g).active)
    }
    @Test fun poseRestsWhilePausedAndStaysInRange() {
        assertEquals(Anim.IDLE to 0, WidgetSnapshot.pose(false, 123456789))
        val seen = HashSet<Anim>(); val frames = HashSet<Int>()
        for (t in 0L..60_000L step 500) { val (a, f) = WidgetSnapshot.pose(true, t); seen += a; frames += f; assertTrue(f in 0..7) }
        assertEquals(setOf(Anim.BOUNCE, Anim.SWAY, Anim.GROOVE), seen); assertEquals(8, frames.size)
    }

    @Test fun nextSongTravelsAndOldLinesStillRead() {
        val s = WidgetSnapshot("yt:a", "Now", "Artist", true, "Up | next")
        val back = WidgetSnapshot.decode(s.encode()); assertEquals("Up  next", back.next); assertEquals("Artist", back.subtitle)
        assertEquals("", WidgetSnapshot.decode("OSMW|1|1|yt:a|Now|Artist").next); assertEquals(6, WidgetSnapshot("a", "b", "c", true).encode().split("|").size)
    }
}
