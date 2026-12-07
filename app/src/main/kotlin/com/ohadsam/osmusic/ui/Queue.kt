package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** The play queue: tap a song to jump to it, nudge it up or down, or take it out (the playing one stays). Up / down buttons rather than dragging, so it works with TalkBack and big fingers. */
@Composable
fun QueueDialog(actions: PlayerActions, onClose: () -> Unit) {
    var tick by remember { mutableIntStateOf(0) }
    val items = remember(tick) { actions.queue() }
    var saveAs by remember { mutableStateOf(false) }
    val up = stringResource(R.string.queue_up); val down = stringResource(R.string.queue_down); val remove = stringResource(R.string.queue_remove)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.queue_title)) },
        text = { Column {
            val suggested = remember { com.ohadsam.osmusic.core.queue.ContextQueue.suggest(java.time.LocalDateTime.now()) }
            Text(stringResource(R.string.queue_fill), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(com.ohadsam.osmusic.core.queue.ContextQueue.Kind.SLEEP to "😴 " + stringResource(R.string.queue_fill_sleep), com.ohadsam.osmusic.core.queue.ContextQueue.Kind.DRIVING to "🚗 " + stringResource(R.string.queue_fill_driving), com.ohadsam.osmusic.core.queue.ContextQueue.Kind.SHABBAT to "🕯 " + stringResource(R.string.queue_fill_shabbat)).forEach { (k, label) ->
                    AppChip(suggested == k, { actions.queueFill(k.name); tick++ }, { Text(label, maxLines = 1) })
                }
            }
            OutlinedBtn("💾 " + stringResource(R.string.queue_save), { saveAs = true }, Modifier.fillMaxWidth())
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(items, key = { it.index }) { q ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton({ actions.queueJump(q.index); tick++ }, Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text((if (q.current) "▶ " else "") + q.title.ifEmpty { "-" }, maxLines = 2, fontWeight = if (q.current) FontWeight.Bold else FontWeight.Normal)
                        }
                        TextButton({ actions.queueMove(q.index, -1); tick++ }, Modifier.size(48.dp).semantics { contentDescription = up }, contentPadding = PaddingValues(0.dp)) { Text("▲") }
                        TextButton({ actions.queueMove(q.index, 1); tick++ }, Modifier.size(48.dp).semantics { contentDescription = down }, contentPadding = PaddingValues(0.dp)) { Text("▼") }
                        TextButton({ actions.queueRemove(q.index); tick++ }, Modifier.size(48.dp).semantics { contentDescription = remove }, enabled = !q.current && items.size > 1, contentPadding = PaddingValues(0.dp)) { Text("✕") }
                    }
                }
            }
        } },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
    )
    if (saveAs) NameDialog(stringResource(R.string.queue_save), stringResource(R.string.pl_new_name_hint), stringResource(R.string.queue_save_name), stringResource(R.string.pl_create), { n -> saveAs = false; actions.queueSave(n) }) { saveAs = false }
}
