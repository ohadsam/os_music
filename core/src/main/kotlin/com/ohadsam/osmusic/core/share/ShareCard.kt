package com.ohadsam.osmusic.core.share

/** Numbers and texts of the picture card shared to WhatsApp ("song of the day"). Pure, so they can be tested; the drawing is in :app. */
object ShareCard {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    /** [s] cut to [max] characters with an ellipsis, on a space when there is one near the end. */
    fun fit(s: String, max: Int): String {
        val t = com.ohadsam.osmusic.core.youtube.TrackText.clean(s)
        if (t.length <= max) return t
        val cut = t.take(max - 1)
        val sp = cut.lastIndexOf(' ')
        return (if (sp > max * 2 / 3) cut.take(sp) else cut).trimEnd() + "…"
    }

    /** Two gradient colours (ARGB) for a song: always the same for the same song, calm violet-to-teal family, never washed out. */
    fun colors(key: String): Pair<Int, Int> {
        val h = Math.floorMod(key.hashCode(), 360)
        return hsv(h, 0.62f, 0.42f) to hsv((h + 55) % 360, 0.70f, 0.20f)
    }

    private fun hsv(h: Int, s: Float, v: Float): Int {
        val c = v * s; val x = c * (1 - Math.abs((h / 60f) % 2 - 1)); val m = v - c
        val (r, g, b) = when (h / 60) { 0 -> Triple(c, x, 0f); 1 -> Triple(x, c, 0f); 2 -> Triple(0f, c, x); 3 -> Triple(0f, x, c); 4 -> Triple(x, 0f, c); else -> Triple(c, 0f, x) }
        fun ch(f: Float) = ((f + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    /** The line that travels with the picture. */
    fun caption(title: String, link: String, hebrew: Boolean): String {
        val head = if (hebrew) "🎵 השיר של היום שלי" else "🎵 My song of the day"
        return listOf(head, com.ohadsam.osmusic.core.youtube.TrackText.clean(title), link).filter { it.isNotBlank() }.joinToString("\n")
    }
}
