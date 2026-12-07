package com.ohadsam.osmusic.core.suggest

import com.ohadsam.osmusic.core.library.AutoTagger
import com.ohadsam.osmusic.core.library.Taxonomy

enum class SuggestKind { ARTIST, SIMILAR, STYLE, MOOD, TOPIC, LANGUAGE, VERSION }

/** One tappable "see similar things" idea: a short label (both languages) and the YouTube search it runs. */
data class Suggestion(val kind: SuggestKind, val he: String, val en: String, val query: String) {
    fun label(hebrew: Boolean) = if (hebrew) he else en
}

/**
 * Ideas for "more like this", worked out from the song title and artist only (nothing is sent anywhere until a chip is tapped):
 * the same artist, similar artists, the song's style / mood / topic (the automatic tagger's words), and its language. Pure.
 */
object Suggestions {
    private val NOISE = Regex("(?i)\\s*[-–]\\s*topic$|vevo$|\\s+official(\\s+channel)?$|\\s+music$|\\s+records?$|\\s+ערוץ רשמי$")

    /** The artist as a person would type it: channel decorations ("- Topic", "VEVO", "Official") removed. Blank when nothing is left. */
    fun cleanArtist(raw: String): String = raw.trim().let { var s = it; var prev: String; do { prev = s; s = s.replace(NOISE, "").trim() } while (s != prev); s }.take(60)

    private fun hebrewScript(s: String) = s.count { it in 'א'..'ת' } > s.count { it in 'a'..'z' || it in 'A'..'Z' }

    private val groupKind = mapOf("style" to SuggestKind.STYLE, "type" to SuggestKind.STYLE, "mood" to SuggestKind.MOOD, "holidays" to SuggestKind.TOPIC, "events" to SuggestKind.TOPIC, "audience" to SuggestKind.TOPIC)

    private fun tagChips(text: String, artist: String, hebrewUi: Boolean): List<Suggestion> =
        AutoTagger.suggest(text, artist, Taxonomy.defaults).mapNotNull { hit ->
            val kind = groupKind[Taxonomy.group(hit.tagId)] ?: return@mapNotNull null
            val d = Taxonomy.defaults.first { it.id == hit.tagId }
            Suggestion(kind, d.he, d.en, if (hebrewUi) "שירי ${d.he}" else "${d.en} songs")
        }

    private fun artistChips(artist: String, hebrewUi: Boolean): List<Suggestion> {
        val a = cleanArtist(artist); if (a.length < 2) return emptyList()
        return listOf(
            Suggestion(SuggestKind.ARTIST, "עוד מאת $a", "More by $a", a),
            Suggestion(SuggestKind.SIMILAR, "דומים ל-$a", "Similar to $a", if (hebrewUi) "אמנים דומים ל$a" else "artists like $a"),
        )
    }

    private fun languageChip(text: String, hebrewUi: Boolean): Suggestion =
        if (hebrewScript(text)) Suggestion(SuggestKind.LANGUAGE, "להיטים בעברית", "Hebrew hits", if (hebrewUi) "להיטים בעברית" else "Hebrew hits")
        else Suggestion(SuggestKind.LANGUAGE, "להיטים באנגלית", "English hits", if (hebrewUi) "להיטים באנגלית" else "English hits")

    private fun finish(all: List<Suggestion>, limit: Int) = all.distinctBy { it.query.lowercase() }.take(limit)

    /** For the song that plays or is chosen. Order: artist, similar artists, then style / mood / topic, then language; at most [limit]. */
    fun forSong(title: String, artist: String, hebrewUi: Boolean, limit: Int = 10): List<Suggestion> {
        val tags = tagChips(title, artist, hebrewUi)
        val t = title.take(50)
        val versions = listOf(
            Suggestion(SuggestKind.VERSION, "גרסת קריוקי", "Karaoke version", if (hebrewUi) "קריוקי $t" else "$t karaoke"),
            Suggestion(SuggestKind.VERSION, "בלי שירה", "Without vocals", if (hebrewUi) "$t ללא מילים" else "$t instrumental"),
        ).filter { title.isNotBlank() }
        val ordered = artistChips(artist, hebrewUi) + tags.sortedBy { it.kind.ordinal } + languageChip("$title $artist", hebrewUi) + versions
        val out = ordered.ifEmpty { listOf(Suggestion(SuggestKind.SIMILAR, "דומים לשיר", "Similar songs", if (hebrewUi) "שירים כמו ${title.take(50)}" else "songs like ${title.take(50)}")) }
        return finish(out, limit)
    }

    /** While searching: [text] is what was typed. A name gets artist ideas; known words (rock, Hanukkah, calm...) get their style/topic chips. Empty for blank text. */
    fun forQuery(text: String, hebrewUi: Boolean, limit: Int = 8): List<Suggestion> {
        val q = text.trim(); if (q.length < 2) return emptyList()
        val tags = tagChips(q, "", hebrewUi)
        val asName = if (tags.isEmpty()) listOf(
            Suggestion(SuggestKind.ARTIST, "הלהיטים של $q", "Hits of $q", if (hebrewUi) "$q להיטים" else "$q hits"),
            Suggestion(SuggestKind.SIMILAR, "דומים ל-$q", "Similar to $q", if (hebrewUi) "אמנים דומים ל$q" else "artists like $q"),
            Suggestion(SuggestKind.STYLE, "הופעות חיות", "Live shows", if (hebrewUi) "$q הופעה חיה" else "$q live"),
        ) else emptyList()
        return finish(asName + tags + languageChip(q, hebrewUi), limit)
    }

    /** For a playlist: the most common artists and tags of its songs ([songs] = title to artist pairs). Empty for an empty list. */
    fun forPlaylist(songs: List<Pair<String, String>>, hebrewUi: Boolean, limit: Int = 8): List<Suggestion> {
        if (songs.isEmpty()) return emptyList()
        val artists = songs.map { cleanArtist(it.second) }.filter { it.length >= 2 }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(2)
        val tags = songs.flatMap { (t, a) -> tagChips(t, a, hebrewUi).distinctBy { it.query } }.groupBy { it.query }.entries.sortedByDescending { it.value.size }.map { it.value.first() }.take(4)
        val lang = languageChip(songs.joinToString(" ") { it.first }, hebrewUi)
        return finish(artists.flatMap { artistChips(it.key, hebrewUi).take(1) } + tags + artists.take(1).flatMap { artistChips(it.key, hebrewUi).drop(1) } + lang, limit)
    }
}
