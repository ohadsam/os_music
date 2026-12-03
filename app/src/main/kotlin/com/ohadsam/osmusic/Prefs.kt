package com.ohadsam.osmusic

import android.content.Context

/** Per-device preferences (language, theme, update bookkeeping). The only thing stored in P0; never leaves the phone. */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("os_music_prefs", Context.MODE_PRIVATE)

    var lang: String
        get() = sp.getString("lang", "he").let { if (it == "en") "en" else "he" } // Hebrew is the default
        set(v) { sp.edit().putString("lang", if (v == "en") "en" else "he").apply() }

    /** "dark" (default) | "light" | "system" */
    var theme: String
        get() = sp.getString("theme", "dark").let { if (it == "light" || it == "system") it else "dark" }
        set(v) { sp.edit().putString("theme", v).apply() }

    var autoUpdateCheck: Boolean
        get() = sp.getBoolean("auto_update", true)
        set(v) { sp.edit().putBoolean("auto_update", v).apply() }

    var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0L)
        set(v) { sp.edit().putLong("last_update_check", v).apply() }

    /** Version whose What's New the person has seen; empty on a fresh install (then nothing is shown). */
    var lastSeenVersion: String
        get() = sp.getString("last_seen_version", "") ?: ""
        set(v) { sp.edit().putString("last_seen_version", v).apply() }
}
