package com.ohadsam.osmusic.player

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.ohadsam.osmusic.core.dance.BeatDetector
import com.ohadsam.osmusic.core.dance.BeatFrame
import com.ohadsam.osmusic.core.dance.Spectrum
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Latest music analysis, written by the audio thread and read by the visuals. Analysis only runs while [enabled] (a visualiser is on screen). */
object BeatBus {
    @Volatile var enabled = false
    @Volatile var frame: BeatFrame = BeatFrame.EMPTY
}

/** Passes the audio through untouched and, only while a visualiser is visible, feeds mono blocks to [Spectrum] and [BeatDetector]. */
@UnstableApi
class BeatTap : BaseAudioProcessor() {
    private var spectrum: Spectrum? = null
    private var detector = BeatDetector()
    private val block = FloatArray(1024)
    private var filled = 0
    private var channels = 2
    private var samplesDone = 0L
    private var rate = 44100

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioFormat.NOT_SET // inactive: other encodings just play
        channels = inputAudioFormat.channelCount.coerceAtLeast(1); rate = inputAudioFormat.sampleRate
        spectrum = Spectrum(rate); detector = BeatDetector(); filled = 0; samplesDone = 0
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        if (BeatBus.enabled) analyse(inputBuffer.duplicate().order(ByteOrder.nativeOrder()))
        replaceOutputBuffer(size).put(inputBuffer).flip()
    }

    private fun analyse(b: ByteBuffer) {
        val sp = spectrum ?: return
        while (b.remaining() >= 2 * channels) {
            var sum = 0
            repeat(channels) { sum += b.short.toInt() }
            block[filled++] = sum / (channels * 32768f)
            if (filled == block.size) {
                samplesDone += block.size; filled = 0
                BeatBus.frame = detector.push(sp.analyze(block), samplesDone * 1000 / rate)
            }
        }
    }

    override fun onFlush() { filled = 0 }
    override fun onReset() { spectrum = null; filled = 0; BeatBus.frame = BeatFrame.EMPTY }
}
