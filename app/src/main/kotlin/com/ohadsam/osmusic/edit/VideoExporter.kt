package com.ohadsam.osmusic.edit

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.ohadsam.osmusic.core.video.StreamSig
import com.ohadsam.osmusic.core.video.VideoAudio
import com.ohadsam.osmusic.core.video.VideoClip
import com.ohadsam.osmusic.core.video.VideoPlan
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext

/** How a film export ended. */
sealed interface VideoResult {
    data class Done(val file: File, val inGallery: Boolean = false) : VideoResult
    /** The films differ (size, turn or sound format), so they cannot be copied into one file. */
    data object NotJoinable : VideoResult
    data object Failed : VideoResult
    data object Cancelled : VideoResult
}

/**
 * Cuts and joins films WITHOUT re-encoding: the picture (and the kept sound) is copied sample by sample into a new .mp4 with MediaMuxer, so it is fast and loses no
 * quality. The price: a cut can only start at a key picture (the one at or just before the chosen start; usually within a second or two). Replacing the sound with a song
 * uses the song rendered by [EditExporter] (AAC), copied next to the picture.
 */
object VideoExporter {
    fun dir(ctx: Context) = File(ctx.filesDir, "videos").apply { mkdirs() }
    private const val BUFFER = 2 * 1024 * 1024

    /** Length, size and turn of a film, or null when it cannot be read. */
    data class Info(val durationUs: Long, val width: Int, val height: Int)
    suspend fun info(ctx: Context, uri: String): Info? = withContext(Dispatchers.IO) {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, Uri.parse(uri))
            val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: return@withContext null
            Info(d * 1000, r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0, r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0)
        } catch (e: Exception) { AppLog.w("video", "cannot read film: ${e.javaClass.simpleName}"); null } finally { runCatching { r.release() } }
    }

    /** A small picture of the film at [us] (for the start and end of a clip), or null. */
    suspend fun frame(ctx: Context, uri: String, us: Long, width: Int = 320): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, Uri.parse(uri))
            val b = r.getFrameAtTime(us, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@withContext null
            if (b.width <= width) b else android.graphics.Bitmap.createScaledBitmap(b, width, (b.height * width.toFloat() / b.width).toInt().coerceAtLeast(1), true).also { if (it !== b) b.recycle() }
        } catch (e: Exception) { null } finally { runCatching { r.release() } }
    }

    private class Opened(val ex: MediaExtractor, val video: Int, val audio: Int, val sig: StreamSig)

    private fun open(ctx: Context, source: String): Opened? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(ctx, Uri.parse(source), null)
            var v = -1; var a = -1
            for (i in 0 until ex.trackCount) { val m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty(); if (v < 0 && m.startsWith("video/")) v = i else if (a < 0 && m.startsWith("audio/")) a = i }
            if (v < 0) { ex.release(); return null }
            val vf = ex.getTrackFormat(v); val af = if (a >= 0) ex.getTrackFormat(a) else null
            val sig = StreamSig(vf.getString(MediaFormat.KEY_MIME).orEmpty(), vf.int(MediaFormat.KEY_WIDTH), vf.int(MediaFormat.KEY_HEIGHT), vf.int(MediaFormat.KEY_ROTATION),
                af?.getString(MediaFormat.KEY_MIME), af?.int(MediaFormat.KEY_SAMPLE_RATE) ?: 0, af?.int(MediaFormat.KEY_CHANNEL_COUNT) ?: 0)
            return Opened(ex, v, a, sig)
        } catch (e: Exception) { runCatching { ex.release() }; return null }
    }
    private fun MediaFormat.int(k: String) = if (containsKey(k)) getInteger(k) else 0

    /** The time of the key picture a cut that starts at [us] really starts at (the last one at or before it). */
    private fun keyframeAt(ex: MediaExtractor, track: Int, us: Long): Long {
        ex.selectTrack(track); ex.seekTo(us, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val t = ex.sampleTime; ex.unselectTrack(track)
        return if (t < 0) us else t
    }

    /**
     * Copies samples of [track] of [ex] that lie in [from, to) into [mux] as [outTrack], shifted so [from] lands on [shift]. Returns the time of the first sample copied
     * (for video: the key picture the cut really starts at), or -1 when nothing was copied.
     */
    private fun copy(ex: MediaExtractor, track: Int, mux: MediaMuxer, outTrack: Int, from: Long, to: Long, shift: Long, buf: ByteBuffer, stop: () -> Boolean, onTime: (Long) -> Unit = {}): Long {
        ex.selectTrack(track)
        ex.seekTo(from, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val info = MediaCodec.BufferInfo(); var first = -1L
        while (!stop()) {
            val size = ex.readSampleData(buf, 0); if (size < 0) break
            val t = ex.sampleTime; if (t < 0 || t >= to) break
            if (t < from) { ex.advance(); continue }
            if (first < 0) first = t
            info.set(0, size, t - from + shift, if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
            if (info.presentationTimeUs >= 0) mux.writeSampleData(outTrack, buf, info)
            onTime(t); ex.advance()
        }
        ex.unselectTrack(track)
        return first
    }

    /** The new film, or why not. [music] is an AAC file already rendered to the film's length (null unless the plan says music). [onProgress] gets 0..100. */
    suspend fun export(ctx: Context, plan: VideoPlan, music: File?, name: String, onProgress: (Int) -> Unit = {}): VideoResult = withContext(Dispatchers.IO) {
        val job = coroutineContext[Job]
        val stop = { job?.isActive == false }
        val out = File(dir(ctx), name.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(48).ifEmpty { "film" } + ".mp4")
        val tmp = File(out.path + ".part")
        var mux: MediaMuxer? = null; val opened = ArrayList<Opened>(); var musicEx: MediaExtractor? = null
        var ok = false
        try {
            if (!plan.canExport) return@withContext VideoResult.Failed
            val keep = plan.audio == VideoAudio.KEEP
            for (c in plan.clips) opened += open(ctx, c.source) ?: return@withContext VideoResult.Failed
            val first = opened[0]
            if (opened.any { !first.sig.joinableWith(it.sig, keep) }) return@withContext VideoResult.NotJoinable
            val m = MediaMuxer(tmp.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); mux = m
            m.setOrientationHint(first.sig.rotation)
            val vOut = m.addTrack(first.ex.getTrackFormat(first.video))
            val aOut = when {
                keep && first.audio >= 0 -> m.addTrack(first.ex.getTrackFormat(first.audio))
                plan.audio == VideoAudio.MUSIC && music != null -> {
                    val me = MediaExtractor().apply { setDataSource(music.path) }; musicEx = me
                    val ti = (0 until me.trackCount).firstOrNull { me.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") } ?: return@withContext VideoResult.Failed
                    m.addTrack(me.getTrackFormat(ti))
                }
                else -> -1
            }
            m.start()
            val buf = ByteBuffer.allocate(BUFFER)
            val total = plan.totalUs.coerceAtLeast(1)
            var shift = 0L
            for ((i, c) in plan.clips.withIndex()) {
                val o = opened[i]
                // a cut can only start at a key picture: find it first, then picture and sound both start there so they stay together
                val k = keyframeAt(o.ex, o.video, c.inUs)
                val before = shift
                copy(o.ex, o.video, m, vOut, k, c.outUs, shift, buf, stop) { t -> onProgress(((before + (t - k)) * 100 / total).toInt().coerceIn(0, 99)) }
                if (stop()) return@withContext VideoResult.Cancelled
                if (keep && aOut >= 0 && o.audio >= 0) copy(o.ex, o.audio, m, aOut, k, c.outUs, shift, buf, stop)
                shift += (c.outUs - k).coerceAtLeast(0)
            }
            musicEx?.let { me ->
                val ti = (0 until me.trackCount).first { me.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/") }
                copy(me, ti, m, aOut, 0, shift.coerceAtLeast(1), 0, buf, stop)
            }
            if (stop()) return@withContext VideoResult.Cancelled
            m.stop()
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) return@withContext VideoResult.Failed
            ok = true; onProgress(100)
            VideoResult.Done(out)
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLog.w("video", "export failed: ${e.javaClass.simpleName}: ${e.message}")
            VideoResult.Failed
        } finally {
            opened.forEach { runCatching { it.ex.release() } }; runCatching { musicEx?.release() }; runCatching { mux?.release() }
            if (!ok) tmp.delete()
        }
    }

    /** Puts a copy of the finished film in the phone's Movies folder (the gallery shows it). Android 10 and later; older phones keep it in the app and share it. Returns true when saved. */
    suspend fun saveToGallery(ctx: Context, file: File): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 29) return@withContext false
        try {
            val v = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name); put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/SoundLikeIt"); put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v) ?: return@withContext false
            ctx.contentResolver.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) } } ?: return@withContext false
            ctx.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            true
        } catch (e: Exception) { AppLog.w("video", "gallery save failed: ${e.javaClass.simpleName}"); false }
    }

    /** Removes finished films that are older than a week (they were already copied to the gallery or shared). */
    fun sweep(ctx: Context) { val limit = System.currentTimeMillis() - 7 * 86_400_000L; dir(ctx).listFiles().orEmpty().forEach { if (it.lastModified() < limit || it.name.endsWith(".part")) it.delete() } }
}
