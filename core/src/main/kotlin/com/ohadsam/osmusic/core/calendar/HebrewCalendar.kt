package com.ohadsam.osmusic.core.calendar

import java.time.LocalDate

/** A date in the Hebrew calendar. [month] counts from Nisan = 1 (so Tishrei = 7); in a leap year Adar I = 12 and Adar II = 13. */
data class HebrewDate(val year: Int, val month: Int, val day: Int)

/** The Hebrew calendar by arithmetic (no library, no network): civil date to Hebrew date, whole days (a day is taken as midnight to midnight). Pure, tested against known dates. */
object HebrewCalendar {
    private const val EPOCH = -1373427L // fixed day number of 1 Tishrei of year 1 (day 1 = 1 January of year 1, Gregorian)
    private const val UNIX_TO_FIXED = 719163L

    fun isLeap(year: Int): Boolean = (7 * year + 1) % 19 < 7

    private fun monthsElapsed(y: Int): Long = Math.floorDiv(235L * y - 234L, 19L)

    private fun delay1(y: Int): Long {
        val m = monthsElapsed(y)
        val d = 29 * m + (12084 + 13753 * m) / 25920
        return if ((3 * (d + 1)) % 7 < 3) d + 1 else d
    }

    private fun delay2(y: Int): Long {
        val a = delay1(y - 1); val b = delay1(y); val c = delay1(y + 1)
        return if (c - b == 356L) 2 else if (b - a == 382L) 1 else 0
    }

    private fun newYear(y: Int): Long = EPOCH + delay1(y) + delay2(y)

    fun daysInYear(y: Int): Int = (newYear(y + 1) - newYear(y)).toInt()

    /** Month lengths of a Hebrew year in calendar order from Tishrei: (month number, days). */
    fun months(y: Int): List<Pair<Int, Int>> {
        val n = daysInYear(y)
        return buildList {
            add(7 to 30); add(8 to if (n % 10 == 5) 30 else 29); add(9 to if (n % 10 == 3) 29 else 30); add(10 to 29); add(11 to 30)
            if (isLeap(y)) { add(12 to 30); add(13 to 29) } else add(12 to 29)
            add(1 to 30); add(2 to 29); add(3 to 30); add(4 to 29); add(5 to 30); add(6 to 29)
        }
    }

    fun toHebrew(date: LocalDate): HebrewDate {
        val fixed = date.toEpochDay() + UNIX_TO_FIXED
        var y = ((fixed - EPOCH) / 365.24682220597794).toInt() - 1
        while (newYear(y + 1) <= fixed) y++
        while (newYear(y) > fixed) y--
        var doy = (fixed - newYear(y)).toInt()
        for ((m, len) in months(y)) { if (doy < len) return HebrewDate(y, m, doy + 1); doy -= len }
        error("unreachable: day $fixed past the end of year $y")
    }
}
