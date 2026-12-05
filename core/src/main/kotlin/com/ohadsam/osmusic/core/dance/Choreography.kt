package com.ohadsam.osmusic.core.dance

/** The dance loops delivered per dancer. [file] is the sprite name part; [oneShot] loops are not picked automatically. */
enum class Anim(val file: String, val oneShot: Boolean = false) { IDLE("idle"), SWAY("sway"), BOUNCE("bounce"), GROOVE("groove"), HYPE("hype"), SINGING("singing"), CELEBRATE("celebrate", true), POSES("poses", true) }

object Dancers {
    val ids = listOf("beanie", "noodle", "pip", "boxy", "mochi", "cloudy")
    /** Stable pick for "surprise me": the same song always gets the same dancer, a new song usually a new one. */
    fun forSong(key: String?): String = ids[Math.floorMod((key ?: "").hashCode(), ids.size)]
    fun sprite(dancer: String, anim: Anim) = "dancers/$dancer-${anim.file}.webp"
}

object Choreography {
    const val HOLD_MS = 4_000L

    /** Which loop fits the music. Not playing -> idle at once; otherwise a change waits [HOLD_MS] so the dancer does not flicker. */
    fun pick(current: Anim, playing: Boolean, bpm: Int, level: Float, sinceChangeMs: Long): Anim {
        val target = when {
            !playing -> Anim.IDLE
            bpm == 0 -> if (level < 0.25f) Anim.SWAY else if (level < 0.5f) Anim.BOUNCE else Anim.GROOVE
            bpm < 85 -> Anim.SWAY
            bpm < 112 -> Anim.BOUNCE
            bpm < 135 -> Anim.GROOVE
            else -> Anim.HYPE
        }
        if (target == current) return current
        if (!playing || current == Anim.IDLE) return target
        return if (sinceChangeMs >= HOLD_MS) target else current
    }
}

/** Walks the 8 frames of a loop: one frame per half beat, a beat pulls the dancer to the next frame so the moves land on the music. Calm: at most [MAX_FPS] frames a second. */
class DanceClock {
    private var phase = 0f
    var frame = 0; private set

    fun tick(dtMs: Long, beat: Boolean, bpm: Int): Int {
        val fps = (if (bpm > 0) bpm / 60f * 2f else 3.5f).coerceIn(2f, MAX_FPS)
        phase += fps * dtMs / 1000f
        if (beat && phase - phase.toInt() > 0.4f) phase = phase.toInt() + 1f
        phase %= 8f
        frame = phase.toInt().coerceIn(0, 7)
        return frame
    }
    fun reset() { phase = 0f; frame = 0 }
    companion object { const val MAX_FPS = 8f }
}
