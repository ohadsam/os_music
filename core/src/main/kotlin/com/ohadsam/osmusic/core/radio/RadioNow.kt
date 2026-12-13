package com.ohadsam.osmusic.core.radio

import com.ohadsam.osmusic.core.library.Norm

/** The song a radio station says it is playing right now. [artist] may be empty when the station sends one text only. */
data class LiveSong(val artist: String, val song: String) {
    val line: String get() = if (artist.isEmpty()) song else "$artist – $song"
}

/**
 * Turns what a station sends about the current song (the stream's "StreamTitle" text, or the title and artist of timed
 * ID3 data) into a clean artist + song, or null when it is only the station name, an advert marker or nothing. Pure.
 */
object RadioNow {
    private val JUNK = setOf("unknown", "unknown - unknown", "n/a", "na", "-", "--", "live", "on air", "advert", "adverts", "advertisement", "ads", "commercial", "commercial break", "jingle", "פרסומות", "פרסומת", "לא ידוע", "שידור חי")
    private val SPLIT = Regex("""\s+[-–—]\s+""")

    private fun clean(s: String?): String = s.orEmpty().removePrefix("StreamTitle=").trim().trimEnd(';').trim().trim('\'', '"').replace(Regex("\\s+"), " ").trim()

    fun parse(rawTitle: String?, rawArtist: String?, station: String): LiveSong? {
        val title = clean(rawTitle); val artist = clean(rawArtist)
        val st = Norm.text(station)
        fun bad(x: String): Boolean { val n = Norm.text(x); return n.isEmpty() || n in JUNK || n == st || n.startsWith("http") }
        if (bad(title)) return null
        if (artist.isNotEmpty() && !bad(artist)) return LiveSong(artist, title)
        val parts = SPLIT.split(title, 2)
        if (parts.size == 2) {
            val (l, r) = parts.map { it.trim() }
            if (!bad(l) && !bad(r)) return LiveSong(l, r)
            if (bad(l) && !bad(r)) return LiveSong("", r) // "Station - Song"
            if (bad(r) && !bad(l)) return LiveSong("", l)
        }
        return LiveSong("", title)
    }
}
