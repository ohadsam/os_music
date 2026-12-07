package com.ohadsam.osmusic.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.update.Updater
import com.ohadsam.osmusic.update.UpdateSource
import kotlinx.coroutines.launch

/**
 * Offered by itself when a newer version is found: install now, or "later" (remembered for that version, so it does not nag
 * again until an even newer one appears). Uses the same download, check and install steps as Settings.
 */
@Composable
fun UpdatePrompt(updater: UpdateSource, found: Updater.Check.Available, onLater: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var canInstall by remember { mutableStateOf(updater.canInstall()) }
    AlertDialog(
        onDismissRequest = { if (!busy) onLater() },
        title = { Text(stringResource(R.string.update_prompt_title, found.version)) },
        text = {
            Column {
                Text(stringResource(if (canInstall) R.string.update_prompt_body else R.string.update_allow_hint))
                if (status.isNotEmpty()) Text(status, Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!canInstall) {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")))
                    canInstall = updater.canInstall()
                } else {
                    busy = true; status = ctx.getString(R.string.update_downloading, 0)
                    scope.launch {
                        val err = updater.downloadAndInstall(found,
                            onProgress = { p -> status = ctx.getString(R.string.update_downloading, p) },
                            onVerifying = { status = ctx.getString(R.string.update_verifying) })
                        if (err == null) onDone() else { status = ctx.getString(R.string.update_failed, err); busy = false }
                    }
                }
            }, Modifier.heightIn(min = 48.dp), enabled = !busy) {
                Text(stringResource(if (canInstall) R.string.update_prompt_install else R.string.update_allow))
            }
        },
        dismissButton = { TextButton(onClick = onLater, Modifier.heightIn(min = 48.dp), enabled = !busy) { Text(stringResource(R.string.update_prompt_later)) } },
    )
}
