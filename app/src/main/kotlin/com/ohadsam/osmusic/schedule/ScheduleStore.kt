package com.ohadsam.osmusic.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ohadsam.osmusic.core.schedule.Schedule
import com.ohadsam.osmusic.core.schedule.ScheduleCodec
import com.ohadsam.osmusic.core.schedule.ScheduleMath
import com.ohadsam.osmusic.log.AppLog
import java.io.File
import java.time.ZoneId

/** The scheduled plays in a small private file, and the alarms that wake the app for them. */
object ScheduleStore {
    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, "schedules.txt")
    fun load(ctx: Context): List<Schedule> = ScheduleCodec.decode(runCatching { file(ctx).takeIf { it.exists() }?.readText() }.getOrNull())

    /** Saves the list and re-arms every alarm. [removed] ids get their alarm cancelled. */
    @Synchronized fun save(ctx: Context, list: List<Schedule>, removed: Collection<String> = emptyList()) {
        val f = file(ctx); val tmp = File(f.path + ".tmp")
        try { tmp.writeText(ScheduleCodec.encode(list)); if (!tmp.renameTo(f)) { f.writeText(ScheduleCodec.encode(list)); tmp.delete() } }
        catch (e: Exception) { AppLog.e("scheduler", "save failed: ${e.message}") }
        removed.forEach { cancel(ctx, it) }
        rearm(ctx)
    }

    private fun pending(ctx: Context, id: String): PendingIntent =
        PendingIntent.getBroadcast(ctx, id.hashCode(), Intent(ctx, ScheduleReceiver::class.java).setAction(ScheduleReceiver.FIRE).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun cancel(ctx: Context, id: String) { ctx.getSystemService(AlarmManager::class.java)?.cancel(pending(ctx, id)) }

    /** Sets one exact alarm per enabled schedule (the next time only; it re-arms itself after firing, after a reboot, a time change or an app update). */
    fun rearm(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis(); val zone = ZoneId.systemDefault()
        load(ctx).forEach { s ->
            val at = ScheduleMath.next(s, now, zone)
            if (at == null) { am.cancel(pending(ctx, s.id)); return@forEach }
            val p = pending(ctx, s.id)
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            try { if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p) }
            catch (e: SecurityException) { AppLog.w("scheduler", "exact alarm refused: ${e.message}"); am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p) }
            AppLog.i("scheduler", "armed ${s.id} for $at (exact=$exact)")
        }
    }
}
