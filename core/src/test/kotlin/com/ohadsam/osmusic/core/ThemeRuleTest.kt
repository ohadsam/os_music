package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.theme.ThemeRule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemeRuleTest {
    @Test fun timeModeIsDarkFromEveningUntilMorning() {
        assertTrue(ThemeRule.isDark("time", 19, false)); assertTrue(ThemeRule.isDark("time", 23, false)); assertTrue(ThemeRule.isDark("time", 0, false)); assertTrue(ThemeRule.isDark("time", 5, false))
        assertFalse(ThemeRule.isDark("time", 6, true)); assertFalse(ThemeRule.isDark("time", 12, true)); assertFalse(ThemeRule.isDark("time", 18, true))
    }

    @Test fun otherModesIgnoreTheClock() {
        assertTrue(ThemeRule.isDark("dark", 12, false)); assertFalse(ThemeRule.isDark("light", 23, true))
        assertTrue(ThemeRule.isDark("system", 12, true)); assertFalse(ThemeRule.isDark("system", 23, false))
    }

    @Test fun unknownModeFallsBackToDark() {
        assertEquals("dark", ThemeRule.clean("nonsense")); assertEquals("dark", ThemeRule.clean(null)); assertEquals("time", ThemeRule.clean("time"))
        assertTrue(ThemeRule.isDark("nonsense", 12, false))
    }
}
