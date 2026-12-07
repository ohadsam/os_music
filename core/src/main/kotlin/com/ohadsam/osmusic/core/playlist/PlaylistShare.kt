package com.ohadsam.osmusic.core.playlist

import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.YouTubeLink

/**
 * A playlist as plain text that can travel through any messenger and be opened by SoundLikeIt on another phone (no server).
 * Format: one header line `OSMLIST|1|<name>` then one line per YouTube song `<id>|<seconds>|<title>|<artist>`. Text from outside is untrusted: ids must be real video ids, texts are cleaned and the size is capped.
 */
object PlaylistShare {
    const val HEAD = "OSMLIST|1|"
    const val MAX_SONGS = 300
    private const val MAX_TEXT = 120

    class Shared(val name: String, val tracks: List<Track>)

    fun encode(name: String, tracks: List<Track>): String = buildString {
        append(HEAD).append(clean(name)).append('\n')
        tracks.filter { !it.device && YouTubeLink.isVideoId(it.id) }.take(MAX_SONGS).forEach { append(it.id).append('|').append(it.durationSec.coerceAtLeast(0)).append('|').append(clean(it.title)).append('|').append(clean(it.artist)).append('\n') }
    }.trimEnd()

    /** Finds a shared playlist anywhere in [text] (a message may have words around it). Null when there is none or nothing playable in it. */
    fun decode(text: String): Shared? {
        val at = text.indexOf(HEAD)
        if (at < 0) return null
        val lines = text.substring(at).lines()
        val name = clean(lines.first().removePrefix(HEAD)).ifEmpty { return null }
        val tracks = ArrayList<Track>()
        for (l in lines.drop(1)) {
            val p = l.trim().split('|')
            if (p.size < 4) { if (tracks.isNotEmpty()) break else continue } // the list ends at the first line that is not a song
            if (!YouTubeLink.isVideoId(p[0]) || tracks.any { it.id == p[0] }) continue
            tracks += Track(p[0], clean(p[2].ifEmpty { p[0] }), clean(p[3]), (p[1].toLongOrNull() ?: 0L).coerceIn(0, 86_400))
            if (tracks.size >= MAX_SONGS) break
        }
        return if (tracks.isEmpty()) null else Shared(name, tracks)
    }

    /** A safe file name for the shared file (no folders, no odd characters), ending in `.osmlist`. */
    fun fileName(name: String): String = name.replace(Regex("[^\\p{L}\\p{N} _-]"), "").trim().replace(Regex("\\s+"), "-").take(40).ifEmpty { "songs" } + ".osmlist"

    private fun clean(s: String) = s.filter { !it.isISOControl() && it !in "‪‫‬‭‮⁦⁧⁨⁩‎‏" }.replace('|', '/').trim().take(MAX_TEXT)
}
