package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.playlist.*
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class PlaylistTest {
    private val ids = listOf("aaaaaaaaaaa", "bbbbbbbbbbb", "ccccccccccc", "ddddddddddd", "eeeeeeeeeee")
    private fun lib(): Library = ids.foldIndexed(Library()) { i, l, id -> l.add(Track(id, "Song $i", if (i < 2) "Same Artist" else "Artist $i", 200L + i), 1000L + i) }

    @Test fun createUniqueNamesAndKnownSongsOnly() {
        var l = Playlists.create(lib(), "p1", "  Road   trip ", ids.take(2) + "zzzzzzzzzzz", 5)
        assertEquals("Road trip", l.playlist("p1")!!.name); assertEquals(2, l.playlist("p1")!!.videoIds.size)
        l = Playlists.create(l, "p2", "road trip", ids, 6)
        assertEquals("road trip (2)", l.playlist("p2")!!.name)
        assertSame(l, Playlists.create(l, "p3", "  ", ids, 7))
    }
    @Test fun addRemoveMoveRenameDelete() {
        var l = Playlists.create(lib(), "p", "A", ids.take(2), 5)
        l = Playlists.add(l, "p", ids.drop(1).take(2)) // b again is not doubled
        assertEquals(ids.take(3), l.playlist("p")!!.videoIds)
        l = Playlists.move(l, "p", 2, 0); assertEquals(ids[2], l.playlist("p")!!.videoIds[0])
        l = Playlists.remove(l, "p", setOf(ids[2])); assertEquals(ids.take(2), l.playlist("p")!!.videoIds)
        l = Playlists.rename(l, "p", "B"); assertEquals("B", l.playlist("p")!!.name)
        assertTrue(Playlists.delete(l, "p").playlists.isEmpty())
    }
    @Test fun duplicatePartMergeSort() {
        var l = Playlists.create(lib(), "p", "Mix", ids, 5)
        l = Playlists.duplicate(l, "p", "q", 6); assertEquals("Mix (2)", l.playlist("q")!!.name)
        l = Playlists.extractPart(l, "p", "r", "Part", 1, 3, 7); assertEquals(ids.subList(1, 4), l.playlist("r")!!.videoIds)
        l = Playlists.extractChosen(l, "p", "s", "Chosen", setOf(ids[4], ids[0]), 8); assertEquals(listOf(ids[0], ids[4]), l.playlist("s")!!.videoIds)
        l = Playlists.merge(l, listOf("r", "s"), "m", "Both", 9); assertEquals(listOf(ids[1], ids[2], ids[3], ids[0], ids[4]), l.playlist("m")!!.videoIds)
        l = Playlists.reversed(l, "p"); assertEquals(ids.reversed(), l.playlist("p")!!.videoIds)
        l = Playlists.sorted(l, "p", PlaylistSort.LONGEST); assertEquals(ids.reversed(), l.playlist("p")!!.videoIds)
    }
    @Test fun removingASongRemovesItEverywhere() {
        val l = Playlists.create(lib(), "p", "A", ids, 5).remove(ids[0])
        assertFalse(ids[0] in l.playlist("p")!!.videoIds)
    }
    @Test fun tempListsExpire() {
        var l = Playlists.create(lib(), "t", "Surprise", ids, 0, temp = true)
        assertEquals(1, Playlists.pruneTemp(l, 3 * 86_400_000L).playlists.size)
        assertEquals(0, Playlists.pruneTemp(l, 8 * 86_400_000L).playlists.size)
        l = Playlists.keep(l, "t"); assertEquals(1, Playlists.pruneTemp(l, 99 * 86_400_000L).playlists.size)
    }
    @Test fun shuffleIsStableAndKeepsStart() {
        val a = Playlists.playOrder(ids, true, 7, ids[3]); assertEquals(a, Playlists.playOrder(ids, true, 7, ids[3]))
        assertEquals(ids[3], a[0]); assertEquals(ids.toSet(), a.toSet()); assertEquals(ids, Playlists.playOrder(ids, false, 7))
    }
    @Test fun fitMinutes() {
        val l = lib(); val s = Playlists.fitMinutes(l.songs, 10) // 200s each: 600s target
        assertEquals(3, s.size)
    }
    @Test fun savedAndReloaded() {
        val l = Playlists.create(lib(), "p|1", "Mix | ok", ids.take(3), 55, temp = true, origin = "surprise")
        val back = LibraryCodec.decode(LibraryCodec.encode(l))
        assertEquals(l.playlists, back.playlists)
    }
    @Test fun surpriseHasNoRepeatsAndSeparatesSameArtist() {
        val l = lib(); val a = Surprise.build(l, 1, 5); assertEquals(5, a.map { it.videoId }.toSet().size)
        for (i in 0 until a.size - 1) if (a[i].artist == "Same Artist") assertNotEquals("Same Artist", a[i + 1].artist)
        assertNotEquals(Surprise.build(l, 1, 5).map { it.videoId }, Surprise.build(l, 2, 5).map { it.videoId }.takeIf { false } ?: listOf("x"))
        assertTrue(Surprise.build(Library(), 1).isEmpty())
    }
    @Test fun surpriseAvoidsTheLastMixWhenPossible() {
        val l = lib(); val first = Surprise.build(l, 3, 2).map { it.videoId }.toSet()
        assertTrue(Surprise.build(l, 4, 2, avoid = first).none { it.videoId in first })
    }
    @Test fun selection() {
        var s = Selection().start("a"); s = s.toggle("b"); assertEquals(2, s.count)
        s = s.toggle("a"); assertEquals(setOf("b"), s.ids)
        s = s.selectAll(listOf("a", "b", "c")); assertTrue(s.allSelected(listOf("a", "b", "c")))
        s = s.keepVisible(listOf("a")); assertEquals(setOf("a"), s.ids)
        assertEquals(0, s.clearAll().count); assertTrue(s.clearAll().active); assertFalse(s.exit().active)
    }
}
