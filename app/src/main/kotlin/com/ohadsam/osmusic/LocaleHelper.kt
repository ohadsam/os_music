package com.ohadsam.osmusic

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/** Applies the language chosen in Settings (Hebrew by default, whatever the phone's language is) incl. layout direction. */
object LocaleHelper {
    /** "he" or "en" as a locale; the language list is set explicitly (not only the old single locale) so the strings really switch, not only the direction. */
    fun locale(base: Context): Locale = Locale.forLanguageTag(Prefs(base).lang)

    /** Puts [locale] into [cfg]: the whole locale list and the layout direction. */
    fun apply(cfg: Configuration, locale: Locale): Configuration {
        Locale.setDefault(locale)
        cfg.setLocales(LocaleList(locale))
        cfg.setLayoutDirection(locale)
        return cfg
    }

    fun wrap(base: Context): Context {
        val locale = locale(base)
        return base.createConfigurationContext(apply(Configuration(base.resources.configuration), locale))
    }
}
