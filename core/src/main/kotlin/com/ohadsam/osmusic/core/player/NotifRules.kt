package com.ohadsam.osmusic.core.player

/** What the notification says about the song after this one. Pure. */
object NotifRules {
    /** The next song's title for the small line under the title, or null (radio has no next song, blank titles show nothing). Long titles are cut with an ellipsis. */
    fun nextTitle(title: String?, radio: Boolean, max: Int = 48): String? {
        if (radio) return null
        val t = title?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        if (t.isEmpty()) return null
        return if (t.length <= max) t else t.take(max - 1).trimEnd() + "…"
    }
}
