package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.player.ResumeSnapshot
import kotlin.test.*

class ResumeSnapshotTest {
    @Test fun roundTrip() {
        val s = ResumeSnapshot("radio", "galgalatz", 0, 1f, 1000)
        assertEquals(s, ResumeSnapshot.decode(s.encode()))
    }
    @Test fun idsWithSeparatorsSurvive() {
        val s = ResumeSnapshot("youtube", "a|b%c", 12_345, 1.5f, 5)
        assertEquals(s, ResumeSnapshot.decode(s.encode()))
    }
    @Test fun garbageIsNull() {
        for (t in listOf(null, "", "x", "v1|radio|id|1|1|", "v2|radio|a|0|1|1", "v1|bogus|a|0|1|1", "v1|radio|a|-5x|1|1", "v1|radio|a|0|fast|1")) assertNull(ResumeSnapshot.decode(t), t)
    }
    @Test fun valuesAreClamped() {
        val s = ResumeSnapshot.decode("v1|library|x|999999999999|99|1")!!
        assertTrue(s.positionMs <= 86_400_000L * 7); assertEquals(4f, s.speed)
    }
    @Test fun offerRules() {
        val day = 86_400_000L
        assertTrue(ResumeSnapshot("radio", "a", savedAtMs = 0).shouldOffer(29 * day))
        assertFalse(ResumeSnapshot("radio", "a", savedAtMs = 0).shouldOffer(31 * day))
        assertFalse(ResumeSnapshot("radio", "", savedAtMs = 0).shouldOffer(1))
        assertTrue(ResumeSnapshot("radio", "a", savedAtMs = 5000).shouldOffer(1000)) // clock went backwards
    }
}
