package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.radio.LiveSong
import com.ohadsam.osmusic.core.radio.RadioFallback
import com.ohadsam.osmusic.core.radio.RadioFallback.Source
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RadioFallbackTest {
    private fun ms(s: String) = Instant.parse(s).toEpochMilli()
    private val kan = """{"title":"Young Love","artists":["Q-Factory","Robert Etoll"],"startTime":"2026-12-13T17:58:50Z","endTime":"2026-12-13T17:59:54Z","delayTime":5000,"programData":{"programName":"מוזיקה ישראלית","imageSrc":"/x.jpg"}}"""

    @Test fun stationsWithASource() {
        assertEquals(Source.Kan(9), RadioFallback.sourceOf("reshet-gimel"))
        assertEquals(Source.Glz(1051), RadioFallback.sourceOf("galgalatz"))
        assertNull(RadioFallback.sourceOf("99fm"))
        assertEquals("https://www.kan.org.il/api/arc-cloud/get-live-track-data?channelId=9", Source.Kan(9).url)
    }
    @Test fun kanSongAndProgramme() {
        val i = RadioFallback.parse(Source.Kan(9), kan, ms("2026-12-13T17:59:00Z"))!!
        assertEquals(LiveSong("Q-Factory, Robert Etoll", "Young Love"), i.song)
        assertEquals("מוזיקה ישראלית", i.program)
    }
    @Test fun kanOldAnswerKeepsOnlyTheProgramme() {
        val i = RadioFallback.parse(Source.Kan(9), kan, ms("2026-12-13T18:30:00Z"))!!
        assertNull(i.song); assertEquals("מוזיקה ישראלית", i.program)
    }
    @Test fun kanUnknownOrEmptyOrBad() {
        assertNull(RadioFallback.parse(Source.Kan(9), """{"title":"Unknown","artists":[],"programData":{}}""", 0))
        assertNull(RadioFallback.parse(Source.Kan(9), "", 0))
        assertNull(RadioFallback.parse(Source.Kan(9), "not json", 0))
    }
    @Test fun galgalatzProgrammeNow() {
        val j = """{"segments":[{"title":"הקשב!","desc":"יניב יוסף","startsUtc":"2026-12-13T18:00:00Z","endsUtc":"2026-12-13T20:00:00Z"},{"title":"חיים של אחרים","desc":"ערן סבאג","startsUtc":"2026-12-13T20:00:00Z","endsUtc":"2026-12-13T21:00:00Z"}]}"""
        assertEquals("הקשב! · יניב יוסף", RadioFallback.parse(Source.Glz(1051), j, ms("2026-12-13T19:00:00Z"))!!.program)
        assertEquals("חיים של אחרים · ערן סבאג", RadioFallback.parse(Source.Glz(1051), j, ms("2026-12-13T20:00:00Z"))!!.program)
        assertNull(RadioFallback.parse(Source.Glz(1051), j, ms("2026-12-13T22:00:00Z")))
    }
}
