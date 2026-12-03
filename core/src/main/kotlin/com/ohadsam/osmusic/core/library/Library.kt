package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.youtube.Track

/** A song the person keeps. [customTitle] (if any) is what is shown; [originalTitle] never changes so "restore the original" always works. */
data class SongEntry(
    val id: String, val videoId: String, val originalTitle: String, val artist: String, val durationSec: Long,
    val addedAt: Long, val customTitle: String? = null, val lastPlayedAt: Long = 0, val playCount: Int = 0,
    val favorite: Boolean = false, val folderId: String? = null,
) {
    val title: String get() = customTitle?.takeIf { it.isNotBlank() } ?: originalTitle
    fun toTrack() = Track(videoId, title, artist, durationSec)
}

data class Folder(val id: String, val name: String)

/** Filing rules: songs by an artist go to the folder the person last used for that artist; new songs without a rule go to [defaultFolderId]. */
data class FilingRules(val byArtist: Map<String, String> = emptyMap(), val defaultFolderId: String? = null, val learn: Boolean = true)

/** What the library list can show: the built-in smart views or one of the person's folders. */
sealed interface View {
    data object All : View
    data object Recent : View
    data object MostPlayed : View
    data object Favorites : View
    data object Old : View
    data object Unfiled : View
    data class OfFolder(val id: String) : View
}

/** The whole library as an immutable value: every change returns a new one (easy to test, easy to save). */
data class Library(val songs: List<SongEntry> = emptyList(), val folders: List<Folder> = emptyList(), val rules: FilingRules = FilingRules()) {
    fun song(videoId: String) = songs.firstOrNull { it.videoId == videoId }
    fun contains(videoId: String) = song(videoId) != null

    /** Adds a song (no duplicates), filed by the artist rule, else the default folder. */
    fun add(t: Track, now: Long): Library {
        if (contains(t.id)) return this
        val artist = NameSuggester.cleanArtist(t.artist)
        val folder = (rules.byArtist[Norm.text(artist)] ?: rules.defaultFolderId)?.takeIf { f -> folders.any { it.id == f } }
        return copy(songs = songs + SongEntry("yt:${t.id}", t.id, t.title, artist, t.durationSec, now, folderId = folder))
    }

    fun remove(videoId: String) = copy(songs = songs.filter { it.videoId != videoId })
    private fun edit(videoId: String, f: (SongEntry) -> SongEntry) = copy(songs = songs.map { if (it.videoId == videoId) f(it) else it })

    /** Blank or equal-to-original clears the custom name. */
    fun rename(videoId: String, name: String) = edit(videoId) { it.copy(customTitle = name.trim().take(120).takeIf { n -> n.isNotEmpty() && n != it.originalTitle }) }
    fun restoreName(videoId: String) = edit(videoId) { it.copy(customTitle = null) }
    fun toggleFavorite(videoId: String) = edit(videoId) { it.copy(favorite = !it.favorite) }
    fun recordPlay(videoId: String, now: Long) = edit(videoId) { it.copy(playCount = it.playCount + 1, lastPlayedAt = now) }

    /** Moves a song; with learning on, remembers "this artist -> this folder" for the next new songs. */
    fun move(videoId: String, folderId: String?): Library {
        val s = song(videoId) ?: return this
        if (folderId != null && folders.none { it.id == folderId }) return this
        val key = Norm.text(s.artist)
        val rules2 = if (rules.learn && key.isNotEmpty()) rules.copy(byArtist = if (folderId == null) rules.byArtist - key else rules.byArtist + (key to folderId)) else rules
        return edit(videoId) { it.copy(folderId = folderId) }.copy(rules = rules2)
    }

    fun addFolder(id: String, name: String): Library {
        val n = name.trim().take(40)
        return if (n.isEmpty() || folders.any { Norm.text(it.name) == Norm.text(n) }) this else copy(folders = folders + Folder(id, n))
    }
    fun renameFolder(id: String, name: String): Library {
        val n = name.trim().take(40)
        return if (n.isEmpty() || folders.any { it.id != id && Norm.text(it.name) == Norm.text(n) }) this else copy(folders = folders.map { if (it.id == id) it.copy(name = n) else it })
    }
    /** Deleting a folder keeps its songs (they become unfiled) and forgets rules that pointed to it. */
    fun deleteFolder(id: String) = copy(
        folders = folders.filter { it.id != id }, songs = songs.map { if (it.folderId == id) it.copy(folderId = null) else it },
        rules = rules.copy(byArtist = rules.byArtist.filterValues { it != id }, defaultFolderId = rules.defaultFolderId?.takeIf { it != id }),
    )
    fun setDefaultFolder(id: String?) = copy(rules = rules.copy(defaultFolderId = id?.takeIf { f -> folders.any { it.id == f } }))
    fun setLearn(on: Boolean) = copy(rules = rules.copy(learn = on))

    /** Songs of a view, filtered by an optional search text (display name, original name, artist; he/en, no niqqud). */
    fun list(view: View, query: String = "", now: Long = 0, oldDays: Int = 60): List<SongEntry> {
        val base = when (view) {
            View.All -> songs.sortedBy { Norm.text(it.title) }
            View.Recent -> songs.sortedByDescending { it.addedAt }
            View.MostPlayed -> songs.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
            View.Favorites -> songs.filter { it.favorite }.sortedBy { Norm.text(it.title) }
            View.Old -> songs.filter { (it.lastPlayedAt.takeIf { t -> t > 0 } ?: it.addedAt) < now - oldDays * 86_400_000L }.sortedBy { it.lastPlayedAt }
            View.Unfiled -> songs.filter { it.folderId == null }.sortedBy { Norm.text(it.title) }
            is View.OfFolder -> songs.filter { it.folderId == view.id }.sortedBy { Norm.text(it.title) }
        }
        return if (query.isBlank()) base else base.filter { Norm.matches(listOf(it.title, it.originalTitle, it.artist), query) }
    }
}
