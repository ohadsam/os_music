package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.*
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.YouTubeLink
import kotlin.test.*

class DeviceSongTest {
    @Test fun idsAreStableAndShaped() {
        val a = DeviceSong.idFor("content://x/1"); assertEquals(a, DeviceSong.idFor("content://x/1")); assertNotEquals(a, DeviceSong.idFor("content://x/2"))
        assertEquals(11, a.length); assertTrue(YouTubeLink.isVideoId(a)); assertTrue(a.startsWith("f"))
    }
    @Test fun titles() {
        assertEquals("My Song", DeviceSong.titleFromFileName("01 - My_Song.mp3"))
        assertEquals("שיר יפה", DeviceSong.titleFromFileName("שיר יפה.m4a"))
        assertEquals("2024 live", DeviceSong.titleFromFileName("2024 live.mp3"))      // a bare year is not a track number
        assertEquals("track", DeviceSong.titleFromFileName("track"))
        assertEquals("Real Title", DeviceSong.pickTitle("Real Title (Official Video)", "x.mp3")); assertEquals("File", DeviceSong.pickTitle("  ", "File.mp3")); assertEquals("File", DeviceSong.pickTitle(null, "File.mp3"))
        assertEquals("Band", DeviceSong.pickArtist("Band - Topic")); assertEquals("", DeviceSong.pickArtist(null))
    }
    private fun dev(uri: String, title: String = "שיר ליום הולדת") = Track(DeviceSong.idFor(uri), title, "אמן", 120, uri, device = true)
    @Test fun addsDeviceSongsAndKeepsThemApartFromYoutube() {
        val l = Library().add(dev("content://a"), 1).add(dev("content://a"), 2).add(Track("aaaaaaaaaaa", "Song", "x", 5), 3)
        assertEquals(2, l.songs.size)
        val d = l.songs.first { it.device }; assertEquals("file:" + d.videoId, d.id); assertEquals("content://a", d.fileUri); assertTrue("birthday" in d.tags)
        val t = d.toTrack(); assertTrue(t.device); assertEquals("file:" + d.videoId, t.mediaId); assertEquals("yt:aaaaaaaaaaa", l.song("aaaaaaaaaaa")!!.toTrack().mediaId)
    }
    @Test fun codecKeepsDeviceFields() {
        val l = Library().add(dev("content://a|b%c"), 1).add(Track("aaaaaaaaaaa", "Song", "x", 5), 3)
        assertEquals(l, LibraryCodec.decode(LibraryCodec.encode(l)))
        val old = "OSMLIB|2\nT|hebrew|עברית|Hebrew|0|1\nS|aaaaaaaaaaa|T|A||10|1|0|0|0||||\n"          // a 14-field line from 0.5.x
        assertFalse(LibraryCodec.decode(old).song("aaaaaaaaaaa")!!.device)
    }
}
