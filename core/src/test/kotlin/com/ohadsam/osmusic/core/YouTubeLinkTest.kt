package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.core.youtube.YouTubeLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YouTubeLinkTest {
    private val id = "dQw4w9WgXcQ"
    @Test fun watchLinks() {
        assertEquals(id, YouTubeLink.videoId("https://www.youtube.com/watch?v=$id"))
        assertEquals(id, YouTubeLink.videoId("https://youtube.com/watch?feature=share&v=$id&t=10"))
        assertEquals(id, YouTubeLink.videoId("m.youtube.com/watch?v=$id"))
        assertEquals(id, YouTubeLink.videoId("https://www.youtubekids.com/watch?v=$id"))
        assertEquals(id, YouTubeLink.videoId("https://music.youtube.com/watch?v=$id&list=RDAMVM$id"))
    }
    @Test fun shortAndEmbed() {
        assertEquals(id, YouTubeLink.videoId("https://youtu.be/$id?si=abc"))
        assertEquals(id, YouTubeLink.videoId("https://www.youtube.com/shorts/$id"))
        assertEquals(id, YouTubeLink.videoId("https://www.youtube.com/embed/$id"))
    }
    @Test fun bareIdAndTrailingPunctuation() {
        assertEquals(id, YouTubeLink.videoId(" $id "))
        assertEquals(id, YouTubeLink.videoId("https://youtu.be/$id."))
    }
    @Test fun rejects() {
        assertNull(YouTubeLink.videoId("https://evil.com/watch?v=$id"))
        assertNull(YouTubeLink.videoId("https://youtube.com.evil.com/watch?v=$id"))
        assertNull(YouTubeLink.videoId("https://www.youtube.com/playlist?list=PL123"))
        assertNull(YouTubeLink.videoId("https://www.youtube.com/watch?v=short"))
        assertNull(YouTubeLink.videoId("שיר כלשהו"))
        assertNull(YouTubeLink.videoId(""))
    }
    @Test fun looksLike() { assertTrue(YouTubeLink.looksLikeLink("https://x.y")); assertFalse(YouTubeLink.looksLikeLink("arik einstein")) }
    @Test fun text() {
        assertEquals("Song", TrackText.clean("‮Song\n".replace("\n", "")))
        assertEquals("3:05", TrackText.duration(185)); assertEquals("1:01:01", TrackText.duration(3661)); assertEquals("", TrackText.duration(0))
        assertEquals(120, TrackText.clean("x".repeat(500)).length)
    }

    @Test fun aWholeListIsRecognisedButAVideoInsideAListIsNot() {
        assertEquals("RDdQw4w9WgXcQ", YouTubeLink.listId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ&start_radio=1"))
        assertEquals("PLabcdefghijk12", YouTubeLink.listId("https://www.youtube.com/playlist?list=PLabcdefghijk12"))
        assertEquals("RDEMabcdefghijk12", YouTubeLink.listId("https://music.youtube.com/watch?v=dQw4w9WgXcQ&list=RDEMabcdefghijk12"))
        assertNull(YouTubeLink.listId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLabcdefghijk12&index=3")) // one video of a normal list
        assertNull(YouTubeLink.listId("https://www.youtube.com/watch?v=dQw4w9WgXcQ")); assertNull(YouTubeLink.listId("https://example.com/playlist?list=PLabcdefghijk12")); assertNull(YouTubeLink.listId("hello"))
    }

    @Test fun theListAddressIsBuiltFromTheLink() {
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ", YouTubeLink.listUrl("youtube.com/watch?v=dQw4w9WgXcQ&list=RDdQw4w9WgXcQ&start_radio=1"))
        assertEquals("https://www.youtube.com/playlist?list=PLabcdefghijk12", YouTubeLink.listUrl("https://www.youtube.com/playlist?list=PLabcdefghijk12&si=x"))
        assertNull(YouTubeLink.listUrl("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test fun aLongMixListIdIsReadFromItsPlaylistPageNotFromAMadeUpVideo() {
        assertEquals("https://www.youtube.com/playlist?list=RDCLAK5uy_abcdefghijklmno", YouTubeLink.listUrl("https://music.youtube.com/playlist?list=RDCLAK5uy_abcdefghijklmno"))
    }
}
