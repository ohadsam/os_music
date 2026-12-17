package com.ohadsam.osmusic.core.lyrics

import com.ohadsam.osmusic.core.library.NameSuggester

/**
 * Works out what to ask the lyrics service for a song whose name came from YouTube or a file ("Artist - Title (Official Video) [HD]", "Title (karaoke)", "Title feat. X"):
 * the title and artist cleaned, the "Artist - Title" split in both orders, and free-text search phrases for when the exact lookup finds nothing. Pure.
 */
object LyricsLookup {
    data class Query(val track: String, val artist: String)

    private val VERSION = Regex("""(?i)\s*[(\[{]\s*(karaoke|instrumental|playback|backing track|קריוקי|ללא מילים|פלייבק)[^)\]}]*[)\]}]""")
    private val VERSION_TAIL = Regex("""(?i)\s*[-–—|]\s*(karaoke|instrumental|playback|קריוקי|פלייבק).*$""")
    private val FEAT = Regex("""(?i)\s*[(\[]?\s*(feat\.?|ft\.?|featuring)\s[^)\]]*[)\]]?\s*$""")
    private val DASH = Regex("""\s[-–—]\s""")

    /** The title without version words (karaoke, instrumental), junk brackets and "feat." parts. */
    fun cleanTitle(title: String): String {
        var t = VERSION.replace(title, "")
        t = VERSION_TAIL.replace(t, "")
        t = NameSuggester.clean(t)
        t = FEAT.replace(t, "")
        return t.replace(Regex("\\s+"), " ").trim()
    }

    /** Exact lookups to try, best guess first (at most four, no repeats). An unknown artist gives no exact lookup, only searches. */
    fun queries(title: String, artist: String): List<Query> {
        val t = cleanTitle(title); val a = NameSuggester.cleanArtist(artist).trim()
        val out = LinkedHashSet<Query>()
        val parts = t.split(DASH, limit = 2).map { it.trim() }
        if (parts.size == 2 && parts[0].isNotEmpty() && parts[1].isNotEmpty()) {
            out += Query(parts[1], parts[0]); out += Query(parts[0], parts[1])
            if (a.isNotEmpty()) { out += Query(parts[1], a); out += Query(parts[0], a) }
        } else if (t.isNotEmpty() && a.isNotEmpty()) out += Query(t, a)
        return out.filter { it.track.isNotEmpty() && it.artist.isNotEmpty() }.take(4)
    }

    /** Free-text phrases for the search service, best first (at most four): "artist title", then the title alone, then the split forms. */
    fun searches(title: String, artist: String): List<String> {
        val t = cleanTitle(title); val a = NameSuggester.cleanArtist(artist).trim()
        val out = LinkedHashSet<String>()
        val parts = t.split(DASH, limit = 2).map { it.trim() }
        if (parts.size == 2) { out += "${parts[0]} ${parts[1]}"; out += parts[1]; out += parts[0] }
        else { if (a.isNotEmpty()) out += "$a $t"; out += t }
        return out.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
    }

    /** What the search box on the words screen starts with: "title - artist" when the artist is known. */
    fun display(title: String, artist: String): String {
        val t = cleanTitle(title); val a = NameSuggester.cleanArtist(artist).trim()
        return if (a.isEmpty() || t.contains(a, ignoreCase = true)) t else "$t - $a"
    }
}
