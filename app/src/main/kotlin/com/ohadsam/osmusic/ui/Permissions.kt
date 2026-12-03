package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.perm.PermState

/** One permission row: what it is for (in plain words), its state, and the button that fixes it. The action is a lambda so tests pass a no-op. */
data class PermRow(val title: Int, val why: Int, val state: PermState, val action: () -> Unit)

@Composable
fun PermissionsSection(rows: List<PermRow>) {
    SectionCard(stringResource(R.string.settings_permissions)) {
        rows.forEach { r ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(r.title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    val (label, color) = when (r.state) {
                        PermState.GRANTED -> stringResource(R.string.perm_on) to MaterialTheme.colorScheme.tertiary
                        PermState.ASK -> stringResource(R.string.perm_off) to MaterialTheme.colorScheme.secondary
                        PermState.BLOCKED -> stringResource(R.string.perm_blocked) to MaterialTheme.colorScheme.error
                        PermState.UNSUPPORTED -> stringResource(R.string.perm_na) to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(label, color = color)
                }
                Text(stringResource(r.why), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (r.state == PermState.ASK || r.state == PermState.BLOCKED)
                    OutlinedBtn(stringResource(if (r.state == PermState.ASK) R.string.perm_allow else R.string.perm_open_settings), r.action, Modifier.fillMaxWidth())
            }
        }
    }
}
