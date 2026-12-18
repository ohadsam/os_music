package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.audio.*
import kotlin.math.abs
import kotlin.test.*

class EditPlanTest {
    /** n frames where left = right = value i (so every frame is identifiable). */
    private fun ramp(n: Int, base: Int = 0) = ArrayPcmSource(ShortArray(n * 2) { (base + it / 2).toShort() })
    private fun renderAll(plan: EditPlan, src: List<PcmSource>, from: Long = 0): ShortArray {
        val out = ArrayList<Short>()
        EditRenderer.render(plan, src, from) { b, n -> for (i in 0 until n * 2) out += b[i] }
        return out.toShortArray()
    }
    private fun left(a: ShortArray) = a.filterIndexed { i, _ -> i % 2 == 0 }.map { it.toInt() }

    @Test fun plainPlanReproducesSource() {
        val s = ramp(10000)
        val out = renderAll(EditPlan.of(0, s.frames), listOf(s))
        assertEquals(10000, out.size / 2)
        assertEquals((0 until 10000).toList().map { it.coerceAtMost(32767) }, left(out))
    }
    @Test fun trimKeepsRange() {
        val s = ramp(1000); val p = EditPlan.of(0, 1000).trim(100, 300)
        assertEquals(200, p.frames)
        assertEquals((100 until 300).toList(), left(renderAll(p, listOf(s))))
    }
    @Test fun cutRemovesMiddle() {
        val s = ramp(1000); val p = EditPlan.of(0, 1000).cut(100, 900)
        assertEquals(200, p.frames)
        assertEquals((0 until 100).toList() + (900 until 1000).toList(), left(renderAll(p, listOf(s))))
    }
    @Test fun cutEverythingIsIgnored() { val p = EditPlan.of(0, 100); assertEquals(p, p.cut(0, 100)) }
    @Test fun splitMakesTwoParts() {
        val (a, b) = EditPlan.of(0, 1000).split(400)!!
        assertEquals(400, a.frames); assertEquals(600, b.frames)
        assertEquals(400L, b.pieces.first().from)
        assertNull(EditPlan.of(0, 1000).split(0)); assertNull(EditPlan.of(0, 1000).split(1000))
    }
    @Test fun joinAndInsert() {
        val s = ramp(100); val t = ramp(50, base = 1000)
        val end = EditPlan.of(0, 100).append(1, 50)
        assertEquals(150, end.frames)
        assertEquals((0 until 100).toList() + (1000 until 1050).toList(), left(renderAll(end, listOf(s, t))))
        val mid = EditPlan.of(0, 100).insert(10, 1, 50)
        assertEquals((0 until 10).toList() + (1000 until 1050).toList() + (10 until 100).toList(), left(renderAll(mid, listOf(s, t))))
    }
    @Test fun fadesAreExactAtEnds() {
        val s = ArrayPcmSource(ShortArray(2000) { 10000 })
        val out = left(renderAll(EditPlan.of(0, 1000).withFades(100, 100), listOf(s)))
        assertEquals(0, out.first()); assertEquals(0, out.last())
        assertTrue(abs(out[50] - 5000) < 200, "half way in the fade-in is about half: ${out[50]}")
        assertTrue(abs(out[500] - 10000) < 5)
        assertTrue(out[80] < out[90])
    }
    @Test fun fadesClampedToHalf() { assertEquals(50, EditPlan.of(0, 100).withFades(900, 900).fadeInFrames) }
    @Test fun gainScales() {
        val s = ArrayPcmSource(ShortArray(200) { 8000 })
        val out = left(renderAll(EditPlan.of(0, 100).withGain(-6.0206f), listOf(s)))
        assertTrue(abs(out[10] - 4000) < 30)
    }
    @Test fun layerIsMixed() {
        val s = ArrayPcmSource(ShortArray(2000) { 1000 }); val l = ArrayPcmSource(ShortArray(200) { 500 })
        val p = EditPlan.of(0, 1000).addLayer(Layer(1, 400))
        val out = left(renderAll(p, listOf(s, l)))
        assertEquals(1000, out[399]); assertEquals(1500, out[400]); assertEquals(1500, out[499]); assertEquals(1000, out[500])
    }
    @Test fun layerMovesWithTrimAndCut() {
        val p = EditPlan.of(0, 1000).addLayer(Layer(1, 500))
        assertEquals(400L, p.trim(100, 900).layers[0].atFrame)
        assertEquals(400L, p.cut(100, 200).layers[0].atFrame)
    }
    @Test fun renderFromMiddle() {
        val s = ramp(10000)
        assertEquals((6000 until 10000).toList(), left(renderAll(EditPlan.of(0, 10000), listOf(s), 6000)))
    }
    @Test fun stopHaltsRender() {
        var n = 0; val s = ramp(100000)
        EditRenderer.render(EditPlan.of(0, 100000), listOf(s), stop = { n++ >= 2 }) { _, _ -> }
        assertEquals(3, n)
    }
    @Test fun loudMixIsSoftLimited() {
        val s = ArrayPcmSource(ShortArray(200) { 30000 })
        val p = EditPlan.of(0, 100).addLayer(Layer(0, 0))
        val out = left(renderAll(p, listOf(s)))
        assertTrue(out.all { it in 29000..32767 }); assertTrue(out.max() <= 32767)
    }
    @Test fun normalizeBringsPeakNearTarget() {
        val s = ArrayPcmSource(ShortArray(2000) { if (it == 500) 3000 else 100 })
        val db = EditRenderer.normalizeGainDb(EditPlan.of(0, 1000), listOf(s))
        val p = renderAll(EditPlan.of(0, 1000).withGain(db), listOf(s)).maxOf { abs(it.toInt()) } / 32768f
        assertTrue(p > 0.8 && p < 0.95, "peak $p")
    }
    @Test fun historyUndoRedo() {
        val a = EditPlan.of(0, 100); val h = EditHistory(a)
        h.push(a.trim(10, 50)); h.push(a.trim(10, 20))
        assertEquals(10, h.current.frames); h.undo(); assertEquals(40, h.current.frames)
        assertTrue(h.canRedo); h.redo(); assertEquals(10, h.current.frames)
        h.undo(); h.push(a.trim(0, 5)); assertFalse(h.canRedo)
        h.undo(); h.undo(); assertFalse(h.canUndo); assertEquals(100, h.current.frames)
    }
    @Test fun peaksFollowPlan() {
        val s = ArrayPcmSource(ShortArray(2000) { if (it / 2 < 500) 16384 else 0 })
        val pk = Waveform.peaks(s, 10)
        assertEquals(0.5f, pk[0], 0.01f); assertEquals(0f, pk[9], 0.001f)
        val cutPk = Waveform.peaks(EditPlan.of(0, 1000).cut(0, 500), listOf(s), 4)
        assertTrue(cutPk.all { it == 0f })
    }
    @Test fun resamplerKeepsDurationAndPassesEqualRates() {
        val inp = ShortArray(44100 * 2) { 1000 }
        var n = 0
        LinearResampler(44100, 48000).process(inp, 44100) { _, c -> n += c }
        assertTrue(abs(n - 48000) <= 2, "got $n")
        var same = 0; LinearResampler(48000, 48000).process(inp, 44100) { _, c -> same += c }; assertEquals(44100, same)
    }
    @Test fun layerCanBeChangedAndRemoved() {
        val p = EditPlan.of(0, 1000).addLayer(Layer(1, 100, -6f)).addLayer(Layer(2, 300))
        val q = p.withLayer(0, Layer(1, 150, 0f))
        assertEquals(150L, q.layers[0].atFrame); assertEquals(300L, q.layers[1].atFrame)
        assertEquals(p, p.withLayer(5, Layer(1, 0)))
        assertEquals(listOf(2), p.removeLayer(0).layers.map { it.src })
    }
    @Test fun layerStartingBeforeTheSongIsEnteredPartWayAndGainApplies() {
        val s = ArrayPcmSource(ShortArray(2000) { 0 }); val l = ArrayPcmSource(ShortArray(400) { (it / 2).toShort() })
        val out = left(renderAll(EditPlan.of(0, 1000).addLayer(Layer(1, -50, 0f)), listOf(s, l)))
        assertEquals(50, out[0]); assertEquals(149, out[99]); assertEquals(0, out[150])
        val quiet = left(renderAll(EditPlan.of(0, 1000).addLayer(Layer(1, 0, -6.0206f)), listOf(ArrayPcmSource(ShortArray(2000) { 0 }), ArrayPcmSource(ShortArray(400) { 8000 }))))
        assertTrue(abs(quiet[10] - 4000) < 30)
    }
}
