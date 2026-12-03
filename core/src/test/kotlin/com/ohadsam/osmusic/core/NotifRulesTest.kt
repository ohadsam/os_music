package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.player.NotifRules
import kotlin.test.*

class NotifRulesTest {
    @Test fun nextTitleRules() {
        assertNull(NotifRules.nextTitle("Song", radio = true)); assertNull(NotifRules.nextTitle(null, false)); assertNull(NotifRules.nextTitle("   ", false))
        assertEquals("Hello world", NotifRules.nextTitle("  Hello \n world ", false))
        val cut = NotifRules.nextTitle("x".repeat(80), false)!!; assertEquals(48, cut.length); assertTrue(cut.endsWith("…"))
    }
}
