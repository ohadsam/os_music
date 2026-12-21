package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.video.Keyframes
import com.ohadsam.osmusic.core.video.StreamSig
import com.ohadsam.osmusic.core.video.VideoAudio
import com.ohadsam.osmusic.core.video.VideoClip
import com.ohadsam.osmusic.core.video.VideoPlan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VideoPlanTest {
    private val a = VideoClip("a", 10_000_000)
    private val b = VideoClip("b", 4_000_000)

    @Test fun `trim keeps the ends inside the film and at least half a second apart`() {
        val t = a.trimmed(2_000_000, 6_000_000); assertEquals(4_000_000, t.lengthUs)
        val tooShort = t.trimmed(2_000_000, 2_100_000); assertEquals(VideoPlan.MIN_US, tooShort.lengthUs); assertEquals(2_000_000, tooShort.inUs)
        val moveEnd = t.trimmed(t.inUs, t.inUs + 10); assertEquals(t.inUs, moveEnd.inUs); assertEquals(VideoPlan.MIN_US, moveEnd.lengthUs)
        val outside = a.trimmed(-5, 99_000_000); assertEquals(0, outside.inUs); assertEquals(10_000_000, outside.outUs)
    }

    @Test fun `clips are added removed moved and totalled`() {
        var p = VideoPlan().add(a).add(b)
        assertEquals(14_000_000, p.totalUs)
        p = p.trim(0, 1_000_000, 3_000_000); assertEquals(6_000_000, p.totalUs)
        assertEquals(listOf("b", "a"), p.move(1, -1).clips.map { it.source })
        assertEquals(p, p.move(0, -1)); assertEquals(p, p.remove(7))
        assertEquals(listOf("b"), p.remove(0).clips.map { it.source })
        var many = VideoPlan(); repeat(12) { many = many.add(a) }; assertEquals(VideoPlan.MAX_CLIPS, many.clips.size)
        assertEquals(0, VideoPlan().add(VideoClip("tiny", 100)).clips.size)
    }

    @Test fun `export needs a film and a song when the sound is music`() {
        assertFalse(VideoPlan().canExport)
        val p = VideoPlan().add(a); assertTrue(p.canExport)
        assertFalse(p.withAudio(VideoAudio.MUSIC).canExport); assertTrue(p.withAudio(VideoAudio.MUSIC, "song1", 40f).canExport)
        assertEquals(12f, p.withAudio(VideoAudio.MUSIC, "song1", 40f).musicGainDb)
    }

    @Test fun `films join only when picture and (kept) sound match`() {
        val s = StreamSig("video/avc", 1920, 1080, 90, "audio/mp4a-latm", 48000, 2)
        assertTrue(s.joinableWith(s.copy(), true))
        assertFalse(s.joinableWith(s.copy(width = 1280), false)); assertFalse(s.joinableWith(s.copy(rotation = 0), false))
        assertFalse(s.joinableWith(s.copy(sampleRate = 44100), true)); assertTrue(s.joinableWith(s.copy(sampleRate = 44100, audioMime = null), false))
    }

    @Test fun `a cut starts at the key picture before it`() {
        val k = listOf(0L, 2_000_000, 4_000_000)
        assertEquals(2_000_000, Keyframes.snapBack(k, 3_999_999)); assertEquals(4_000_000, Keyframes.snapBack(k, 4_000_000))
        assertEquals(0, Keyframes.snapBack(k, 100)); assertEquals(500, Keyframes.snapBack(emptyList(), 500)); assertEquals(2_000_000, Keyframes.snapBack(listOf(2_000_000L), 10))
    }
}
