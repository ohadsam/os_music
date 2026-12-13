package com.ohadsam.osmusic.player

enum class PlayState { IDLE, BUFFERING, PLAYING, PAUSED, ERROR }

/** What the screens show about the player. A plain value so screens (and screenshot tests) never touch Media3. */
data class PlayerUi(
    val mediaId: String? = null,
    val title: String = "",
    val nowPlaying: String = "",
    val state: PlayState = PlayState.IDLE,
    val error: String? = null,
    val artist: String = "",
    val speed: Float = 1f,
    val shuffle: Boolean = false,
    val repeat: Int = 0, // 0 off, 1 all, 2 one
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    /** Radio only: the song the station says is on now (artist and song apart; blank when the station sends nothing useful). */
    val liveArtist: String = "", val liveSong: String = "",
    /** Radio only: the programme on air, from the broadcaster's site (blank when unknown). */
    val liveProgram: String = "",
    /** The Settings switch "show the song now playing on radio" (off = the player says nothing about it). */
    val radioInfo: Boolean = true,
) {
    val active: Boolean get() = mediaId != null
    val isPlaying: Boolean get() = state == PlayState.PLAYING || state == PlayState.BUFFERING
    val isYouTube: Boolean get() = mediaId?.startsWith("yt:") == true
    val isDevice: Boolean get() = mediaId?.startsWith("file:") == true
    val isSong: Boolean get() = isYouTube || isDevice
    /** Library key of the playing song (YouTube id or phone-file id). */
    val songId: String? get() = if (isSong) mediaId?.substringAfter(':') else null
    /** YouTube id only (for "open on YouTube" and share links). */
    val videoId: String? get() = if (isYouTube) mediaId?.substring(3) else null
}
