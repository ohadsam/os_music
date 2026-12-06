package com.ohadsam.osmusic

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Temporary probe: which way of switching to Hebrew really finds the Hebrew strings? */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS")
class LocaleProbeTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private fun tryLoc(name: String, mk: () -> Locale): String {
        val l = mk()
        val c = Configuration(ctx.resources.configuration); c.setLocales(LocaleList(l)); c.setLayoutDirection(l)
        val s = ctx.createConfigurationContext(c).getString(R.string.settings_language)
        return "$name lang=${l.language} tag=${l.toLanguageTag()} -> $s"
    }
    @Test fun probe() {
        val out = listOf(
            tryLoc("forLanguageTag he") { Locale.forLanguageTag("he") }, tryLoc("Locale he") { Locale("he") }, tryLoc("Locale iw") { Locale("iw") },
            tryLoc("he-IL") { Locale("he", "IL") }, tryLoc("forLanguageTag he-IL") { Locale.forLanguageTag("he-IL") },
        ).joinToString(" | ")
        val c = Configuration(ctx.resources.configuration); c.setLocales(LocaleList(Locale("he")))
        @Suppress("DEPRECATION") val r = android.content.res.Resources(ctx.resources.assets, ctx.resources.displayMetrics, c)
        fail("PROBE: $out | Resources(...): ${r.getString(R.string.settings_language)} | base=${ctx.resources.configuration.locales}")
    }
}
