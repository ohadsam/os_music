package com.ohadsam.osmusic.core.suggest

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuggestionsTest {
    @Test fun artistNoiseIsRemoved() {
        assertEquals("Queen", Suggestions.cleanArtist("Queen - Topic"))
        assertEquals("Adele", Suggestions.cleanArtist("AdeleVEVO"))
        assertEquals("אריק איינשטיין", Suggestions.cleanArtist("  אריק איינשטיין  "))
    }
    @Test fun songGetsArtistSimilarAndLanguage() {
        val s = Suggestions.forSong("Bohemian Rhapsody", "Queen - Topic", hebrewUi = false)
        assertEquals(SuggestKind.ARTIST, s[0].kind); assertEquals("Queen", s[0].query)
        assertTrue(s.any { it.kind == SuggestKind.SIMILAR && it.query == "artists like Queen" })
        assertTrue(s.any { it.kind == SuggestKind.LANGUAGE && it.query == "English hits" })
    }
    @Test fun hebrewSongUsesHebrewPhrases() {
        val s = Suggestions.forSong("שיר ערש לתינוק", "נעמי שמר", hebrewUi = true)
        assertTrue(s.any { it.kind == SuggestKind.LANGUAGE && it.query == "להיטים בעברית" })
        assertTrue(s.any { it.query == "נעמי שמר" })
    }
    @Test fun styleAndTopicChipsFromTags() {
        val s = Suggestions.forSong("Hanukkah party rock", "Band", hebrewUi = false)
        assertTrue(s.any { it.kind == SuggestKind.TOPIC && it.query == "Hanukkah songs" })
        assertTrue(s.any { it.kind == SuggestKind.STYLE && it.query == "Rock songs" })
    }
    @Test fun noArtistNoTagStillOffersSomething() {
        val s = Suggestions.forSong("zzzz", "", hebrewUi = false)
        assertTrue(s.isNotEmpty()); assertTrue(s.size <= 10)
    }
    @Test fun noDuplicateQueriesAndLimit() {
        val s = Suggestions.forSong("Rock rock rock", "Queen", hebrewUi = false, limit = 3)
        assertEquals(3, s.size); assertEquals(s.map { it.query.lowercase() }.distinct().size, s.size)
    }
    @Test fun queryIdeas() {
        assertTrue(Suggestions.forQuery("", false).isEmpty()); assertTrue(Suggestions.forQuery("a", false).isEmpty())
        val name = Suggestions.forQuery("Shlomo Artzi", false)
        assertTrue(name.any { it.query == "Shlomo Artzi hits" }); assertTrue(name.any { it.query == "artists like Shlomo Artzi" })
        val topic = Suggestions.forQuery("calm", false)
        assertTrue(topic.any { it.kind == SuggestKind.MOOD })
    }
    @Test fun playlistIdeasUseMostCommonArtist() {
        val s = Suggestions.forPlaylist(listOf("a" to "Queen", "b" to "Queen", "c" to "ABBA"), hebrewUi = false)
        assertEquals("Queen", s.first { it.kind == SuggestKind.ARTIST }.query)
        assertTrue(Suggestions.forPlaylist(emptyList(), false).isEmpty())
    }
    @Test fun karaokeAndInstrumentalVersionsAreOffered() {
        val s = Suggestions.forSong("Yesterday", "The Beatles", hebrewUi = false)
        assertTrue(s.any { it.kind == SuggestKind.VERSION && it.query == "Yesterday karaoke" }); assertTrue(s.any { it.query == "Yesterday instrumental" })
        val h = Suggestions.forSong("שיר", "זמר", hebrewUi = true)
        assertTrue(h.any { it.query == "קריוקי שיר" })
    }
}
