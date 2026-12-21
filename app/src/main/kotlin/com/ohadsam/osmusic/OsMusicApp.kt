package com.ohadsam.osmusic

import android.app.Application
import com.ohadsam.osmusic.log.AppLog

/** Process entry point: starts the log and records any crash before the process dies, so it can be read on the next start. */
class OsMusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.i("app", "start ${BuildConfig.VERSION_NAME}")
        if (Prefs(this).autoUpdateCheck) com.ohadsam.osmusic.update.UpdateWatch.schedule(this)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            AppLog.e("crash", "${t.name}: ${e::class.java.simpleName}: ${e.message} @ ${e.stackTrace.firstOrNull()}")
            previous?.uncaughtException(t, e)
        }
    }
}
