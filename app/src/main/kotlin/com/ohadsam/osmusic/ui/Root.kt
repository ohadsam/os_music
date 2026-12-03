package com.ohadsam.osmusic.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.update.UpdateMath
import com.ohadsam.osmusic.update.Updater

private enum class Tab(val label: Int, val glyph: String) {
    Home(R.string.nav_home, "⌂"), Settings(R.string.nav_settings, "⚙"), Guide(R.string.nav_guide, "?"), About(R.string.nav_about, "i")
}

/** Bottom navigation + the daily automatic update check + the one-time What's New after an update. */
@Composable
fun AppRoot(prefs: Prefs, onThemeChange: (String) -> Unit, onLanguageChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val updater = remember { Updater(ctx) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var pending by remember { mutableStateOf<Updater.Check.Available?>(null) }
    var showWhatsNew by remember { mutableStateOf(prefs.lastSeenVersion.isNotEmpty() && prefs.lastSeenVersion != BuildConfig.VERSION_NAME) }

    LaunchedEffect(Unit) {
        if (prefs.lastSeenVersion.isEmpty()) prefs.lastSeenVersion = BuildConfig.VERSION_NAME // fresh install: nothing "new" to show
        if (prefs.autoUpdateCheck && UpdateMath.checkDue(prefs.lastUpdateCheck, System.currentTimeMillis())) {
            val r = updater.check()
            prefs.lastUpdateCheck = System.currentTimeMillis()
            if (r is Updater.Check.Available) pending = r
        }
    }
    BackHandler(enabled = tab != Tab.Home) { tab = Tab.Home }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t }, icon = { Text(t.glyph) }, label = { Text(stringResource(t.label)) })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).statusBarsPadding()) {
            when (tab) {
                Tab.Home -> HomeScreen(pending?.let { ctx.getString(R.string.update_banner, it.version) }, onUpdate = { tab = Tab.Settings })
                Tab.Settings -> SettingsScreen(prefs, updater, pending, onLanguageChange, onThemeChange)
                Tab.Guide -> GuideScreen()
                Tab.About -> AboutScreen()
            }
        }
    }
    if (showWhatsNew) {
        AlertDialog(
            onDismissRequest = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME },
            title = { Text(stringResource(R.string.whatsnew_title, BuildConfig.VERSION_NAME)) },
            text = { Text(stringResource(R.string.whatsnew_body)) },
            confirmButton = { TextButton(onClick = { showWhatsNew = false; prefs.lastSeenVersion = BuildConfig.VERSION_NAME }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
        )
    }
}
