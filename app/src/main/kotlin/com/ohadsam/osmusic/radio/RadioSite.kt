package com.ohadsam.osmusic.radio

import com.ohadsam.osmusic.core.radio.RadioFallback
import com.ohadsam.osmusic.log.AppLog
import java.net.HttpURLConnection
import java.net.URL

/**
 * Asks a broadcaster's own site what is on air (only for stations listed in [RadioFallback.sourceOf], only while that station plays,
 * every 20 s). One plain GET to the station's own host; nothing about the person is sent. Blocking: call from a background thread.
 */
object RadioSite {
    fun fetch(source: RadioFallback.Source): RadioFallback.Info? = runCatching {
        val c = URL(source.url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000; c.setRequestProperty("User-Agent", "SoundLikeIt (Android)"); c.setRequestProperty("Accept", "application/json")
        try { if (c.responseCode == 200) RadioFallback.parse(source, c.inputStream.bufferedReader().use { it.readText().take(200_000) }, System.currentTimeMillis()) else null } finally { c.disconnect() }
    }.onFailure { AppLog.w("radio", "site lookup failed: ${it.javaClass.simpleName}") }.getOrNull()
}
