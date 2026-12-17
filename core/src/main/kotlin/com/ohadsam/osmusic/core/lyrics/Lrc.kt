package com.ohadsam.osmusic.core.lyrics

import java.net.URLEncoder

/** One line of synced lyrics: shown from [atMs] on. */
data class LrcLine(val atMs: Long, val text: String)

/** Synced ("karaoke") lyrics in the common LRC text format, plus the request to the free lrclib.net service. Pure; the network call itself lives in :app and is opt-in. */
object Lrc {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    /** Parses LRC text: `[mm:ss.xx] words` (several stamps per line allowed); lines without a time (tags like [ar:..]) are skipped; sorted by time. */
    fun parse(text: String?): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.orEmpty().lines()) {
            val stamps = stamp.findAll(raw).toList(); if (stamps.isEmpty()) continue
            val words = raw.substring(stamps.last().range.last + 1).trim()
            for (m in stamps) {
                val min = m.groupValues[1].toLong(); val sec = m.groupValues[2].toLong()
                val frac = m.groupValues[3].let { if (it.isEmpty()) 0L else (it.padEnd(3, '0').take(3)).toLong() }
                out += LrcLine(min * 60_000 + sec * 1000 + frac, words)
            }
        }
        return out.sortedBy { it.atMs }
    }

    /** The index of the line being sung at [posMs] (the last one whose time has come), or -1 before the first line. */
    fun indexAt(lines: List<LrcLine>, posMs: Long): Int {
        var lo = 0; var hi = lines.size - 1; var ans = -1
        while (lo <= hi) { val mid = (lo + hi) ushr 1; if (lines[mid].atMs <= posMs) { ans = mid; lo = mid + 1 } else hi = mid - 1 }
        return ans
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    /** The lookup address for a song (title and artist as shown; duration in seconds helps the service pick the right version). */
    fun url(title: String, artist: String, durationSec: Long): String =
        "https://lrclib.net/api/get?track_name=${enc(title.trim().take(120))}&artist_name=${enc(artist.trim().take(80))}" + (if (durationSec > 0) "&duration=$durationSec" else "")

    /** Pulls the `syncedLyrics` text out of the service's JSON answer (null when absent or null). Handles the JSON string escapes. */
    fun syncedFromJson(json: String?): String? = stringField(json, "syncedLyrics")

    /** The `plainLyrics` text (just the words) from a lookup answer, or from a search answer (a list: the first entry that has words). */
    fun plainFromJson(json: String?): String? = stringField(json, "plainLyrics")

    /** The words only, from synced text: the time stamps and the empty "music" lines at the ends go, blank lines between verses stay (never more than one). */
    fun plainFromSynced(synced: String?): String = tidy(parse(synced).joinToString("\n") { it.text })

    /** Words ready to show: one kind of line break, no trailing spaces, at most one blank line in a row, nothing blank at the start or the end. */
    fun tidy(text: String?): String = text.orEmpty().replace("\r", "").lines().map { it.trimEnd() }.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()

    /** The address of the free text search (finds songs when the exact lookup does not). */
    fun searchUrl(query: String): String = "https://lrclib.net/api/search?q=${enc(query.trim().take(160))}"

    /** The first string value of [key] anywhere in [json] (a null or a missing value is skipped, so a search answer yields the first entry that really has the field). */
    internal fun stringField(json: String?, key: String): String? {
        val t = json ?: return null
        val needle = "\"$key\""
        var from = 0
        while (true) {
            val k = t.indexOf(needle, from); if (k < 0) return null
            from = k + needle.length
            var i = t.indexOf(':', from) + 1
            if (i <= 0) return null
            while (i < t.length && t[i].isWhitespace()) i++
            if (i >= t.length || t[i] != '"') continue
            i++
            val sb = StringBuilder()
            while (i < t.length) {
                val c = t[i]
                when {
                    c == '"' -> { val r = sb.toString(); if (r.isNotBlank()) return r; break }
                    c == '\\' && i + 1 < t.length -> {
                        when (val n = t[i + 1]) {
                            'n' -> sb.append('\n'); 't' -> sb.append('\t'); 'r' -> {}; '"' -> sb.append('"'); '\\' -> sb.append('\\'); '/' -> sb.append('/')
                            'u' -> if (i + 5 < t.length) { t.substring(i + 2, i + 6).toIntOrNull(16)?.let { sb.append(it.toChar()) }; i += 4 }
                            else -> sb.append(n)
                        }
                        i += 2; continue
                    }
                    else -> sb.append(c)
                }
                i++
            }
        }
    }
}
