package com.ohadsam.osmusic.core.dance

/** The dance loops delivered per dancer. [file] is the sprite name part; [oneShot] loops are not picked automatically. */
enum class Anim(val file: String, val oneShot: Boolean = false) { IDLE("idle"), SWAY("sway"), BOUNCE("bounce"), GROOVE("groove"), HYPE("hype"), SINGING("singing"), CELEBRATE("celebrate", true), POSES("poses", true) }

object Dancers {
    val ids = listOf("beanie", "noodle", "pip", "boxy", "mochi", "cloudy")
    /** Stable pick for "surprise me": the same song always gets the same dancer, a new song usually a new one. */
    fun forSong(key: String?): String = ids[Math.floorMod((key ?: "").hashCode(), ids.size)]
    fun sprite(dancer: String, anim: Anim) = "dancers/$dancer-${anim.file}.webp"
}

/** How the song's tags colour the dance: calm songs never go wild, party songs never go sleepy, kids songs stay bouncy. */
enum class DanceStyle {
    NEUTRAL, CALM, KIDS, ENERGETIC;
    companion object {
        /** The style for a song's tag ids (calm/sleep win over party when both are present, so a lullaby never goes wild). */
        fun of(tags: Collection<String>): DanceStyle = when {
            tags.any { it == "calm" || it == "sleep" } -> CALM
            tags.any { it == "kids" } -> KIDS
            tags.any { it == "dance" || it == "party" || it == "run" || it == "workout" } -> ENERGETIC
            else -> NEUTRAL
        }
    }
}

object Choreography {
    const val HOLD_MS = 4_000L
    /** Playing but nearly nothing audible for this long (a quiet intro, a gap): the dancer stands and waits. */
    const val SILENCE_MS = 2_500L
    const val SILENCE_LEVEL = 0.02f

    private val ladder = listOf(Anim.SWAY, Anim.BOUNCE, Anim.GROOVE, Anim.HYPE)

    /** Keeps [a] inside what the [style] allows (calm: sway only; kids: at most bounce; energetic: at least groove). */
    fun fit(a: Anim, style: DanceStyle): Anim {
        val i = ladder.indexOf(a); if (i < 0) return a
        val j = when (style) {
            DanceStyle.NEUTRAL -> i
            DanceStyle.CALM -> minOf(i, 0)
            DanceStyle.KIDS -> minOf(i, 1)
            DanceStyle.ENERGETIC -> maxOf(i, 2)
        }
        return ladder[j]
    }

    /** Which loop fits the music. Not playing -> idle at once; otherwise a change waits [HOLD_MS] so the dancer does not flicker. */
    fun pick(current: Anim, playing: Boolean, bpm: Int, level: Float, sinceChangeMs: Long, style: DanceStyle = DanceStyle.NEUTRAL, silentMs: Long = 0): Anim {
        val target = when {
            !playing -> Anim.IDLE
            silentMs >= SILENCE_MS -> Anim.IDLE
            bpm == 0 -> if (level < 0.25f) Anim.SWAY else if (level < 0.5f) Anim.BOUNCE else Anim.GROOVE
            bpm < 85 -> Anim.SWAY
            bpm < 112 -> Anim.BOUNCE
            bpm < 135 -> Anim.GROOVE
            else -> Anim.HYPE
        }.let { if (it == Anim.IDLE) it else fit(it, style) }
        if (target == current) return current
        if (!playing || current == Anim.IDLE || silentMs >= SILENCE_MS) return target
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
