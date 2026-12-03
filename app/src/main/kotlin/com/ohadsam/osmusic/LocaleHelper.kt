package com.ohadsam.osmusic

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Applies the language chosen in Settings (Hebrew by default, whatever the phone's language is) incl. layout direction. */
object LocaleHelper {
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(Prefs(base).lang)
        Locale.setDefault(locale)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(locale)
        cfg.setLayoutDirection(locale)
        return base.createConfigurationContext(cfg)
    }
}
