package com.ohadsam.osmusic.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.log.AppLog
import java.util.concurrent.TimeUnit

/**
 * Looks for a new version in the background (about twice a day, only with a network), so the person does not have to open the app to learn about it.
 * When one is found a single notification is shown (once per version); tapping it opens the app, which then offers the install.
 */
object UpdateWatch {
    private const val WORK = "update-watch"
    private const val CHANNEL = "updates"
    private const val NOTE_ID = 7001

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<UpdateWorker>(12, TimeUnit.HOURS).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun cancel(ctx: Context) { WorkManager.getInstance(ctx).cancelUniqueWork(WORK) }

    /** Shows the "new version" notification unless the person switched notifications off. */
    fun notify(ctx: Context, version: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel(CHANNEL, ctx.getString(R.string.update_channel), NotificationManager.IMPORTANCE_DEFAULT))
        val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return
        val pi = PendingIntent.getActivity(ctx, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(ctx.getString(R.string.update_prompt_title, version))
            .setContentText(ctx.getString(R.string.update_note_body)).setContentIntent(pi).setAutoCancel(true).build()
        NotificationManagerCompat.from(ctx).notify(NOTE_ID, n)
    }
}

class UpdateWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (!prefs.autoUpdateCheck) return Result.success()
        return when (val r = Updater(applicationContext).check()) {
            is Updater.Check.Available -> {
                if (r.version != prefs.updateNotified) { UpdateWatch.notify(applicationContext, r.version); prefs.updateNotified = r.version }
                prefs.lastUpdateCheck = 0L // the app checks again as soon as it opens, and then offers the install
                AppLog.i("update", "background check: ${r.version} is ready"); Result.success()
            }
            Updater.Check.UpToDate -> Result.success()
            is Updater.Check.Failed -> { AppLog.w("update", "background check failed: ${r.message}"); Result.retry() }
        }
    }
}
