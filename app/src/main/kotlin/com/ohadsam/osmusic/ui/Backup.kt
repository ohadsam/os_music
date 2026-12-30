package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.backup.BackupSummary

/** "Replace what is on this phone with the backup?" with the counts, so the person knows what they are choosing. */
@Composable
fun RestoreDialog(s: BackupSummary, date: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.restore_title)) },
        text = {
            Column {
                Text(stringResource(R.string.restore_body, date, s.songs, s.playlists, s.schedules))
                Text(stringResource(R.string.restore_warn), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.restore_go)) } },
        dismissButton = { TextButton(onClick = onCancel, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.dialog_cancel)) } },
    )
}
