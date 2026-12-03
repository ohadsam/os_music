package com.ohadsam.osmusic.core.widget

import com.ohadsam.osmusic.core.dance.Anim

/** What the home-screen widgets show about the player: one small value the service writes and the widgets read (no live connection needed). */
data class WidgetSnapshot(val mediaId: String = "", val title: String = "", val subtitle: String = "", val playing: Boolean = false) {
    val active: Boolean get() = mediaId.isNotEmpty()
    val isRadio: Boolean get() = mediaId.startsWith("radio:")
    val stationId: String? get() = if (isRadio) mediaId.substringAfter(':') else null

    /** One line, `OSMW|1|playing|mediaId|title|subtitle`; free text (song and ICY titles are untrusted) loses control characters, `|` and is clamped. */
    fun encode(): String = listOf("OSMW", "1", if (playing) "1" else "0", clean(mediaId, 40), clean(title, 80), clean(subtitle, 60)).joinToString("|")

    companion object {
        private fun clean(s: String, max: Int) = s.filter { !it.isISOControl() && it != '|' }.trim().take(max)

        fun decode(line: String?): WidgetSnapshot {
            val p = line?.split("|") ?: return WidgetSnapshot()
            if (p.size < 6 || p[0] != "OSMW") return WidgetSnapshot()
            return WidgetSnapshot(mediaId = p[3], title = p[4], subtitle = p.drop(5).joinToString(" "), playing = p[2] == "1")
        }

        /** A widget cannot animate smoothly, so it shows one pose: at rest while paused, a lively frame (changes about every 20 s of wall clock, i.e. whenever the widget redraws) while playing. */
        fun pose(playing: Boolean, nowMs: Long): Pair<Anim, Int> =
            if (!playing) Anim.IDLE to 0 else Anim.BOUNCE to ((nowMs / 20_000) % 4).toInt()
    }
}
