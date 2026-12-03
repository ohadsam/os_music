package com.ohadsam.osmusic.player

enum class PlayState { IDLE, BUFFERING, PLAYING, PAUSED, ERROR }

/** What the screens show about the player. A plain value so screens (and screenshot tests) never touch Media3. */
data class PlayerUi(
    val mediaId: String? = null,
    val title: String = "",
    val nowPlaying: String = "",
    val state: PlayState = PlayState.IDLE,
    val error: String? = null,
) {
    val active: Boolean get() = mediaId != null
    val isPlaying: Boolean get() = state == PlayState.PLAYING || state == PlayState.BUFFERING
}
