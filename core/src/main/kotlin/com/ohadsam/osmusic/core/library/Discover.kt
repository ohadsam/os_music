package com.ohadsam.osmusic.core.library

/** "Song of the day" and duplicate finding: small pure rules over the library (no Android, time is a parameter). */
object Discover {
    /** One song for this day, the same all day and different tomorrow; favourites count double. Archived songs never. Null when the library is empty. */
    fun songOfTheDay(songs: List<SongEntry>, epochDay: Long): SongEntry? {
        val pool = songs.filter { !it.archived }.sortedBy { it.id }.flatMap { if (it.favorite) listOf(it, it) else listOf(it) }
        if (pool.isEmpty()) return null
        return pool[Math.floorMod(epochDay * 2654435761L, pool.size.toLong()).toInt()]
    }

    /** Songs that look like the same recording: equal title and artist once case, spaces and punctuation are ignored. Groups of two or more only. */
    fun duplicateGroups(songs: List<SongEntry>): List<List<SongEntry>> =
        songs.filter { !it.archived }.groupBy { key(it) }.filterKeys { it.isNotEmpty() }.values.filter { it.size > 1 }.map { g -> g.sortedBy { it.addedAt } }

    /** The copy to keep: a saved file first, then a favourite, then the most played, then the oldest. */
    fun keeper(group: List<SongEntry>): SongEntry =
        group.sortedWith(compareByDescending<SongEntry> { it.file != null }.thenByDescending { it.favorite }.thenByDescending { it.playCount }.thenBy { it.addedAt }).first()

    /** Ids to remove so that one copy of each group stays. */
    fun extras(groups: List<List<SongEntry>>): List<String> = groups.flatMap { g -> val k = keeper(g); g.filter { it !== k }.map { it.id } }

    /** The same song in different recordings or versions (a studio song and its live show, a remix): never the same upload, those are [duplicateGroups]. Groups of two or more with at least two kinds. */
    fun versionGroups(songs: List<SongEntry>): List<List<SongEntry>> =
        songs.filter { !it.archived }.groupBy { versionKey(it) }.filterKeys { it.isNotEmpty() }.values
            .filter { g -> g.size > 1 && g.map { key(it) }.distinct().size > 1 }.map { g -> g.sortedBy { it.addedAt } }

    private val NOISE = setOf("official", "video", "music", "lyrics", "lyric", "clip", "audio", "hd", "hq", "4k", "קליפ", "רשמי", "מילים", "וידאו", "אודיו")
    private val MARKERS = listOf("live", "הופעה", "בהופעה", "acoustic", "אקוסטי", "remix", "רמיקס", "cover", "קאבר", "karaoke", "קריוקי", "instrumental")
    private val BRACKETS = Regex("""\([^)]*\)|\[[^\]]*]""")
    private val SPLIT = Regex("[^\\p{L}\\p{N}]+")

    /** The title without brackets, "official video" and "live" style words; the artist is kept. */
    private fun versionKey(s: SongEntry): String {
        val words = (s.customTitle ?: s.originalTitle).lowercase().replace(BRACKETS, " ").split(SPLIT).filter { it.isNotEmpty() && it !in NOISE && it !in MARKERS }
        return if (words.isEmpty()) "" else words.joinToString("") + "|" + s.artist.lowercase().filter { it.isLetterOrDigit() }
    }

    /** One upload of one recording: [versionKey] plus the kind (live, acoustic, remix...) when the title says so. */
    private fun key(s: SongEntry): String {
        val raw = (s.customTitle ?: s.originalTitle).lowercase()
        val tokens = raw.split(SPLIT).toSet(); val marker = MARKERS.firstOrNull { it in tokens }.orEmpty()
        val v = versionKey(s)
        return if (v.isEmpty()) "" else "$v|$marker"
    }
}
