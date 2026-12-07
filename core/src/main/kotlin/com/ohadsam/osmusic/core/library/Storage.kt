package com.ohadsam.osmusic.core.library

/** Saved copies on the phone: sizes, the cleanup suggestion and the changes of a song's saved copy. Pure. */
object Bytes {
    /** [format] as an isolated left-to-right run, so "7.8 MB" keeps its order inside Hebrew text. */
    fun display(n: Long): String = "\u2066" + format(n) + "\u2069"

    /** "950 B", "12.3 KB", "4.0 MB", "1.20 GB" (one decimal below a gigabyte). */
    fun format(n: Long): String {
        val v = n.coerceAtLeast(0).toDouble()
        return when {
            v < 1024 -> "${v.toLong()} B"
            v < 1024 * 1024 -> "%.1f KB".format(java.util.Locale.US, v / 1024)
            v < 1024.0 * 1024 * 1024 -> "%.1f MB".format(java.util.Locale.US, v / 1024 / 1024)
            else -> "%.2f GB".format(java.util.Locale.US, v / 1024 / 1024 / 1024)
        }
    }
}

enum class Why { NEVER_PLAYED, NOT_PLAYED_LONG, OVER_BUDGET }

/** One saved copy worth cleaning, and why. [days] is how long it has been unused. */
data class Suggestion(val videoId: String, val why: Why, val days: Int, val bytes: Long)

object Cleanup {
    const val STALE_DAYS = 60
    const val DAY = 86_400_000L

    const val FORGOTTEN_DAYS = 365

    /**
     * Songs in the library nobody has played for [days] days (or never, and added longer ago than that): never favourites, never songs that sit in a playlist, never archived.
     * Oldest forgotten first. A suggestion only: the person confirms before anything is removed.
     */
    fun forgotten(l: Library, now: Long, days: Int = FORGOTTEN_DAYS): List<SongEntry> {
        val inLists = l.playlists.flatMap { it.videoIds }.toSet()
        return l.songs.filter { s ->
            !s.favorite && !s.archived && s.videoId !in inLists && now - maxOf(s.lastPlayedAt, s.addedAt) > days * DAY
        }.sortedBy { maxOf(it.lastPlayedAt, it.addedAt) }
    }

    /** Space and number of files on the phone: songs that share one file (the smart repository) count it once. */
    fun used(l: Library): Long = l.songs.filter { it.file != null }.distinctBy { it.file }.sumOf { it.fileBytes }
    fun count(l: Library): Int = l.songs.filter { it.file != null }.distinctBy { it.file }.size

    private fun lastUse(s: SongEntry) = maxOf(s.lastPlayedAt, s.savedAt, s.addedAt)

    /**
     * Saved copies that were not played for [staleDays] days (never favourites), biggest first; and, when a [budgetBytes] is set and exceeded,
     * the least recently used others until the total fits. Nothing here deletes anything: the person chooses per song.
     */
    fun suggest(l: Library, now: Long, staleDays: Int = STALE_DAYS, budgetBytes: Long = 0): List<Suggestion> {
        val saved = l.songs.filter { it.file != null && !it.favorite }
        val stale = saved.filter { now - lastUse(it) >= staleDays * DAY }
            .map { Suggestion(it.videoId, if (it.playCount == 0) Why.NEVER_PLAYED else Why.NOT_PLAYED_LONG, ((now - lastUse(it)) / DAY).toInt(), it.fileBytes) }
            .sortedByDescending { it.bytes }
        if (budgetBytes <= 0) return stale
        var total = used(l) - stale.sumOf { it.bytes }
        val extra = ArrayList<Suggestion>()
        for (s in saved.filter { a -> stale.none { it.videoId == a.videoId } }.sortedBy { lastUse(it) }) {
            if (total <= budgetBytes) break
            extra += Suggestion(s.videoId, Why.OVER_BUDGET, ((now - lastUse(s)) / DAY).toInt().coerceAtLeast(0), s.fileBytes); total -= s.fileBytes
        }
        return stale + extra
    }

    private fun edit(l: Library, id: String, f: (SongEntry) -> SongEntry) = l.copy(songs = l.songs.map { if (it.videoId == id) f(it) else it })

    /** The song has a saved copy ([file] is its address). */
    fun markSaved(l: Library, id: String, file: String, bytes: Long, now: Long) = edit(l, id) { it.copy(file = file, fileBytes = bytes.coerceAtLeast(0), savedAt = now) }
    /** The saved copy is gone; the link, tags, folder and history stay. */
    fun deleteFile(l: Library, id: String) = edit(l, id) { it.copy(file = null, fileBytes = 0, savedAt = 0) }
    /** Moves a song out of the lists into the archive (its saved copy is removed to free space; link and tags stay). */
    fun archive(l: Library, id: String) = deleteFile(l, id).let { edit(it, id) { s -> s.copy(archived = true) } }
    /**
     * Makes the library agree with the disk: a song whose file is on disk but not recorded gets it recorded, a recorded file that is gone is forgotten
     * (link, tags and the rest stay). [onDisk] maps video id to (file address, size).
     */
    fun reconcile(l: Library, onDisk: Map<String, Pair<String, Long>>, now: Long): Library = l.copy(songs = l.songs.map { s ->
        val d = onDisk[s.videoId]
        when {
            d != null && s.file != d.first -> s.copy(file = d.first, fileBytes = d.second, savedAt = if (s.savedAt > 0) s.savedAt else now)
            d != null && s.fileBytes != d.second -> s.copy(fileBytes = d.second)
            d == null && s.file != null -> s.copy(file = null, fileBytes = 0, savedAt = 0)
            else -> s
        }
    })
    fun unarchive(l: Library, id: String) = edit(l, id) { it.copy(archived = false) }
}
