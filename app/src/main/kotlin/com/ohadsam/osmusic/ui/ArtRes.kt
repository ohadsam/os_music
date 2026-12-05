package com.ohadsam.osmusic.ui

import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.calendar.Holiday

/** The ChatGPT art as drawables, mapped explicitly (resource shrinking would drop anything only looked up by name). */
object ArtRes {
    fun holiday(h: Holiday): Int = when (h) {
        Holiday.ROSH_HASHANA -> R.drawable.holiday_rosh_hashana
        Holiday.YOM_KIPPUR -> R.drawable.holiday_yom_kippur
        Holiday.SUKKOT -> R.drawable.holiday_sukkot
        Holiday.SIMCHAT_TORAH -> R.drawable.holiday_simchat_torah
        Holiday.HANUKKAH -> R.drawable.holiday_hanukkah
        Holiday.TU_BISHVAT -> R.drawable.holiday_tu_bishvat
        Holiday.PURIM -> R.drawable.holiday_purim
        Holiday.PESACH -> R.drawable.holiday_pesach
        Holiday.YOM_HAATZMAUT -> R.drawable.holiday_independence_day
        Holiday.LAG_BAOMER -> R.drawable.holiday_lag_baomer
        Holiday.SHAVUOT -> R.drawable.holiday_shavuot
    }
    /** The art for a playlist name: a holiday symbol when the name has a holiday in it, else one of the 16 covers, else null. */
    fun forPlaylist(name: String): Int? {
        val h = Holiday.values().firstOrNull { name.contains(it.he) || name.contains(it.en, ignoreCase = true) }
        return if (h != null) holiday(h) else com.ohadsam.osmusic.core.library.CoverArt.forName(name)?.let { cover(it) }
    }
    fun cover(id: String): Int? = when (id) {
        "kids" -> R.drawable.cover_kids
        "driving" -> R.drawable.cover_driving
        "party" -> R.drawable.cover_party
        "calm" -> R.drawable.cover_calm
        "workout" -> R.drawable.cover_workout
        "sleep" -> R.drawable.cover_sleep
        "family" -> R.drawable.cover_family
        "road-trip" -> R.drawable.cover_road_trip
        "morning" -> R.drawable.cover_morning
        "evening" -> R.drawable.cover_evening
        "love" -> R.drawable.cover_love
        "dance" -> R.drawable.cover_dance
        "classic" -> R.drawable.cover_classic
        "rock" -> R.drawable.cover_rock
        "hebrew-songs" -> R.drawable.cover_hebrew_songs
        "favorites" -> R.drawable.cover_favorites
        else -> null
    }
}
