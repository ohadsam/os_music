package com.ohadsam.osmusic.core.library

/** Text rules shared by search and naming: no niqqud, no quotes, one space, lower case. Pure. */
object Norm {
    /** Hebrew points/cantillation (U+0591-U+05C7) and quote-like marks (geresh, gershayim, apostrophes) are dropped so "ג'" matches "ג" and "שִׁיר" matches "שיר". */
    fun text(s: String): String = buildString {
        for (c in s) when {
            c in '֑'..'ׇ' -> {}
            c in "'\"`´׳״’‘“”" -> {}
            c.isISOControl() || c in "‪‫‬‭‮⁦⁧⁨⁩" -> append(' ')
            else -> append(c.lowercaseChar())
        }
    }.replace(Regex("\\s+"), " ").trim()

    /** Every word of the query must appear somewhere in the text (so "יום הולדת" finds "שיר ליום הולדת"). */
    fun matches(haystack: List<String>, query: String): Boolean {
        val words = text(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val h = haystack.map(::text)
        return words.all { w -> h.any { it.contains(w) } }
    }
}

enum class Script { HEBREW, LATIN, OTHER }

object NameSuggester {
    private val JUNK = "official|video|music video|lyrics?|lyric video|audio|hd|hq|4k|1080p|720p|clip|visualizer|full song|קליפ|רשמי|רשמית|הקליפ|מילים|וידאו|אודיו|עם מילים|שיר חדש"
    private val BRACKET = Regex("[(\\[{【]([^)\\]}】]*)[)\\]}】]")
    private val TAIL = Regex("\\s*[-–—|:]?\\s*(official\\s+(music\\s+)?(video|audio|lyric video)|lyrics?|lyric video|music video|video clip|audio|הקליפ הרשמי|קליפ רשמי|מילים)\\s*$", RegexOption.IGNORE_CASE)
    private val JUNK_WORD = Regex("(?<![\\p{L}\\p{N}])($JUNK)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    private val DASH = Regex("\\s[-–—]\\s")

    private fun noEmoji(s: String) = buildString {
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i); i += Character.charCount(cp)
            if (cp >= 0x1F000 || cp in 0x2600..0x27BF || cp == 0xFE0F || cp == 0x200D || cp in 0x2B00..0x2BFF) continue
            appendCodePoint(cp)
        }
    }

    /** Title without "(Official Video)", "[HD]", "קליפ רשמי", emoji, trailing separators. Brackets whose text is not junk stay ("(Live)", "(Remix)"). */
    fun clean(title: String): String {
        var t = noEmoji(title).filter { !it.isISOControl() }
        t = BRACKET.replace(t) { m -> if (JUNK_WORD.containsMatchIn(m.groupValues[1])) "" else m.value }
        repeat(2) { t = TAIL.replace(t, "") }
        return t.replace(Regex("\\s+"), " ").trim().trim('-', '–', '—', '|', ':', ' ')
    }

    /** "Naomi Shemer - Topic" / "XVEVO" style channel names are not the artist's name. */
    fun cleanArtist(a: String): String = noEmoji(a).replace(Regex("\\s*[-–]\\s*Topic$", RegexOption.IGNORE_CASE), "").replace(Regex("VEVO$", RegexOption.IGNORE_CASE), "").trim()

    fun script(s: String): Script {
        val he = s.count { it in 'א'..'ת' }; val la = s.count { it in 'a'..'z' || it in 'A'..'Z' }
        return when { he == 0 && la == 0 -> Script.OTHER; he >= la -> Script.HEBREW; else -> Script.LATIN }
    }

    /** Up to 3 alternatives to [currentName] (never the same as it). Order: the cleaned name first, then the swap / artist forms. */
    fun suggest(originalTitle: String, artist: String, currentName: String = ""): List<String> {
        val cleaned = clean(originalTitle)
        val a = cleanArtist(artist)
        val out = LinkedHashSet<String>()
        if (cleaned.isNotEmpty()) out += cleaned
        val parts = cleaned.split(DASH, limit = 2)
        if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            out += "${parts[1].trim()} - ${parts[0].trim()}"
            out += parts[1].trim()
        } else if (cleaned.isNotEmpty() && a.isNotEmpty() && !Norm.text(cleaned).contains(Norm.text(a))) {
            out += "$a - $cleaned"
            out += "$cleaned - $a"
        }
        return out.filter { it.isNotBlank() && it != currentName.trim() }.take(3)
    }
}
