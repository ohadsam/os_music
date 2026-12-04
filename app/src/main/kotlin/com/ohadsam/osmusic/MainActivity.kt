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

    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { resumeTick.intValue++ }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(LocaleHelper.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val stations = RadioStations.load(this)
        library = LibraryStore(this)
        val controller = PlayerController(this, prefs, stations).also { player = it }
        setContent {
            var theme by remember { mutableStateOf(prefs.theme) }
            OsMusicTheme(theme) { com.ohadsam.osmusic.ui.AppBackdrop {
                AppRoot(
                    prefs = prefs, library = library, player = controller, stations = stations, onPickFiles = { filePicker.launch(arrayOf("audio/*")) },
                    permissions = permissionRows(resumeTick.intValue),
                    onThemeChange = { theme = it; prefs.theme = it },
                    onLanguageChange = { prefs.lang = it; recreate() },
                )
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

        return listOf(
            PermRow(R.string.perm_notifications, R.string.perm_notifications_why, notif) {
                if (notif == PermState.ASK) { prefs.askedNotifications = true; notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            },
            PermRow(R.string.perm_battery, R.string.perm_battery_why, batt) { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
            PermRow(R.string.perm_install, R.string.perm_install_why, install) {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            },
        )
    }
}
