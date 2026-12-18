package com.ohadsam.osmusic.edit

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.BufferedOutputStream
import java.io.File

/**
 * Records the microphone (mono, 44.1 kHz, 16-bit) into a private temporary file in the same stereo layout [FilePcm] reads, so it can be mixed like any other sound. The sound goes nowhere
 * else: no network, no sharing, deleted when the editor closes. The caller must hold the RECORD_AUDIO permission (the editor asks for it only when the person taps Record).
 */
class MicRecorder(private val file: File) {
    @Volatile private var running = false
    @Volatile var frames = 0L; private set
    private var thread: Thread? = null

    /** Starts recording; false when the microphone cannot be opened (no permission, busy). [maxFrames] ends it by itself; [onEnd] is called from the recording thread. */
    @SuppressLint("MissingPermission") // the caller checks the permission first
    fun start(maxFrames: Long, onEnd: () -> Unit): Boolean {
        val min = AudioRecord.getMinBufferSize(PcmDecoder.RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return false
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.MIC, PcmDecoder.RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min * 2, 16384))
        } catch (_: Exception) { return false }
        if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return false }
        val os = try { BufferedOutputStream(file.outputStream(), 1 shl 16) } catch (_: Exception) { rec.release(); return false }
        try { rec.startRecording() } catch (_: Exception) { rec.release(); os.close(); return false }
        if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) { rec.release(); os.close(); return false }
        frames = 0; running = true
        val th = Thread({
            val buf = ShortArray(4096); val bytes = ByteArray(4096 * 4)
            try {
                while (running && frames < maxFrames) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n <= 0) { if (n < 0) break else continue }
                    for (i in 0 until n) { val lo = buf[i].toByte(); val hi = (buf[i].toInt() shr 8).toByte(); bytes[i * 4] = lo; bytes[i * 4 + 1] = hi; bytes[i * 4 + 2] = lo; bytes[i * 4 + 3] = hi }
                    os.write(bytes, 0, n * 4); frames += n
                }
            } catch (_: Exception) {
            } finally {
                running = false
                runCatching { rec.stop() }; rec.release(); runCatching { os.close() }
                onEnd()
            }
        }, "mic-recorder")
        thread = th; th.start()
        return true
    }

    /** Stops and waits for the file to be closed; returns how many frames were recorded. */
    fun stop(): Long { running = false; thread?.let { runCatching { it.join(1500) } }; thread = null; return frames }
    val active: Boolean get() = running
}
