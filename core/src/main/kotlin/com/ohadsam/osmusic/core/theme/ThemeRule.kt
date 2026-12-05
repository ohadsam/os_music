package com.ohadsam.osmusic.core.theme

/** Which look to use: pure rule (the hour and the phone's own dark setting are parameters). Modes: "dark", "light", "system", "time" (dark in the evening and at night). */
object ThemeRule {
    const val NIGHT_FROM = 19
    const val NIGHT_TO = 6
    val MODES = listOf("dark", "light", "system", "time")

    fun clean(mode: String?): String = if (mode in MODES) mode!! else "dark"

    /** The background colour families (Settings): the glow at the top of every screen. */
    val BACKDROPS = listOf("violet", "ocean", "sunset", "forest")
    fun cleanBackdrop(id: String?): String = if (id in BACKDROPS) id!! else "violet"

    private val DAY_KEYS = listOf(0 to 0xFF312E81L, 330 to 0xFFF59E0BL, 540 to 0xFF38BDF8L, 840 to 0xFF22D3EEL, 1080 to 0xFFFB7185L, 1260 to 0xFF7C3AEDL, 1440 to 0xFF312E81L)

    /** Channel-wise blend of two ARGB colours, [t] 0..1. */
    fun mix(a: Long, b: Long, t: Float): Long {
        val k = t.coerceIn(0f, 1f)
        fun ch(shift: Int): Long { val x = (a shr shift) and 0xFF; val y = (b shr shift) and 0xFF; return (x + (y - x) * k).toLong().coerceIn(0, 255) shl shift }
        return ch(24) or ch(16) or ch(8) or ch(0)
    }

    /** The glow colour at this minute of the day: it glides from night indigo through dawn amber, morning sky, noon cyan, evening coral and dusk violet, with no hard cut (and midnight matches the end of the day). */
    fun dayTint(minuteOfDay: Int): Long {
        val m = Math.floorMod(minuteOfDay, 1440)
        val i = DAY_KEYS.indexOfLast { it.first <= m }
        val (m0, c0) = DAY_KEYS[i]; val (m1, c1) = DAY_KEYS[minOf(i + 1, DAY_KEYS.size - 1)]
        return mix(c0, c1, if (m1 == m0) 0f else (m - m0).toFloat() / (m1 - m0))
    }

    fun isDark(mode: String, hour: Int, systemDark: Boolean): Boolean = when (mode) {
        "light" -> false
        "system" -> systemDark
        "time" -> hour >= NIGHT_FROM || hour < NIGHT_TO
        else -> true
    }
}
