package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.playback.VoiceCommand
import com.ohadsam.osmusic.core.playback.VoiceCommand.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VoiceCommandTest {
    @Test fun understandsHebrewAndEnglishCommands() {
        assertEquals(Kind.NEXT, VoiceCommand.parse("Next")); assertEquals(Kind.NEXT, VoiceCommand.parse("  דלג  ")); assertEquals(Kind.PREVIOUS, VoiceCommand.parse("חזור"))
        assertEquals(Kind.PAUSE, VoiceCommand.parse("Stop.")); assertEquals(Kind.RESUME, VoiceCommand.parse("נגן")); assertEquals(Kind.MORE_LIKE_THIS, VoiceCommand.parse("more   like this"))
    }
    @Test fun anythingElseIsASearch() {
        assertNull(VoiceCommand.parse("שלום חנוך")); assertNull(VoiceCommand.parse("next to you")); assertNull(VoiceCommand.parse(""))
    }
}
