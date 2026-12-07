package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.*
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class StorageTest {
    private val D = Cleanup.DAY
    private fun lib(): Library = listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc", "ddddddddddd").foldIndexed(Library()) { i, l, id -> l.add(Track(id, "Song $i", "Artist $i", 200), 0) }

    @Test fun bytesFormat() {
        assertEquals("950 B", Bytes.format(950)); assertEquals("1.5 KB", Bytes.format(1536)); assertEquals("4.0 MB", Bytes.format(4 * 1024 * 1024L)); assertEquals("1.50 GB", Bytes.format(1536L * 1024 * 1024)); assertEquals("0 B", Bytes.format(-5))
    }
    @Test fun displayIsIsolatedForRtl() { assertEquals("\u20664.0 MB\u2069", Bytes.display(4 * 1024 * 1024L)) }
    @Test fun savedCopyChangesAndKeepsTheRest() {
        var l = Cleanup.markSaved(lib().addSongTag("aaaaaaaaaaa", "kids"), "aaaaaaaaaaa", "file:///x/a.m4a", 4_000_000, 10)
        assertEquals(1, Cleanup.count(l)); assertEquals(4_000_000, Cleanup.used(l)); assertEquals("file:///x/a.m4a", l.song("aaaaaaaaaaa")!!.toTrack().fileUri)
        l = Cleanup.deleteFile(l, "aaaaaaaaaaa")
        assertEquals(0, Cleanup.count(l)); assertTrue("kids" in l.song("aaaaaaaaaaa")!!.tags); assertNull(l.song("aaaaaaaaaaa")!!.toTrack().fileUri)
    }
    @Test fun suggestsStaleNeverFavoritesBiggestFirst() {
        var l = lib()
        l = Cleanup.markSaved(l, "aaaaaaaaaaa", "f1", 1_000, 0); l = Cleanup.markSaved(l, "bbbbbbbbbbb", "f2", 9_000, 0); l = Cleanup.markSaved(l, "ccccccccccc", "f3", 5_000, 0)
        l = l.toggleFavorite("ccccccccccc").recordPlay("aaaaaaaaaaa", 30 * D)
        val s = Cleanup.suggest(l, 100 * D)
        assertEquals(listOf("bbbbbbbbbbb", "aaaaaaaaaaa"), s.map { it.videoId })          // favourite is never suggested; biggest first
        assertEquals(Why.NEVER_PLAYED, s[0].why); assertEquals(Why.NOT_PLAYED_LONG, s[1].why); assertEquals(100, s[0].days); assertEquals(70, s[1].days)
        assertTrue(Cleanup.suggest(l, 40 * D).isEmpty())                                      // nothing is old enough yet
    }
    @Test fun budgetAddsLeastRecentlyUsed() {
        var l = lib()
        listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc").forEachIndexed { i, id -> l = Cleanup.markSaved(l, id, "f$id", 10_000, i * D) }
        l = l.recordPlay("aaaaaaaaaaa", 5 * D)
        val s = Cleanup.suggest(l, 6 * D, budgetBytes = 15_000)   // 30k used, none stale, must free 15k
        assertEquals(listOf("bbbbbbbbbbb", "ccccccccccc"), s.map { it.videoId }); assertTrue(s.all { it.why == Why.OVER_BUDGET })
    }
    @Test fun archiveHidesFromListsKeepsLinkAndTags() {
        var l = Cleanup.markSaved(lib().addSongTag("bbbbbbbbbbb", "kids"), "bbbbbbbbbbb", "f", 100, 1)
        l = Cleanup.archive(l, "bbbbbbbbbbb")
        assertNull(l.song("bbbbbbbbbbb")!!.file); assertTrue("bbbbbbbbbbb" !in l.list(View.All).map { it.videoId }); assertEquals(listOf("bbbbbbbbbbb"), l.list(View.Archived).map { it.videoId })
        assertEquals(listOf("bbbbbbbbbbb"), l.list(View.Archived, "Song 1").map { it.videoId })     // searchable
        assertTrue("kids" in l.song("bbbbbbbbbbb")!!.tags)
        assertTrue("bbbbbbbbbbb" in Cleanup.unarchive(l, "bbbbbbbbbbb").list(View.All).map { it.videoId })
    }
    @Test fun reconcileMakesLibraryAgreeWithDisk() {
        var l = Cleanup.markSaved(lib(), "bbbbbbbbbbb", "file:///gone.m4a", 50, 1)
        l = Cleanup.reconcile(l, mapOf("aaaaaaaaaaa" to ("file:///a.m4a" to 900L), "zzzzzzzzzzz" to ("file:///orphan.m4a" to 1L)), 99)
        assertEquals("file:///a.m4a", l.song("aaaaaaaaaaa")!!.file); assertEquals(900, l.song("aaaaaaaaaaa")!!.fileBytes); assertEquals(99, l.song("aaaaaaaaaaa")!!.savedAt)
        assertNull(l.song("bbbbbbbbbbb")!!.file); assertEquals(1, Cleanup.count(l))
        assertSame(l.songs.size, Cleanup.reconcile(l, mapOf("aaaaaaaaaaa" to ("file:///a.m4a" to 900L)), 100).songs.size)
    }
    @Test fun savedFieldsSurviveTheFile() {
        val l = Cleanup.markSaved(lib(), "aaaaaaaaaaa", "file:///data/a|b.m4a", 123, 77).let { Cleanup.archive(it, "ccccccccccc") }.let { Cleanup.markSaved(it, "ddddddddddd", "f", 5, 6) }
        val back = LibraryCodec.decode(LibraryCodec.encode(l))
        assertEquals("file:///data/a|b.m4a", back.song("aaaaaaaaaaa")!!.file); assertEquals(123, back.song("aaaaaaaaaaa")!!.fileBytes); assertEquals(77, back.song("aaaaaaaaaaa")!!.savedAt)
        assertTrue(back.song("ccccccccccc")!!.archived)
    }

    @Test fun forgottenSongsAreOldUnplayedNonFavouritesOutsidePlaylists() {
        val day = Cleanup.DAY; val now = 1_000 * day
        fun s(id: String, added: Long, last: Long = 0, fav: Boolean = false, archived: Boolean = false) = SongEntry(id, id, "t", "", 1, added * day, lastPlayedAt = last * day, favorite = fav, archived = archived)
        val l = Library(songs = listOf(s("old", 100), s("oldPlayedLongAgo", 100, 300), s("recentlyPlayed", 100, 900), s("new", 900), s("fav", 100, fav = true), s("arch", 100, archived = true), s("inList", 100)),
            playlists = listOf(com.ohadsam.osmusic.core.playlist.Playlist("p", "P", listOf("inList"))))
        assertEquals(listOf("old", "oldPlayedLongAgo"), Cleanup.forgotten(l, now).map { it.id })
    }
}
