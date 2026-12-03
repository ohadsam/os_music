package com.ohadsam.osmusic.core.radio

/** One radio station with its stream URLs (first = preferred, the rest are backups tried in order). */
data class RadioStation(val id: String, val nameHe: String, val nameEn: String, val urls: List<String>) {
    fun name(lang: String) = if (lang == "he") nameHe else nameEn
}

/** Accepts only well-formed stations from the (untrusted-ish) station file: https URLs, sane ids and names. */
object StationRules {
    private val ID = Regex("^[a-z0-9][a-z0-9-]{0,31}$")
    private val URL = Regex("^https://[A-Za-z0-9.-]+(:\\d{1,5})?(/[^\\s]*)?$")

    fun cleanName(s: String): String = s.filter { !it.isISOControl() && it !in "‪‫‬‭‮⁦⁧⁨⁩" }.trim().take(40)

    fun sanitize(id: String, he: String, en: String, urls: List<String>): RadioStation? {
        if (!ID.matches(id)) return null
        val good = urls.filter { it.length <= 300 && URL.matches(it) }.distinct().take(4)
        val h = cleanName(he); val e = cleanName(en)
        if (good.isEmpty() || h.isEmpty() || e.isEmpty()) return null
        return RadioStation(id, h, e, good)
    }
}
