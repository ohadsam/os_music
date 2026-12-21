package com.ohadsam.osmusic

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.ohadsam.osmusic.core.perm.PermMath
import com.ohadsam.osmusic.core.perm.PermState
import com.ohadsam.osmusic.library.DeviceImport
import com.ohadsam.osmusic.library.LibraryStore
import com.ohadsam.osmusic.log.AppLog
import com.ohadsam.osmusic.player.PlayerController
import com.ohadsam.osmusic.radio.RadioStations
import com.ohadsam.osmusic.ui.AppRoot
import com.ohadsam.osmusic.ui.OsMusicTheme
import com.ohadsam.osmusic.ui.PermRow

/** The single activity. Language is applied in attachBaseContext; screens switch inside [AppRoot]. Owns the permission requests so screens stay plain. */
class MainActivity : ComponentActivity() {
    private lateinit var prefs: Prefs
    private var player: PlayerController? = null
    private val resumeTick = mutableIntStateOf(0)
    /** Text another app shared to us (a YouTube link or a shared playlist); the screen takes it and clears it. */
    private var incoming by mutableStateOf<String?>(null)
    private var importFile by mutableStateOf<Pair<String, String>?>(null)
    /**
     * What an incoming intent asks for, as one short text the app understands: shared text, a spoken "play ..." request ("osm:voice:..."), or a home-screen shortcut ("osm:go:..."; only the four known places).
     * Nothing from outside is run: it is only matched against the library or put in the search box.
     */
    private fun sharedText(i: Intent?): String? {
        val intent = i ?: return null
        return when (intent.action) {
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)?.take(60_000) ?: streamOf(intent)?.let { readOsmList(it) }
            Intent.ACTION_VIEW -> intent.data?.let { d -> if (d.scheme == "https" || d.scheme == "http") d.toString().take(2_000).takeIf { com.ohadsam.osmusic.core.youtube.YouTubeLink.videoId(it) != null } else readOsmList(d) } // a tapped YouTube / YouTube Music / YouTube Kids link, or a received .osmlist file
            "android.media.action.MEDIA_PLAY_FROM_SEARCH" -> "osm:voice:" + intent.getStringExtra("query").orEmpty().trim().take(200)
            "com.ohadsam.osmusic.SHORTCUT" -> intent.getStringExtra("to")?.takeIf { it in setOf("radio", "stats", "driving", "kids", "playlists") }?.let { "osm:go:$it" }
            else -> null
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); incoming = sharedText(intent); backupFromIntent(intent) }

    private lateinit var library: LibraryStore
    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        Thread {
            val tracks = DeviceImport.read(this, uris)
            runOnUiThread {
                val before = library.lib.songs.size
                library.update { l -> tracks.fold(l) { acc, t -> acc.add(t, System.currentTimeMillis()) } }
                val added = library.lib.songs.size - before
                Toast.makeText(this, if (added > 0) getString(R.string.import_done, added) else getString(R.string.import_none), Toast.LENGTH_LONG).show()
                AppLog.i("library", "import: picked ${uris.size}, readable ${tracks.size}, new $added")
            }
        }.start()
    }

    private var pendingRestore by mutableStateOf<com.ohadsam.osmusic.core.backup.BackupData?>(null)
    private val backupSaver = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) android.widget.Toast.makeText(this, if (com.ohadsam.osmusic.backup.BackupIo.write(this, uri, library)) R.string.backup_saved else R.string.backup_failed, android.widget.Toast.LENGTH_LONG).show()
    }
    /** The weekly automatic backup: the person picks one folder once (access to that folder only), the first copy is written at once and then every week. */
    private var autoBackupTick by mutableIntStateOf(0)
    private val backupFolderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            prefs.autoBackupUri = uri.toString()
            com.ohadsam.osmusic.backup.AutoBackupRunner.schedule(this)
            Thread { val ok = com.ohadsam.osmusic.backup.AutoBackupRunner.runNow(this); runOnUiThread { autoBackupTick++; android.widget.Toast.makeText(this, if (ok) R.string.auto_backup_done else R.string.backup_failed, android.widget.Toast.LENGTH_LONG).show() } }.start()
        }
    }
    private val backupPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { val d = com.ohadsam.osmusic.backup.BackupIo.read(this, uri); if (d == null) android.widget.Toast.makeText(this, R.string.restore_bad, android.widget.Toast.LENGTH_LONG).show() else pendingRestore = d }
    }
    /** "Send to my new phone": the backup goes to the system share sheet, where the person picks Bluetooth, Quick Share, WhatsApp, Drive... Nothing is sent without that tap. */
    private fun migrateSend() {
        val f = com.ohadsam.osmusic.backup.BackupIo.exportForSharing(this, library)
        if (f == null) { android.widget.Toast.makeText(this, R.string.backup_failed, android.widget.Toast.LENGTH_LONG).show(); return }
        val uri = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", f)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_SUBJECT, getString(R.string.migrate_subject)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, getString(R.string.migrate_send)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** A backup file that arrived through the share sheet (the old phone's "Send to my new phone"): read it and ask before restoring. */
    private fun streamOf(i: Intent): Uri? = if (android.os.Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) else @Suppress("DEPRECATION") i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)

    /** The text of a received `.osmlist` file (a song or playlist from another phone), only if it really is one; capped, never run. */
    private fun readOsmList(uri: Uri): String? = runCatching {
        contentResolver.openInputStream(uri)?.use { s -> String(java.io.ByteArrayOutputStream().also { out -> val buf = ByteArray(8192); var left = 200_000; while (left > 0) { val n = s.read(buf, 0, minOf(buf.size, left)); if (n < 0) break; out.write(buf, 0, n); left -= n } }.toByteArray(), Charsets.UTF_8) }
    }.getOrNull()?.takeIf { com.ohadsam.osmusic.core.playlist.PlaylistShare.HEAD in it }

    /** "Receive from another phone": the person picks a received `.osmlist` file (Bluetooth / Quick Share save it in Downloads). */
    private val receivePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val t = readOsmList(uri)
        if (t == null) android.widget.Toast.makeText(this, R.string.nearby_bad, android.widget.Toast.LENGTH_LONG).show() else incoming = t
    }

    /** "Import a playlist": a Spotify export (JSON / CSV) or a text file; handed to the import screen as (name, text). */
    private val importPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val name = runCatching { contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } }.getOrNull().orEmpty()
        val text = runCatching { contentResolver.openInputStream(uri)?.use { s -> String(s.readBytes().let { b -> if (b.size > 3_000_000) b.copyOf(3_000_000) else b }, Charsets.UTF_8) } }.getOrNull()
        if (text == null) android.widget.Toast.makeText(this, R.string.imp_read_fail, android.widget.Toast.LENGTH_LONG).show() else importFile = name to text
    }

    private fun backupFromIntent(i: Intent?) {
        if (i?.action != Intent.ACTION_SEND) return
        val uri = streamOf(i) ?: return
        if (i.getStringExtra(Intent.EXTRA_TEXT) != null || readOsmList(uri) != null) return // a song or playlist from another phone, handled as text
        val d = com.ohadsam.osmusic.backup.BackupIo.read(this, uri)
        if (d == null) android.widget.Toast.makeText(this, R.string.restore_bad, android.widget.Toast.LENGTH_LONG).show() else pendingRestore = d
    }
    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { resumeTick.intValue++ }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(LocaleHelper.wrap(newBase))

    /** The system hands the activity its own configuration (with the phone's language) at times; our language always wins over it, so Hebrew stays Hebrew in the strings too. */
    override fun applyOverrideConfiguration(overrideConfiguration: android.content.res.Configuration?) {
        if (overrideConfiguration != null) runCatching { LocaleHelper.apply(overrideConfiguration, LocaleHelper.locale(baseContext)) }
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs(this).autoUpdateCheck) runCatching { com.ohadsam.osmusic.update.UpdateWatch.schedule(this) } // the background update check (Robolectric tests have no WorkManager)
        prefs = Prefs(this)
        if (prefs.autoBackupUri.isNotEmpty() && com.ohadsam.osmusic.core.backup.AutoBackup.due(prefs.lastAutoBackup, System.currentTimeMillis())) Thread { com.ohadsam.osmusic.backup.AutoBackupRunner.runNow(this) }.start() // catch up when the weekly job was late
        val stations = RadioStations.load(this)
        library = LibraryStore(this)
        val controller = PlayerController(this, prefs, stations).also { player = it }
        incoming = sharedText(intent); backupFromIntent(intent)
        setContent {
            var theme by remember { mutableStateOf(prefs.theme) }
            val tint = remember(resumeTick.intValue, theme, com.ohadsam.osmusic.ui.LiveLook.holidays) { if (com.ohadsam.osmusic.ui.LiveLook.holidays) com.ohadsam.osmusic.core.calendar.Holidays.current(java.time.LocalDateTime.now())?.let { androidx.compose.ui.graphics.Color(it.color1) } else null }
            OsMusicTheme(theme) { com.ohadsam.osmusic.ui.AppBackdrop(tint) {
                AppRoot(
                    prefs = prefs, library = library, player = controller, stations = stations, onPickFiles = { filePicker.launch(arrayOf("audio/*")) },
                    permissions = permissionRows(resumeTick.intValue),
                    onThemeChange = { theme = it; prefs.theme = it },
                    onLanguageChange = { prefs.lang = it; recreate() },
                    onBackup = { backupSaver.launch(com.ohadsam.osmusic.backup.BackupIo.suggestedName()) }, onRestore = { backupPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }, onMigrate = { migrateSend() },
                    autoBackupLabel = autoBackupTick.let { prefs.autoBackupUri.takeIf { u -> u.isNotEmpty() }?.let { u -> com.ohadsam.osmusic.backup.AutoBackupRunner.folderLabel(u) }.orEmpty() }, autoBackupLast = autoBackupTick.let { prefs.lastAutoBackup },
                    onAutoBackupPick = { backupFolderPicker.launch(null) }, onAutoBackupOff = { prefs.autoBackupUri = ""; com.ohadsam.osmusic.backup.AutoBackupRunner.cancel(this); autoBackupTick++ },
                    incoming = incoming, onIncomingHandled = { incoming = null }, onReceive = { receivePicker.launch(arrayOf("*/*")) }, importFile = importFile, onImportHandled = { importFile = null }, onImportPick = { importPicker.launch(arrayOf("*/*")) },
                )
                com.ohadsam.osmusic.ui.LogoSplash()
                pendingRestore?.let { d ->
                    com.ohadsam.osmusic.ui.RestoreDialog(com.ohadsam.osmusic.core.backup.BackupCodec.summary(d), java.text.DateFormat.getDateInstance().format(java.util.Date(d.createdAt)),
                        onConfirm = { pendingRestore = null; val ok = com.ohadsam.osmusic.backup.BackupIo.apply(this, d, library); android.widget.Toast.makeText(this, if (ok) R.string.restore_done else R.string.backup_failed, android.widget.Toast.LENGTH_LONG).show(); if (ok) recreate() },
                        onCancel = { pendingRestore = null })
                }
            } }
        }
    }

    /** Coming back from a system settings screen re-reads every permission. */
    override fun onResume() { super.onResume(); resumeTick.intValue++ }

    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }

    private fun permissionRows(@Suppress("UNUSED_PARAMETER") tick: Int): List<PermRow> {
        val notifSupported = Build.VERSION.SDK_INT >= 33
        val notifGranted = !notifSupported || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val notifCanAsk = !prefs.askedNotifications || (notifSupported && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        val notif = PermMath.state(notifSupported, notifGranted, notifCanAsk, prefs.askedNotifications)

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batt = if (pm.isIgnoringBatteryOptimizations(packageName)) PermState.GRANTED else PermState.ASK
        val install = if (packageManager.canRequestPackageInstalls()) PermState.GRANTED else PermState.ASK

        val mic = if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) PermState.GRANTED else PermState.ASK
        return listOf(
            PermRow(R.string.perm_notifications, R.string.perm_notifications_why, notif) {
                if (notif == PermState.ASK) { prefs.askedNotifications = true; notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            },
            PermRow(R.string.perm_battery, R.string.perm_battery_why, batt) { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
            PermRow(R.string.perm_mic, R.string.perm_mic_why, mic) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) },
            PermRow(R.string.perm_install, R.string.perm_install_why, install) {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            },
        )
    }
}
