package com.ohadsam.osmusic.core.schedule

import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) = ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()
    private fun dt(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone)

    // 2026-12-06 is a Sunday
    @Test fun onceTodayIfStillAhead() {
        val n = ScheduleMath.next(Schedule("a", hour = 8, minute = 30), at(2026, 12, 6, 7, 0), zone)!!
        assertEquals(at(2026, 12, 6, 8, 30), n)
    }

    @Test fun onceTomorrowIfPassed() {
        val n = ScheduleMath.next(Schedule("a", hour = 8, minute = 30), at(2026, 12, 6, 9, 0), zone)!!
        assertEquals(at(2026, 12, 7, 8, 30), n)
    }

    @Test fun exactlyNowMeansNextDay() = assertEquals(at(2026, 12, 7, 8, 0), ScheduleMath.next(Schedule("a", hour = 8), at(2026, 12, 6, 8, 0), zone))

    @Test fun weeklyPicksTheRightWeekday() {
        val fri = Schedule("f", hour = 6, minute = 15, days = Schedule.dayBit(DayOfWeek.FRIDAY))
        val n = dt(ScheduleMath.next(fri, at(2026, 12, 6, 12, 0), zone)!!)
        assertEquals(DayOfWeek.FRIDAY, n.dayOfWeek); assertEquals(11, n.dayOfMonth)
    }

    @Test fun sundayIsBitZero() {
        val sun = Schedule("s", hour = 6, days = Schedule.dayBit(DayOfWeek.SUNDAY))
        assertEquals(1, sun.days)
        assertTrue(sun.runsOn(DayOfWeek.SUNDAY)); assertTrue(!sun.runsOn(DayOfWeek.MONDAY))
        assertTrue(Schedule("w", days = Schedule.WEEKDAYS).runsOn(DayOfWeek.THURSDAY)); assertTrue(!Schedule("w", days = Schedule.WEEKDAYS).runsOn(DayOfWeek.FRIDAY))
    }

    @Test fun offMeansNull() = assertNull(ScheduleMath.next(Schedule("a", enabled = false), 0, zone))

    @Test fun survivesClockChangeNight() { // the clocks go forward on 2027-03-26 in Israel; a 7:00 alarm stays at 7:00 local
        val n = dt(ScheduleMath.next(Schedule("a", hour = 7, days = Schedule.EVERY_DAY), at(2027, 3, 26, 1, 0), zone)!!)
        assertEquals(7, n.hour); assertEquals(0, n.minute)
    }

    @Test fun oneTimeSwitchesOffAfterFiring() {
        assertTrue(!ScheduleMath.afterFire(Schedule("a")).enabled)
        assertTrue(ScheduleMath.afterFire(Schedule("a", days = 1)).enabled)
    }

    @Test fun fadeInRisesSmoothlyAndEndsAtOne() {
        assertEquals(1f, ScheduleMath.fadeInGain(0, 0))
        assertEquals(0f, ScheduleMath.fadeInGain(0, 5))
        val half = ScheduleMath.fadeInGain(150_000, 5); assertTrue(half in 0.4f..0.6f)
        assertEquals(1f, ScheduleMath.fadeInGain(10 * 60_000L, 5))
    }

    @Test fun codecRoundTripsAndSanitises() {
        val list = listOf(Schedule("x1", "Wake up", 6, 45, 0b0111110, "radio:galgalatz", 5, 60, true), Schedule("x2", "bad|name", 99, 99, 999, "list:p|1", 99, 999, false))
        val back = ScheduleCodec.decode(ScheduleCodec.encode(list))
        assertEquals(2, back.size)
        assertEquals(list[0], back[0])
        assertEquals(23, back[1].hour); assertEquals(59, back[1].minute); assertEquals(30, back[1].fadeInMin); assertEquals("bad/name", back[1].name); assertTrue(!back[1].enabled)
    }

    @Test fun damagedFileGivesNothing() {
        assertTrue(ScheduleCodec.decode(null).isEmpty()); assertTrue(ScheduleCodec.decode("junk").isEmpty())
        assertEquals(1, ScheduleCodec.decode("OSMSCH|1\nonly|two\nok|n|7|0|0|radio:a|0|0|1").size)
    }

    @Test fun shabbatEvePresetIsFridayAfternoonAndSane() {
        val p = Schedule.shabbatEve("x", "n", "radio:galgalatz")
        assertTrue(p.runsOn(java.time.DayOfWeek.FRIDAY)); assertFalse(p.runsOn(java.time.DayOfWeek.SATURDAY)); assertFalse(p.runsOn(java.time.DayOfWeek.MONDAY))
        assertEquals(15, p.hour); assertEquals(p, p.sane())
    }

    @Test fun songAlarmAndShabbatSongPresets() {
        val a = Schedule.alarm("a", "n", ScheduleSongs.key("v1"))
        assertEquals(7, a.hour); assertEquals(5, a.fadeInMin); assertEquals(30, a.stopAfterMin); assertTrue(a.runsOn(java.time.DayOfWeek.SUNDAY)); assertFalse(a.runsOn(java.time.DayOfWeek.FRIDAY)); assertEquals(a, a.sane())
        val s = Schedule.shabbatSong("s", "n", "song:v2")
        assertTrue(s.runsOn(java.time.DayOfWeek.FRIDAY)); assertFalse(s.runsOn(java.time.DayOfWeek.SATURDAY)); assertEquals(s, s.sane())
        assertEquals(a, ScheduleCodec.decode(ScheduleCodec.encode(listOf(a))).single())
    }

    @Test fun songSourceKeysAndPicks() {
        assertEquals("v1", ScheduleSongs.videoId("song:v1")); assertEquals(null, ScheduleSongs.videoId("radio:x")); assertEquals(null, ScheduleSongs.videoId("song:"))
        fun song(id: String, tags: Set<String> = emptySet(), fav: Boolean = false, plays: Int = 0, archived: Boolean = false) =
            com.ohadsam.osmusic.core.library.SongEntry(id, id, "t", "", 1, 0, playCount = plays, favorite = fav, manualTags = tags, archived = archived)
        val l = listOf(song("a", plays = 9), song("b", fav = true), song("c", setOf("shabbat")), song("d", archived = true, fav = true))
        assertEquals(listOf("c", "b", "a"), ScheduleSongs.picks(l, true).map { it.id })
        assertEquals(listOf("b", "a", "c"), ScheduleSongs.picks(l, false).map { it.id })
    }
}
