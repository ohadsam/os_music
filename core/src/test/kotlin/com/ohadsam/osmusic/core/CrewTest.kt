package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.dance.Crew
import com.ohadsam.osmusic.core.dance.Dancers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CrewTest {
    @Test fun offGivesNobodyAndOneIsTheDefault() {
        assertEquals(emptyList(), Crew.pick("off", 3, true, "k"))
        assertEquals(listOf("pip"), Crew.pick("pip", 1, true, "k"))
    }

    @Test fun countIsClampedToOneToThree() {
        assertEquals(1, Crew.pick("pip", 0, true, "k").size); assertEquals(3, Crew.pick("pip", 9, true, "k").size)
    }

    @Test fun mixedCrewHasDifferentCharactersStartingWithTheChosenOne() {
        val c = Crew.pick("noodle", 3, true, "k")
        assertEquals("noodle", c[0]); assertEquals(3, c.toSet().size); assertTrue(c.all { it in Dancers.ids })
    }

    @Test fun theNewCharactersAreInTheCrewPool() {
        assertTrue("mochi" in Dancers.ids && "cloudy" in Dancers.ids && Dancers.ids.size == 6)
        assertEquals(listOf("boxy", "mochi", "cloudy"), Crew.pick("boxy", 3, true, "k"))
        assertEquals(listOf("cloudy", "beanie", "noodle"), Crew.pick("cloudy", 3, true, "k"))
    }

    @Test fun unmixedCrewIsTheSameCharacter() {
        assertEquals(listOf("boxy", "boxy"), Crew.pick("boxy", 2, false, "k"))
    }

    @Test fun autoFollowsTheSongAndIsStable() {
        assertEquals(Crew.pick("auto", 2, true, "song-1"), Crew.pick("auto", 2, true, "song-1"))
        assertEquals(Dancers.forSong("song-1"), Crew.pick("auto", 2, true, "song-1")[0])
    }
}
