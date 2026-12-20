package com.ohadsam.osmusic.core.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow

/**
 * Sound effects for the whole edited song (all off by default): [echoMix] 0..1 of repeats every [echoMs] that fade by [echoFeedback]; [reverbMix] 0..1 of a room of size [reverbRoom] 0..1;
 * [bassDb] and [trebleDb] (-12..12) turn the low and the high sound up or down.
 */
data class Fx(
    val echoMix: Float = 0f, val echoMs: Int = 350, val echoFeedback: Float = 0.35f,
    val reverbMix: Float = 0f, val reverbRoom: Float = 0.5f,
    val bassDb: Float = 0f, val trebleDb: Float = 0f,
    /** Pitch in semitones (-12..12; 12 = one octave up) with the same speed. */
    val pitchSemis: Float = 0f,
    /** 0..1: evens out the volume (a compressor: loud parts come down, the whole is brought back up). */
    val evenOut: Float = 0f,
) {
    val isOff: Boolean get() = echoMix <= 0f && reverbMix <= 0f && bassDb == 0f && trebleDb == 0f && pitchSemis == 0f && evenOut <= 0f
    fun clamped() = Fx(echoMix.coerceIn(0f, 1f), echoMs.coerceIn(60, 1000), echoFeedback.coerceIn(0f, 0.8f), reverbMix.coerceIn(0f, 1f), reverbRoom.coerceIn(0f, 1f), bassDb.coerceIn(-12f, 12f), trebleDb.coerceIn(-12f, 12f), pitchSemis.coerceIn(-12f, 12f), evenOut.coerceIn(0f, 1f))
}

/**
 * Applies [Fx] to interleaved stereo float blocks, in place, keeping its state between blocks (so any block size gives the same sound). Order: bass and treble, echo, reverb.
 * The reverb is a small Schroeder room (four comb filters and two all-pass filters per side, the right side slightly longer so the room is wide).
 */
class FxProcessor(private val rate: Int, fx: Fx) {
    private val f = fx.clamped()
    // pitch: two taps of a delay line whose delay slowly slides (so the sound is read faster or slower than it is written), cross-faded so the jump of each tap is never heard
    private val pitchOn = f.pitchSemis != 0f
    private val ratio = 2.0.pow(f.pitchSemis / 12.0)
    private val win = (rate * 0.06).toInt().coerceAtLeast(64)
    private val pbuf = Array(2) { FloatArray(win + 4) }; private var pw = 0; private var phase = 0.0
    private fun tap(ch: Int, delay: Double): Float {
        val b = pbuf[ch]; val n = b.size
        var pos = pw - delay; while (pos < 0) pos += n
        val i0 = pos.toInt() % n; val i1 = (i0 + 1) % n; val fr = (pos - pos.toInt()).toFloat()
        return b[i0] * (1 - fr) + b[i1] * fr
    }
    // tone: one-pole low-pass at 200 Hz (bass) and 4 kHz (treble) split
    private val bassA = 1f - exp(-2.0 * PI * 200 / rate).toFloat(); private val trebA = 1f - exp(-2.0 * PI * 4000 / rate).toFloat()
    private val bassG = 10.0.pow(f.bassDb / 20.0).toFloat() - 1f; private val trebG = 10.0.pow(f.trebleDb / 20.0).toFloat() - 1f
    private val lpB = FloatArray(2); private val lpT = FloatArray(2)
    // echo
    private val echoLen = (rate * f.echoMs / 1000).coerceAtLeast(1)
    private val echoBuf = Array(2) { FloatArray(echoLen) }; private var echoPos = 0
    // reverb
    private val combTimes = intArrayOf(1116, 1188, 1277, 1356).map { (it * rate / 44100 * (0.6f + 0.8f * f.reverbRoom)).toInt().coerceAtLeast(8) }
    private val combs = Array(2) { ch -> Array(4) { FloatArray(combTimes[it] + ch * 23) } }; private val combPos = Array(2) { IntArray(4) }; private val combLp = Array(2) { FloatArray(4) }
    private val apTimes = intArrayOf(556, 441).map { (it * rate / 44100).coerceAtLeast(8) }
    private val aps = Array(2) { ch -> Array(2) { FloatArray(apTimes[it] + ch * 11) } }; private val apPos = Array(2) { IntArray(2) }
    private val combFb = 0.70f + 0.26f * f.reverbRoom
    // even out (compressor): one level follower for both sides
    private var env = 0f; private val envAtt = 1f - exp(-1.0 / (0.005 * rate)).toFloat(); private val envRel = 1f - exp(-1.0 / (0.15 * rate)).toFloat()
    private val cRatio = 1f + 5f * f.evenOut; private val cMakeup = 1f + 0.9f * f.evenOut

    fun process(b: FloatArray, frames: Int) {
        if (f.isOff) return
        if (pitchOn) { // done first, for both sides together, because the two taps share one moving phase
            for (i in 0 until frames) {
                val d1 = phase * win; val q = (phase + 0.5) % 1.0; val d2 = q * win
                val w1 = Math.sin(Math.PI * phase).let { (it * it).toFloat() }; val w2 = 1f - w1
                for (ch in 0..1) { pbuf[ch][pw] = b[i * 2 + ch]; b[i * 2 + ch] = tap(ch, d1 + 1) * w1 + tap(ch, d2 + 1) * w2 }
                pw = (pw + 1) % pbuf[0].size
                phase += (1.0 - ratio) / win; phase -= Math.floor(phase)
            }
        }
        for (i in 0 until frames) for (ch in 0..1) {
            var x = b[i * 2 + ch]
            if (bassG != 0f || trebG != 0f) {
                lpB[ch] += bassA * (x - lpB[ch]); lpT[ch] += trebA * (x - lpT[ch])
                x += bassG * lpB[ch] + trebG * (x - lpT[ch])
            }
            if (f.echoMix > 0f) {
                val buf = echoBuf[ch]; val ep = (echoPos + i) % echoLen; val d = buf[ep]
                buf[ep] = x + d * f.echoFeedback
                x += d * f.echoMix
            }
            if (f.reverbMix > 0f) {
                val inp = x * 0.25f; var acc = 0f
                for (k in 0 until 4) {
                    val buf = combs[ch][k]; val p = combPos[ch][k]; val o = buf[p]
                    combLp[ch][k] = o * 0.7f + combLp[ch][k] * 0.3f // damping: the room gets duller as it fades
                    buf[p] = inp + combLp[ch][k] * combFb
                    combPos[ch][k] = if (p + 1 >= buf.size) 0 else p + 1
                    acc += o
                }
                for (k in 0 until 2) {
                    val buf = aps[ch][k]; val p = apPos[ch][k]; val o = buf[p]
                    val out = -acc + o
                    buf[p] = acc + o * 0.5f
                    apPos[ch][k] = if (p + 1 >= buf.size) 0 else p + 1
                    acc = out
                }
                x = x * (1f - 0.35f * f.reverbMix) + acc * f.reverbMix
            }
            b[i * 2 + ch] = x
        }
        if (f.evenOut > 0f) for (i in 0 until frames) {
            val peak = maxOf(kotlin.math.abs(b[i * 2]), kotlin.math.abs(b[i * 2 + 1]))
            env += (if (peak > env) envAtt else envRel) * (peak - env)
            val g = (if (env > EVEN_TH) (EVEN_TH / env).pow(1f - 1f / cRatio) else 1f) * cMakeup
            b[i * 2] *= g; b[i * 2 + 1] *= g
        }
        if (f.echoMix > 0f) echoPos = (echoPos + frames) % echoLen // advance after both channels use the same position
    }
    private companion object { const val EVEN_TH = 0.25f }
}
