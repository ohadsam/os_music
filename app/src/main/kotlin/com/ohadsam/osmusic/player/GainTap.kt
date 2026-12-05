package com.ohadsam.osmusic.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.ohadsam.osmusic.core.playback.Leveler
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** What the audio chain should do to the volume right now: the song-change fade, and (when switched on) the loudness levelling. Written by the service, read by [GainTap]. */
object GainBus {
    @Volatile var fade = 1f
    @Volatile var leveling = false
    @Volatile var levelGain = 1f
    val leveler = Leveler()
    fun target(): Float = fade * (if (leveling) levelGain else 1f)
}

/**
 * Scales the sound by [GainBus] (smoothly across each buffer, so no clicks) and measures its loudness for the leveller. 16-bit sound only; anything else passes through untouched.
 * It sits after the beat tap, so the dancer and the bars see the original sound.
 */
@UnstableApi
class GainTap : BaseAudioProcessor() {
    private var channels = 2
    private var last = 1f

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioFormat.NOT_SET
        channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val target = GainBus.target(); val measure = GainBus.leveling
        if (last == 1f && target == 1f && !measure) { replaceOutputBuffer(size).put(inputBuffer).flip(); return }
        val out = replaceOutputBuffer(size).order(ByteOrder.nativeOrder())
        val src = inputBuffer.order(ByteOrder.nativeOrder())
        val frames = size / (2 * channels)
        var sumSq = 0.0
        for (f in 0 until frames) {
            val g = last + (target - last) * (f + 1) / frames
            repeat(channels) {
                val s = src.short.toInt()
                if (measure) { val x = s / 32768.0; sumSq += x * x }
                out.putShort((s * g).roundToInt().coerceIn(-32768, 32767).toShort())
            }
        }
        while (src.hasRemaining()) out.put(src.get())
        out.flip()
        last = target
        if (measure) GainBus.leveler.addBlock(sumSq, frames.toLong() * channels)
    }

    override fun onFlush() { last = GainBus.target() }
}
