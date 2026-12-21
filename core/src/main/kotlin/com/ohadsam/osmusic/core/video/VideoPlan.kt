package com.ohadsam.osmusic.core.video

/** What happens to the sound of the film. */
enum class VideoAudio { KEEP, MUTE, MUSIC }

/** A stretch [inUs, outUs) of one film ([source] is its address), all times in microseconds. The film itself is never touched. */
data class VideoClip(val source: String, val durationUs: Long, val inUs: Long = 0, val outUs: Long = durationUs) {
    val lengthUs: Long get() = outUs - inUs
    /** The same film with new ends, kept inside the film and at least [VideoPlan.MIN_US] long (the end that was not moved gives way last). */
    fun trimmed(newIn: Long, newOut: Long): VideoClip {
        var i = newIn.coerceIn(0, durationUs); var o = newOut.coerceIn(0, durationUs)
        if (o - i < VideoPlan.MIN_US) { if (newIn != inUs) i = (o - VideoPlan.MIN_US).coerceAtLeast(0) else o = (i + VideoPlan.MIN_US).coerceAtMost(durationUs) }
        return copy(inUs = i, outUs = maxOf(o, i))
    }
}

/**
 * A film made of clips joined one after another (no re-encoding: the clips are copied, so it is fast and loses no quality), with the sound kept, muted or replaced by
 * a song of the library ([musicSong], [musicGainDb], looped or cut to the length of the film, fading out at the end). Every change returns a new plan, so undo is keeping the old one.
 */
data class VideoPlan(val clips: List<VideoClip> = emptyList(), val audio: VideoAudio = VideoAudio.KEEP, val musicSong: String = "", val musicGainDb: Float = 0f) {
    val totalUs: Long get() = clips.sumOf { it.lengthUs }
    val canExport: Boolean get() = clips.isNotEmpty() && totalUs >= MIN_US && (audio != VideoAudio.MUSIC || musicSong.isNotEmpty())

    fun add(c: VideoClip): VideoPlan = if (clips.size >= MAX_CLIPS || c.durationUs < MIN_US) this else copy(clips = clips + c)
    fun remove(i: Int): VideoPlan = if (i in clips.indices) copy(clips = clips.filterIndexed { k, _ -> k != i }) else this
    fun with(i: Int, c: VideoClip): VideoPlan = if (i in clips.indices) copy(clips = clips.mapIndexed { k, x -> if (k == i) c else x }) else this
    fun trim(i: Int, newIn: Long, newOut: Long): VideoPlan = clips.getOrNull(i)?.let { with(i, it.trimmed(newIn, newOut)) } ?: this
    /** Moves clip [i] by [delta] places (-1 earlier, +1 later). */
    fun move(i: Int, delta: Int): VideoPlan {
        val j = i + delta
        if (i !in clips.indices || j !in clips.indices) return this
        val l = clips.toMutableList(); val c = l.removeAt(i); l.add(j, c); return copy(clips = l)
    }
    fun withAudio(mode: VideoAudio, song: String = musicSong, gainDb: Float = musicGainDb): VideoPlan = copy(audio = mode, musicSong = song, musicGainDb = gainDb.coerceIn(-24f, 12f))

    companion object { const val MIN_US = 500_000L; const val MAX_CLIPS = 8 }
}

/** What must match between films before they can be copied into one file without re-encoding. */
data class StreamSig(val videoMime: String, val width: Int, val height: Int, val rotation: Int, val audioMime: String?, val sampleRate: Int, val channels: Int) {
    /** Films can be joined when the picture is the same kind and size, and (only when the sound is kept) the sound too. */
    fun joinableWith(o: StreamSig, keepSound: Boolean): Boolean =
        videoMime == o.videoMime && width == o.width && height == o.height && rotation == o.rotation &&
            (!keepSound || (audioMime == o.audioMime && sampleRate == o.sampleRate && channels == o.channels))
}

object Keyframes {
    /** Where a cut starting at [t] really starts: copying cannot begin between key pictures, so it begins at the last one at or before [t] (the first one if there is none before). */
    fun snapBack(keyframesUs: List<Long>, t: Long): Long {
        if (keyframesUs.isEmpty()) return t
        val sorted = keyframesUs.sorted()
        return sorted.lastOrNull { it <= t } ?: sorted.first()
    }
}
