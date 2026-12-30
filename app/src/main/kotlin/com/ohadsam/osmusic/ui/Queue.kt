package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** The play queue: tap a song to jump to it, nudge it up or down, or take it out (the playing one stays). Up / down buttons rather than dragging, so it works with TalkBack and big fingers. */
@Composable
fun QueueDialog(actions: PlayerActions, onClose: () -> Unit, fillOnly: Boolean = false) { // fillOnly: the song player lists the queue inline, so here only the "songs that fit" quick fill remains
    var tick by remember { mutableIntStateOf(0) }
    val items = remember(tick) { actions.queue() }
    var saveAs by remember { mutableStateOf(false) }
    val up = stringResource(R.string.queue_up); val down = stringResource(R.string.queue_down); val remove = stringResource(R.string.queue_remove); val dragCd = stringResource(R.string.queue_drag)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(if (fillOnly) R.string.queue_fill_btn else R.string.queue_title)) },
        text = { Column {
            val suggested = remember { com.ohadsam.osmusic.core.queue.ContextQueue.suggest(java.time.LocalDateTime.now()) }
            Text(stringResource(R.string.queue_fill), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(com.ohadsam.osmusic.core.queue.ContextQueue.Kind.SLEEP to "😴 " + stringResource(R.string.queue_fill_sleep), com.ohadsam.osmusic.core.queue.ContextQueue.Kind.DRIVING to "🚗 " + stringResource(R.string.queue_fill_driving), com.ohadsam.osmusic.core.queue.ContextQueue.Kind.SHABBAT to "🕯 " + stringResource(R.string.queue_fill_shabbat)).forEach { (k, label) ->
                    AppChip(suggested == k, { actions.queueFill(k.name); tick++ }, { Text(label, maxLines = 1) })
                }
            }
            if (!fillOnly) OutlinedBtn("🔎 " + stringResource(R.string.queue_add_songs), { onClose(); actions.addSongs() }, Modifier.fillMaxWidth())
            if (!fillOnly) OutlinedBtn("💾 " + stringResource(R.string.queue_save), { saveAs = true }, Modifier.fillMaxWidth())
            if (!fillOnly) LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(items, key = { it.index }) { q ->
                    var dy by remember(q.index) { mutableFloatStateOf(0f) }; var rowPx by remember { mutableFloatStateOf(1f) }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).onSizeChanged { rowPx = it.height.toFloat() }.graphicsLayer { translationY = dy; shadowElevation = if (dy != 0f) 16f else 0f }
                        .semantics { customActions = listOf( // TalkBack: move without dragging
                            CustomAccessibilityAction(up) { actions.queueMove(q.index, -1); tick++; true }, CustomAccessibilityAction(down) { actions.queueMove(q.index, 1); tick++; true }) },
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).pointerInput(q.index, items.size) {
                            detectDragGestures(onDragCancel = { dy = 0f }, onDragEnd = {
                                val d = com.ohadsam.osmusic.core.queue.QueueRules.dragDelta(dy, rowPx, q.index, items.size); dy = 0f
                                if (d != 0) { actions.queueMove(q.index, d); tick++ }
                            }) { change, drag -> change.consume(); dy += drag.y }
                        }.semantics { contentDescription = dragCd }, contentAlignment = Alignment.Center) { Text("☰") }
                        TextButton({ actions.queueJump(q.index); tick++ }, Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text((if (q.current) "▶ " else "") + q.title.ifEmpty { "-" }, maxLines = 2, fontWeight = if (q.current) FontWeight.Bold else FontWeight.Normal)
                        }
                        TextButton({ actions.queueRemove(q.index); tick++ }, Modifier.size(48.dp).semantics { contentDescription = remove }, enabled = !q.current && items.size > 1, contentPadding = PaddingValues(0.dp)) { Text("✕") }
                    }
                }
            }
        } },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.whatsnew_ok)) } },
    )
    if (saveAs) NameDialog(stringResource(R.string.queue_save), stringResource(R.string.pl_new_name_hint), stringResource(R.string.queue_save_name), stringResource(R.string.pl_create), { n -> saveAs = false; actions.queueSave(n) }) { saveAs = false }
}


/** "Keep the music going": your playlists (and this time of day's mix) that fit the song playing now; one tap puts all its songs after the current one in the queue. */
@Composable
fun NextListsRow(picks: List<com.ohadsam.osmusic.core.queue.NextLists.Pick>, onAdd: (com.ohadsam.osmusic.core.queue.NextLists.Pick) -> Unit) {
    if (picks.isEmpty()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.next_title), style = MaterialTheme.typography.titleMedium)
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(picks.size) { i ->
                val p = picks[i]
                Card(Modifier.widthIn(min = 150.dp, max = 220.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { onAdd(p) }, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text((if (p.mix) "✨ " else "🎵 ") + p.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(stringResource(R.string.next_count, p.songIds.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("➕ " + stringResource(R.string.next_add), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}
