package com.ohadsam.osmusic.core.audio

import kotlin.math.abs
import kotlin.math.pow

/**
 * A stretch [from, to) of source number [src] (whole source is [srcLen] frames long) placed on the timeline at frame [at], [gainDb] louder or quieter, with fades at both ends.
 * Moving it never changes which part of the source it plays; trimming does.
 */
data class Clip(val id: Int, val src: Int, val srcLen: Long, val from: Long, val to: Long, val at: Long, val gainDb: Float = 0f, val fadeIn: Long = 0, val fadeOut: Long = 0) {
    val frames: Long get() = to - from
    val end: Long get() = at + frames
}

/** One lane of the timeline: its clips (may touch but a person usually keeps them apart), a volume, and mute / solo. */
data class Track(val id: Int, val name: String, val clips: List<Clip> = emptyList(), val gainDb: Float = 0f, val mute: Boolean = false, val solo: Boolean = false)

/**
 * A multi-track mix as plain immutable data: lanes of clips from different songs, each lane and clip with its own volume. Every change returns a new value (undo = keep the old one,
 * see [History]). Positions are frames at the editor's sample rate.
 */
data class MultiTrack(val tracks: List<Track> = emptyList(), val nextId: Int = 1, val masterDb: Float = 0f) {
    val frames: Long get() = tracks.maxOfOrNull { t -> t.clips.maxOfOrNull { it.end } ?: 0L } ?: 0L
    val clips: List<Clip> get() = tracks.flatMap { it.clips }
    fun clip(id: Int): Clip? = clips.firstOrNull { it.id == id }
    fun trackOf(clipId: Int): Track? = tracks.firstOrNull { t -> t.clips.any { it.id == clipId } }
    fun track(id: Int): Track? = tracks.firstOrNull { it.id == id }

    /** Tracks that are heard: when any track is on solo only those, otherwise all that are not muted. */
    fun audible(): List<Track> { val solo = tracks.filter { it.solo }; return if (solo.isNotEmpty()) solo else tracks.filter { !it.mute } }

    fun addTrack(name: String): Pair<MultiTrack, Int> = copy(tracks = tracks + Track(nextId, name), nextId = nextId + 1) to nextId
    fun removeTrack(id: Int) = copy(tracks = tracks.filter { it.id != id })
    private fun mapTrack(id: Int, f: (Track) -> Track) = copy(tracks = tracks.map { if (it.id == id) f(it) else it })
    fun renameTrack(id: Int, name: String) = mapTrack(id) { it.copy(name = name) }
    fun setTrackGain(id: Int, db: Float) = mapTrack(id) { it.copy(gainDb = db.coerceIn(-24f, 12f)) }
    fun setMute(id: Int, on: Boolean) = mapTrack(id) { it.copy(mute = on) }
    fun setSolo(id: Int, on: Boolean) = mapTrack(id) { it.copy(solo = on) }
    fun setMaster(db: Float) = copy(masterDb = db.coerceIn(-24f, 12f))

    /** Puts the whole of a source on a track at [at]; returns the new mix and the clip's id. */
    fun addClip(trackId: Int, src: Int, srcLen: Long, at: Long, gainDb: Float = 0f): Pair<MultiTrack, Int> {
        if (track(trackId) == null || srcLen <= 0) return this to -1
        val c = Clip(nextId, src, srcLen, 0, srcLen, at.coerceAtLeast(0), gainDb)
        return mapTrack(trackId) { it.copy(clips = it.clips + c) }.copy(nextId = nextId + 1) to c.id
    }
    private fun mapClip(id: Int, f: (Clip) -> Clip) = copy(tracks = tracks.map { t -> if (t.clips.any { it.id == id }) t.copy(clips = t.clips.map { if (it.id == id) f(it) else it }) else t })
    fun removeClip(id: Int) = copy(tracks = tracks.map { t -> t.copy(clips = t.clips.filter { it.id != id }) })
    fun setClipGain(id: Int, db: Float) = mapClip(id) { it.copy(gainDb = db.coerceIn(-24f, 12f)) }
    fun setClipFades(id: Int, inF: Long, outF: Long) = mapClip(id) { val h = it.frames / 2; it.copy(fadeIn = inF.coerceIn(0, h), fadeOut = outF.coerceIn(0, h)) }

    /** Moves a clip so it starts at [at] (not before 0), optionally onto another track. */
    fun moveClip(id: Int, at: Long, toTrack: Int? = null): MultiTrack {
        val c = clip(id) ?: return this
        val moved = c.copy(at = at.coerceAtLeast(0))
        val from = trackOf(id) ?: return this
        val dest = toTrack?.takeIf { track(it) != null } ?: from.id
        return copy(tracks = tracks.map { t ->
            when {
                t.id == from.id && t.id == dest -> t.copy(clips = t.clips.map { if (it.id == id) moved else it })
                t.id == from.id -> t.copy(clips = t.clips.filter { it.id != id })
                t.id == dest -> t.copy(clips = t.clips + moved)
                else -> t
            }
        })
    }

    /** Cuts the start of a clip off (or gives it back, down to the start of the source): the rest keeps sounding at the same place on the timeline. */
    fun trimStart(id: Int, newStart: Long): MultiTrack {
        val c = clip(id) ?: return this
        val s = newStart.coerceIn(c.at - c.from, c.end - MIN)           // cannot give back more than the source has
        val d = s - c.at
        return mapClip(id) { it.copy(from = it.from + d, at = s, fadeIn = it.fadeIn.coerceAtMost((it.frames - d) / 2)) }
    }
    /** Cuts the end of a clip off (or gives it back, up to the end of the source). */
    fun trimEnd(id: Int, newEnd: Long): MultiTrack {
        val c = clip(id) ?: return this
        val e = newEnd.coerceIn(c.at + MIN, c.at + (c.srcLen - c.from))
        return mapClip(id) { it.copy(to = it.from + (e - it.at), fadeOut = it.fadeOut.coerceAtMost((e - it.at) / 2)) }
    }
    /** Splits a clip in two at timeline frame [atFrame] (both parts stay where they are). Returns null when [atFrame] is not inside the clip. */
    fun splitClip(id: Int, atFrame: Long): MultiTrack? {
        val c = clip(id) ?: return null
        if (atFrame <= c.at + MIN / 2 || atFrame >= c.end - MIN / 2) return null
        val cut = c.from + (atFrame - c.at)
        val a = c.copy(to = cut, fadeOut = 0); val b = c.copy(id = nextId, from = cut, at = atFrame, fadeIn = 0)
        return copy(tracks = tracks.map { t -> if (t.id == trackOf(id)?.id) t.copy(clips = t.clips.flatMap { if (it.id == id) listOf(a, b) else listOf(it) }) else t }, nextId = nextId + 1)
    }
    /** A copy of a clip right after the original on the same track. */
    fun duplicateClip(id: Int): MultiTrack {
        val c = clip(id) ?: return this
        return mapTrack(trackOf(id)!!.id) { it.copy(clips = it.clips + c.copy(id = nextId, at = c.end)) }.copy(nextId = nextId + 1)
    }

    /** Where a dragged edge or start should land: on one of [targets] when closer than [within] frames, otherwise [raw] rounded to a twentieth of a second. */
    fun snap(raw: Long, targets: List<Long>, within: Long, rate: Int = EditRenderer.PcmRate): Long {
        val near = targets.minByOrNull { abs(it - raw) }
        return if (near != null && abs(near - raw) <= within) near else (raw / (rate / 20)) * (rate / 20)
    }
    /** The timeline positions worth snapping to: 0, every clip's start and end (except the clip being moved), and [extra] such as the playhead. */
    fun snapTargets(exceptClip: Int, extra: List<Long>): List<Long> = listOf(0L) + clips.filter { it.id != exceptClip }.flatMap { listOf(it.at, it.end) } + extra

    companion object { const val MIN = 2205L } // a clip is never shorter than 50 ms
}

/** Plays a [MultiTrack] into 16-bit stereo blocks (preview and export): every audible lane mixed, clip and lane volumes, clip fades, master volume, soft limiter. */
object MixRenderer {
    private fun lin(db: Float) = 10.0.pow(db / 20.0).toFloat()

    fun render(mt: MultiTrack, sources: List<PcmSource>, from: Long = 0, stop: () -> Boolean = { false }, sink: (ShortArray, Int) -> Unit) {
        val total = mt.frames
        val mix = FloatArray(EditRenderer.BLOCK * 2); val tmp = ShortArray(EditRenderer.BLOCK * 2); val out = ShortArray(EditRenderer.BLOCK * 2)
        val master = lin(mt.masterDb)
        val lanes = mt.audible()
        var pos = from.coerceIn(0, total)
        while (pos < total) {
            if (stop()) return
            val n = minOf(EditRenderer.BLOCK.toLong(), total - pos).toInt()
            java.util.Arrays.fill(mix, 0, n * 2, 0f)
            for (t in lanes) {
                val tg = lin(t.gainDb)
                for (c in t.clips) {
                    val a = maxOf(pos, c.at); val b = minOf(pos + n, c.end)
                    if (b <= a) continue
                    val src = sources.getOrNull(c.src) ?: continue
                    val got = src.read(c.from + (a - c.at), tmp, (b - a).toInt())
                    val g = tg * lin(c.gainDb); val o = (a - pos).toInt()
                    for (i in 0 until got) {
                        var gi = g; val rel = a + i - c.at; val left = c.end - (a + i)
                        if (c.fadeIn > 0 && rel < c.fadeIn) gi *= rel.toFloat() / c.fadeIn
                        if (c.fadeOut > 0 && left <= c.fadeOut) gi *= (left - 1).coerceAtLeast(0).toFloat() / c.fadeOut
                        mix[(o + i) * 2] += tmp[i * 2] / 32768f * gi; mix[(o + i) * 2 + 1] += tmp[i * 2 + 1] / 32768f * gi
                    }
                }
            }
            for (i in 0 until n * 2) out[i] = (EditRenderer.limit(mix[i] * master) * 32768f).toInt().coerceIn(-32768, 32767).toShort()
            sink(out, n)
            pos += n
        }
    }

    /** The master volume (dB) that brings the loudest moment of the mix to -1 dBFS (0 when silent). */
    fun normalizeDb(mt: MultiTrack, sources: List<PcmSource>): Float {
        var m = 0
        render(mt.setMaster(0f), sources) { b, n -> for (i in 0 until n * 2) m = maxOf(m, abs(b[i].toInt())) }
        val p = m / 32768f; if (p < 1e-4f) return 0f
        return (20 * kotlin.math.log10(0.891f / p)).coerceIn(-24f, 12f)
    }
}
