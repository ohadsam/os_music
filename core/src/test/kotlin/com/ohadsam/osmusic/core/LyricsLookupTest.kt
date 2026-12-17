package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.lyrics.Lrc
import com.ohadsam.osmusic.core.lyrics.LyricsLookup
import kotlin.test.*

class LyricsLookupTest {
    @Test fun cleansJunkVersionsAndFeaturing() {
        assertEquals("Hello", LyricsLookup.cleanTitle("Hello (Official Video) [HD]"))
        assertEquals("ירושלים של זהב", LyricsLookup.cleanTitle("ירושלים של זהב (קריוקי)"))
        assertEquals("Hello", LyricsLookup.cleanTitle("Hello - Karaoke Version"))
        assertEquals("Song", LyricsLookup.cleanTitle("Song (feat. Someone)"))
        assertEquals("Song (Live)", LyricsLookup.cleanTitle("Song (Live)"))
        assertEquals("בואי עם הרוח", LyricsLookup.cleanTitle("בואי עם הרוח")) // a Hebrew "with" in a title is not a featuring part
    }

    @Test fun artistDashTitleIsTriedInBothOrders() {
        val q = LyricsLookup.queries("Adele - Hello (Official Video)", "AdeleVEVO")
        assertEquals(LyricsLookup.Query("Hello", "Adele"), q.first())
        assertTrue(LyricsLookup.Query("Adele", "Hello") in q)
        assertTrue(q.size <= 4 && q.toSet().size == q.size)
    }

    @Test fun plainTitleUsesTheArtistAndNoArtistMeansSearchOnly() {
        assertEquals(listOf(LyricsLookup.Query("Hatikva", "Israel Philharmonic")), LyricsLookup.queries("Hatikva", "Israel Philharmonic - Topic"))
        assertTrue(LyricsLookup.queries("Hatikva", "").isEmpty())
        assertEquals(listOf("Israel Philharmonic Hatikva", "Hatikva"), LyricsLookup.searches("Hatikva", "Israel Philharmonic"))
        assertEquals(listOf("Hatikva"), LyricsLookup.searches("Hatikva", ""))
    }

    @Test fun displayShowsTitleAndArtistOnce() {
        assertEquals("Hello - Adele", LyricsLookup.display("Hello (Official)", "Adele"))
        assertEquals("Adele - Hello", LyricsLookup.display("Adele - Hello", "Adele"))
    }

    @Test fun plainWordsComeFromLookupSearchAndSyncedAnswers() {
        assertEquals("line one\nline \"two\"", Lrc.plainFromJson("""{"id":1,"plainLyrics":"line one\nline \"two\"","syncedLyrics":null}"""))
        // a search answer is a list; the first entry without words is skipped
        assertEquals("the words", Lrc.plainFromJson("""[{"plainLyrics":null,"syncedLyrics":null},{"plainLyrics":"the words"}]"""))
        assertNull(Lrc.plainFromJson("""{"plainLyrics":null}"""))
        assertNull(Lrc.plainFromJson(null))
        assertEquals("first\n\nsecond", Lrc.plainFromSynced("[ar:x]\n[00:01.00] first\n[00:05.00]\n[00:06.00]\n[00:07.50] second\n[00:09.00]"))
        assertEquals("a\n\nb", Lrc.tidy("\r\n\na  \n\n\n\nb\n\n"))
        assertTrue(Lrc.searchUrl("שלמה ארצי").startsWith("https://lrclib.net/api/search?q="))
    }

    @Test fun existingSyncedExtractionStillWorks() {
        assertEquals("[00:01.00] hi", Lrc.syncedFromJson("""{"syncedLyrics":"[00:01.00] hi"}"""))
        assertNull(Lrc.syncedFromJson("""{"syncedLyrics":null}"""))
    }
}
