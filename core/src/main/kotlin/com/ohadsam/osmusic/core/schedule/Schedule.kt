package com.ohadsam.osmusic.core.schedule

import com.ohadsam.osmusic.core.sleep.SleepTimer
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * A scheduled play: at [hour]:[minute], on the chosen [days] (bit 0 = Sunday ... bit 6 = Saturday; 0 = just once, the next time that clock time comes).
 * [source] is `radio:<stationId>`, `list:<playlistId>` or `mix:<all|fav|top|fo:<id>|pl:<id>>` (a shuffled mix, same keys as the library widget).
 * [fadeInMin] = the volume rises from silence over that many minutes (0 = at once); [stopAfterMin] = stop (with a gentle fade) after that long (0 = keep going).
 */
data class Schedule(
    val id: String, val name: String = "", val hour: Int = 7, val minute: Int = 0, val days: Int = 0, val source: String = "",
    val fadeInMin: Int = 0, val stopAfterMin: Int = 0, val enabled: Boolean = true,
) {
    /** Values clamped to what the app offers, so a damaged file can never schedule nonsense. */
    fun sane() = copy(name = name.replace('|', '/').replace('\n', ' ').trim().take(40), hour = hour.coerceIn(0, 23), minute = minute.coerceIn(0, 59), days = days and 0x7F,
        source = source.replace('|', '/').replace('\n', ' ').take(80), fadeInMin = fadeInMin.coerceIn(0, 30), stopAfterMin = stopAfterMin.coerceIn(0, 360))

    fun runsOn(d: DayOfWeek): Boolean = days == 0 || days and (1 shl (d.value % 7)) != 0 // DayOfWeek: Monday = 1 ... Sunday = 7 -> Sunday = bit 0

    companion object {
        val FADES = listOf(0, 1, 5, 10, 20)
        val STOPS = listOf(0, 30, 60, 120)
        fun dayBit(d: DayOfWeek) = 1 shl (d.value % 7)
        /** Shabbat-eve preset: Friday 15:00, fading in over 5 minutes, stopping after two hours. */
        fun shabbatEve(id: String, name: String, source: String) = Schedule(id, name, 15, 0, dayBit(DayOfWeek.FRIDAY), source, 5, 120)
        /** Wake-up preset: a song from the library, Sunday to Thursday 07:00, rising from silence over 5 minutes, stops itself after 30. */
        fun alarm(id: String, name: String, source: String) = Schedule(id, name, 7, 0, WEEKDAYS, source, 5, 30)
        /** Shabbat song preset: Friday 15:00 (change the time in the dialog), rising over a minute, stops after 15 minutes. */
        fun shabbatSong(id: String, name: String, source: String) = Schedule(id, name, 15, 0, dayBit(DayOfWeek.FRIDAY), source, 1, 15)
        const val EVERY_DAY = 0x7F
        const val WEEKDAYS = 0b0011111 // Sunday..Thursday (the Israeli working week)
    }
}

object ScheduleMath {
    /** The next time (epoch ms) this schedule should fire after [nowMs], or null when it is off. Looks at most 8 days ahead, so a weekly one is always found. */
    fun next(s: Schedule, nowMs: Long, zone: ZoneId): Long? {
        if (!s.enabled) return null
        val now = Instant.ofEpochMilli(nowMs).atZone(zone)
        for (add in 0..8) {
            val day: ZonedDateTime = now.plusDays(add.toLong()).withHour(s.hour).withMinute(s.minute).withSecond(0).withNano(0)
            if (day.toInstant().toEpochMilli() > nowMs && s.runsOn(day.dayOfWeek)) return day.toInstant().toEpochMilli()
        }
        return null
    }

    /** After a one-time schedule has fired it switches itself off; repeating ones stay on. */
    fun afterFire(s: Schedule) = if (s.days == 0) s.copy(enabled = false) else s

    /** Volume (0..1) of the fade-in [elapsedMs] after the start: the same smooth ease as the bedtime fade. */
    fun fadeInGain(elapsedMs: Long, fadeInMin: Int): Float {
        if (fadeInMin <= 0) return 1f
        return SleepTimer.smooth((elapsedMs / (fadeInMin * 60_000f)).coerceIn(0f, 1f))
    }
}

/** A single library song as the source of a schedule (`song:<videoId>`): it plays on repeat until it stops itself, so it works as a wake-up call. */
object ScheduleSongs {
    fun key(videoId: String) = "song:$videoId"
    fun videoId(source: String): String? = source.takeIf { it.startsWith("song:") }?.substringAfter(':')?.takeIf { it.isNotBlank() }

    /** The songs offered in the schedule picker: with [shabbat] the ones tagged Shabbat first; then favourites, then most played. Archived never. */
    fun picks(songs: List<com.ohadsam.osmusic.core.library.SongEntry>, shabbat: Boolean, limit: Int = 12): List<com.ohadsam.osmusic.core.library.SongEntry> =
        songs.filter { !it.archived && !it.device }.sortedWith(
            compareByDescending<com.ohadsam.osmusic.core.library.SongEntry> { shabbat && "shabbat" in it.tags }.thenByDescending { it.favorite }.thenByDescending { it.playCount }.thenBy { it.id },
        ).take(limit)
}

/** Plain text storage: `OSMSCH|1` then one line per schedule. */
object ScheduleCodec {
    private const val HEAD = "OSMSCH|1"
    fun encode(list: List<Schedule>): String = (listOf(HEAD) + list.map { val s = it.sane(); listOf(s.id, s.name, s.hour, s.minute, s.days, s.source, s.fadeInMin, s.stopAfterMin, if (s.enabled) 1 else 0).joinToString("|") }).joinToString("\n")
    fun decode(text: String?): List<Schedule> {
        val lines = text?.lines().orEmpty()
        if (lines.firstOrNull() != HEAD) return emptyList()
        return lines.drop(1).mapNotNull { l ->
            val f = l.split("|"); if (f.size < 9 || f[0].isBlank()) return@mapNotNull null
            runCatching { Schedule(f[0], f[1], f[2].toInt(), f[3].toInt(), f[4].toInt(), f[5], f[6].toInt(), f[7].toInt(), f[8] == "1").sane() }.getOrNull()
        }.distinctBy { it.id }.take(30)
    }
}
