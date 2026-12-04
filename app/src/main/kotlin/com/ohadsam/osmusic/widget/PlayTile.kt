package com.ohadsam.osmusic.widget

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.LocaleHelper
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.widget.WidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Quick Settings tile: tap = play / pause, from the notification shade. Shows the current song while something is loaded. */
class PlayTile : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() = redraw()

    override fun onClick() {
        scope.launch {
            runCatching { withController(applicationContext) { c -> if (c.isPlaying || c.playWhenReady) c.pause() else if (c.mediaItemCount > 0) { c.prepare(); c.play() } } }
                .onFailure { AppLog.w("tile", "toggle failed: ${it.message}") }
            redraw()
        }
    }

    private fun redraw() {
        val tile = qsTile ?: return
        val snap = WidgetSnapshot.decode(Prefs(applicationContext).widgetSnap)
        val ctx = LocaleHelper.wrap(applicationContext)
        tile.label = ctx.getString(R.string.tile_label)
        val line = if (snap.active) snap.title else ctx.getString(R.string.widget_player_idle)
        if (android.os.Build.VERSION.SDK_INT >= 29) tile.subtitle = line else tile.label = line // Android 9 has no subtitle: the song name goes in the label
        tile.state = if (snap.active && snap.playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, if (snap.playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        tile.updateTile()
    }

    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
