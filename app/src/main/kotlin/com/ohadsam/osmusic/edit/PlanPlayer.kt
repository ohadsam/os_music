package com.ohadsam.osmusic.edit

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.ohadsam.osmusic.core.audio.EditPlan
import com.ohadsam.osmusic.core.audio.EditRenderer
import com.ohadsam.osmusic.core.audio.PcmSource

/**
 * Plays what an [EditPlan] will sound like (preview), straight from the editor's temporary files: no export needed. One thread renders blocks into an [AudioTrack];
 * [position] is the output frame being heard now. Stopping is immediate and always releases the audio resources.
 */
class PlanPlayer(private val rate: Int = PcmDecoder.RATE) {
    @Volatile private var stopFlag = false
    @Volatile private var thread: Thread? = null
    @Volatile private var track: AudioTrack? = null
    @Volatile private var base = 0L
    val playing: Boolean get() = thread != null

    /** The frame being heard now (the start frame when nothing plays). */
    val position: Long get() = base + (runCatching { track?.playbackHeadPosition?.toLong() }.getOrNull() ?: 0L)

    fun play(plan: EditPlan, sources: List<PcmSource>, from: Long, until: Long = Long.MAX_VALUE, onEnd: (Long) -> Unit) =
        playRender(plan.frames, from, until, { f, stop, sink -> EditRenderer.render(plan, sources, f, stop, sink) }, onEnd)

    /** Plays anything that can render blocks from a position (an edit plan, a multi-track mix): [render] gets the start frame, a stop check and the block sink. */
    fun playRender(totalFrames: Long, from: Long, until: Long = Long.MAX_VALUE, render: (Long, () -> Boolean, (ShortArray, Int) -> Unit) -> Unit, onEnd: (Long) -> Unit) {
        stop()
        stopFlag = false; base = from.coerceIn(0, totalFrames)
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(8192)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setBufferSizeInBytes(min * 4).setTransferMode(AudioTrack.MODE_STREAM).build()
        track = t
        val start = base
        val th = Thread({
            var sent = 0L
            try {
                t.play()
                render(start, { stopFlag || start + sent >= until }) { b, n ->
                    val take = minOf(n.toLong(), (until - start - sent).coerceAtLeast(0)).toInt()
                    if (take > 0) { t.write(b, 0, take * 2); sent += take }
                }
                // let what was written finish sounding
                var guard = 0
                while (!stopFlag && t.playbackHeadPosition < sent && guard++ < 400) Thread.sleep(15)
            } catch (_: Exception) {
            } finally {
                val end = base + (runCatching { t.playbackHeadPosition.toLong() }.getOrNull() ?: 0L)
                runCatching { t.stop() }; runCatching { t.release() }
                if (track === t) { track = null; thread = null } // only if a newer preview has not started meanwhile
                if (!stopFlag) onEnd(end.coerceAtMost(totalFrames)) else onEnd(-1)
            }
        }, "plan-player")
        thread = th; th.start()
    }

    /** Stops now and returns where it was. */
    fun stop(): Long {
        val at = position
        stopFlag = true
        thread?.let { runCatching { it.join(500) } }
        thread = null
        return at
    }
}
