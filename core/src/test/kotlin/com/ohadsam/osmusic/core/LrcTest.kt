package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.lyrics.Lrc
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LrcTest {
    @Test fun parsesStampsTagsAndMultipleStamps() {
        val l = Lrc.parse("[ar:X]\n[00:12.50] second\n[00:01.00]first\n[00:30.5][01:00.00] chorus\nno stamp")
        assertEquals(listOf(1000L, 12500L, 30500L, 60000L), l.map { it.atMs }); assertEquals("first", l[0].text); assertEquals("chorus", l[3].text)
    }
    @Test fun findsTheLineBeingSung() {
        val l = Lrc.parse("[00:05.00]a\n[00:10.00]b\n[00:20.00]c")
        assertEquals(-1, Lrc.indexAt(l, 4999)); assertEquals(0, Lrc.indexAt(l, 5000)); assertEquals(1, Lrc.indexAt(l, 19_999)); assertEquals(2, Lrc.indexAt(l, 999_999)); assertEquals(-1, Lrc.indexAt(emptyList(), 5))
    }
    @Test fun requestUrlIsEncoded() {
        val u = Lrc.url("שלום & hi", "A B", 200)
        assertTrue(u.startsWith("https://lrclib.net/api/get?track_name=")); assertTrue("&hi" !in u && "%26" in u); assertTrue(u.endsWith("&duration=200"))
        assertTrue("duration" !in Lrc.url("t", "a", 0))
    }
    @Test fun readsSyncedLyricsOutOfJson() {
        val j = """{"id":1,"plainLyrics":"x","syncedLyrics":"[00:01.00] he said \"hi\"\n[00:02.00] שלום"}"""
        val t = Lrc.syncedFromJson(j)!!
        assertEquals("he said \"hi\"", Lrc.parse(t)[0].text); assertEquals("שלום", Lrc.parse(t)[1].text)
        assertNull(Lrc.syncedFromJson("""{"syncedLyrics":null}""")); assertNull(Lrc.syncedFromJson("{}")); assertNull(Lrc.syncedFromJson(null)); assertNull(Lrc.syncedFromJson("""{"syncedLyrics":""}"""))
    }
}
