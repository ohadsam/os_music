package com.ohadsam.osmusic.core.share

import java.net.URLEncoder

/** The link behind the player's "Lyrics" button: a plain web search the person taps (nothing is fetched or embedded). Brackets such as "(Official Video)" are dropped from the title. */
object LyricsLink {
    private val BRACKETS = Regex("""\([^)]*\)|\[[^\]]*]""")

    fun url(title: String, artist: String, hebrew: Boolean): String {
        val clean = title.replace(BRACKETS, " ").replace(Regex("\\s+"), " ").trim()
        val q = listOf(clean, artist.trim(), if (hebrew) "מילים" else "lyrics").filter { it.isNotEmpty() }.joinToString(" ").take(200)
        return "https://www.google.com/search?q=" + URLEncoder.encode(q, "UTF-8")
    }
}
