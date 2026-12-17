package com.ohadsam.osmusic.library

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.ohadsam.osmusic.core.audio.CenterCut
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

/** How making a karaoke version ended. */
sealed interface KaraokeResult {
    data class Done(val file: File, val durationSec: Long, val keptEnergy: Double) : KaraokeResult
    /** The song is mono (or almost): both channels are the same, so a voice cannot be told from the music. */
    data object Mono : KaraokeResult
    data object Unreadable : KaraokeResult
    data class Failed(val why: String) : KaraokeResult
}

/**
 * Turns a song file into a karaoke version on the phone, with no network: decode (MediaCodec) -> turn the centred voice down ([CenterCut]) -> encode AAC into an .m4a (MediaCodec + MediaMuxer)
 * in the app's private "karaoke" folder. The whole song is streamed through small buffers, so a long song does not need much memory. Cancel by cancelling the coroutine (the half file is deleted).
 * Blocking work: it switches to the IO dispatcher itself.
 */
object KaraokeMaker {
    private const val BITRATE = 160_000
    private const val EARLY_MONO_CHECK_SEC = 15

    fun dir(ctx: Context) = File(ctx.filesDir, "karaoke").apply { mkdirs() }
    fun isKaraokeFile(ctx: Context, uri: String?) = uri != null && Uri.parse(uri).path?.startsWith(dir(ctx).path) == true

    /** Removes karaoke files that no song in the library uses any more (run once when the app starts, never during an undo window). */
    fun sweep(ctx: Context, usedUris: Set<String>) {
        val used = usedUris.mapNotNull { runCatching { Uri.parse(it).path }.getOrNull() }.toSet()
        dir(ctx).listFiles().orEmpty().forEach { f -> if (f.path !in used) f.delete() }
    }

    suspend fun make(ctx: Context, source: String, name: String, strength: Float = 1f, onProgress: (Int) -> Unit = {}): KaraokeResult = withContext(Dispatchers.IO) {
        val out = File(dir(ctx), name.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(40).ifEmpty { "song" } + ".m4a")
        val tmp = File(out.path + ".part")
        var extractor: MediaExtractor? = null; var dec: MediaCodec? = null; var enc: MediaCodec? = null; var mux: MediaMuxer? = null
        var ok = false
        try {
            extractor = MediaExtractor().apply { setDataSource(ctx, Uri.parse(source), null) }
            val ex = extractor
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return@withContext KaraokeResult.Unreadable
            val inFmt = ex.getTrackFormat(track); ex.selectTrack(track)
            if (inFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT) && inFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) < 2) return@withContext KaraokeResult.Mono
            val durationUs = if (inFmt.containsKey(MediaFormat.KEY_DURATION)) inFmt.getLong(MediaFormat.KEY_DURATION) else 0L
            val decoder = MediaCodec.createDecoderByType(inFmt.getString(MediaFormat.KEY_MIME)!!); dec = decoder
            decoder.configure(inFmt, null, null, 0); decoder.start()

            var cut: CenterCut? = null
            var rate = 0; var channels = 2; var floatPcm = false
            var muxTrack = -1; var muxStarted = false; var samplesOut = 0L
            val info = MediaCodec.BufferInfo(); val encInfo = MediaCodec.BufferInfo()
            var encoder: MediaCodec? = null; var muxer: MediaMuxer? = null
            var framesSeen = 0L; var monoChecked = false

            fun drainEncoder() {
                val e = encoder ?: return; val m = muxer ?: return
                while (true) {
                    val i = e.dequeueOutputBuffer(encInfo, 0)
                    when {
                        i == MediaCodec.INFO_TRY_AGAIN_LATER -> return
                        i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { muxTrack = m.addTrack(e.outputFormat); m.start(); muxStarted = true }
                        i >= 0 -> {
                            val b = e.getOutputBuffer(i)!!
                            if (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && encInfo.size > 0 && muxStarted) { b.position(encInfo.offset); b.limit(encInfo.offset + encInfo.size); m.writeSampleData(muxTrack, b, encInfo) }
                            e.releaseOutputBuffer(i, false)
                            if (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                        }
                    }
                }
            }
            fun feedEncoder(bytes: ByteArray, len: Int) {
                val e = encoder ?: return
                var off = 0
                while (off < len) {
                    val i = e.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = e.getInputBuffer(i)!!; b.clear()
                        val k = (minOf(b.remaining(), len - off) / 4) * 4
                        b.put(bytes, off, k); e.queueInputBuffer(i, 0, k, samplesOut * 1_000_000L / rate, 0)
                        samplesOut += k / 4; off += k
                    }
                    drainEncoder()
                }
            }
            val sink: (FloatArray, FloatArray, Int) -> Unit = { l, r, n ->
                val bytes = ByteArray(n * 4)
                for (i in 0 until n) {
                    val a = (l[i] * 32767f).toInt().coerceIn(-32768, 32767); val b = (r[i] * 32767f).toInt().coerceIn(-32768, 32767)
                    bytes[i * 4] = a.toByte(); bytes[i * 4 + 1] = (a shr 8).toByte(); bytes[i * 4 + 2] = b.toByte(); bytes[i * 4 + 3] = (b shr 8).toByte()
                }
                feedEncoder(bytes, bytes.size)
            }
            fun startOutput(r: Int, ch: Int, fp: Boolean) {
                rate = r; channels = ch; floatPcm = fp
                cut = CenterCut(r, strength)
                val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, r, 2).apply {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_BIT_RATE, BITRATE); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
                }
                encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also { it.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); it.start() }
                enc = encoder
                muxer = MediaMuxer(tmp.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); mux = muxer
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
                        val enc16 = if (f.containsKey(MediaFormat.KEY_PCM_ENCODING)) f.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                        val ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        if (ch < 2) return@withContext KaraokeResult.Mono
                        if (encoder == null) startOutput(f.getInteger(MediaFormat.KEY_SAMPLE_RATE), ch, enc16 == AudioFormat.ENCODING_PCM_FLOAT) else { channels = ch; floatPcm = enc16 == AudioFormat.ENCODING_PCM_FLOAT }
                    }
                    o >= 0 -> {
                        if (encoder == null) { val f = decoder.outputFormat; startOutput(f.getInteger(MediaFormat.KEY_SAMPLE_RATE), f.getInteger(MediaFormat.KEY_CHANNEL_COUNT), false) }
                        if (info.size > 0) {
                            val bb = decoder.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); bb.position(info.offset); bb.limit(info.offset + info.size)
                            val frames = info.size / (channels * if (floatPcm) 4 else 2)
                            val l = FloatArray(frames); val r = FloatArray(frames)
                            if (floatPcm) { val fb = bb.asFloatBuffer(); for (i in 0 until frames) { l[i] = fb.get(i * channels); r[i] = fb.get(i * channels + 1) } }
                            else { val sb = bb.asShortBuffer(); for (i in 0 until frames) { l[i] = sb.get(i * channels) / 32768f; r[i] = sb.get(i * channels + 1) / 32768f } }
                            cut!!.process(l, r, frames, sink)
                            framesSeen += frames
                            if (!monoChecked && framesSeen > EARLY_MONO_CHECK_SEC.toLong() * rate) { monoChecked = true; if (cut!!.isNearlyMono) return@withContext KaraokeResult.Mono }
                        }
                        decoder.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                }
            }
            val c = cut ?: return@withContext KaraokeResult.Unreadable
            c.flush(sink)
            if (c.isNearlyMono) return@withContext KaraokeResult.Mono
            // end of stream for the encoder, then wait until it says it has finished
            val e = encoder!!
            var sent = false
            while (!sent) { val i = e.dequeueInputBuffer(10_000); if (i >= 0) { e.queueInputBuffer(i, 0, 0, samplesOut * 1_000_000L / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM); sent = true } else drainEncoder() }
            var guard = 0
            while (guard++ < 2000) {
                val i = e.dequeueOutputBuffer(encInfo, 10_000)
                if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { muxTrack = muxer!!.addTrack(e.outputFormat); muxer!!.start(); muxStarted = true }
                else if (i >= 0) {
                    val b = e.getOutputBuffer(i)!!
                    if (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && encInfo.size > 0 && muxStarted) { b.position(encInfo.offset); b.limit(encInfo.offset + encInfo.size); muxer!!.writeSampleData(muxTrack, b, encInfo) }
                    e.releaseOutputBuffer(i, false)
                    if (encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
            muxer!!.stop(); muxStarted = false
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) return@withContext KaraokeResult.Failed("rename")
            ok = true
            onProgress(100)
            KaraokeResult.Done(out, samplesOut / rate, c.keptEnergy)
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w("karaoke", "failed: ${e.javaClass.simpleName}: ${e.message}")
            KaraokeResult.Failed(e.javaClass.simpleName)
        } finally {
            runCatching { dec?.stop() }; runCatching { dec?.release() }
            runCatching { enc?.stop() }; runCatching { enc?.release() }
            runCatching { mux?.release() }; runCatching { extractor?.release() }
            if (!ok) tmp.delete()
        }
    }
}
