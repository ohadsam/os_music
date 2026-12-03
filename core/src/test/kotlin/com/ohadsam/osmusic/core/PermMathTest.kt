package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.perm.*
import kotlin.test.*

class PermMathTest {
    @Test fun states() {
        assertEquals(PermState.UNSUPPORTED, PermMath.state(false, false, true, false))
        assertEquals(PermState.GRANTED, PermMath.state(true, true, true, true))
        assertEquals(PermState.ASK, PermMath.state(true, false, true, false))
        assertEquals(PermState.ASK, PermMath.state(true, false, true, true))
        assertEquals(PermState.BLOCKED, PermMath.state(true, false, false, true))
        assertEquals(PermState.ASK, PermMath.state(true, false, false, false)) // never asked: the dialog may still show
    }
}
