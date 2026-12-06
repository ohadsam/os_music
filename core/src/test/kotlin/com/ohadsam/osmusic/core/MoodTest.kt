package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.dance.Anim
import com.ohadsam.osmusic.core.dance.Choreography
import com.ohadsam.osmusic.core.dance.DanceStyle
import com.ohadsam.osmusic.core.library.MoodCard
import com.ohadsam.osmusic.core.library.Mixes
import com.ohadsam.osmusic.core.library.SongEntry
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoodTest {
    private fun song(id: String, tags: Set<String> = emptySet(), fav: Boolean = false, plays: Int = 0, archived: Boolean = false) =
        SongEntry(id, id, "t$id", "", 100, 0, playCount = plays, favorite = fav, manualTags = tags, archived = archived)

    @Test fun styleFromTags() {
        assertEquals(DanceStyle.CALM, DanceStyle.of(setOf("calm", "party")))
        assertEquals(DanceStyle.CALM, DanceStyle.of(setOf("sleep")))
        assertEquals(DanceStyle.KIDS, DanceStyle.of(setOf("kids")))
        assertEquals(DanceStyle.ENERGETIC, DanceStyle.of(setOf("dance")))
        assertEquals(DanceStyle.NEUTRAL, DanceStyle.of(emptySet()))
    }

    @Test fun styleLimitsTheLoop() {
        assertEquals(Anim.SWAY, Choreography.pick(Anim.IDLE, true, 150, 0.9f, 0, DanceStyle.CALM))
        assertEquals(Anim.BOUNCE, Choreography.pick(Anim.IDLE, true, 150, 0.9f, 0, DanceStyle.KIDS))
        assertEquals(Anim.GROOVE, Choreography.pick(Anim.IDLE, true, 60, 0.1f, 0, DanceStyle.ENERGETIC))
        assertEquals(Anim.HYPE, Choreography.pick(Anim.IDLE, true, 150, 0.9f, 0, DanceStyle.ENERGETIC))
        assertEquals(Anim.HYPE, Choreography.pick(Anim.IDLE, true, 150, 0.9f, 0)) // unchanged without a style
    }

    @Test fun silenceMakesTheDancerWait() {
        assertEquals(Anim.IDLE, Choreography.pick(Anim.GROOVE, true, 120, 0f, 0, silentMs = Choreography.SILENCE_MS))
        assertEquals(Anim.IDLE, Choreography.pick(Anim.GROOVE, true, 120, 0f, 100, DanceStyle.ENERGETIC, Choreography.SILENCE_MS)) // immediate, no hold
        assertEquals(Anim.GROOVE, Choreography.pick(Anim.GROOVE, true, 120, 0.5f, 0, silentMs = 100))
    }

    @Test fun moodCardPrefersHistoryThenTags() {
        val utc = ZoneId.of("UTC")
        val lively = listOf(song("a", setOf("dance"), fav = true), song("b", setOf("party")), song("c", setOf("kids")), song("d", setOf("calm")))
        val morning = assertNotNull(MoodCard.of(lively, 8, utc))
        assertEquals(Mixes.Daypart.MORNING, morning.part); assertTrue(!morning.fromHistory); assertEquals("a", morning.songs.first().id)
        assertTrue(morning.songs.none { it.id == "d" })
        assertNull(MoodCard.of(lively, 20, utc)) // only one calm song: not enough for an evening mix
        val calm = listOf(song("x", setOf("calm")), song("y", setOf("sleep")), song("z", setOf("calm"), archived = true), song("w", setOf("calm")))
        assertEquals(setOf("x", "y", "w"), MoodCard.of(calm, 23, utc)!!.songs.map { it.id }.toSet())
    }
}
