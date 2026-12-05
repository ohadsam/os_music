package com.ohadsam.osmusic.core.theme

/** Which look to use: pure rule (the hour and the phone's own dark setting are parameters). Modes: "dark", "light", "system", "time" (dark in the evening and at night). */
object ThemeRule {
    const val NIGHT_FROM = 19
    const val NIGHT_TO = 6
    val MODES = listOf("dark", "light", "system", "time")

    fun clean(mode: String?): String = if (mode in MODES) mode!! else "dark"

    fun isDark(mode: String, hour: Int, systemDark: Boolean): Boolean = when (mode) {
        "light" -> false
        "system" -> systemDark
        "time" -> hour >= NIGHT_FROM || hour < NIGHT_TO
        else -> true
    }
}
