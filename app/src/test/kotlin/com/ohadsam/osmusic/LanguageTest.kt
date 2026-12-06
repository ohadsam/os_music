package com.ohadsam.osmusic

import android.content.Context
import android.os.LocaleList
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** The chosen language must change the strings, not only the layout direction (owner report 2026-12-06: Hebrew chosen, English shown). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en-rUS")
class LanguageTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun hebrewChoiceGivesHebrewStringsOnAnEnglishPhone() {
        Prefs(ctx).lang = "he"
        val c = LocaleHelper.wrap(ctx)
        assertEquals("שפה", c.getString(R.string.settings_language))
        assertEquals(android.view.View.LAYOUT_DIRECTION_RTL, c.resources.configuration.layoutDirection)
    }

    @Test fun englishChoiceGivesEnglishStringsOnAHebrewPhone() {
        Prefs(ctx).lang = "en"
        val base = ctx.createConfigurationContext(android.content.res.Configuration(ctx.resources.configuration).also { it.setLocales(LocaleList(Locale("he"))) })
        assertEquals("Language", LocaleHelper.wrap(base).getString(R.string.settings_language))
    }

    @Test fun anOverrideFromTheSystemKeepsOurLanguage() {
        Prefs(ctx).lang = "he"
        val sys = android.content.res.Configuration().also { it.setLocales(LocaleList(Locale.US)) }
        LocaleHelper.apply(sys, LocaleHelper.locale(ctx))
        assertEquals("he", sys.locales[0].toLanguageTag())
    }
}
