package com.ohadsam.osmusic.player

import android.content.Context
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import com.google.common.collect.ImmutableList
import com.ohadsam.osmusic.LocaleHelper
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.player.NotifRules

/** Session commands behind the notification's extra buttons. */
object NotifCommands {
    const val CLOSE = "os.close"; const val VOL_UP = "os.vol_up"; const val VOL_DOWN = "os.vol_down"
    /** Sleep timer: arg "min" = minutes (0 = cancel). Sent by the app, never shown as a notification button. */
    const val SLEEP = "os.sleep"
    /** A scheduled play just started: args "fade" (minutes of fade-in, 0 = none) and "stop" (minutes until it stops, 0 = never). */
    const val SCHEDULED = "os.scheduled"
    /** Video on or off for the current YouTube song: arg "on". */
    const val VIDEO = "os.video"
    val all = listOf(CLOSE, VOL_UP, VOL_DOWN, SLEEP, SCHEDULED, VIDEO).map { SessionCommand(it, Bundle.EMPTY) }

    /** Volume down, volume up, close (the standard play/pause and next buttons come first). */
    fun layout(ctx: Context): ImmutableList<CommandButton> {
        val c = LocaleHelper.wrap(ctx)
        fun b(cmd: String, icon: Int, name: Int) = CommandButton.Builder().setDisplayName(c.getString(name)).setIconResId(icon).setSessionCommand(SessionCommand(cmd, Bundle.EMPTY)).build()
        return ImmutableList.of(b(VOL_DOWN, R.drawable.ic_notif_vol_down, R.string.notif_vol_down), b(VOL_UP, R.drawable.ic_notif_vol_up, R.string.notif_vol_up), b(CLOSE, R.drawable.ic_notif_close, R.string.notif_close))
    }
}

/** The media notification: no "previous" (room for volume and close, 5 buttons at most) and a small "Next: ..." line under the title for songs. Wraps the default provider (its createNotification is final). */
@UnstableApi
class AppNotificationProvider(private val ctx: Context) : MediaNotification.Provider {
    private val inner = object : DefaultMediaNotificationProvider(ctx) {
        override fun getMediaButtons(session: MediaSession, playerCommands: Player.Commands, customLayout: ImmutableList<CommandButton>, showPauseButton: Boolean): ImmutableList<CommandButton> {
            val keep = super.getMediaButtons(session, playerCommands, customLayout, showPauseButton)
                .filter { it.playerCommand != Player.COMMAND_SEEK_TO_PREVIOUS && it.playerCommand != Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM }
            return ImmutableList.copyOf(keep.take(5))
        }
    }.also { it.setSmallIcon(R.drawable.ic_notification) }

    override fun createNotification(session: MediaSession, customLayout: ImmutableList<CommandButton>, actionFactory: MediaNotification.ActionFactory, onNotificationChangedCallback: MediaNotification.Provider.Callback): MediaNotification {
        val n = inner.createNotification(session, customLayout, actionFactory, onNotificationChangedCallback)
        val p = session.player
        val i = p.nextMediaItemIndex
        val title = if (i != C.INDEX_UNSET && i < p.mediaItemCount) p.getMediaItemAt(i).mediaMetadata.title?.toString() else null
        val radio = p.currentMediaItem?.mediaId?.startsWith("radio:") == true
        NotifRules.nextTitle(title, radio)?.let { n.notification.extras.putCharSequence(NotificationCompat.EXTRA_SUB_TEXT, LocaleHelper.wrap(ctx).getString(R.string.notif_next, it)) }
        return n
    }

    override fun handleCustomCommand(session: MediaSession, action: String, extras: Bundle): Boolean = inner.handleCustomCommand(session, action, extras)
}
