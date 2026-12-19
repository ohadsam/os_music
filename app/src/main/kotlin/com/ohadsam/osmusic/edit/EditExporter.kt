package com.ohadsam.osmusic.edit

import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.ohadsam.osmusic.core.audio.EditPlan
import com.ohadsam.osmusic.core.audio.EditRenderer
import com.ohadsam.osmusic.core.audio.PcmSource
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

/** Writes a finished [EditPlan] as a new .m4a (AAC 160 kbps) in the app's private "edits" folder. The original song is never touched. */
object EditExporter {
    private const val BITRATE = 160_000

    fun dir(ctx: Context) = File(ctx.filesDir, "edits").apply { mkdirs() }
    fun isEditFile(ctx: Context, uri: String?) = uri != null && Uri.parse(uri).path?.startsWith(dir(ctx).path) == true

    /** Removes edited files that no song in the library uses any more (run once at app start). */
    fun sweep(ctx: Context, usedUris: Set<String>) {
        val used = usedUris.mapNotNull { runCatching { Uri.parse(it).path }.getOrNull() }.toSet()
        dir(ctx).listFiles().orEmpty().forEach { f -> if (f.path !in used) f.delete() }
    }

    /** The saved file, or null when it did not work or was cancelled (the half file is deleted). [onProgress] gets 0..100. */
    suspend fun export(ctx: Context, plan: EditPlan, sources: List<PcmSource>, name: String, onProgress: (Int) -> Unit = {}): File? =
        exportRender(ctx, plan.frames, name, onProgress) { stop, sink -> EditRenderer.render(plan, sources, 0, stop, sink) }

    /** Exports anything that renders blocks (a plan, a multi-track mix): [render] gets a stop check and the block sink. */
    suspend fun exportRender(ctx: Context, totalFrames: Long, name: String, onProgress: (Int) -> Unit = {}, render: ((() -> Boolean), (ShortArray, Int) -> Unit) -> Unit): File? = withContext(Dispatchers.IO) {
        val job = coroutineContext[Job]
        val out = File(dir(ctx), name.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(48).ifEmpty { "edit" } + ".m4a")
        val tmp = File(out.path + ".part")
        var enc: MediaCodec? = null; var mux: MediaMuxer? = null
        var ok = false
        try {
            val rate = PcmDecoder.RATE
            val f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 2).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC); setInteger(MediaFormat.KEY_BIT_RATE, BITRATE); setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024)
            }
            val e = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).also { it.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); it.start() }; enc = e
            val m = MediaMuxer(tmp.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); mux = m
            val info = MediaCodec.BufferInfo()
            var track = -1; var started = false; var framesIn = 0L
            fun drain(wait: Long): Boolean { // true when the end of the stream came out
                while (true) {
                    val i = e.dequeueOutputBuffer(info, wait)
                    when {
                        i == MediaCodec.INFO_TRY_AGAIN_LATER -> return false
                        i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { track = m.addTrack(e.outputFormat); m.start(); started = true }
                        i >= 0 -> {
                            val b = e.getOutputBuffer(i)!!
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0 && started) { b.position(info.offset); b.limit(info.offset + info.size); m.writeSampleData(track, b, info) }
                            e.releaseOutputBuffer(i, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                        }
                    }
                }
            }
            val total = totalFrames.coerceAtLeast(1)
            render({ job?.isActive == false }) { s, n ->
                val bytes = ByteArray(n * 4)
                for (i in 0 until n * 2) { bytes[i * 2] = s[i].toByte(); bytes[i * 2 + 1] = (s[i].toInt() shr 8).toByte() }
                var off = 0
                while (off < bytes.size) {
                    val i = e.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = e.getInputBuffer(i)!!; b.clear()
                        val k = (minOf(b.remaining(), bytes.size - off) / 4) * 4
                        b.put(bytes, off, k); e.queueInputBuffer(i, 0, k, framesIn * 1_000_000L / rate, 0)
                        framesIn += k / 4; off += k
                    }
                    drain(0)
                }
                onProgress((framesIn * 100 / total).toInt().coerceIn(0, 99))
            }
            if (job?.isActive == false) return@withContext null
            var sent = false
            while (!sent) { val i = e.dequeueInputBuffer(10_000); if (i >= 0) { e.queueInputBuffer(i, 0, 0, framesIn * 1_000_000L / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM); sent = true } else drain(0) }
            var guard = 0
            while (guard++ < 2000 && !drain(10_000)) { /* wait for the encoder to finish */ }
            if (!started) return@withContext null
            m.stop()
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) return@withContext null
            ok = true; onProgress(100)
            out
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w("edit", "export failed: ${e.javaClass.simpleName}: ${e.message}")
            null
        } finally {
            runCatching { enc?.stop() }; runCatching { enc?.release() }; runCatching { mux?.release() }
            if (!ok) tmp.delete()
        }
    }
}
