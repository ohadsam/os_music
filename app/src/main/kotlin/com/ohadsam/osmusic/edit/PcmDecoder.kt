package com.ohadsam.osmusic.edit

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.ohadsam.osmusic.core.audio.LinearResampler
import com.ohadsam.osmusic.core.audio.PcmSource
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

/** A song turned into plain 16-bit stereo sound in a temporary file of the app (private cache), so any part of it can be read, drawn and played at once. */
class FilePcm(val file: File) : PcmSource {
    private val raf = RandomAccessFile(file, "r")
    override val frames: Long = file.length() / 4
    private var bytes = ByteArray(0)
    @Synchronized override fun read(at: Long, out: ShortArray, count: Int): Int {
        if (at < 0 || at >= frames) return 0
        val n = minOf(count.toLong(), frames - at).toInt()
        if (bytes.size < n * 4) bytes = ByteArray(n * 4)
        raf.seek(at * 4); raf.readFully(bytes, 0, n * 4)
        for (i in 0 until n * 2) out[i] = ((bytes[i * 2].toInt() and 0xff) or (bytes[i * 2 + 1].toInt() shl 8)).toShort()
        return n
    }
    fun close() { runCatching { raf.close() } }
}

sealed interface DecodeResult {
    data class Ready(val pcm: FilePcm) : DecodeResult
    data object TooLong : DecodeResult
    data object NoSpace : DecodeResult
    data object Unreadable : DecodeResult
}

/** Decodes any song the phone can play (MediaCodec) to [RATE] Hz stereo 16-bit in cacheDir/edit. Works in small blocks, so memory stays small; cancel by cancelling the coroutine. */
object PcmDecoder {
    const val RATE = 44100
    const val MAX_MINUTES = 15
    private const val BYTES_PER_SEC = RATE * 4L

    fun dir(ctx: Context) = File(ctx.cacheDir, "edit").apply { mkdirs() }
    /** Leftovers of an editing session that was cut short (run when the app starts). */
    fun sweep(ctx: Context) { File(ctx.cacheDir, "edit").listFiles().orEmpty().forEach { it.delete() } }

    suspend fun decode(ctx: Context, source: String, name: String, onProgress: (Int) -> Unit = {}): DecodeResult = withContext(Dispatchers.IO) {
        val out = File(dir(ctx), name.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(40).ifEmpty { "pcm" } + ".pcm")
        var extractor: MediaExtractor? = null; var dec: MediaCodec? = null
        var ok = false
        try {
            extractor = MediaExtractor().apply { setDataSource(ctx, Uri.parse(source), null) }
            val ex = extractor
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return@withContext DecodeResult.Unreadable
            val inFmt = ex.getTrackFormat(track); ex.selectTrack(track)
            val durationUs = if (inFmt.containsKey(MediaFormat.KEY_DURATION)) inFmt.getLong(MediaFormat.KEY_DURATION) else 0L
            if (durationUs > MAX_MINUTES * 60_000_000L) return@withContext DecodeResult.TooLong
            val need = (if (durationUs > 0) durationUs / 1_000_000 else 600) * BYTES_PER_SEC
            if (ctx.cacheDir.usableSpace < need * 6 / 5 + 50_000_000L) return@withContext DecodeResult.NoSpace
            val decoder = MediaCodec.createDecoderByType(inFmt.getString(MediaFormat.KEY_MIME)!!); dec = decoder
            decoder.configure(inFmt, null, null, 0); decoder.start()

            var resampler: LinearResampler? = null
            var channels = 2; var floatPcm = false; var rate = RATE
            val info = MediaCodec.BufferInfo()
            var written = 0L
            BufferedOutputStream(out.outputStream(), 1 shl 16).use { os ->
                val sink: (ShortArray, Int) -> Unit = { s, n ->
                    val b = ByteArray(n * 4)
                    for (i in 0 until n * 2) { b[i * 2] = s[i].toByte(); b[i * 2 + 1] = (s[i].toInt() shr 8).toByte() }
                    os.write(b); written += n
                }
                var inputDone = false; var outputDone = false
                while (!outputDone) {
                    coroutineContext.ensureActive()
                    if (!inputDone) {
                        val i = decoder.dequeueInputBuffer(10_000)
                        if (i >= 0) {
                            val b = decoder.getInputBuffer(i)!!
                            val n = ex.readSampleData(b, 0)
                            if (n < 0) { decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                            else { decoder.queueInputBuffer(i, 0, n, ex.sampleTime, 0); if (durationUs > 0) onProgress((ex.sampleTime * 100 / durationUs).toInt().coerceIn(0, 99)); ex.advance() }
                        }
                    }
                    val o = decoder.dequeueOutputBuffer(info, 10_000)
                    when {
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val f = decoder.outputFormat
                            floatPcm = f.containsKey(MediaFormat.KEY_PCM_ENCODING) && f.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                            channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1); rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            resampler = LinearResampler(rate, RATE)
                        }
                        o >= 0 -> {
                            if (resampler == null) { val f = decoder.outputFormat; channels = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1); rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); resampler = LinearResampler(rate, RATE) }
                            if (info.size > 0) {
                                val bb = decoder.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); bb.position(info.offset); bb.limit(info.offset + info.size)
                                val frames = info.size / (channels * if (floatPcm) 4 else 2)
                                val s = ShortArray(frames * 2)
                                if (floatPcm) { val fb = bb.asFloatBuffer(); for (i in 0 until frames) { s[i * 2] = (fb.get(i * channels) * 32767f).toInt().coerceIn(-32768, 32767).toShort(); s[i * 2 + 1] = (fb.get(i * channels + (if (channels > 1) 1 else 0)) * 32767f).toInt().coerceIn(-32768, 32767).toShort() } }
                                else { val sb = bb.asShortBuffer(); for (i in 0 until frames) { s[i * 2] = sb.get(i * channels); s[i * 2 + 1] = sb.get(i * channels + (if (channels > 1) 1 else 0)) } }
                                resampler!!.process(s, frames, sink)
                                if (written > MAX_MINUTES * 60L * RATE) return@withContext DecodeResult.TooLong
                            }
                            decoder.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                        }
                    }
                }
            }
            if (written < RATE / 10) return@withContext DecodeResult.Unreadable
            ok = true; onProgress(100)
            DecodeResult.Ready(FilePcm(out))
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w("edit", "decode failed: ${e.javaClass.simpleName}: ${e.message}")
            DecodeResult.Unreadable
        } finally {
            runCatching { dec?.stop() }; runCatching { dec?.release() }; runCatching { extractor?.release() }
            if (!ok) out.delete()
        }
    }
}
