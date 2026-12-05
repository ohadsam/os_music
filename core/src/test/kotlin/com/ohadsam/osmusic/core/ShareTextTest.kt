package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.share.ShareText
import kotlin.test.*

class ShareTextTest {
    @Test fun inviteHasLinkInBothLanguages() {
        assertTrue(ShareText.appInvite("he").contains(ShareText.STORE_URL))
        assertTrue(ShareText.appInvite("he").startsWith("SoundLikeIt - אפליקציית"))
        assertTrue(ShareText.appInvite("en").contains("Get it here"))
    }
    @Test fun songFormats() {
        val l = "https://youtu.be/x"
        assertEquals(l, ShareText.song(0, "Song", l))
        assertEquals("Song - $l", ShareText.song(1, "Song", l))
        assertEquals("Song (a, b) - $l", ShareText.song(2, "Song", l, listOf("a", "b")))
        assertEquals("Song - $l", ShareText.song(2, "Song", l))
        assertEquals(l, ShareText.song(1, "  ", l))
    }
    @Test fun controlCharsAreStripped() {
        assertEquals("ab - u", ShareText.song(1, "a\u0007b", "u"))
    }
    @Test fun songWithoutLinkSharesNameOnly() { assertEquals("Name", ShareText.song(1, " Name ", "")) }
}
