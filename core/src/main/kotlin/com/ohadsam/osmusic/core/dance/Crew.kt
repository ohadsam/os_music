package com.ohadsam.osmusic.core.dance

/** Which dancers appear on the player: one to three, the same character or a mix. Pure. */
object Crew {
    const val MAX = 3

    fun clampCount(n: Int) = n.coerceIn(1, MAX)

    /**
     * [setting] is the person's choice ("auto", "off" or a dancer id), [key] the song (for "auto"). With [mix] the other dancers are the next different characters after the first
     * (so a crew of three always has three different ones); without it everyone is the same character. "off" gives nobody.
     */
    fun pick(setting: String, count: Int, mix: Boolean, key: String?): List<String> {
        if (setting == "off") return emptyList()
        val first = if (setting in Dancers.ids) setting else Dancers.forSong(key)
        val n = clampCount(count)
        if (!mix) return List(n) { first }
        val at = Dancers.ids.indexOf(first)
        return List(n) { Dancers.ids[(at + it) % Dancers.ids.size] }
    }
}
