package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.*
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class LibraryTest {
    private val a = Track("aaaaaaaaaaa", "Song A (Official Video)", "Artist One - Topic", 200)
    private val b = Track("bbbbbbbbbbb", "שיר ב׳ [HD]", "אמן", 180)
    private fun lib() = Library().add(a, 1000).add(b, 2000)

    @Test fun addNoDuplicatesAndCleansArtist() {
        val l = lib().add(a, 3000); assertEquals(2, l.songs.size); assertEquals("Artist One", l.song("aaaaaaaaaaa")!!.artist)
    }
    @Test fun renameAndRestore() {
        var l = lib().rename("aaaaaaaaaaa", "  My name "); assertEquals("My name", l.song("aaaaaaaaaaa")!!.title)
        l = l.restoreName("aaaaaaaaaaa"); assertEquals("Song A (Official Video)", l.song("aaaaaaaaaaa")!!.title)
        assertEquals("Song A (Official Video)", lib().rename("aaaaaaaaaaa", "Song A (Official Video)").song("aaaaaaaaaaa")!!.customTitle?.let { it } ?: "Song A (Official Video)")
    }
    @Test fun foldersAndLearning() {
        var l = lib().addFolder("f1", "Kids").addFolder("f1b", " kids ")
        assertEquals(1, l.folders.size)                       // same name (case/space) is not added twice
        l = l.move("bbbbbbbbbbb", "f1")
        assertEquals("f1", l.rules.byArtist[Norm.text("אמן")])
        val c = Track("ccccccccccc", "עוד שיר", "אמן", 100)
        assertEquals("f1", l.add(c, 5).song("ccccccccccc")!!.folderId)   // the rule files it
        assertNull(l.setLearn(false).move("bbbbbbbbbbb", null).song("bbbbbbbbbbb")!!.folderId); // moving out still works
        val d = l.deleteFolder("f1"); assertNull(d.song("bbbbbbbbbbb")!!.folderId); assertTrue(d.rules.byArtist.isEmpty())
    }
    @Test fun defaultFolder() {
        val l = Library().addFolder("f", "New").setDefaultFolder("f").add(a, 1); assertEquals("f", l.song(a.id)!!.folderId)
        assertNull(Library().setDefaultFolder("nope").rules.defaultFolderId)
    }
    @Test fun views() {
        val day = 86_400_000L; val now = 100 * day
        var l = Library().add(a, 1 * day).add(b, 90 * day).toggleFavorite("bbbbbbbbbbb").recordPlay("bbbbbbbbbbb", 95 * day).recordPlay("bbbbbbbbbbb", 96 * day)
        assertEquals(listOf("bbbbbbbbbbb"), l.list(View.Favorites).map { it.videoId })
        assertEquals(listOf("bbbbbbbbbbb"), l.list(View.MostPlayed).map { it.videoId })
        assertEquals(listOf("aaaaaaaaaaa"), l.list(View.Old, now = now).map { it.videoId })
        assertEquals("bbbbbbbbbbb", l.list(View.Recent).first().videoId)
        assertEquals(2, l.list(View.Unfiled).size)
    }
    @Test fun searchHebrewAndEnglishNoNiqqudNoQuotes() {
        val l = lib()
        assertEquals(listOf("bbbbbbbbbbb"), l.list(View.All, "שיר ב").map { it.videoId })        // geresh in the title is ignored
        assertEquals(listOf("aaaaaaaaaaa"), l.list(View.All, "artist song").map { it.videoId })
        assertEquals(listOf("bbbbbbbbbbb"), l.list(View.All, "שִׁיר").map { it.videoId })
        assertEquals(2, l.list(View.All, "").size)
    }
    @Test fun codecRoundTripAndTolerance() {
        val l = lib().addFolder("f1", "Kids|One\nTwo").move("bbbbbbbbbbb", "f1").rename("aaaaaaaaaaa", "A | b %").toggleFavorite("aaaaaaaaaaa").recordPlay("aaaaaaaaaaa", 5)
        assertEquals(l, LibraryCodec.decode(LibraryCodec.encode(l)))
        val broken = LibraryCodec.encode(l) + "S|bad\nS|short|x|y|z|abc|1|1|1|0|\ngarbage\n"
        assertEquals(l, LibraryCodec.decode(broken))
        assertEquals(Library(), LibraryCodec.decode("not a library")); assertEquals(Library(), LibraryCodec.decode(null))
    }
    @Test fun codecDropsDanglingFolderRefs() {
        val text = "OSMLIB|1\nS|aaaaaaaaaaa|T|A||10|1|0|0|0|ghost\n"
        assertNull(LibraryCodec.decode(text).song("aaaaaaaaaaa")!!.folderId)
    }
}

class NameSuggesterTest {
    @Test fun cleansJunk() {
        assertEquals("Naomi Shemer - Jerusalem", NameSuggester.clean("Naomi Shemer - Jerusalem (Official Video) 🎵"))
        assertEquals("שיר יפה", NameSuggester.clean("שיר יפה [קליפ רשמי]"))
        assertEquals("Song (Live)", NameSuggester.clean("Song (Live) [HD]"))
        assertEquals("Song", NameSuggester.clean("Song | Official Audio"))
        assertEquals("Song", NameSuggester.clean("Song - Lyrics"))
    }
    @Test fun artistNames() { assertEquals("Arik Einstein", NameSuggester.cleanArtist("Arik Einstein - Topic")); assertEquals("Artist", NameSuggester.cleanArtist("ArtistVEVO")) }
    @Test fun suggestsSwapAndArtist() {
        assertEquals(listOf("Artist - Song", "Song - Artist", "Song"), NameSuggester.suggest("Artist - Song (Official Video)", "Artist"))
        assertEquals(listOf("Song", "Artist - Song", "Song - Artist"), NameSuggester.suggest("Song", "Artist"))
        assertEquals(listOf("Song - Artist", "Song"), NameSuggester.suggest("Artist - Song", "x", currentName = "Artist - Song"))
        assertEquals(listOf("Song"), NameSuggester.suggest("Song", "Song"))   // artist already inside the name
    }
    @Test fun script() { assertEquals(Script.HEBREW, NameSuggester.script("שירים song")); assertEquals(Script.LATIN, NameSuggester.script("hello")); assertEquals(Script.OTHER, NameSuggester.script("123")) }
}
