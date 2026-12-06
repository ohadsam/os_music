package com.ohadsam.osmusic.core.library

import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.youtube.Track

/** A song the person keeps. [customTitle] (if any) is what is shown; [originalTitle] never changes so "restore the original" always works. */
data class SongEntry(
    val id: String, val videoId: String, val originalTitle: String, val artist: String, val durationSec: Long,
    val addedAt: Long, val customTitle: String? = null, val lastPlayedAt: Long = 0, val playCount: Int = 0,
    val favorite: Boolean = false, val folderId: String? = null,
    val manualTags: Set<String> = emptySet(), val autoTags: Set<String> = emptySet(), val blockedTags: Set<String> = emptySet(),
    val device: Boolean = false, val fileUri: String? = null,
    /** Per-song playback (1 = normal) and what search knew about it. */
    val speed: Float = 1f, val volume: Float = 1f, val thumb: String = "", val uploadedMs: Long = 0,
    /** Saved copy on the phone (P3c-2): file name inside the app's songs folder, size, when saved, and whether the song is in the archive. */
    val file: String? = null, val fileBytes: Long = 0, val savedAt: Long = 0, val archived: Boolean = false,
) {
    /** What the song is tagged with now: the person's tags plus automatic ones they did not remove. */
    val tags: Set<String> get() = manualTags + (autoTags - blockedTags)
    val title: String get() = customTitle?.takeIf { it.isNotBlank() } ?: originalTitle
    /** A saved copy plays from its file (no network); a phone file from its own address. */
    fun toTrack() = Track(videoId, title, artist, durationSec, fileUri ?: file, device, thumb, uploadedMs)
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
    data object Archived : View
    data class OfFolder(val id: String) : View
}

/** The whole library as an immutable value: every change returns a new one (easy to test, easy to save). */
data class Library(val songs: List<SongEntry> = emptyList(), val folders: List<Folder> = emptyList(), val rules: FilingRules = FilingRules(), val tagDefs: List<TagDef> = Taxonomy.defaults, val playlists: List<Playlist> = emptyList()) {
    fun playlist(id: String) = playlists.firstOrNull { it.id == id }
    /** The songs of a playlist, in its order (songs that are gone are skipped). */
    fun playlistSongs(id: String): List<SongEntry> = playlist(id)?.videoIds?.mapNotNull { song(it) }.orEmpty()

    /** Both languages of every tag of the song, so searching "יום הולדת" or "birthday" finds the same songs. */
    fun tagNames(s: SongEntry): List<String> = s.tags.mapNotNull { id -> tagDef(id) }.flatMap { listOf(it.he, it.en) }

    fun song(videoId: String) = songs.firstOrNull { it.videoId == videoId }
    fun contains(videoId: String) = song(videoId) != null

    /** Adds a song (no duplicates), filed by the artist rule, else the default folder. */
    fun add(t: Track, now: Long): Library {
        if (contains(t.id)) return this
        val artist = NameSuggester.cleanArtist(t.artist)
        val folder = (rules.byArtist[Norm.text(artist)] ?: rules.defaultFolderId)?.takeIf { f -> folders.any { it.id == f } }
        val e = SongEntry((if (t.device) "file:" else "yt:") + t.id, t.id, t.title, artist, t.durationSec, now, folderId = folder, device = t.device, fileUri = t.fileUri, thumb = t.thumb, uploadedMs = t.uploadedMs)
        return copy(songs = songs + e.copy(autoTags = autoTagsOf(e)))
    }

    /** What the person's own tag corrections teach about one artist: a tag removed from at least [LESSON_MIN] of their songs is no longer suggested for them (off), a tag added by hand to at least that many is suggested for them (on). */
    data class Lessons(val off: Set<String> = emptySet(), val on: Set<String> = emptySet())
    fun lessonsFor(artist: String): Lessons {
        val key = Norm.text(artist); if (key.isBlank()) return Lessons()
        val same = songs.filter { Norm.text(it.artist) == key }
        fun common(pick: (SongEntry) -> Set<String>) = same.flatMap(pick).groupingBy { it }.eachCount().filterValues { it >= LESSON_MIN }.keys.filter { id -> tagDef(id) != null }.toSet()
        return Lessons(off = common { it.blockedTags }, on = common { it.manualTags })
    }

    private fun autoTagsOf(e: SongEntry): Set<String> {
        val l = lessonsFor(e.artist)
        return (AutoTagger.suggest(e.title, e.artist, tagDefs).map { it.tagId }.toSet() - l.off) + (l.on - e.manualTags)
    }

    /** Re-runs the automatic tagger on every song (after tags change, or on a library saved before tagging existed). Manual choices are never touched. */
    fun autoTagAll() = copy(songs = songs.map { it.copy(autoTags = autoTagsOf(it)) })

    fun tagDef(id: String) = tagDefs.firstOrNull { it.id == id }

    fun remove(videoId: String) = copy(songs = songs.filter { it.videoId != videoId }, playlists = playlists.map { p -> if (videoId in p.videoIds) p.copy(videoIds = p.videoIds - videoId) else p })
    /** Puts another video in place of one that is gone: tags, favourite, folder, play count, names and playlist places all stay; only what belongs to the video changes. */
    fun replaceVideo(oldId: String, t: com.ohadsam.osmusic.core.youtube.Track): Library =
        if (songs.any { it.videoId == t.id }) this else copy(
            songs = songs.map { if (it.videoId == oldId) it.copy(videoId = t.id, durationSec = t.durationSec.takeIf { d -> d > 0 } ?: it.durationSec, thumb = t.thumb.ifEmpty { it.thumb }, uploadedMs = t.uploadedMs) else it },
            playlists = playlists.map { p -> if (oldId in p.videoIds) p.copy(videoIds = p.videoIds.map { v -> if (v == oldId) t.id else v }) else p },
        )

    private fun edit(videoId: String, f: (SongEntry) -> SongEntry) = copy(songs = songs.map { if (it.videoId == videoId) f(it) else it })

    /** Blank or equal-to-original clears the custom name. */
    fun rename(videoId: String, name: String) = edit(videoId) { it.copy(customTitle = name.trim().take(120).takeIf { n -> n.isNotEmpty() && n != it.originalTitle }) }
    fun restoreName(videoId: String) = edit(videoId) { it.copy(customTitle = null) }

    // ---- tags on a song: what the person does always wins over the automatic tagger
    fun addSongTag(videoId: String, tagId: String): Library = if (tagDef(tagId) == null) this else edit(videoId) { it.copy(manualTags = it.manualTags + tagId, blockedTags = it.blockedTags - tagId) }
    fun removeSongTag(videoId: String, tagId: String): Library = edit(videoId) { it.copy(manualTags = it.manualTags - tagId, blockedTags = if (tagId in it.autoTags) it.blockedTags + tagId else it.blockedTags) }
    fun addTagToSongs(videoIds: Set<String>, tagId: String): Library = videoIds.fold(this) { l, v -> l.addSongTag(v, tagId) }

    // ---- tag management
    fun addTag(id: String, he: String, en: String): Library {
        val h = he.trim().take(30); val e = en.trim().take(30)
        if ((h.isEmpty() && e.isEmpty()) || tagDefs.any { it.id == id }) return this
        val clash = tagDefs.any { Norm.text(it.he) == Norm.text(h.ifEmpty { e }) || Norm.text(it.en) == Norm.text(e.ifEmpty { h }) }
        return if (clash) this else copy(tagDefs = tagDefs + TagDef(id, h.ifEmpty { e }, e.ifEmpty { h })).autoTagAll()
    }
    fun editTag(id: String, he: String, en: String): Library {
        val h = he.trim().take(30); val e = en.trim().take(30)
        if (h.isEmpty() || e.isEmpty()) return this
        return copy(tagDefs = tagDefs.map { if (it.id == id) it.copy(he = h, en = e) else it }).autoTagAll()
    }
    fun hideTag(id: String, hidden: Boolean) = copy(tagDefs = tagDefs.map { if (it.id == id) it.copy(hidden = hidden) else it })
    /** Deleting removes the tag from every song; a built-in tag can be brought back with [resetTags]. */
    fun deleteTag(id: String) = copy(tagDefs = tagDefs.filter { it.id != id }, songs = songs.map { it.copy(manualTags = it.manualTags - id, autoTags = it.autoTags - id, blockedTags = it.blockedTags - id) })
    /** [from] disappears and its songs get [into] (kept as the person's own choice). */
    fun mergeTags(from: String, into: String): Library {
        if (from == into || tagDef(from) == null || tagDef(into) == null) return this
        return copy(songs = songs.map { s -> if (from in s.tags) s.copy(manualTags = s.manualTags + into, blockedTags = s.blockedTags - into) else s }).deleteTag(from)
    }
    /** Brings back deleted built-in tags and their names; custom tags and every song's own choices stay. */
    fun resetTags(): Library {
        val back = Taxonomy.defaults.map { d -> tagDefs.firstOrNull { it.id == d.id }?.let { d.copy(hidden = false) } ?: d }
        return copy(tagDefs = back + tagDefs.filter { !it.builtin }).autoTagAll()
    }
    /** Tags that at least one song has, in the person's order (for the filter chips). */
    fun usedTags(): List<TagDef> { val used = songs.flatMap { it.tags }.toSet(); return tagDefs.filter { it.id in used && !it.hidden } }
    fun toggleFavorite(videoId: String) = edit(videoId) { it.copy(favorite = !it.favorite) }
    /** Speed (0.5-2) and volume (0-1) this song always plays at. */
    fun setPlayback(videoId: String, speed: Float, volume: Float) = edit(videoId) { it.copy(speed = speed.coerceIn(0.5f, 2f), volume = volume.coerceIn(0f, 1f)) }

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
    fun list(view: View, query: String = "", now: Long = 0, oldDays: Int = 60, tagFilter: Set<String> = emptySet(), matchAll: Boolean = true): List<SongEntry> {
        val live = songs.filter { !it.archived }
        val base = when (view) {
            View.Archived -> songs.filter { it.archived }.sortedBy { Norm.text(it.title) }
            View.All -> live.sortedBy { Norm.text(it.title) }
            View.Recent -> live.sortedByDescending { it.addedAt }
            View.MostPlayed -> live.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
            View.Favorites -> live.filter { it.favorite }.sortedBy { Norm.text(it.title) }
            View.Old -> live.filter { (it.lastPlayedAt.takeIf { t -> t > 0 } ?: it.addedAt) < now - oldDays * 86_400_000L }.sortedBy { it.lastPlayedAt }
            View.Unfiled -> live.filter { it.folderId == null }.sortedBy { Norm.text(it.title) }
            is View.OfFolder -> live.filter { it.folderId == view.id }.sortedBy { Norm.text(it.title) }
        }
        val byTag = if (tagFilter.isEmpty()) base else base.filter { s -> if (matchAll) tagFilter.all { it in s.tags } else tagFilter.any { it in s.tags } }
        return if (query.isBlank()) byTag else byTag.filter { Norm.matches(listOf(it.title, it.originalTitle, it.artist) + tagNames(it), query) }
    }

    companion object { const val LESSON_MIN = 2 }
}
