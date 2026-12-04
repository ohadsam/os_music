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
    const val MAX_QUERIES = 4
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
        val base = join(c.topic, c.artist)
        val mods = join(audienceWord(c.audience, hebrewUi), moodWord(c.mood, hebrewUi), c.decade, langWord(c.lang, hebrewUi))
        val best = if (hebrewUi) "הכי טובים" else "best"
        val hits = if (hebrewUi) "להיטים" else "hits"
        val out = linkedSetOf(join(base, mods), join(base, mods, best), join(base, mods, hits))
        if (mods.isNotEmpty()) out += base
        return out.filter { it.isNotBlank() }.take(MAX_QUERIES)
    }

    /** A short default name for the playlist ("Hanukkah", "Arik Einstein - kids"). */
    fun name(c: SmartCriteria): String = listOf(c.topic, c.artist, c.decade).filter { it.isNotBlank() }.joinToString(" · ").take(40)
}
