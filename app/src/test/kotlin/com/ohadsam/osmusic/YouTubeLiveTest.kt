package com.ohadsam.osmusic

import com.ohadsam.osmusic.youtube.YouTube
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL
import kotlin.test.assertTrue

/**
 * The only test that talks to the real YouTube. It runs only when OSMUSIC_LIVE=1 (the weekly "YouTube canary" workflow), never in the normal CI,
 * because YouTube changes and may refuse a data-center address. A failure here means: update the NewPipeExtractor version (see docs/RELEASING.md).
 */
class YouTubeLiveTest {
    private fun live() = assumeTrue("set OSMUSIC_LIVE=1 to run", System.getenv("OSMUSIC_LIVE") == "1")

    @Test fun searchThenResolveAndReadAudioBytes() {
        live()
        val results = YouTube.search("Naomi Shemer Jerusalem of Gold")
        println("results: ${results.size}; first: ${results.firstOrNull()}")
        assertTrue(results.isNotEmpty(), "search returned nothing")
        val url = try { YouTube.audioUrl(results.first().id) } catch (e: Exception) {
            // A refused address is not a broken app: report it, do not fail (search above already proved the extractor works).
            assumeTrue("BLOCKED on this IP: ${e.message}", !YouTube.isBlocked(e)); throw e
        }
        println("audio url host: ${URL(url).host}")
        assertTrue(url.startsWith("https://"))
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("Range", "bytes=0-65535"); c.connectTimeout = 20_000; c.readTimeout = 20_000
        val code = c.responseCode; val type = c.contentType
        val n = c.inputStream.use { it.readNBytes(65536).size }
        println("range read: HTTP $code, $type, $n bytes")
        assertTrue(code == 200 || code == 206, "HTTP $code"); assertTrue(type?.startsWith("audio") == true || type?.startsWith("video") == true, "type $type"); assertTrue(n > 1000)
    }

    @Test fun linkInfo() {
        live()
        val t = YouTube.trackInfo("dQw4w9WgXcQ")
        println("track: $t")
        assertTrue(t.title.isNotBlank() && t.durationSec > 0)
    }
}
