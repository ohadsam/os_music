package com.ohadsam.osmusic.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.SessionCommand
import com.ohadsam.osmusic.LocaleHelper
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.LibraryCodec
import com.ohadsam.osmusic.core.schedule.Schedule
import com.ohadsam.osmusic.core.schedule.ScheduleMath
import com.ohadsam.osmusic.core.widget.LibraryPicks
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.player.NotifCommands
import com.ohadsam.osmusic.player.trackItem
import com.ohadsam.osmusic.radio.RadioStations
import com.ohadsam.osmusic.widget.withController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import java.io.File

/** Wakes up for a scheduled play (our own alarm; not exported, so no other app can trigger it) and sets the next alarms. */
class ScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pending = goAsync(); val app = ctx.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action == FIRE) fire(app, intent.getStringExtra("id").orEmpty())
                ScheduleStore.rearm(app)
            } catch (e: Exception) { AppLog.e("scheduler", "receiver failed: ${e.javaClass.simpleName}: ${e.message}") }
            finally { pending.finish() }
        }
    }

    private suspend fun fire(ctx: Context, id: String) {
        val all = ScheduleStore.load(ctx); val s = all.firstOrNull { it.id == id } ?: return
        if (!s.enabled) return
        AppLog.i("scheduler", "fire ${s.id} (${s.source})")
        val items = itemsFor(ctx, s)
        if (items.isEmpty()) { AppLog.w("scheduler", "nothing to play for ${s.id}"); ScheduleStore.save(ctx, all.map { if (it.id == id) ScheduleMath.afterFire(it) else it }); return }
        val oneSong = kind(s) == "song" // a wake-up song keeps repeating until it stops itself (the stop-after setting) or you stop it
        withController(ctx) { c ->
            c.setMediaItems(items, 0, 0L); c.repeatMode = if (oneSong) androidx.media3.common.Player.REPEAT_MODE_ONE else androidx.media3.common.Player.REPEAT_MODE_OFF; c.prepare(); c.play()
            c.sendCustomCommand(SessionCommand(NotifCommands.SCHEDULED, Bundle.EMPTY), Bundle().apply { putInt("fade", s.fadeInMin); putInt("stop", s.stopAfterMin) }).await()
        }
        ScheduleStore.save(ctx, all.map { if (it.id == id) ScheduleMath.afterFire(it) else it })
    }

    private fun itemsFor(ctx: Context, s: Schedule): List<MediaItem> {
        val kind = s.source.substringBefore(':'); val arg = s.source.substringAfter(':', "")
        if (kind == "radio") {
            val st = RadioStations.load(ctx).firstOrNull { it.id == arg } ?: return emptyList()
            val prefs = Prefs(ctx)
            return listOf(MediaItem.Builder().setMediaId("radio:${st.id}").setUri(st.urls.first())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(st.name(prefs.lang)).setArtist(LocaleHelper.wrap(ctx).getString(R.string.radio_artist)).setIsPlayable(true).build()).build())
        }
        val lib = LibraryCodec.decode(runCatching { File(ctx.filesDir, "library.txt").takeIf { it.exists() }?.readText() }.getOrNull())
        val songs = when (kind) {
            "list" -> lib.playlistSongs(arg).filter { !it.archived }; "mix" -> LibraryPicks.queue(lib, arg, System.nanoTime())
            "song" -> listOfNotNull(lib.songs.firstOrNull { it.videoId == arg && !it.archived }); else -> emptyList()
        }
        return songs.map { trackItem(it.toTrack()) }
    }

    private fun kind(s: Schedule) = s.source.substringBefore(':')

    companion object { const val FIRE = "com.ohadsam.osmusic.SCHEDULE_FIRE" }
}

/** The system says "booted / clock changed / app updated": set the alarms again from the stored schedules. Exported only because the system must reach it; it reads nothing from the intent. */
class ScheduleBootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { runCatching { ScheduleStore.rearm(ctx.applicationContext) } }
}
