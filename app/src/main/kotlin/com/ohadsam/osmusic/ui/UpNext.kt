package com.ohadsam.osmusic.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.queue.QueueRules
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.player.PlayerController.QueueItem

/** What the "Up next" block of the player needs; every action is one tap on the row itself. */
class UpNextActions(
    val jump: (Int) -> Unit = {}, val move: (Int, Int) -> Unit = { _, _ -> }, val remove: (Int) -> Unit = {}, val reroll: (Int) -> Unit = {},
    val autoNext: Boolean = false, val onAutoNext: (Boolean) -> Unit = {},
    val addSuggestion: (Track) -> Unit = {}, val addAllSuggestions: () -> Unit = {}, val refreshSuggestions: () -> Unit = {},
    val save: () -> Unit = {}, val addNew: () -> Unit = {}, val pickList: () -> Unit = {},
    val search: () -> Unit = {}, val clearAll: () -> Unit = {}, val clearFrom: (Int) -> Unit = {},
)

private const val SHOWN = 6

/** A small picture of a YouTube song (nothing for phone files), 48 dp square. */
@Composable
private fun Thumb(mediaId: String) {
    val id = mediaId.removePrefix("yt:").takeIf { mediaId.startsWith("yt:") }
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
        if (id != null) coil.compose.AsyncImage("https://i.ytimg.com/vi/$id/default.jpg", null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Text("🎵")
    }
}

/**
 * Under the player controls, like YouTube's own mixes: the songs that come next as a plain list (tap = jump, 🎲 = another song instead, ✕ = take out, ☰ = drag to reorder),
 * the switch that keeps the music going by itself, one-tap saving of what played into a playlist, and the suggested songs with a tap to add each.
 * [queue] is the whole play queue (the current song is marked); [listName] is the playlist that already received this session's songs, if any.
 */
@Composable
fun UpNextPanel(queue: List<QueueItem>, suggestions: List<Track>, loading: Boolean, playedCount: Int, listName: String?, a: UpNextActions) {
    val cur = queue.indexOfFirst { it.current }
    val upcoming = if (cur < 0) emptyList() else queue.drop(cur + 1)
    var all by rememberSaveable { mutableStateOf(false) }
    val shown = if (all) upcoming else upcoming.take(SHOWN)
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        var confirmClear by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.up_next) + if (upcoming.isNotEmpty()) " (${upcoming.size})" else "", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (upcoming.isNotEmpty()) TextButton(onClick = { confirmClear = true }, Modifier.heightIn(min = 48.dp)) { Text("🗑 " + stringResource(R.string.upn_clear_all)) }
        }
        if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text(stringResource(R.string.upn_clear_title)) }, text = { Text(stringResource(R.string.upn_clear_body, upcoming.size)) },
            confirmButton = { TextButton({ confirmClear = false; a.clearAll() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.upn_clear_yes)) } }, dismissButton = { TextButton({ confirmClear = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.upn_clear_no)) } })
        // Search without leaving the player: a big box that opens the search; each result has an "Add to queue" button.
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = a.search).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🔍"); Text(stringResource(R.string.upn_search), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AutoNextChip(a.autoNext, a.onAutoNext)
        if (a.autoNext) Text(stringResource(R.string.upn_auto_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (shown.isEmpty()) Text(stringResource(R.string.upn_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        shown.forEachIndexed { pos, q -> key(q.index) { UpNextRow(q, pos, shown.size, a) } }
        if (upcoming.size > SHOWN) OutlinedBtn(stringResource(if (all) R.string.upn_less else R.string.upn_all, upcoming.size), { all = !all }, Modifier.fillMaxWidth())
        if (playedCount > 0 || listName != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (listName == null) BigButton("💾 " + stringResource(R.string.upn_save, playedCount), a.save, Modifier.weight(1f))
            else BigButton("➕ " + stringResource(R.string.upn_add_new, listName), a.addNew, Modifier.weight(1f))
            OutlinedBtn("📋 " + stringResource(R.string.upn_pick), a.pickList, Modifier.weight(1f))
        }
        if (suggestions.isNotEmpty() || loading) {
            Text(stringResource(R.string.upn_sug_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            if (suggestions.isEmpty()) Text(stringResource(R.string.upn_sug_loading), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            suggestions.forEach { t -> key(t.id) { SuggestionRow(t, a.addSuggestion) } }
            if (suggestions.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("➕ " + stringResource(R.string.upn_sug_all), a.addAllSuggestions, Modifier.weight(1f))
                OutlinedBtn("🔄 " + stringResource(R.string.upn_sug_refresh), a.refreshSuggestions, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun UpNextRow(q: QueueItem, pos: Int, count: Int, a: UpNextActions) {
    var dy by remember(q.index) { mutableFloatStateOf(0f) }; var rowPx by remember { mutableFloatStateOf(1f) }
    val drag = stringResource(R.string.queue_drag); val up = stringResource(R.string.queue_up); val down = stringResource(R.string.queue_down)
    val remove = stringResource(R.string.queue_remove); val more = stringResource(R.string.cd_more_options); var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)).onSizeChanged { rowPx = it.height.toFloat() }
        .graphicsLayer { translationY = dy; shadowElevation = if (dy != 0f) 16f else 0f }
        .semantics { customActions = listOfNotNull(if (pos > 0) CustomAccessibilityAction(up) { a.move(q.index, -1); true } else null, if (pos < count - 1) CustomAccessibilityAction(down) { a.move(q.index, 1); true } else null) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(40.dp).pointerInput(q.index, pos, count) {
            detectDragGestures(onDragCancel = { dy = 0f }, onDragEnd = { val d = QueueRules.dragDelta(dy, rowPx, pos, count); dy = 0f; if (d != 0) a.move(q.index, d) }) { change, amount -> change.consume(); dy += amount.y }
        }.semantics { contentDescription = drag }, contentAlignment = Alignment.Center) { Text("☰", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(Modifier.weight(1f).heightIn(min = 56.dp).clickable(role = androidx.compose.ui.semantics.Role.Button) { a.jump(q.index) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Thumb(q.mediaId)
            Column(Modifier.weight(1f)) {
                Text(q.title.ifEmpty { "-" }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (q.artist.isNotBlank()) Text(q.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box {
            IconButton({ menu = true }, Modifier.size(48.dp).semantics { contentDescription = more }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
            DropdownMenu(menu, { menu = false }) {
                if (pos > 0) DropdownMenuItem({ Text("⏫ " + stringResource(R.string.upn_to_top)) }, { menu = false; a.move(q.index, -pos) }, Modifier.heightIn(min = 48.dp))
                DropdownMenuItem({ Text("🎲 " + stringResource(R.string.upn_reroll)) }, { menu = false; a.reroll(q.index) }, Modifier.heightIn(min = 48.dp))
                DropdownMenuItem({ Text("✂ " + stringResource(R.string.upn_clear_from)) }, { menu = false; a.clearFrom(q.index) }, Modifier.heightIn(min = 48.dp))
            }
        }
        IconButton({ a.remove(q.index) }, Modifier.size(48.dp).semantics { contentDescription = remove }) { Text("✕", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun SuggestionRow(t: Track, onAdd: (Track) -> Unit) {
    val add = stringResource(R.string.upn_sug_add)
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp)), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Thumb("yt:" + t.id)
        Column(Modifier.weight(1f)) {
            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (t.artist.isNotBlank()) Text(t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FilledTonalButton({ onAdd(t) }, Modifier.heightIn(min = 48.dp).semantics { contentDescription = add }, shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(horizontal = 12.dp)) { Text("➕ " + stringResource(R.string.upn_add_btn), maxLines = 1) }
    }
}
