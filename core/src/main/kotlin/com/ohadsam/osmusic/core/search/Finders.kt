package com.ohadsam.osmusic.core.search

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.NameSuggester
import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.youtube.Track

/** Is this song already ours? Same video, or the same cleaned title (and a compatible artist). Pure. */
object Duplicates {
    private fun key(title: String) = Norm.text(NameSuggester.clean(title)).replace(Regex("[^\\p{L}\\p{N} ]"), " ").replace(Regex("\\s+"), " ").trim()
    private fun words(s: String) = key(s).split(' ').filter { it.length > 1 }.toSet()

    fun find(l: Library, t: Track): List<SongEntry> {
        l.song(t.id)?.let { return listOf(it) }
        val kw = words(t.title); if (kw.isEmpty()) return emptyList()
        val ta = Norm.text(NameSuggester.cleanArtist(t.artist))
        return l.songs.filter { s ->
            val sw = words(s.title) + words(s.originalTitle).takeIf { s.customTitle != null }.orEmpty()
            val sa = Norm.text(s.artist)
            val artistOk = ta.isEmpty() || sa.isEmpty() || ta.contains(sa) || sa.contains(ta) || kw.containsAll(words(s.artist)) || sw.containsAll(words(t.artist))
            val same = sw.isNotEmpty() && (kw == sw || (kw intersect sw).size * 100 / (kw union sw).size >= 85)
            same && artistOk
        }
    }
    /** What we already hold for a typed search (title/artist words all match). */
    fun findForQuery(l: Library, query: String, max: Int = 5): List<SongEntry> {
        if (Norm.text(query).length < 2) return emptyList()
        return l.songs.filter { Norm.matches(listOf(it.title, it.originalTitle, it.artist), query) }.take(max)
    }
    /** Does the song have its own file (saved copy or a phone file) so it plays without the network? */
    fun hasFile(s: SongEntry) = s.device || s.file != null
}

/** "Other versions of this song": the search text to use and a short label per result (live, acoustic, remix...). */
object Versions {
    private val LABELS = listOf(
        "live" to Regex("(?<![\\p{L}\\p{N}])(live|בהופעה|הופעה חיה|הופעה)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "acoustic" to Regex("(?<![\\p{L}\\p{N}])(acoustic|אקוסטי|אקוסטית|unplugged)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "remix" to Regex("(?<![\\p{L}\\p{N}])(remix|רימיקס|mix|dj)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "cover" to Regex("(?<![\\p{L}\\p{N}])(cover|קאבר|כיסוי)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "lyrics" to Regex("(?<![\\p{L}\\p{N}])(lyrics?|lyric video|מילים|עם מילים)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "instrumental" to Regex("(?<![\\p{L}\\p{N}])(instrumental|karaoke|קריוקי|אינסטרומנטלי|פלייבק)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
        "official" to Regex("(?<![\\p{L}\\p{N}])(official|רשמי|רשמית|הקליפ)(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE),
    )
    /** "live", "acoustic", "remix", "cover", "lyrics", "instrumental", "official" or "" (the first that matches). */
    fun label(title: String): String = LABELS.firstOrNull { it.second.containsMatchIn(title) }?.first.orEmpty()

    /** Title and artist without the junk and without "live/remix" words, so the search finds all versions. */
    fun query(t: Track): String {
        var c = NameSuggester.clean(t.title)
        LABELS.forEach { c = it.second.replace(c, " ") }
        c = c.replace(Regex("[()\\[\\]]"), " ").replace(Regex("\\s+"), " ").trim()
        val a = NameSuggester.cleanArtist(t.artist)
        return if (a.isNotEmpty() && !Norm.text(c).contains(Norm.text(a))) "$c $a".trim() else c
    }
    /** The results without the song we started from. */
    fun others(results: List<Track>, current: Track) = results.filter { it.id != current.id }
}

/** One thing the global search can open. [kind] is "action", "song", "playlist", "folder", "tag", "history". */
data class Hit(val kind: String, val id: String, val title: String, val sub: String = "")
data class GlobalAction(val id: String, val he: String, val en: String, val keywords: String = "")

/** The one search box: actions of the app, songs, playlists, folders, tags and past searches. Pure. */
object GlobalSearch {
    fun run(l: Library, history: SearchHistory, actions: List<GlobalAction>, query: String, lang: String, perKind: Int = 6): List<Hit> {
        if (Norm.text(query).isEmpty()) return emptyList()
        val out = ArrayList<Hit>()
        out += actions.filter { Norm.matches(listOf(it.he, it.en, it.keywords), query) }.take(perKind).map { Hit("action", it.id, if (lang == "he") it.he else it.en) }
        out += l.list(com.ohadsam.osmusic.core.library.View.All, query).take(perKind * 2).map { Hit("song", it.videoId, it.title, it.artist) }
        out += l.playlists.filter { Norm.matches(listOf(it.name), query) }.take(perKind).map { Hit("playlist", it.id, it.name, "${it.videoIds.size}") }
        out += l.folders.filter { Norm.matches(listOf(it.name), query) }.take(perKind).map { Hit("folder", it.id, it.name) }
        out += l.tagDefs.filter { !it.hidden && Norm.matches(listOf(it.he, it.en), query) }.take(perKind).map { Hit("tag", it.id, it.name(lang)) }
        out += history.entries.filter { Norm.matches(listOf(it.query), query) }.sortedByDescending { it.lastMs }.take(3).map { Hit("history", it.scope, it.query) }
        return out
    }
}

/** A playlist made from the person's own searches: library songs matching any recent search. */
object QuickList {
    fun fromSearches(l: Library, h: SearchHistory, scope: String = "yt", queries: Int = 5, size: Int = 25): List<SongEntry> {
        val qs = h.recent(scope, queries).map { it.query }
        return qs.flatMap { q -> l.songs.filter { Norm.matches(listOf(it.title, it.originalTitle, it.artist) + l.tagNames(it), q) } }.distinctBy { it.videoId }.take(size)
    }
}
