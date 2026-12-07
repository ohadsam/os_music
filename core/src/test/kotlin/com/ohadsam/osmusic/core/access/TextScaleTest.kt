package com.ohadsam.osmusic.core.access

import kotlin.test.Test
import kotlin.test.assertEquals

class TextScaleTest {
    @Test fun snapsToNearestStep() {
        assertEquals(1.0f, TextScale.clean(1.02f)); assertEquals(1.15f, TextScale.clean(1.2f)); assertEquals(1.5f, TextScale.clean(2f))
    }
    @Test fun junkGivesNormal() {
        assertEquals(1.0f, TextScale.clean(Float.NaN)); assertEquals(1.0f, TextScale.clean(-3f)); assertEquals(1.0f, TextScale.clean(99f))
    }
    @Test fun nextWraps() {
        assertEquals(1.15f, TextScale.next(1.0f)); assertEquals(1.0f, TextScale.next(1.5f))
    }
}
