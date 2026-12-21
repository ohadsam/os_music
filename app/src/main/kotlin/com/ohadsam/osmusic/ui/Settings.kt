package com.ohadsam.osmusic.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.SettingsStore
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.share.ShareText
import com.ohadsam.osmusic.update.UpdateSource
import com.ohadsam.osmusic.update.Updater
import kotlinx.coroutines.launch

/** Settings: language, appearance, playback, permissions, updates (check + install + automatic daily check), share the app. */
@Composable
fun SettingsScreen(prefs: SettingsStore, updater: UpdateSource, pending: Updater.Check.Available?, permissions: List<PermRow>, onLanguage: (String) -> Unit, onTheme: (String) -> Unit, onOpenLogs: () -> Unit, onClearHistory: () -> Unit = {}, onOpenStorage: () -> Unit = {}, onBackup: () -> Unit = {}, onMigrate: () -> Unit = {}, onRestore: () -> Unit = {}, autoBackupLabel: String = "", autoBackupLast: Long = 0, onAutoBackupPick: () -> Unit = {}, onAutoBackupOff: () -> Unit = {}, onRadioInfo: () -> Unit = {}, onGuide: (() -> Unit)? = null, onAbout: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    var theme by remember { mutableStateOf(prefs.theme) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (onGuide != null && onAbout != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { // the "More" tab: Guide and About are one tap away
            OutlinedBtn("❓ " + stringResource(R.string.nav_guide), onGuide, Modifier.weight(1f))
            OutlinedBtn("ℹ️ " + stringResource(R.string.nav_about), onAbout, Modifier.weight(1f))
        }
        SectionCard(stringResource(R.string.settings_language)) {
            ChoiceRow(listOf("he" to stringResource(R.string.lang_he), "en" to stringResource(R.string.lang_en)), prefs.lang, onLanguage)
        }
        SectionCard(stringResource(R.string.settings_theme)) {
            ChoiceRow(listOf("dark" to stringResource(R.string.theme_dark), "light" to stringResource(R.string.theme_light), "system" to stringResource(R.string.theme_system), "time" to stringResource(R.string.theme_time)), theme) { theme = it; onTheme(it) }
            var bd by remember { mutableStateOf(prefs.backdrop) }
            Text(stringResource(R.string.backdrop_title), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf("violet" to stringResource(R.string.bd_violet), "ocean" to stringResource(R.string.bd_ocean), "sunset" to stringResource(R.string.bd_sunset), "forest" to stringResource(R.string.bd_forest)), bd) { bd = it; prefs.backdrop = it }
            var live by remember { mutableStateOf(prefs.liveBackdrop) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.live_glow), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = live, onCheckedChange = { live = it; prefs.liveBackdrop = it })
            }
        }
        SectionCard(stringResource(R.string.settings_playback)) {
            var keepOn by remember { mutableStateOf(prefs.keepScreenOn) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.keep_screen_on), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = keepOn, onCheckedChange = { keepOn = it; prefs.keepScreenOn = it })
            }
            Text(stringResource(R.string.keep_screen_on_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            var fade by remember { mutableStateOf(prefs.fadeSec) }
            Text(stringResource(R.string.fade_title), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf("0" to stringResource(R.string.fade_off)) + listOf(2, 4, 6, 8).map { it.toString() to stringResource(R.string.fade_sec, it) }, fade.toString()) { fade = it.toInt(); prefs.fadeSec = fade }
            var level by remember { mutableStateOf(prefs.leveling) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.level_on), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = level, onCheckedChange = { level = it; prefs.leveling = it })
            }
            Text(stringResource(R.string.level_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard(stringResource(R.string.links_title)) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            Text(stringResource(R.string.links_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedBtn("🔗 " + stringResource(R.string.links_open), {
                val pkg = android.net.Uri.parse("package:" + ctx.packageName)
                val i = if (android.os.Build.VERSION.SDK_INT >= 31) android.content.Intent(android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, pkg) else android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
                runCatching { ctx.startActivity(i) }
            }, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.radio_info_title)) {
            var info by remember { mutableStateOf(prefs.radioInfo) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.radio_info_switch), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = info, onCheckedChange = { info = it; prefs.radioInfo = it; onRadioInfo() })
            }
            Text(stringResource(R.string.radio_info_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard(stringResource(R.string.storage_title)) {
            var wifi by remember { mutableStateOf(prefs.saveWifiOnly) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.storage_wifi), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = wifi, onCheckedChange = { wifi = it; prefs.saveWifiOnly = it })
            }
            Text(stringResource(R.string.storage_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedBtn(stringResource(R.string.storage_open), onOpenStorage, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.migrate_title)) {
            Text(stringResource(R.string.migrate_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("1. " + stringResource(R.string.migrate_step1), style = MaterialTheme.typography.titleSmall)
            OutlinedBtn("📲 " + stringResource(R.string.migrate_send), onMigrate, Modifier.fillMaxWidth())
            Text("2. " + stringResource(R.string.migrate_step2), style = MaterialTheme.typography.titleSmall)
            OutlinedBtn("📥 " + stringResource(R.string.migrate_receive), onRestore, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.auto_backup_title)) {
            Text(stringResource(R.string.auto_backup_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (autoBackupLabel.isNotEmpty()) {
                Text(stringResource(R.string.auto_backup_on, autoBackupLabel), style = MaterialTheme.typography.titleSmall)
                if (autoBackupLast > 0) Text(stringResource(R.string.auto_backup_last, java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(autoBackupLast))), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedBtn(stringResource(R.string.auto_backup_change), onAutoBackupPick, Modifier.fillMaxWidth())
                OutlinedBtn(stringResource(R.string.auto_backup_off), onAutoBackupOff, Modifier.fillMaxWidth())
            } else OutlinedBtn("🗓 " + stringResource(R.string.auto_backup_pick), onAutoBackupPick, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.backup_title)) {
            Text(stringResource(R.string.backup_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedBtn(stringResource(R.string.backup_save), onBackup, Modifier.fillMaxWidth())
            OutlinedBtn(stringResource(R.string.backup_restore), onRestore, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.settings_dancer)) {
            var dancer by remember { mutableStateOf(prefs.dancer) }
            var vis by remember { mutableStateOf(prefs.visualizer) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.visualizer_on), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = vis, onCheckedChange = { vis = it; prefs.visualizer = it })
            }
            ChoiceRow(listOf("auto" to stringResource(R.string.dancer_auto), "off" to stringResource(R.string.dancer_off)), dancer) { dancer = it; prefs.dancer = it }
            ChoiceRow(listOf("beanie" to "Beanie", "noodle" to "Noodle", "pip" to "Pip"), dancer) { dancer = it; prefs.dancer = it }
            ChoiceRow(listOf("boxy" to "Boxy", "mochi" to "Mochi", "cloudy" to "Cloudy"), dancer) { dancer = it; prefs.dancer = it }
            var count by remember { mutableStateOf(prefs.dancerCount) }
            var mix by remember { mutableStateOf(prefs.dancerMix) }
            Text(stringResource(R.string.dancer_count), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf("1" to "1", "2" to "2", "3" to "3"), count.toString()) { count = it.toInt(); prefs.dancerCount = count }
            if (count > 1) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.dancer_mix), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = mix, onCheckedChange = { mix = it; prefs.dancerMix = it })
            }
            var art by remember { mutableStateOf(prefs.songBackground) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.song_bg), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = art, onCheckedChange = { art = it; prefs.songBackground = it })
            }
            var eq by remember { mutableStateOf(prefs.eqMode) }
            Text(stringResource(R.string.eq_title), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf("real" to stringResource(R.string.eq_real), "demo" to stringResource(R.string.eq_demo)), eq) { eq = it; prefs.eqMode = it }
            Text(stringResource(R.string.eq_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            var hol by remember { mutableStateOf(prefs.holidayLook) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.holiday_look), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = hol, onCheckedChange = { hol = it; prefs.holidayLook = it })
            }
            Text(stringResource(R.string.dancer_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard(stringResource(R.string.access_title)) {
            var scale by remember { mutableStateOf(prefs.textScale) }
            Text(stringResource(R.string.access_text_size), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf("1.0" to "A", "1.15" to "A+", "1.3" to "A++", "1.5" to "A+++"), scale.toString()) { scale = it.toFloat(); prefs.textScale = scale }
            var contrast by remember { mutableStateOf(prefs.highContrast) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.access_contrast), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = contrast, onCheckedChange = { contrast = it; prefs.highContrast = it })
            }
        }
        SectionCard(stringResource(R.string.density_title)) {
            var density by remember { mutableStateOf(prefs.density) }
            ChoiceRow(listOf("full" to stringResource(R.string.density_full), "compact" to stringResource(R.string.density_compact)), density) { density = it; prefs.density = it }
            Text(stringResource(R.string.density_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard(stringResource(R.string.ed_fx_settings)) {
            var fxOn by remember { mutableStateOf(prefs.editorEffects) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.ed_fx_settings_on), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = fxOn, onCheckedChange = { fxOn = it; prefs.editorEffects = it })
            }
            Text(stringResource(R.string.ed_fx_settings_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard(stringResource(R.string.easy_title)) {
            var easy by remember { mutableStateOf(prefs.easyMode) }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.easy_on), Modifier.weight(1f).padding(end = 12.dp))
                Switch(checked = easy, onCheckedChange = { easy = it; prefs.easyMode = it })
            }
            Text(stringResource(R.string.easy_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        PermissionsSection(permissions)
        UpdateSection(prefs, updater, pending)
        SectionCard(stringResource(R.string.settings_help)) {
            OutlinedBtn(stringResource(R.string.logs_open), onOpenLogs, Modifier.fillMaxWidth())
            OutlinedBtn(stringResource(R.string.hist_clear_all), onClearHistory, Modifier.fillMaxWidth())
        }
        SectionCard(stringResource(R.string.share_title)) {
            val text = ShareText.appInvite(prefs.lang)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton(stringResource(R.string.share_whatsapp), { shareWhatsApp(ctx, text) }, Modifier.weight(1f))
                BigButton(stringResource(R.string.share_other), { ctx.startActivity(Intent.createChooser(sendIntent(text), null)) }, Modifier.weight(1f))
            }
            OutlinedBtn(stringResource(R.string.share_copy), { copy(ctx, ShareText.STORE_URL) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UpdateSection(prefs: SettingsStore, updater: UpdateSource, pending: Updater.Check.Available?) {
    val scope = rememberCoroutineScope()
    var available by remember { mutableStateOf(pending) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(prefs.autoUpdateCheck) }
    var canInstall by remember { mutableStateOf(updater.canInstall()) }
    val ctx = LocalContext.current
    val checking = stringResource(R.string.update_checking)
    val verifying = stringResource(R.string.update_verifying)
    val installing = stringResource(R.string.update_installing)
    val downloadingFmt = stringResource(R.string.update_downloading, 0)
    val latestFmt = { v: String -> ctx.getString(R.string.update_latest, v) }
    val failedFmt = { m: String -> ctx.getString(R.string.update_failed, m) }

    SectionCard(stringResource(R.string.settings_updates)) {
        if (status.isNotEmpty()) Text(status)
        val a = available
        if (a != null) {
            Text(stringResource(R.string.update_available, a.version), color = MaterialTheme.colorScheme.tertiary)
            if (!canInstall) {
                Text(stringResource(R.string.update_allow_hint), style = MaterialTheme.typography.bodyMedium)
                BigButton(stringResource(R.string.update_allow), {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")))
                }, Modifier.fillMaxWidth())
                OutlinedBtn("✓", { canInstall = updater.canInstall() }, Modifier.fillMaxWidth())
            } else {
                BigButton(stringResource(R.string.update_install), {
                    busy = true; status = downloadingFmt
                    scope.launch {
                        val err = updater.downloadAndInstall(a,
                            onProgress = { p -> status = ctx.getString(R.string.update_downloading, p) },
                            onVerifying = { status = verifying })
                        status = if (err == null) installing else failedFmt(err)
                        busy = false
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy)
            }
        }
        BigButton(stringResource(R.string.update_check), {
            busy = true; status = checking
            scope.launch {
                when (val r = updater.check()) {
                    is Updater.Check.Available -> { available = r; status = ""; canInstall = updater.canInstall() }
                    Updater.Check.UpToDate -> { available = null; status = latestFmt(com.ohadsam.osmusic.BuildConfig.VERSION_NAME) }
                    is Updater.Check.Failed -> status = failedFmt(r.message)
                }
                prefs.lastUpdateCheck = System.currentTimeMillis()
                busy = false
            }
        }, Modifier.fillMaxWidth(), enabled = !busy)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.update_auto), Modifier.weight(1f).padding(end = 12.dp))
            Switch(checked = auto, onCheckedChange = { auto = it; prefs.autoUpdateCheck = it; if (it) com.ohadsam.osmusic.update.UpdateWatch.schedule(ctx) else com.ohadsam.osmusic.update.UpdateWatch.cancel(ctx) })
        }
    }
}

private fun sendIntent(text: String) = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)

fun shareWhatsApp(ctx: Context, text: String) {
    val i = sendIntent(text).setPackage("com.whatsapp")
    try { ctx.startActivity(i) } catch (_: Exception) { ctx.startActivity(Intent.createChooser(sendIntent(text), null)) } // WhatsApp missing -> the system sheet
}

private fun copy(ctx: Context, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("SoundLikeIt", text))
    Toast.makeText(ctx, R.string.share_copied, Toast.LENGTH_SHORT).show()
}
