package com.ohadsam.osmusic.lyrics

import android.content.Context
import com.ohadsam.osmusic.core.lyrics.Lrc
import com.ohadsam.osmusic.core.lyrics.LyricsLookup
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** What the words lookup found: [text] (blank = nothing found) and [offline] (a network problem: nothing was cached, trying again may work). */
data class WordsResult(val text: String, val offline: Boolean = false)

/**
 * "Just the words" for the in-app words screen, from the free lrclib.net service (the same one, with the same opt-in, as the synced lyrics): the song name is cleaned
 * and tried as "title + artist" in the likely orders, then as a free-text search. A song whose synced lyrics are already on the phone needs no network. Answers are cached
 * on the phone (an empty file = "none found"), so each song is asked about at most once unless the person searches again by hand.
 */
object PlainLyrics {
    private fun dir(ctx: Context) = File(ctx.filesDir, "lyrics").apply { mkdirs() }
    private fun safe(id: String) = id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(40)
    private fun cacheFile(ctx: Context, id: String) = File(dir(ctx), safe(id) + ".txt")

    private fun get(url: String): Pair<Int, String?> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 8000; c.setRequestProperty("User-Agent", "SoundLikeIt (Android)")
        return try { c.responseCode.let { code -> code to (if (code == 200) c.inputStream.bufferedReader().use { it.readText() } else null) } } finally { c.disconnect() }
    }

    /** [manual] is a phrase the person typed ("song - artist"): it skips the cache and is searched directly. */
    suspend fun load(ctx: Context, id: String, title: String, artist: String, durationSec: Long, manual: String? = null): WordsResult = withContext(Dispatchers.IO) {
        val cache = cacheFile(ctx, id)
        if (manual == null) {
            runCatching { if (cache.exists()) return@withContext WordsResult(cache.readText()) }
            runCatching { File(dir(ctx), safe(id) + ".lrc").takeIf { it.exists() }?.readText()?.let { Lrc.plainFromSynced(it) }?.takeIf { it.isNotBlank() }?.let { return@withContext WordsResult(it) } }
        }
        var failed = false
        fun attempt(url: String, pick: (String?) -> String?): String? = try {
            val (code, body) = get(url)
            if (code == 200) pick(body)?.takeIf { it.isNotBlank() }?.let { Lrc.tidy(it) } else { if (code >= 500 || code == 429) failed = true; null }
        } catch (e: Exception) { AppLog.w("lyrics", "words lookup failed: ${e.javaClass.simpleName}"); failed = true; null }
        fun words(body: String?) = Lrc.plainFromJson(body) ?: Lrc.plainFromSynced(Lrc.syncedFromJson(body))
        var found: String? = null
        if (manual == null) LyricsLookup.queries(title, artist).let { qs ->
            for ((n, q) in qs.withIndex()) { found = attempt(Lrc.url(q.track, q.artist, if (n == 0) durationSec else 0), ::words); if (found != null || failed) break }
        }
        if (found == null && !failed) for (q in (if (manual != null) listOf(manual) else LyricsLookup.searches(title, artist))) {
            found = attempt(Lrc.searchUrl(q), ::words); if (found != null || failed) break
        }
        when {
            found != null -> { runCatching { cache.writeText(found) }; WordsResult(found) }
            failed -> WordsResult("", offline = true)
            else -> { if (manual == null) runCatching { cache.writeText("") }; WordsResult("") }
        }
    }
}
