package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.playlist.Playlist

/** One tolerant text file for the library (no JSON library in :core): a version line, then one line per record. Unknown/broken lines are skipped, never fatal. */
object LibraryCodec {
    private fun esc(s: String) = s.replace("%", "%25").replace("|", "%7C").replace("\n", "%0A").replace("\r", "%0D")
    private fun unesc(s: String) = s.replace("%0D", "\r").replace("%0A", "\n").replace("%7C", "|").replace("%25", "%")

    fun encode(l: Library): String = buildString {
        append("OSMLIB|5\n")
        l.tagDefs.forEach { append("T|${esc(it.id)}|${esc(it.he)}|${esc(it.en)}|${if (it.hidden) 1 else 0}|${if (it.builtin) 1 else 0}\n") }
        l.folders.forEach { append("F|${esc(it.id)}|${esc(it.name)}\n") }
        append("D|${esc(l.rules.defaultFolderId.orEmpty())}|${if (l.rules.learn) 1 else 0}\n")
        l.rules.byArtist.forEach { (a, f) -> append("R|${esc(a)}|${esc(f)}\n") }
        l.playlists.forEach { append("P|${esc(it.id)}|${esc(it.name)}|${it.createdAt}|${if (it.temp) 1 else 0}|${esc(it.origin)}|${it.videoIds.joinToString(",") { v -> esc(v) }}\n") }
        l.songs.forEach { s ->
            if (s.hasExtras()) append("X|${esc(s.videoId)}|${s.speed}|${s.volume}|${esc(s.thumb)}|${s.uploadedMs}|${esc(s.file.orEmpty())}|${s.fileBytes}|${s.savedAt}|${if (s.archived) 1 else 0}\n")
            append("S|${esc(s.videoId)}|${esc(s.originalTitle)}|${esc(s.artist)}|${esc(s.customTitle.orEmpty())}|${s.durationSec}|${s.addedAt}|${s.lastPlayedAt}|${s.playCount}|${if (s.favorite) 1 else 0}|${esc(s.folderId.orEmpty())}|${s.manualTags.joinToString(",") { esc(it) }}|${s.autoTags.joinToString(",") { esc(it) }}|${s.blockedTags.joinToString(",") { esc(it) }}|${if (s.device) 1 else 0}|${esc(s.fileUri.orEmpty())}\n")
        }
    }

    private fun SongEntry.hasExtras() = speed != 1f || volume != 1f || thumb.isNotEmpty() || uploadedMs != 0L || file != null || archived

    fun decode(text: String?): Library {
        if (text.isNullOrBlank()) return Library()
        val lines = text.lines()
        if (lines.firstOrNull()?.startsWith("OSMLIB|") != true) return Library()
        val extras = HashMap<String, List<String>>()
        var folders = emptyList<Folder>(); var rules = FilingRules(); var tagDefs = emptyList<TagDef>(); val songs = ArrayList<SongEntry>(); val lists = ArrayList<Playlist>(); val byArtist = LinkedHashMap<String, String>()
        for (line in lines.drop(1)) {
            val p = line.split('|')
            try {
                when (p[0]) {
                    "F" -> if (p.size == 3) folders = folders + Folder(unesc(p[1]), unesc(p[2]))
                    "D" -> if (p.size == 3) rules = rules.copy(defaultFolderId = unesc(p[1]).ifEmpty { null }, learn = p[2] != "0")
                    "R" -> if (p.size == 3) byArtist[unesc(p[1])] = unesc(p[2])
                    "P" -> if (p.size == 7) lists += Playlist(unesc(p[1]), unesc(p[2]), p[6].split(',').filter { it.isNotEmpty() }.map(::unesc), p[3].toLong(), p[4] == "1", unesc(p[5]))
                    "X" -> if (p.size == 10) extras[unesc(p[1])] = p
                    "T" -> if (p.size == 6) tagDefs = tagDefs + TagDef(unesc(p[1]), unesc(p[2]), unesc(p[3]), p[4] == "1", p[5] == "1")
                    "S" -> if ((p.size == 11 || p.size == 14 || p.size == 16) && YouTubeIdOk(unesc(p[1]))) songs += SongEntry(
                        id = (if (p.size == 16 && p[14] == "1") "file:" else "yt:") + unesc(p[1]), videoId = unesc(p[1]), originalTitle = unesc(p[2]), artist = unesc(p[3]), customTitle = unesc(p[4]).ifEmpty { null },
                        durationSec = p[5].toLong(), addedAt = p[6].toLong(), lastPlayedAt = p[7].toLong(), playCount = p[8].toInt().coerceAtLeast(0),
                        favorite = p[9] == "1", folderId = unesc(p[10]).ifEmpty { null },
                        manualTags = if (p.size >= 14) set(p[11]) else emptySet(), autoTags = if (p.size >= 14) set(p[12]) else emptySet(), blockedTags = if (p.size >= 14) set(p[13]) else emptySet(),
                        device = p.size == 16 && p[14] == "1", fileUri = if (p.size == 16) unesc(p[15]).ifEmpty { null } else null,
                    )
                }
            } catch (_: NumberFormatException) { /* skip a damaged line */ }
        }
        for (i in songs.indices) extras[songs[i].videoId]?.let { x -> try {
            songs[i] = songs[i].copy(speed = x[2].toFloat().coerceIn(0.5f, 2f), volume = x[3].toFloat().coerceIn(0f, 1f), thumb = unesc(x[4]), uploadedMs = x[5].toLong(), file = unesc(x[6]).ifEmpty { null }, fileBytes = x[7].toLong().coerceAtLeast(0), savedAt = x[8].toLong(), archived = x[9] == "1")
        } catch (_: NumberFormatException) { /* keep defaults */ } }
        val have = songs.map { it.videoId }.toSet()
        val ids = folders.map { it.id }.toSet()
        val oldFormat = lines.first() == "OSMLIB|1" // saved before tags existed: start from the built-in tags and tag every song once
        val defs = if (oldFormat) Taxonomy.defaults else tagDefs
        val tagIds = defs.map { it.id }.toSet()
        val lib = Library(songs.distinctBy { it.videoId }.map { if (it.folderId != null && it.folderId !in ids) it.copy(folderId = null) else it }, folders, rules.copy(byArtist = byArtist.filterValues { it in ids }, defaultFolderId = rules.defaultFolderId?.takeIf { it in ids }), defs, lists.filter { l -> l.id.isNotEmpty() && l.name.isNotEmpty() }.distinctBy { it.id }.map { l -> l.copy(videoIds = l.videoIds.filter { v -> v in have }.distinct()) })
            .let { l -> l.copy(songs = l.songs.map { it.copy(manualTags = it.manualTags.filter { t -> t in tagIds }.toSet(), autoTags = it.autoTags.filter { t -> t in tagIds }.toSet(), blockedTags = it.blockedTags.filter { t -> t in tagIds }.toSet()) }) }
        return if (oldFormat) lib.autoTagAll() else lib
    }

    private fun set(s: String) = s.split(',').filter { it.isNotEmpty() }.map(::unesc).toSet()

    private fun YouTubeIdOk(id: String) = com.ohadsam.osmusic.core.youtube.YouTubeLink.isVideoId(id)
}
