package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.audio.*
import kotlin.math.abs
import kotlin.test.*

class MultiTrackTest {
    private fun const(v: Int, n: Int) = ArrayPcmSource(ShortArray(n * 2) { v.toShort() })
    private fun ramp(n: Int, base: Int = 0) = ArrayPcmSource(ShortArray(n * 2) { (base + it / 2).toShort() })
    private fun render(mt: MultiTrack, src: List<PcmSource>, from: Long = 0): List<Int> { val o = ArrayList<Int>(); MixRenderer.render(mt, src, from) { b, n -> for (i in 0 until n) o += b[i * 2].toInt() }; return o }
    private fun twoTracks(): Triple<MultiTrack, Int, Int> { val (a, t1) = MultiTrack().addTrack("A"); val (b, t2) = a.addTrack("B"); return Triple(b, t1, t2) }

    @Test fun clipsGiveLengthAndKeepIds() {
        val (m, t1, _) = twoTracks()
        val (m2, c) = m.addClip(t1, 0, 1000, 500)
        assertEquals(1500L, m2.frames); assertEquals(500L, m2.clip(c)!!.at); assertEquals(t1, m2.trackOf(c)!!.id)
        assertEquals(m2, m2.addClip(99, 0, 10, 0).first)  // no such track
    }
    @Test fun movingKeepsTheSoundAndCanChangeTrack() {
        val (m, t1, t2) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 1000, 0)
        val moved = m2.moveClip(c, 300, t2)
        assertEquals(t2, moved.trackOf(c)!!.id); assertEquals(300L, moved.clip(c)!!.at); assertEquals(0L, moved.clip(c)!!.from)
        assertEquals(0L, m2.moveClip(c, -50).clip(c)!!.at)
    }
    @Test fun trimStartKeepsTheRestInPlace() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 10000, 1000)
        val t = m2.trimStart(c, 3000).clip(c)!!
        assertEquals(2000L, t.from); assertEquals(3000L, t.at); assertEquals(11000L, t.end)
        val back = m2.trimStart(c, 3000).trimStart(c, 1000).clip(c)!!   // give it back
        assertEquals(0L, back.from); assertEquals(1000L, back.at)
        assertEquals(0L, m2.trimStart(c, -500000).clip(c)!!.from)       // never more than the source has
    }
    @Test fun trimEndAndLimits() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 10000, 0)
        assertEquals(4000L, m2.trimEnd(c, 4000).clip(c)!!.to)
        assertEquals(10000L, m2.trimEnd(c, 4000).trimEnd(c, 99999).clip(c)!!.to)
        assertTrue(m2.trimEnd(c, 1).clip(c)!!.frames >= MultiTrack.MIN)
    }
    @Test fun splitMakesTwoClipsThatSoundTheSame() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 5000, 100)
        val s = m2.splitClip(c, 2100)!!
        assertEquals(2, s.track(t1)!!.clips.size)
        val src = listOf(ramp(5000))
        assertEquals(render(m2, src), render(s, src))
        assertNull(m2.splitClip(c, 100)); assertNull(m2.splitClip(c, 99999))
    }
    @Test fun duplicateAndRemove() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 1000, 0)
        val d = m2.duplicateClip(c)
        assertEquals(2000L, d.frames); assertEquals(1, d.removeClip(c).clips.size)
    }
    @Test fun twoTracksAreMixedWithTheirOwnVolumes() {
        val (m, t1, t2) = twoTracks()
        val a = m.addClip(t1, 0, 1000, 0).first.addClip(t2, 1, 1000, 500).first
        val out = render(a, listOf(const(1000, 1000), const(2000, 1000)))
        assertEquals(1000, out[100]); assertEquals(3000, out[700]); assertEquals(2000, out[1200])
        val quiet = a.setTrackGain(t2, -6.0206f); assertTrue(abs(render(quiet, listOf(const(1000, 1000), const(2000, 1000)))[700] - 2000) < 20)
        val clipQuiet = a.setClipGain(a.track(t1)!!.clips[0].id, -6.0206f); assertTrue(abs(render(clipQuiet, listOf(const(1000, 1000), const(2000, 1000)))[700] - 2500) < 20)
    }
    @Test fun muteAndSolo() {
        val (m, t1, t2) = twoTracks()
        val a = m.addClip(t1, 0, 1000, 0).first.addClip(t2, 1, 1000, 0).first
        val s = listOf(const(1000, 1000), const(2000, 1000))
        assertEquals(1000, render(a.setMute(t2, true), s)[10]); assertEquals(2000, render(a.setSolo(t2, true), s)[10])
        assertEquals(2000, render(a.setSolo(t2, true).setMute(t2, true).setMute(t1, false), s)[10])  // solo wins over mute
        assertEquals(1, a.setSolo(t1, true).audible().size)
    }
    @Test fun clipFadesAreExact() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 1000, 0)
        val out = render(m2.setClipFades(c, 100, 100), listOf(const(10000, 1000)))
        assertEquals(0, out[0]); assertEquals(0, out[999]); assertTrue(abs(out[50] - 5000) < 200); assertEquals(10000, out[500])
    }
    @Test fun renderFromMiddleAndMasterAndNormalize() {
        val (m, t1, _) = twoTracks(); val (m2, _) = m.addClip(t1, 0, 10000, 0)
        assertEquals((6000 until 10000).toList(), render(m2, listOf(ramp(10000)), 6000))
        val s = listOf(ArrayPcmSource(ShortArray(20000) { if (it == 500) 12000 else 400 }))
        val db = MixRenderer.normalizeDb(m2.copy(), s)
        val peak = render(m2.setMaster(db), s).maxOf { abs(it) } / 32768f
        assertTrue(peak > 0.8f && peak < 0.95f, "peak $peak")
    }
    @Test fun snapGoesToEdgesOrToTwentiethsOfASecond() {
        val (m, t1, _) = twoTracks(); val (m2, c) = m.addClip(t1, 0, 10000, 5000)
        val targets = m2.snapTargets(-1, listOf(20000L))
        assertEquals(5000L, m2.snap(5100, targets, 300)); assertEquals(20000L, m2.snap(19900, targets, 300))
        assertEquals(0L, m2.snap(1000, listOf(), 10)); assertEquals(2205L, m2.snap(2300, listOf(), 10))
        assertTrue(m2.snapTargets(c, emptyList()).none { it == 5000L })
    }
    @Test fun historyWorksOnMixes() {
        val h = History(MultiTrack()); val (m, t) = MultiTrack().addTrack("x")
        h.push(m); h.push(m.removeTrack(t)); assertTrue(h.current.tracks.isEmpty()); h.undo(); assertEquals(1, h.current.tracks.size); h.redo(); assertTrue(h.canUndo)
    }
}
