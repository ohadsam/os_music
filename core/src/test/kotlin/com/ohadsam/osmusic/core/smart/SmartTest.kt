package com.ohadsam.osmusic.core.smart

import com.ohadsam.osmusic.core.youtube.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SmartTest {
    private fun t(id: String, title: String, views: Long = 1000, sec: Long = 200) = Track(id, title, "a", sec, views = views)

    @Test fun catalogueIsUsable() {
        assertEquals(SmartTopics.all.size, SmartTopics.all.map { it.id }.toSet().size)
        assertTrue(SmartTopics.all.all { it.he.isNotBlank() && it.en.isNotBlank() && it.searchHe.isNotBlank() && it.searchEn.isNotBlank() })
        assertTrue(TopicGroup.entries.all { SmartTopics.inGroup(it).isNotEmpty() })
        assertTrue(SmartTopics.all.none { '"' in it.he })
    }

    @Test fun queriesCombineTopicArtistAndWizardChoices() {
        val q = SmartQuery.queries(SmartCriteria(topic = "שירי חנוכה", audience = Audience.KIDS, mood = Mood.HAPPY), true)
        assertTrue(q.isNotEmpty() && q.size <= SmartQuery.MAX_QUERIES)
        assertTrue(q.all { "חנוכה" in it })
        assertTrue(q.first().contains("לילדים") && q.first().contains("שמחים"))
        assertTrue("שירי חנוכה" in q) // the plain topic is always one of the searches
        assertEquals(q.size, q.toSet().size)
    }

    @Test fun artistOnlyAndEnglish() {
        val q = SmartQuery.queries(SmartCriteria(artist = "Queen", lang = SongLang.EN, decade = "80s"), false)
        assertTrue(q.all { "Queen" in it }); assertTrue(q.any { "best" in it }); assertTrue(q.first().contains("80s") && q.first().contains("English"))
    }

    @Test fun emptyCriteriaMakeNoQueries() {
        assertTrue(SmartQuery.queries(SmartCriteria(), true).isEmpty())
        assertTrue(SmartQuery.queries(SmartCriteria(topic = "  "), true).isEmpty())
    }

    @Test fun defaultName() {
        assertEquals("חנוכה · 80s", SmartQuery.name(SmartCriteria(topic = "חנוכה", decade = "80s")))
        assertTrue(SmartQuery.name(SmartCriteria(topic = "x".repeat(100))).length <= 40)
    }

    @Test fun junkIsFiltered() {
        assertFalse(SmartRank.isSong(t("a", "Best songs 1 hour mix")))
        assertFalse(SmartRank.isSong(t("b", "מיקס שירי חנוכה")))
        assertFalse(SmartRank.isSong(t("c", "intro", sec = 20)))
        assertFalse(SmartRank.isSong(t("d", "long", sec = 3600)))
        assertTrue(SmartRank.isSong(t("e", "Song", sec = 0))) // unknown length stays
        assertTrue(SmartRank.isSong(t("f", "Hours of fun")).not()) // "hours" word
    }

    @Test fun mergeOrdersByViewsAndDropsDuplicates() {
        val a = listOf(t("1", "Maoz Tzur", 5_000_000), t("2", "Sevivon", 100_000), t("3", "Hanerot", 900_000))
        val b = listOf(t("4", "Maoz Tzur (Official Video)", 7_000_000), t("5", "Mix 2 hours"), t("2x", "Sevivon", 50_000))
        val m = SmartRank.merge(listOf(a, b), 10)
        assertEquals(listOf("4", "3", "2"), m.map { it.id }) // best upload of each song, most viewed first
    }

    @Test fun songFoundByManySearchesGetsABoost() {
        val a = listOf(t("1", "Alpha", 10_000), t("2", "Beta", 11_000))
        val b = listOf(t("1b", "Alpha", 9_000))
        val m = SmartRank.merge(listOf(a, b), 10)
        assertEquals("Alpha", m.first().title)
    }

    @Test fun limitAndUnknownViews() {
        val many = (1..30).map { t("i$it", "Song $it", it * 100L) }
        assertEquals(10, SmartRank.merge(listOf(many), 10).size)
        assertEquals(1, SmartRank.merge(listOf(listOf(t("u", "Unknown", -1))), 5).size)
    }

    @Test fun severalTopicsEachGetTheirOwnSearches() {
        assertEquals(listOf("חנוכה", "פורים"), SmartQuery.topics("חנוכה, פורים"))
        assertEquals(listOf("rock", "love"), SmartQuery.topics("rock + love ; rock"))
        val q = SmartQuery.queries(SmartCriteria(topic = "hanukkah, purim"), false)
        assertTrue(q.any { it == "hanukkah" } && q.any { it == "purim" } && q.size <= SmartQuery.MAX_QUERIES)
    }
    @Test fun moreSongsUseOtherWordsEachRound() {
        val c = SmartCriteria(topic = "love")
        val r1 = SmartQuery.more(c, false, 1); val r2 = SmartQuery.more(c, false, 2)
        assertTrue(r1.isNotEmpty() && r2.isNotEmpty()); assertTrue(r1.none { it in r2 })
        assertTrue(SmartQuery.more(SmartCriteria(), false, 1).isEmpty())
    }
}
