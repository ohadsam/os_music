package com.ohadsam.osmusic.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.BuildConfig
import com.ohadsam.osmusic.Prefs
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.log.Level
import com.ohadsam.osmusic.core.player.ResumeSnapshot
import com.ohadsam.osmusic.core.radio.RadioStation
import com.ohadsam.osmusic.core.update.UpdateMath
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.player.PlayerController
import com.ohadsam.osmusic.update.Updater

private enum class Sub { Radio, Logs }

private fun copyText(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("OS Music", text))
    Toast.makeText(ctx, R.string.logs_copied, Toast.LENGTH_SHORT).show()
}

private enum class Tab(val label: Int, val glyph: String) {
    Home(R.string.nav_home, "⌂"), Settings(R.string.nav_settings, "⚙"), Guide(R.string.nav_guide, "?"), About(R.string.nav_about, "i")
}

/** Bottom navigation (+ radio and logs sub-screens, the mini player, keep-screen-on) + the daily automatic update check + the one-time What's New after an update. */
@Composable
fun AppRoot(prefs: Prefs, player: PlayerController, stations: List<RadioStation>, permissions: List<PermRow>, onThemeChange: (String) -> Unit, onLanguageChange: (String) -> Unit) {
    val ctx = LocalContext.current
    val updater = remember { Updater(ctx) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var sub by rememberSaveable { mutableStateOf<Sub?>(null) }
    var logLevel by remember { mutableStateOf(Level.DEBUG) }
    var logQuery by remember { mutableStateOf("") }
    var logTick by remember { mutableIntStateOf(0) }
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
    BackHandler(enabled = sub != null || tab != Tab.Home) { if (sub != null) sub = null else tab = Tab.Home }
    // Optional: keep the screen on only while something plays.
    val view = LocalView.current
    val ui = player.ui
    SideEffect { view.keepScreenOn = prefs.keepScreenOn && ui.isPlaying }
    val resume = remember(prefs.resume, ui.active) { ResumeSnapshot.decode(prefs.resume)?.takeIf { it.shouldOffer(System.currentTimeMillis()) && it.source == "radio" } }
    val resumeStation = resume?.let { r -> stations.firstOrNull { it.id == r.id } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
          Column {
            if (ui.active) MiniPlayer(ui, onToggle = player::toggle, onStop = player::stop)
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(selected = tab == t, onClick = { tab = t; sub = null }, icon = { Text(t.glyph) }, label = { Text(stringResource(t.label)) })
                }
            }
          }
        },
    ) { pad ->
        Box(Modifier.padding(pad).statusBarsPadding()) {
            when {
                sub == Sub.Radio -> RadioScreen(stations, prefs.lang, ui, onPlay = player::playStation, onBack = { sub = null })
                sub == Sub.Logs -> {
                    val entries = remember(logLevel, logQuery, logTick) { AppLog.snapshot(logLevel, logQuery) }
                    LogsScreen(entries, logLevel, logQuery, { logLevel = it }, { logQuery = it },
                        onCopy = { copyText(ctx, AppLog.exportText()) },
                        onShare = { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, AppLog.exportText()), null)) },
                        onClear = { AppLog.clear(); logTick++ }, onBack = { sub = null })
                }
                else -> when (tab) {
                Tab.Home -> HomeScreen(pending?.let { ctx.getString(R.string.update_banner, it.version) }, onUpdate = { tab = Tab.Settings },
                    resumeLabel = if (resumeStation != null && !ui.active) resumeStation.name(prefs.lang) else null,
                    onResume = { resumeStation?.let(player::playStation) }, onRadio = { sub = Sub.Radio })
                Tab.Settings -> SettingsScreen(prefs, updater, pending, permissions, onLanguageChange, onThemeChange, onOpenLogs = { sub = Sub.Logs })
                Tab.Guide -> GuideScreen()
                Tab.About -> AboutScreen()
                }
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
