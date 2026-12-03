package com.ohadsam.osmusic

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ohadsam.osmusic.ui.AppRoot
import com.ohadsam.osmusic.ui.OsMusicTheme

/** The single activity. Language is applied in attachBaseContext; screens switch inside [AppRoot]. */
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(LocaleHelper.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        setContent {
            var theme by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(prefs.theme) }
            OsMusicTheme(theme) {
                AppRoot(prefs = prefs, onThemeChange = { theme = it; prefs.theme = it }, onLanguageChange = { prefs.lang = it; recreate() })
            }
        }
    }
}
