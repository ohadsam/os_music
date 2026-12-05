package com.ohadsam.osmusic.core.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/** A holiday the app dresses up for: names, a greeting, a symbol and two colours (ARGB) for its look. Only joyful or neutral days; memorial days and fasts are left alone on purpose. */
enum class Holiday(val he: String, val en: String, val greetHe: String, val greetEn: String, val glyph: String, val color1: Long, val color2: Long) {
    ROSH_HASHANA("ראש השנה", "Rosh Hashanah", "שנה טובה ומתוקה", "A good and sweet new year", "🍎", 0xFFDC2626, 0xFFF59E0B),
    YOM_KIPPUR("יום כיפור", "Yom Kippur", "גמר חתימה טובה", "G'mar chatima tova", "🕊️", 0xFF64748B, 0xFF94A3B8),
    SUKKOT("סוכות", "Sukkot", "חג סוכות שמח", "Happy Sukkot", "🌿", 0xFF059669, 0xFF84CC16),
    SIMCHAT_TORAH("שמחת תורה", "Simchat Torah", "חג שמח", "Happy holiday", "📜", 0xFF7C3AED, 0xFFF59E0B),
    HANUKKAH("חנוכה", "Hanukkah", "חנוכה שמח", "Happy Hanukkah", "🕎", 0xFF2563EB, 0xFF38BDF8),
    TU_BISHVAT("ט\"ו בשבט", "Tu BiShvat", "ט\"ו בשבט שמח", "Happy Tu BiShvat", "🌳", 0xFF16A34A, 0xFFA3E635),
    PURIM("פורים", "Purim", "פורים שמח", "Happy Purim", "🎭", 0xFFDB2777, 0xFF8B5CF6),
    PESACH("פסח", "Pesach", "חג פסח שמח", "Happy Pesach", "🍷", 0xFFB91C1C, 0xFFF59E0B),
    YOM_HAATZMAUT("יום העצמאות", "Independence Day", "יום עצמאות שמח", "Happy Independence Day", "🇮🇱", 0xFF2563EB, 0xFF93C5FD),
    LAG_BAOMER("ל\"ג בעומר", "Lag BaOmer", "ל\"ג בעומר שמח", "Happy Lag BaOmer", "🔥", 0xFFEA580C, 0xFFFACC15),
    SHAVUOT("שבועות", "Shavuot", "חג שבועות שמח", "Happy Shavuot", "🌾", 0xFFCA8A04, 0xFF65A30D);
}

object Holidays {
    /** The holiday on this civil day (Israel's calendar: one day of Rosh Hashanah's second day included, Sukkot and Pesach seven days, Shavuot one). Null on an ordinary day. */
    fun on(date: LocalDate): Holiday? {
        val h = HebrewCalendar.toHebrew(date)
        val lastAdar = if (HebrewCalendar.isLeap(h.year)) 13 else 12
        return when {
            h.month == 7 && h.day in 1..2 -> Holiday.ROSH_HASHANA
            h.month == 7 && h.day == 10 -> Holiday.YOM_KIPPUR
            h.month == 7 && h.day in 15..21 -> Holiday.SUKKOT
            h.month == 7 && h.day == 22 -> Holiday.SIMCHAT_TORAH
            hanukkahDay(h) in 1..8 -> Holiday.HANUKKAH
            h.month == 11 && h.day == 15 -> Holiday.TU_BISHVAT
            h.month == lastAdar && h.day == 14 -> Holiday.PURIM
            h.month == 1 && h.day in 15..21 -> Holiday.PESACH
            h.month == 2 && h.day == 18 -> Holiday.LAG_BAOMER
            h.month == 2 && isIndependenceDay(date, h) -> Holiday.YOM_HAATZMAUT
            h.month == 3 && h.day == 6 -> Holiday.SHAVUOT
            else -> null
        }
    }

    /** The holiday to show right now: its own day, and from 18:00 the evening before it (a Jewish day begins at nightfall). */
    fun current(now: LocalDateTime): Holiday? = on(now.toLocalDate()) ?: if (now.hour >= 18) on(now.toLocalDate().plusDays(1)) else null

    /** 1..8 on the eight days of Hanukkah (it starts on 25 Kislev and runs into Tevet), else a number outside 1..8. */
    fun hanukkahDay(h: HebrewDate): Int = when {
        h.month == 9 -> h.day - 24
        h.month == 10 -> (HebrewCalendar.months(h.year).first { it.first == 9 }.second - 24) + h.day
        else -> 0
    }

    /** Independence Day is 5 Iyar, moved to Thursday when that is a Friday or Shabbat, and to Tuesday when it is a Monday. */
    private fun isIndependenceDay(date: LocalDate, h: HebrewDate): Boolean {
        val fifth = date.plusDays((5 - h.day).toLong())
        val target = when (fifth.dayOfWeek) {
            DayOfWeek.FRIDAY -> fifth.minusDays(1)
            DayOfWeek.SATURDAY -> fifth.minusDays(2)
            DayOfWeek.MONDAY -> fifth.plusDays(1)
            else -> fifth
        }
        return date == target
    }
}
