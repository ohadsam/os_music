package com.ohadsam.osmusic.lyrics

import android.content.Context
import com.ohadsam.osmusic.core.lyrics.Lrc
import com.ohadsam.osmusic.core.lyrics.LrcLine
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Synced lyrics from the free lrclib.net service. Opt-in only (Prefs.syncedLyrics, switched on by the person on the player): the lookup sends the song's title, artist and
 * length to that one host and nothing else. Answers are cached on the phone (an empty file = "none found"), so each song is asked about at most once.
 */
object SyncedLyrics {
    private fun cacheFile(ctx: Context, id: String) = File(File(ctx.filesDir, "lyrics").apply { mkdirs() }, id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(40) + ".lrc")

    suspend fun load(ctx: Context, id: String, title: String, artist: String, durationSec: Long): List<LrcLine> = withContext(Dispatchers.IO) {
        val f = cacheFile(ctx, id)
        runCatching { if (f.exists()) return@withContext Lrc.parse(f.readText()) }
        val text = runCatching {
            val c = URL(Lrc.url(title, artist, durationSec)).openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000; c.setRequestProperty("User-Agent", "SoundLikeIt (Android)")
            try { if (c.responseCode == 200) Lrc.syncedFromJson(c.inputStream.bufferedReader().use { it.readText() }) else if (c.responseCode == 404) "" else null } finally { c.disconnect() }
        }.onFailure { AppLog.w("lyrics", "lookup failed: ${it.javaClass.simpleName}") }.getOrNull()
        if (text != null) runCatching { f.writeText(text) } // null = a network problem: do not cache, try again next time
        Lrc.parse(text)
    }
}
