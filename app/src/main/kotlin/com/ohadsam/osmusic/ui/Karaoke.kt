package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** "Making a karaoke version of ...": a progress bar and Cancel. It cannot be dismissed by tapping outside (it would hide work that is still running). */
@Composable
fun KaraokeProgressDialog(songTitle: String, percent: Int, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.karaoke_making), maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(songTitle, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                LinearProgressIndicator(progress = { percent.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth())
                Text(stringResource(R.string.karaoke_percent, percent.coerceIn(0, 100)), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.karaoke_wait), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onCancel, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.karaoke_cancel)) } },
    )
}
