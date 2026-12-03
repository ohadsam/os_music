package com.ohadsam.osmusic

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.ohadsam.osmusic.ui.AboutScreen
import com.ohadsam.osmusic.ui.GuideScreen
import com.ohadsam.osmusic.ui.HomeScreen
import com.ohadsam.osmusic.ui.OsMusicTheme
import com.ohadsam.osmusic.ui.SettingsScreen
import com.ohadsam.osmusic.update.UpdateSource
import com.ohadsam.osmusic.update.Updater
import org.junit.Rule
import org.junit.Test

/**
 * Screenshots of every screen in Hebrew + English x dark + light. CI records them (`recordPaparazziDebug`) and uploads them as the
 * "screenshots" artifact: they are the pictures for the guide and the store (never drawn by hand), and the proof that every screen renders.
 */
class ScreenshotsTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5, theme = "android:Theme.Material.Light.NoActionBar")

    private val store = object : SettingsStore {
        override var lang = "he"; override var theme = "dark"; override var autoUpdateCheck = true; override var lastUpdateCheck = 0L
    }
    private val updater = object : UpdateSource {
        override suspend fun check() = Updater.Check.UpToDate
        override suspend fun downloadAndInstall(a: Updater.Check.Available, onProgress: (Int) -> Unit, onVerifying: () -> Unit): String? = null
        override fun canInstall() = true
    }

    private fun shoot(screen: String, content: @Composable () -> Unit) {
        for (lang in listOf("he", "en")) for (theme in listOf("dark", "light")) {
            paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_5.copy(locale = lang))
            store.lang = lang; store.theme = theme
            paparazzi.snapshot("${screen}_${lang}_$theme") {
                CompositionLocalProvider(LocalLayoutDirection provides if (lang == "he") LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    OsMusicTheme(theme) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() } }
                }
            }
        }
    }

    @Test fun home() = shoot("home") { HomeScreen(updateBanner = null, onUpdate = {}) }
    @Test fun homeWithUpdate() = shoot("home-update") { HomeScreen(updateBanner = "0.2.0", onUpdate = {}) }
    @Test fun guide() = shoot("guide") { GuideScreen() }
    @Test fun about() = shoot("about") { AboutScreen() }
    @Test fun settings() = shoot("settings") { SettingsScreen(store, updater, null, {}, {}) }
}
