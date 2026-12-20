package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.audio.ArrayPcmSource
import com.ohadsam.osmusic.core.audio.EditPlan
import com.ohadsam.osmusic.core.audio.EditRenderer
import com.ohadsam.osmusic.core.audio.Fx
import com.ohadsam.osmusic.core.audio.FxProcessor
import com.ohadsam.osmusic.core.audio.PcmSource
import com.ohadsam.osmusic.core.audio.Silence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdvancedEditTest {
    private fun src(vararg frames: Int) = ArrayPcmSource(ShortArray(frames.size * 2) { frames[it / 2].toShort() })
    private fun render(p: EditPlan, s: List<PcmSource>): List<Int> { val out = ArrayList<Int>(); EditRenderer.render(p.copy(gainDb = 0f), s) { b, n -> for (i in 0 until n) out += b[i * 2].toInt() }; return out }
    private fun thousands(x: List<Int>) = x.map { Math.round(it / 1000.0).toInt() }

    @Test fun `reverse plays the selected part backwards and twice gives the original`() {
        val s = src(1000, 2000, 3000, 4000, 5000, 6000)
        val plan = EditPlan.of(0, 6)
        val r = plan.reverse(1, 5)
        assertEquals(listOf(1, 5, 4, 3, 2, 6), thousands(render(r, listOf(s))))
        assertEquals(render(plan, listOf(s)), render(r.reverse(1, 5), listOf(s)))
        assertEquals(6L, r.frames)
    }

    @Test fun `reverse then cut and trim still read the right frames`() {
        val s = src(1000, 2000, 3000, 4000, 5000, 6000)
        val r = EditPlan.of(0, 6).reverse(0, 6)               // 6 5 4 3 2 1
        assertEquals(listOf(5, 4, 3), thousands(render(r.trim(1, 4), listOf(s))))
        assertEquals(listOf(6, 5, 2, 1), thousands(render(r.cut(2, 4), listOf(s))))
    }

    @Test fun `silences are found and shortened and sound is kept`() {
        val rate = EditRenderer.PcmRate
        val data = ShortArray(rate * 4 * 2) { i -> val sec = i / 2 / rate; if (sec == 1 || sec == 2) 0 else 12000 }
        val plan = EditPlan.of(0, rate * 4L)
        val found = Silence.ranges(plan, listOf(ArrayPcmSource(data)), -45f, rate / 2L)
        assertEquals(1, found.size)
        assertEquals(rate.toLong(), found[0].first); assertEquals(rate * 3L, found[0].last + 1)
        val shorter = Silence.shorten(plan, found, rate / 10L)
        assertEquals(rate * 2L + rate / 10, shorter.frames)
    }

    @Test fun `evening out brings the loud part closer to the quiet part`() {
        val rate = EditRenderer.PcmRate
        val n = rate
        val b = FloatArray(n * 2) { i -> val loud = i / 2 < n / 2; (if (loud) 0.8f else 0.05f) * kotlin.math.sin(2 * Math.PI * 440 * (i / 2) / rate).toFloat() }
        fun level(x: FloatArray, from: Int, to: Int): Double { var t = 0.0; for (i in from until to) t += x[i * 2] * x[i * 2]; return kotlin.math.sqrt(t / (to - from)) }
        val before = level(b, 2000, 20000) / level(b, n / 2 + 2000, n / 2 + 20000)
        val c = b.copyOf(); FxProcessor(rate, Fx(evenOut = 1f)).process(c, n)
        val after = level(c, 2000, 20000) / level(c, n / 2 + 2000, n / 2 + 20000)
        assertTrue(after < before * 0.6, "ratio $before -> $after")
        assertTrue(Fx().isOff && !Fx(evenOut = 0.2f).isOff)
    }
}
