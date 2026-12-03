package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.library.*
import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.*

class TagsTest {
    private val defs = Taxonomy.defaults
    private fun ids(title: String, artist: String = "") = AutoTagger.suggest(title, artist, defs).map { it.tagId }.toSet()

    @Test fun eventsAndHolidaysHebrew() {
        assertTrue("birthday" in ids("שיר ליום הולדת שמח"))            // prefix ל + phrase
        assertTrue("wedding" in ids("שיר לחתונה"))
        assertTrue("hanukkah" in ids("סביבון סב סב סב - שירי חנוכה"))
        assertTrue("pesach" in ids("מה נשתנה"))
        assertTrue("independence" in ids("ירושלים של זהב"))
        assertTrue("memorial" in ids("יזכור - הרי גולן"))
        assertTrue("purim" in ids("ושושנת יעקב צהלה ושמחה"))
    }
    @Test fun english() {
        assertTrue("birthday" in ids("Happy Birthday to You"))
        assertTrue("birthday" in ids("Birthdays mix"))                 // inflection
        assertTrue("hanukkah" in ids("Maoz Tzur - Hanukkah song"))
        assertTrue("kids" in ids("Nursery rhymes for kids"))
        assertTrue("live" in ids("Artist - Song (Live at Caesarea)"))
        assertTrue("hiphop" in ids("Hip Hop freestyle"))
    }
    @Test fun languageFromScript() {
        assertTrue("hebrew" in ids("שיר יפה")); assertFalse("english" in ids("שיר יפה"))
        assertTrue("english" in ids("Pretty song"))
        assertTrue(ids("1234").none { it == "hebrew" || it == "english" })
    }
    @Test fun noFalsePositivesOnPlainTitles() {
        val r = ids("Yesterday - The Beatles")
        assertFalse("birthday" in r); assertFalse("kids" in r); assertFalse("pesach" in r)
        assertFalse("pop" in ids("Popular song"))                       // short keyword must match a whole word
        assertFalse("sad" in ids("Saddle up"))
    }
    @Test fun weakNeedsTwo() {
        assertFalse("calm" in ids("Slow"))             // one weak hit
        assertTrue("calm" in ids("Slow  שלווה"))       // two weak hits
    }
    @Test fun customTagMatchesItsOwnNames() {
        val d = defs + TagDef("c1", "גן הפרחים", "Flower garden")
        assertTrue("c1" in AutoTagger.suggest("שיר בגן הפרחים", "", d).map { it.tagId })
    }

    private val t = Track("aaaaaaaaaaa", "שיר ליום הולדת", "אמן", 100)
    @Test fun addTagsAutomatically() {
        val l = Library().add(t, 1); val s = l.song(t.id)!!
        assertTrue("birthday" in s.tags); assertTrue("birthday" in s.autoTags); assertTrue(s.manualTags.isEmpty())
    }
    @Test fun manualWinsAndRemovedAutoStaysRemoved() {
        var l = Library().add(t, 1).removeSongTag(t.id, "birthday")
        assertFalse("birthday" in l.song(t.id)!!.tags)
        l = l.autoTagAll(); assertFalse("birthday" in l.song(t.id)!!.tags)    // re-running the tagger does not bring it back
        l = l.addSongTag(t.id, "birthday"); assertTrue("birthday" in l.song(t.id)!!.tags); assertTrue(l.song(t.id)!!.blockedTags.isEmpty())
        l = l.addSongTag(t.id, "kids"); assertTrue("kids" in l.song(t.id)!!.manualTags)
        assertEquals(l, l.addSongTag(t.id, "nope"))
    }
    @Test fun searchByTagNameBothLanguages() {
        val l = Library().add(t, 1)
        assertEquals(1, l.list(View.All, "birthday").size); assertEquals(1, l.list(View.All, "יום הולדת").size); assertEquals(0, l.list(View.All, "wedding").size)
    }
    @Test fun tagFilterAndOr() {
        val l = Library().add(t, 1).add(Track("bbbbbbbbbbb", "Wedding song", "x", 1), 2).addSongTag("bbbbbbbbbbb", "kids")
        assertEquals(1, l.list(View.All, tagFilter = setOf("birthday", "hebrew"), matchAll = true).size)
        assertEquals(2, l.list(View.All, tagFilter = setOf("birthday", "wedding"), matchAll = false).size)
        assertEquals(0, l.list(View.All, tagFilter = setOf("birthday", "wedding"), matchAll = true).size)
        assertTrue(l.usedTags().any { it.id == "kids" })
    }
    @Test fun manageTags() {
        var l = Library().add(t, 1).addTag("c1", "ריקוד עם", "Folk dance")
        assertEquals(1, l.tagDefs.count { it.id == "c1" }); assertEquals(l, l.addTag("c1", "x", "y"))      // same id ignored
        assertEquals(l, l.addTag("c2", "יום הולדת", "Zzz"))                                                  // same name ignored
        l = l.addSongTag(t.id, "c1").editTag("c1", "ריקודי עם", "Folk dancing"); assertEquals("ריקודי עם", l.tagDef("c1")!!.he)
        l = l.mergeTags("c1", "kids"); assertNull(l.tagDef("c1")); assertTrue("kids" in l.song(t.id)!!.tags)
        l = l.hideTag("kids", true); assertFalse(l.usedTags().any { it.id == "kids" })
        l = l.deleteTag("birthday"); assertFalse("birthday" in l.song(t.id)!!.tags); assertNull(l.tagDef("birthday"))
        l = l.resetTags(); assertNotNull(l.tagDef("birthday")); assertTrue("birthday" in l.song(t.id)!!.tags); assertFalse(l.tagDef("kids")!!.hidden)
    }
    @Test fun codecKeepsTagsAndUpgradesOldFiles() {
        val l = Library().add(t, 1).removeSongTag(t.id, "birthday").addSongTag(t.id, "kids").addTag("c1", "מיוחד", "Special")
        assertEquals(l, LibraryCodec.decode(LibraryCodec.encode(l)))
        val old = "OSMLIB|1\nS|aaaaaaaaaaa|%D7%A9%D7%99%D7%A8 ליום הולדת|A||10|1|0|0|0|\n"
        val up = LibraryCodec.decode(old).song("aaaaaaaaaaa")!!
        assertTrue("birthday" in up.tags)
        val noTags = Library().deleteTag("hebrew").let { it.copy(tagDefs = emptyList()) }
        assertEquals(emptyList(), LibraryCodec.decode(LibraryCodec.encode(noTags)).tagDefs)   // deleting every tag stays deleted
    }
}
