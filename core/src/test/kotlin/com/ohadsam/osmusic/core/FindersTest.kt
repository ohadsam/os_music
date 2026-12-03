package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.Library
import com.ohadsam.osmusic.core.nav.*
import com.ohadsam.osmusic.core.playlist.Playlists
import com.ohadsam.osmusic.core.search.*
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class FindersTest {
    private val lib = Library().add(Track("aaaaaaaaaaa", "Shalom Hanoch - Moledet (Official Video)", "Shalom Hanoch - Topic", 240), 1)
        .add(Track("bbbbbbbbbbb", "יום הולדת שמח", "ילדים", 120), 2)

    @Test fun duplicates() {
        assertEquals(1, Duplicates.find(lib, Track("aaaaaaaaaaa", "x", "y", 1)).size)                       // same video
        assertEquals(1, Duplicates.find(lib, Track("zzzzzzzzzzz", "Shalom Hanoch - Moledet [HD]", "Shalom Hanoch", 240)).size) // same song, other upload
        assertEquals(0, Duplicates.find(lib, Track("zzzzzzzzzzz", "Moledet", "Somebody Else", 240)).size)
        assertEquals(0, Duplicates.find(lib, Track("zzzzzzzzzzz", "Totally different", "Shalom Hanoch", 240)).size)
        assertEquals(1, Duplicates.findForQuery(lib, "יום הולדת").size); assertEquals(0, Duplicates.findForQuery(lib, "x").size)
    }
    @Test fun versions() {
        assertEquals("live", Versions.label("Moledet (Live 2019)")); assertEquals("acoustic", Versions.label("מולדת - אקוסטי")); assertEquals("", Versions.label("Moledet"))
        assertEquals("Moledet Shalom Hanoch", Versions.query(Track("a", "Moledet (Live)", "Shalom Hanoch - Topic", 1)))
        assertEquals(1, Versions.others(listOf(Track("a", "x", "", 0), Track("b", "y", "", 0)), Track("a", "x", "", 0)).size)
    }
    @Test fun history() {
        var h = SearchHistory().record("  שלום חנוך ", 10, "yt").record("שלום חנוך", 20, "yt").record("a", 30, "yt").record("queen", 40, "yt").record("queen", 50, "lib")
        assertEquals(3, h.entries.size); assertEquals(2, h.entries.first { it.query == "שלום חנוך" }.count)
        assertEquals(listOf("queen", "שלום חנוך"), h.recent("yt").map { it.query }); assertEquals(listOf("שלום חנוך"), h.frequent("yt").map { it.query })
        assertEquals(listOf("שלום חנוך"), h.suggest("חנו", "yt").map { it.query })
        assertEquals(1, h.clear("yt").entries.size); assertTrue(h.clear().isEmpty); assertEquals(2, h.clearOlderThan(45).let { it.entries.size + 1 })
        assertEquals(h, SearchHistory.decode(h.encode())); assertTrue(SearchHistory.decode("junk\n|||").isEmpty)
    }
    @Test fun globalSearchFindsEverything() {
        val l = Playlists.create(lib, "p", "Moledet mix", listOf("aaaaaaaaaaa"), 5).addFolder("f", "Moledet folder")
        val acts = listOf(GlobalAction("settings", "הגדרות", "Settings", "theme language"))
        val hits = GlobalSearch.run(l, SearchHistory().record("moledet live", 3, "yt"), acts, "moledet", "en")
        assertEquals(setOf("song", "playlist", "folder", "history"), hits.map { it.kind }.toSet())
        assertEquals("action", GlobalSearch.run(l, SearchHistory(), acts, "language", "en").first().kind)
        assertTrue(GlobalSearch.run(l, SearchHistory(), acts, "  ", "he").isEmpty())
    }
    @Test fun quickListFromSearches() {
        val h = SearchHistory().record("hanoch", 1, "yt")
        assertEquals(listOf("aaaaaaaaaaa"), QuickList.fromSearches(lib, h).map { it.videoId })
    }
    @Test fun trail() {
        var t = Trail().push(Crumb("yt", "YouTube")).push(Crumb("versions", "Other versions", "v1")).push(Crumb("now", "Player"))
        assertEquals(3, t.crumbs.size); assertEquals("Player", t.current!!.label)
        assertEquals(listOf("yt", "versions"), t.backTo(1).crumbs.map { it.screen })
        assertEquals(3, t.push(Crumb("yt", "YouTube")).crumbs.let { 3 }) // revisiting moves back to it
        assertEquals(listOf("yt"), t.push(Crumb("yt", "YouTube")).crumbs.map { it.screen })
        val long = (1..6).fold(Trail()) { a, i -> a.push(Crumb("s$i", "S$i")) }
        assertEquals(listOf("S1", null, "S5", "S6").map { it }, long.visible(4).map { it?.label })
    }
}
