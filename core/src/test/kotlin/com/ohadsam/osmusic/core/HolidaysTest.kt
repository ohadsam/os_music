package com.ohadsam.osmusic.core

import com.ohadsam.osmusic.core.calendar.HebrewCalendar
import com.ohadsam.osmusic.core.calendar.HebrewDate
import com.ohadsam.osmusic.core.calendar.Holiday
import com.ohadsam.osmusic.core.calendar.Holidays
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HolidaysTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate.of(y, m, day)

    @Test fun knownHebrewDates() {
        assertEquals(HebrewDate(5785, 7, 1), HebrewCalendar.toHebrew(d(2024, 10, 3)))
        assertEquals(HebrewDate(5786, 7, 1), HebrewCalendar.toHebrew(d(2025, 9, 23)))
        assertEquals(HebrewDate(5787, 7, 1), HebrewCalendar.toHebrew(d(2026, 9, 12)))
        assertEquals(HebrewDate(5787, 9, 25), HebrewCalendar.toHebrew(d(2026, 12, 5)))
        assertEquals(HebrewDate(5785, 1, 15), HebrewCalendar.toHebrew(d(2025, 4, 13)))
    }

    @Test fun leapYears() {
        assertTrue(HebrewCalendar.isLeap(5784)); assertTrue(!HebrewCalendar.isLeap(5785))
        assertEquals(383, HebrewCalendar.daysInYear(5784)) // a "deficient" leap year
    }

    @Test fun everyDayHasAConsistentYearLength() {
        var date = d(2020, 1, 1); var prev = HebrewCalendar.toHebrew(date)
        repeat(365 * 12) {
            date = date.plusDays(1); val h = HebrewCalendar.toHebrew(date)
            assertTrue(h.day in 1..30 && h.month in 1..13)
            assertTrue(h.year == prev.year || (h.month == 7 && h.day == 1), "year changes only on 1 Tishrei: $date")
            prev = h
        }
    }

    @Test fun holidaysOnKnownDays() {
        assertEquals(Holiday.ROSH_HASHANA, Holidays.on(d(2024, 10, 3)))
        assertEquals(Holiday.YOM_KIPPUR, Holidays.on(d(2024, 10, 12)))
        assertEquals(Holiday.PURIM, Holidays.on(d(2025, 3, 14)))
        assertEquals(Holiday.PESACH, Holidays.on(d(2025, 4, 13)))
        assertEquals(Holiday.SHAVUOT, Holidays.on(d(2025, 6, 2)))
        assertEquals(Holiday.YOM_HAATZMAUT, Holidays.on(d(2025, 5, 1))) // 5 Iyar fell on Shabbat: moved to Thursday
        assertEquals(Holiday.YOM_HAATZMAUT, Holidays.on(d(2024, 5, 14)))
        assertEquals(Holiday.YOM_HAATZMAUT, Holidays.on(d(2023, 4, 26)))
        assertNull(Holidays.on(d(2025, 5, 3)))
    }

    @Test fun hanukkahRunsEightDaysAcrossTheMonthBreak() {
        val days = generateSequence(d(2026, 12, 4)) { it.plusDays(1) }.take(12).filter { Holidays.on(it) == Holiday.HANUKKAH }.toList()
        assertEquals(8, days.size)
        assertEquals(d(2026, 12, 5), days.first())
        assertEquals(d(2026, 12, 12), days.last())
    }

    @Test fun eveStartsAtSix() {
        assertEquals(Holiday.ROSH_HASHANA, Holidays.current(LocalDateTime.of(2025, 9, 22, 18, 30)))
        assertNull(Holidays.current(LocalDateTime.of(2025, 9, 22, 12, 0)))
        assertEquals(Holiday.ROSH_HASHANA, Holidays.current(LocalDateTime.of(2025, 9, 23, 9, 0)))
    }

    @Test fun everyHolidayHasBothLanguages() {
        Holiday.entries.forEach { assertTrue(it.he.isNotBlank() && it.en.isNotBlank() && it.greetHe.isNotBlank() && it.greetEn.isNotBlank() && it.glyph.isNotBlank()) }
    }
}
