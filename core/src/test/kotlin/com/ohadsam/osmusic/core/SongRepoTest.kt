package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.*
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class SongRepoTest {
    private fun base(): Library {
        var l = Library()
        l = l.add(Track("bbbbbbbbbbb", "Hello", "Adele", 200), 0).add(Track("ccccccccccc", "Hello", "Adele", 203), 0).add(Track("ddddddddddd", "Hello", "Adele", 400), 0).add(Track("eeeeeeeeeee", "Other", "Someone", 100), 0)
        return Cleanup.markSaved(l, "bbbbbbbbbbb", "file:///x/songs/bbbbbbbbbbb.m4a", 4000, 1)
    }

    @Test fun fileKeyIsTheNameOfTheFile() {
        assertEquals("abc", SongRepo.fileKey("file:///x/songs/abc.m4a")); assertNull(SongRepo.fileKey(null)); assertNull(SongRepo.fileKey("file:///x/"))
    }

    @Test fun sameRecordingUnderAnotherIdIsLinkedNotDownloaded() {
        val l = base()
        assertEquals(SongRepo.Plan.Have, SongRepo.plan(l, "bbbbbbbbbbb"))
        assertEquals(SongRepo.Plan.Link("bbbbbbbbbbb"), SongRepo.plan(l, "ccccccccccc"))      // same title/artist, length within 6 s
        assertEquals(SongRepo.Plan.Download, SongRepo.plan(l, "ddddddddddd"))                  // a very different length is another version
        assertEquals(SongRepo.Plan.Download, SongRepo.plan(l, "eeeeeeeeeee"))
        assertEquals(SongRepo.Plan.Download, SongRepo.plan(l, "zzzzzzzzzzz"))                  // unknown id
    }

    @Test fun releasingHandsTheFileToAnotherHolderOrDeletesIt() {
        val aliases = mapOf("c" to "b", "d" to "b")
        val own = SongRepo.release(aliases, "b")
        assertFalse(own.deleteOwn); assertEquals("c", own.promoteTo); assertEquals(setOf("d"), own.repoint)
        val pointer = SongRepo.release(aliases, "c"); assertTrue(pointer.dropAlias); assertFalse(pointer.deleteOwn)
        val alone = SongRepo.release(emptyMap(), "x"); assertTrue(alone.deleteOwn); assertNull(alone.promoteTo)
    }

    @Test fun exclusiveSongsAreOnlyThoseInNoOtherListAndNotFavourites() {
        var l = base()
        l = Playlists.create(l, "p1", "One", listOf("bbbbbbbbbbb", "ccccccccccc", "eeeeeeeeeee"), 0)
        l = Playlists.create(l, "p2", "Two", listOf("ccccccccccc"), 0).toggleFavorite("eeeeeeeeeee")
        assertEquals(listOf("bbbbbbbbbbb"), SongRepo.exclusive(l, "p1").map { it.videoId })
        assertEquals(emptyList(), SongRepo.exclusive(l, "p2").map { it.videoId })
        assertEquals(emptyList(), SongRepo.exclusive(l, "none"))
    }

    @Test fun missingIsWhatHasNoCopyYet() {
        val l = Playlists.create(base(), "p1", "One", listOf("bbbbbbbbbbb", "ccccccccccc", "eeeeeeeeeee"), 0)
        assertEquals(listOf("ccccccccccc", "eeeeeeeeeee"), SongRepo.missing(l, "p1").map { it.videoId })
    }

    @Test fun classifyTagsAndFilesByTheArtistRule() {
        var l = base().addFolder("f1", "Adele").let { it.copy(rules = it.rules.copy(byArtist = mapOf(Norm.text("Adele") to "f1"))) }
        l = l.copy(songs = l.songs.map { it.copy(folderId = null) })
        val out = SongRepo.classify(l, listOf("ccccccccccc"))
        assertEquals("f1", out.song("ccccccccccc")!!.folderId)
        assertNull(out.song("eeeeeeeeeee")!!.folderId)       // not in the list: untouched
    }

    @Test fun linkedSongsShareOneFileInTheSpaceCount() {
        var l = base()
        l = Cleanup.markSaved(l, "ccccccccccc", "file:///x/songs/bbbbbbbbbbb.m4a", 4000, 2)   // c points at b's file
        assertEquals(1, Cleanup.count(l)); assertEquals(4000L, Cleanup.used(l))
    }
}
