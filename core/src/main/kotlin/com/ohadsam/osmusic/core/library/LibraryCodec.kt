package com.ohadsam.osmusic.core.library

/** One tolerant text file for the library (no JSON library in :core): a version line, then one line per record. Unknown/broken lines are skipped, never fatal. */
object LibraryCodec {
    private fun esc(s: String) = s.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A").replace("\r", "%0D")
    private fun unesc(s: String) = s.replace("%0D", "\r").replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")

    fun encode(l: Library): String = buildString {
        append("OSMLIB|1\n")
        l.folders.forEach { append("F|${esc(it.id)}|${esc(it.name)}\n") }
        append("D|${esc(l.rules.defaultFolderId.orEmpty())}|${if (l.rules.learn) 1 else 0}\n")
        l.rules.byArtist.forEach { (a, f) -> append("R|${esc(a)}|${esc(f)}\n") }
        l.songs.forEach { s ->
            append("S|${esc(s.videoId)}|${esc(s.originalTitle)}|${esc(s.artist)}|${esc(s.customTitle.orEmpty())}|${s.durationSec}|${s.addedAt}|${s.lastPlayedAt}|${s.playCount}|${if (s.favorite) 1 else 0}|${esc(s.folderId.orEmpty())}\n")
        }
    }

    fun decode(text: String?): Library {
        if (text.isNullOrBlank()) return Library()
        val lines = text.lines()
        if (lines.firstOrNull()?.startsWith("OSMLIB|") != true) return Library()
        var folders = emptyList<Folder>(); var rules = FilingRules(); val songs = ArrayList<SongEntry>(); val byArtist = LinkedHashMap<String, String>()
        for (line in lines.drop(1)) {
            val p = line.split('|')
            try {
                when (p[0]) {
                    "F" -> if (p.size == 3) folders = folders + Folder(unesc(p[1]), unesc(p[2]))
                    "D" -> if (p.size == 3) rules = rules.copy(defaultFolderId = unesc(p[1]).ifEmpty { null }, learn = p[2] != "0")
                    "R" -> if (p.size == 3) byArtist[unesc(p[1])] = unesc(p[2])
                    "S" -> if (p.size == 11 && YouTubeIdOk(unesc(p[1]))) songs += SongEntry(
                        id = "yt:" + unesc(p[1]), videoId = unesc(p[1]), originalTitle = unesc(p[2]), artist = unesc(p[3]), customTitle = unesc(p[4]).ifEmpty { null },
                        durationSec = p[5].toLong(), addedAt = p[6].toLong(), lastPlayedAt = p[7].toLong(), playCount = p[8].toInt().coerceAtLeast(0),
                        favorite = p[9] == "1", folderId = unesc(p[10]).ifEmpty { null },
                    )
                }
            } catch (_: NumberFormatException) { /* skip a damaged line */ }
        }
        val ids = folders.map { it.id }.toSet()
        return Library(songs.distinctBy { it.videoId }.map { if (it.folderId != null && it.folderId !in ids) it.copy(folderId = null) else it }, folders, rules.copy(byArtist = byArtist.filterValues { it in ids }, defaultFolderId = rules.defaultFolderId?.takeIf { it in ids }))
    }

    private fun YouTubeIdOk(id: String) = com.ohadsam.osmusic.core.youtube.YouTubeLink.isVideoId(id)
}
