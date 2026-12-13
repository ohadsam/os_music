package com.ohadsam.osmusic.core.radio

import com.ohadsam.osmusic.core.playlist.MiniJson
import java.time.Instant

/**
 * When a station's stream says nothing about the song (all the Israeli streams we tried send an empty StreamTitle), a few
 * broadcasters publish it on their own site. Found by the CI probe `scripts/probe-radio-meta.mjs`:
 *  - Kan Gimel / Kan 88: `kan.org.il/api/arc-cloud/get-live-track-data?channelId=N` = title + artists (+ programme); empty answer when nothing is identified.
 *  - Galgalatz: `glz.co.il/umbraco/api/playerv2/LiveSchedule?rootId=1051` = the programme now on air (no songs).
 * Pure: building addresses and reading the answers.
 */
object RadioFallback {
    sealed class Source { abstract val url: String
        data class Kan(val channelId: Int) : Source() { override val url get() = "https://www.kan.org.il/api/arc-cloud/get-live-track-data?channelId=$channelId" }
        data class Glz(val rootId: Int) : Source() { override val url get() = "https://glz.co.il/umbraco/api/playerv2/LiveSchedule?rootId=$rootId" }
    }
    /** What the site said: the song (when it names one) and/or the programme on air. */
    data class Info(val song: LiveSong?, val program: String)

    fun sourceOf(stationId: String): Source? = when (stationId) { "reshet-gimel" -> Source.Kan(9); "galgalatz" -> Source.Glz(1051); else -> null }

    private fun time(s: Any?): Long? = runCatching { Instant.parse(s as String).toEpochMilli() }.getOrNull()
    private fun str(m: Map<*, *>?, k: String) = (m?.get(k) as? String)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()

    fun parse(source: Source, json: String, nowMs: Long): Info? {
        val root = runCatching { MiniJson(json.trim()).value() }.getOrNull() ?: return null
        val info = when (source) { is Source.Kan -> kan(root as? Map<*, *>, nowMs); is Source.Glz -> glz(root as? Map<*, *>, nowMs) }
        return info?.takeIf { it.song != null || it.program.isNotEmpty() }
    }

    private fun kan(m: Map<*, *>?, nowMs: Long): Info? {
        if (m == null) return null
        val title = str(m, "title")
        val artist = (m["artists"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { a -> a.isNotEmpty() } }?.joinToString(", ").orEmpty()
        val end = time(m["endTime"])
        val fresh = end == null || end + 15_000 >= nowMs // an old answer is not what plays now
        val song = if (title.isNotEmpty() && !title.equals("unknown", true) && fresh) LiveSong(artist, title) else null
        return Info(song, str(m["programData"] as? Map<*, *>, "programName"))
    }

    private fun glz(m: Map<*, *>?, nowMs: Long): Info? {
        val seg = (m?.get("segments") as? List<*>)?.mapNotNull { it as? Map<*, *> }?.firstOrNull { s ->
            val a = time(s["startsUtc"]); val b = time(s["endsUtc"]); a != null && b != null && nowMs in a until b
        } ?: return null
        val title = str(seg, "title"); val host = str(seg, "desc")
        return Info(null, if (host.isEmpty() || host == title) title else "$title · $host")
    }
}
