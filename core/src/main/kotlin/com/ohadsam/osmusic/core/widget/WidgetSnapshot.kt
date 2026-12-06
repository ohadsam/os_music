package com.ohadsam.osmusic.core.widget

import com.ohadsam.osmusic.core.dance.Anim

/** What the home-screen widgets show about the player: one small value the service writes and the widgets read (no live connection needed). */
data class WidgetSnapshot(val mediaId: String = "", val title: String = "", val subtitle: String = "", val playing: Boolean = false, val next: String = "") {
    val active: Boolean get() = mediaId.isNotEmpty()
    val isRadio: Boolean get() = mediaId.startsWith("radio:")
    val stationId: String? get() = if (isRadio) mediaId.substringAfter(':') else null

    /** One line, `OSMW|1|playing|mediaId|title|subtitle`; free text (song and ICY titles are untrusted) loses control characters, `|` and is clamped. */
    fun encode(): String = (listOf("OSMW", "1", if (playing) "1" else "0", clean(mediaId, 40), clean(title, 80), clean(subtitle, 60)) + (if (next.isNotBlank()) listOf(clean(next, 80)) else emptyList())).joinToString("|")

    companion object {
        private fun clean(s: String, max: Int) = s.filter { !it.isISOControl() && it != '|' }.trim().take(max)

        fun decode(line: String?): WidgetSnapshot {
            val p = line?.split("|") ?: return WidgetSnapshot()
            if (p.size < 6 || p[0] != "OSMW") return WidgetSnapshot()
            return WidgetSnapshot(mediaId = p[3], title = p[4], subtitle = p[5], playing = p[2] == "1", next = p.getOrElse(6) { "" })
        }

        /** How often the dancer in the player widget changes frame while music plays (a widget cannot animate smoothly, so this is a slow, calm dance). */
        const val FRAME_MS = 1_500L
        private val CYCLE = listOf(Anim.BOUNCE, Anim.SWAY, Anim.GROOVE)

        /** At rest while paused; while playing it cycles bounce, sway, groove (a new dance every 6 s) and steps through the 8 frames of the sheet every [FRAME_MS]. */
        fun pose(playing: Boolean, nowMs: Long): Pair<Anim, Int> =
            if (!playing) Anim.IDLE to 0 else CYCLE[((nowMs / 6_000) % CYCLE.size).toInt()] to ((nowMs / FRAME_MS) % 8).toInt()
    }
}
