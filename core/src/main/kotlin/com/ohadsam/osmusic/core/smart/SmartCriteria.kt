package com.ohadsam.osmusic.core.smart

enum class Audience { ANY, KIDS, TEENS, ADULTS, SENIORS }
enum class SongLang { ANY, HE, EN }
enum class Mood { ANY, HAPPY, CALM, DANCE, SENTIMENTAL }

/** What the wizard collected. Blank/ANY means "do not care". [count] = how many songs the playlist should have. */
data class SmartCriteria(
    val topic: String = "", val artist: String = "", val audience: Audience = Audience.ANY, val lang: SongLang = SongLang.ANY,
    val mood: Mood = Mood.ANY, val decade: String = "", val count: Int = 20,
) {
    fun isEmpty() = topic.isBlank() && artist.isBlank()
}

/** Turns criteria into a few YouTube search phrases (searching several phrases and merging gives better, more varied results than one). Pure. */
object SmartQuery {
    const val MAX_QUERIES = 6
    /** The topics typed in one box: separated by commas, plus, \"&\" or new lines (at most four). */
    fun topics(raw: String): List<String> = raw.split(Regex("[,،;+\n]|\\s&\\s")).map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(4)
    val COUNTS = listOf(10, 20, 30, 50)

    private fun audienceWord(a: Audience, he: Boolean) = when (a) {
        Audience.ANY -> ""; Audience.KIDS -> if (he) "לילדים" else "for kids"; Audience.TEENS -> if (he) "לנוער" else "teen"
        Audience.ADULTS -> if (he) "למבוגרים" else "adult"; Audience.SENIORS -> if (he) "נוסטלגיה זמר עברי ישן" else "oldies nostalgia"
    }
    private fun moodWord(m: Mood, he: Boolean) = when (m) {
        Mood.ANY -> ""; Mood.HAPPY -> if (he) "שמחים" else "happy"; Mood.CALM -> if (he) "רגועים" else "calm"
        Mood.DANCE -> if (he) "לריקודים" else "dance"; Mood.SENTIMENTAL -> if (he) "מרגשים" else "emotional"
    }
    private fun langWord(l: SongLang, he: Boolean) = when (l) { SongLang.ANY -> ""; SongLang.HE -> if (he) "בעברית" else "Hebrew"; SongLang.EN -> if (he) "באנגלית" else "English" }

    /** [hebrewUi]: phrase the helper words in Hebrew (true) or English (false); topic/artist words are used as typed. */
    fun queries(c: SmartCriteria, hebrewUi: Boolean): List<String> {
        if (c.isEmpty()) return emptyList()
        fun join(vararg p: String) = p.filter { it.isNotBlank() }.joinToString(" ") { it.trim() }.replace(Regex("\\s+"), " ")
        val mods = join(audienceWord(c.audience, hebrewUi), moodWord(c.mood, hebrewUi), c.decade, langWord(c.lang, hebrewUi))
        val best = if (hebrewUi) "הכי טובים" else "best"
        val hits = if (hebrewUi) "להיטים" else "hits"
        val topics = topics(c.topic).ifEmpty { listOf("") }
        val out = linkedSetOf<String>()
        if (topics.size == 1) { val base = join(topics[0], c.artist); out += join(base, mods); out += join(base, mods, best); out += join(base, mods, hits); if (mods.isNotEmpty()) out += base }
        else topics.forEach { t -> val base = join(t, c.artist); out += join(base, mods); out += join(base, mods, best) } // several topics: each gets its own searches, merged later
        return out.filter { it.isNotBlank() }.take(MAX_QUERIES)
    }

    /** Different searches for the same wishes ("find more songs"): [round] 1, 2, 3... picks other helper words, so each press brings new songs. */
    fun more(c: SmartCriteria, hebrewUi: Boolean, round: Int): List<String> {
        if (c.isEmpty()) return emptyList()
        val extras = if (hebrewUi) listOf("חדשים", "קלאסיקות", "מומלצים", "הופעה חיה", "רשימה", "פלייליסט") else listOf("new", "classics", "popular", "live", "playlist", "mix")
        val pick = (0 until 2).map { extras[(round * 2 + it) % extras.size] }
        val base = queries(c, hebrewUi).firstOrNull() ?: return emptyList()
        val topics = topics(c.topic)
        return (if (topics.size > 1) topics.map { t -> queries(c.copy(topic = t), hebrewUi).first() } else listOf(base)).flatMap { b -> pick.map { "$b $it" } }.distinct().take(MAX_QUERIES)
    }

    /** A short default name for the playlist ("Hanukkah", "Arik Einstein - kids"). */
    fun name(c: SmartCriteria): String = listOf(c.topic, c.artist, c.decade).filter { it.isNotBlank() }.joinToString(" · ").take(40)
}
