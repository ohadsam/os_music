package com.ohadsam.osmusic.core.playlist

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.Norm
import com.ohadsam.osmusic.core.library.SongEntry
import java.util.Random

/** A named, ordered list of library songs. [temp] lists are scratch lists (e.g. "surprise me") that clean themselves up unless kept. [origin] says how it was made (for the "why this list" line). */
data class Playlist(val id: String, val name: String, val videoIds: List<String>, val createdAt: Long = 0, val temp: Boolean = false, val origin: String = "")

enum class PlaylistSort { TITLE, ARTIST, NEWEST, OLDEST, SHORTEST, LONGEST }

/** Playlist management as pure functions on [Library] (every change returns a new library). */
object Playlists {
    const val TEMP_DAYS = 7

    fun cleanName(s: String) = s.trim().replace(Regex("\\s+"), " ").take(40)

    /** A name nobody else uses: "Road trip", then "Road trip (2)"... */
    fun uniqueName(l: Library, wanted: String, except: String? = null): String {
        val base = cleanName(wanted)
        if (base.isEmpty()) return ""
        val taken = l.playlists.filter { it.id != except }.map { Norm.text(it.name) }.toSet()
        if (Norm.text(base) !in taken) return base
        var n = 2
        while (Norm.text("$base ($n)") in taken) n++
        return "$base ($n)"
    }

    private fun known(l: Library, ids: Collection<String>) = ids.filter { l.contains(it) }.distinct()
    private fun edit(l: Library, id: String, f: (Playlist) -> Playlist) = l.copy(playlists = l.playlists.map { if (it.id == id) f(it) else it })

    fun create(l: Library, id: String, name: String, ids: Collection<String>, now: Long, temp: Boolean = false, origin: String = ""): Library {
        val n = uniqueName(l, name); if (n.isEmpty() || l.playlists.any { it.id == id }) return l
        return l.copy(playlists = l.playlists + Playlist(id, n, known(l, ids), now, temp, origin))
    }
    fun rename(l: Library, id: String, name: String): Library { val n = uniqueName(l, name, id); return if (n.isEmpty()) l else edit(l, id) { it.copy(name = n) } }
    fun delete(l: Library, id: String) = l.copy(playlists = l.playlists.filter { it.id != id })
    /** A copy with a new id; the name gets the next free "(2)". */
    fun duplicate(l: Library, id: String, newId: String, now: Long): Library { val p = l.playlist(id) ?: return l; return create(l, newId, p.name, p.videoIds, now, origin = "copy") }
    /** Turns a scratch list into a normal one. */
    fun keep(l: Library, id: String) = edit(l, id) { it.copy(temp = false) }
    /** Forgets scratch lists older than [TEMP_DAYS] days. */
    fun pruneTemp(l: Library, now: Long) = l.copy(playlists = l.playlists.filter { !(it.temp && it.createdAt < now - TEMP_DAYS * 86_400_000L) })

    fun add(l: Library, id: String, ids: Collection<String>): Library = edit(l, id) { p -> p.copy(videoIds = p.videoIds + known(l, ids).filter { it !in p.videoIds }) }
    fun remove(l: Library, id: String, ids: Set<String>): Library = edit(l, id) { p -> p.copy(videoIds = p.videoIds.filter { it !in ids }) }
    fun move(l: Library, id: String, from: Int, to: Int): Library = edit(l, id) { p ->
        if (from !in p.videoIds.indices || to !in p.videoIds.indices || from == to) p else p.copy(videoIds = p.videoIds.toMutableList().also { it.add(to, it.removeAt(from)) })
    }
    /** Songs [from]..[to] (both included, 0-based) as a new list. */
    fun extractPart(l: Library, id: String, newId: String, name: String, from: Int, to: Int, now: Long): Library {
        val p = l.playlist(id) ?: return l
        val a = from.coerceAtLeast(0); val b = to.coerceAtMost(p.videoIds.lastIndex)
        return if (a > b) l else create(l, newId, name, p.videoIds.subList(a, b + 1), now, origin = "part")
    }
    /** A new list made of the chosen songs of [id] (not necessarily next to each other). */
    fun extractChosen(l: Library, id: String, newId: String, name: String, chosen: Set<String>, now: Long): Library {
        val p = l.playlist(id) ?: return l
        return create(l, newId, name, p.videoIds.filter { it in chosen }, now, origin = "part")
    }
    fun merge(l: Library, ids: List<String>, newId: String, name: String, now: Long): Library =
        create(l, newId, name, ids.flatMap { l.playlist(it)?.videoIds.orEmpty() }, now, origin = "merge")
    fun sorted(l: Library, id: String, by: PlaylistSort): Library = edit(l, id) { p ->
        val songs = p.videoIds.mapNotNull { l.song(it) }
        val s: List<SongEntry> = when (by) {
            PlaylistSort.TITLE -> songs.sortedBy { Norm.text(it.title) }
            PlaylistSort.ARTIST -> songs.sortedWith(compareBy({ Norm.text(it.artist) }, { Norm.text(it.title) }))
            PlaylistSort.NEWEST -> songs.sortedByDescending { it.addedAt }
            PlaylistSort.OLDEST -> songs.sortedBy { it.addedAt }
            PlaylistSort.SHORTEST -> songs.sortedBy { if (it.durationSec > 0) it.durationSec else Long.MAX_VALUE }
            PlaylistSort.LONGEST -> songs.sortedByDescending { it.durationSec }
        }
        p.copy(videoIds = s.map { it.videoId })
    }
    fun reversed(l: Library, id: String) = edit(l, id) { it.copy(videoIds = it.videoIds.reversed()) }

    /** The order to play: as listed, or a fair shuffle (same seed = same order, so "back" works). [startAt] stays first when given. */
    fun playOrder(ids: List<String>, shuffle: Boolean, seed: Long, startAt: String? = null): List<String> {
        if (!shuffle) return ids
        val r = ids.toMutableList().also { java.util.Collections.shuffle(it, Random(seed)) }
        if (startAt != null && startAt in r) { r.remove(startAt); r.add(0, startAt) }
        return r
    }

    /** Total length in seconds of the known lengths, and how many songs have no length. */
    fun totalSec(l: Library, id: String): Pair<Long, Int> { val s = l.playlistSongs(id); return s.sumOf { it.durationSec } to s.count { it.durationSec <= 0 } }

    /** Songs that fill about [minutes] (a "30 minutes of calm" list): takes songs in the given order until the next would overshoot by more than 20 %. */
    fun fitMinutes(songs: List<SongEntry>, minutes: Int): List<SongEntry> {
        val target = minutes * 60L; val out = ArrayList<SongEntry>(); var sum = 0L
        for (s in songs) { if (s.durationSec <= 0) continue; if (sum + s.durationSec > target * 12 / 10 && out.isNotEmpty()) continue; out += s; sum += s.durationSec; if (sum >= target) break }
        return out
    }
}
