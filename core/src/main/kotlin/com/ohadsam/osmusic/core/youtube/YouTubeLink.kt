package com.ohadsam.osmusic.core.youtube

/** Pure rules for YouTube links: what counts as one, and which 11-character video id it names. Nothing here touches the network. */
object YouTubeLink {
    private val ID = Regex("^[A-Za-z0-9_-]{11}$")
    private val HOSTS = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "www.youtu.be", "youtubekids.com", "www.youtubekids.com")

    fun isVideoId(s: String) = ID.matches(s)

    /** Video id from a pasted link or a bare id; null when the text is not a YouTube video link (playlists/channels alone give null). */
    fun videoId(text: String): String? {
        val t = text.trim().trimEnd('.', ',', ')', ' ')
        if (isVideoId(t)) return t
        val m = Regex("^(?:https?://)?([^/?#]+)([^?#]*)(?:\\?([^#]*))?").find(t) ?: return null
        val host = m.groupValues[1].lowercase().substringBefore(':')
        if (host !in HOSTS) return null
        val path = m.groupValues[2]
        val query = m.groupValues[3]
        val fromQuery = query.split('&').firstOrNull { it.startsWith("v=") }?.substring(2)
        val candidate = when {
            host.endsWith("youtu.be") -> path.trimStart('/').substringBefore('/')
            path.startsWith("/watch") -> fromQuery
            path.startsWith("/shorts/") || path.startsWith("/embed/") || path.startsWith("/live/") -> path.split('/').getOrNull(2)
            else -> null
        }
        return candidate?.takeIf { isVideoId(it) }
    }

    /** The canonical link used for sharing and for "open on YouTube". */
    fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

    /** True when the text looks like a link rather than a search phrase (so the search box can accept both). */
    private val LIST = Regex("^[A-Za-z0-9_-]{10,64}$")

    /**
     * The list id of a pasted link that means a WHOLE list: a /playlist link, or a YouTube Mix (list id starting with RD, usually next to a video). A video link that merely
     * sits inside a normal playlist (watch?v=...&list=PL...) stays a video. Null for everything else.
     */
    fun listId(text: String): String? {
        val t = text.trim().trimEnd('.', ',', ')', ' ')
        val m = Regex("^(?:https?://)?([^/?#]+)([^?#]*)(?:\\?([^#]*))?").find(t) ?: return null
        if (m.groupValues[1].lowercase().substringBefore(':') !in HOSTS) return null
        val list = m.groupValues[3].split('&').firstOrNull { it.startsWith("list=") }?.substring(5)?.takeIf { LIST.matches(it) } ?: return null
        return if (m.groupValues[2].startsWith("/playlist") || list.startsWith("RD")) list else null
    }

    /** The address the playlist reader needs: a mix is read from its video ("watch?v=..&list=RD.."), anything else from its /playlist page. */
    fun listUrl(text: String): String? {
        val id = listId(text) ?: return null
        val v = videoId(text) ?: if (id.startsWith("RD") && id.length >= 13) id.substring(2, 13).takeIf { isVideoId(it) } else null
        return if (id.startsWith("RD") && v != null) "https://www.youtube.com/watch?v=$v&list=$id" else "https://www.youtube.com/playlist?list=$id"
    }

    fun looksLikeLink(text: String) = text.trim().let { it.startsWith("http://") || it.startsWith("https://") || videoId(it) != null }
}

/** A song as the app handles it: the YouTube id (or a phone-file id) plus what search/metadata returned; [fileUri] = what to play locally, if any. Titles are cleaned for display only. */
data class Track(
    val id: String, val title: String, val artist: String, val durationSec: Long, val fileUri: String? = null, val device: Boolean = false,
    /** Search extras (not needed to play): picture address, upload time (epoch ms, 0 = unknown), views (-1 = unknown). */
    val thumb: String = "", val uploadedMs: Long = 0, val views: Long = -1,
) {
    /** "yt:ID" for YouTube songs (also when a saved local copy is played), "file:ID" for songs from the phone. */
    val mediaId: String get() = if (device) "file:$id" else "yt:$id"
}

object TrackText {
    /** Control/bidi characters out, length capped; titles come from the internet. */
    fun clean(s: String, max: Int = 120): String =
        s.filter { !it.isISOControl() && it !in "‪‫‬‭‮⁦⁧⁨⁩" }.trim().take(max)

    fun duration(sec: Long): String = if (sec <= 0) "" else if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, sec % 3600 / 60, sec % 60) else "%d:%02d".format(sec / 60, sec % 60)
}
