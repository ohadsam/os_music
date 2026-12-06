package com.ohadsam.osmusic.core.library

import java.time.ZoneId

/**
 * The daily mood card on Home: a mix for this time of day. First the songs you really play at this hour (see [Mixes.forDaypart]); with too little history, songs whose
 * tags suit the hour (morning: lively; evening and night: calm), favourites first. Pure; nothing leaves the phone.
 */
object MoodCard {
    class Card(val part: Mixes.Daypart, val songs: List<SongEntry>, val fromHistory: Boolean)

    private fun tagsFor(part: Mixes.Daypart): Set<String> = when (part) {
        Mixes.Daypart.MORNING -> setOf("dance", "party", "run", "workout", "kids")
        Mixes.Daypart.AFTERNOON -> setOf("dance", "party", "run", "workout")
        Mixes.Daypart.EVENING -> setOf("calm")
        Mixes.Daypart.NIGHT -> setOf("calm", "sleep")
    }

    fun of(songs: List<SongEntry>, hour: Int, zone: ZoneId = ZoneId.systemDefault(), limit: Int = 30): Card? {
        val part = Mixes.Daypart.of(hour)
        Mixes.forDaypart(songs, part, zone, limit).takeIf { it.isNotEmpty() }?.let { return Card(part, it, true) }
        val tags = tagsFor(part)
        val tagged = songs.filter { !it.archived && it.tags.any { t -> t in tags } }
            .sortedWith(compareByDescending<SongEntry> { it.favorite }.thenByDescending { it.playCount }).take(limit)
        return if (tagged.size >= Mixes.MIN_DAYPART) Card(part, tagged, false) else null
    }
}
