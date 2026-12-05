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
    val up = stringResource(R.string.queue_up); val down = stringResource(R.string.queue_down); val remove = stringResource(R.string.queue_remove)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.queue_title)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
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
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
    )
}
