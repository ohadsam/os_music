package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.playlist.Playlist
import com.ohadsam.osmusic.core.suggest.FeedCard
import com.ohadsam.osmusic.core.suggest.FeedKind
import com.ohadsam.osmusic.core.youtube.Track

/**
 * The Suggestions menu: cards of new songs and automatic playlists. A card loads its songs from YouTube when it first shows (the answers are kept
 * while the screen is open); each can be played, added to an existing playlist or saved as a new one. The refresh button asks for different cards.
 */
@Composable
fun SuggestFeedScreen(
    cards: List<FeedCard>, hebrew: Boolean, lists: List<Playlist>, onRefresh: () -> Unit,
    onPlay: (List<Track>) -> Unit, onAddTo: (String, List<Track>) -> Unit, onMake: (String, List<Track>) -> Unit, onBack: () -> Unit,
    find: suspend (List<String>, Int) -> List<Track>? = { q, n -> smartFind(q, n) },
    onPlayFrom: (List<Track>, Int) -> Unit = { l, _ -> onPlay(l) },
    onDismiss: (FeedCard) -> Unit = {}, onSavedCard: (FeedCard) -> Unit = {}, onReviewed: (FeedCard, List<Track>, List<Track>) -> Unit = { _, _, _ -> }, onMixLink: (String) -> Unit = {}, clip: String? = null,
) {
    val loaded = remember(cards) { mutableStateMapOf<String, List<Track>?>() } // null value = the search failed
    var addFor by remember { mutableStateOf<List<Track>?>(null) }
    var nameFor by remember { mutableStateOf<Triple<FeedCard, String, List<Track>>?>(null) }
    var addCard by remember { mutableStateOf<FeedCard?>(null) }
    var review by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var round by remember { mutableIntStateOf(0) }
    var loadingMore by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val open = cards.firstOrNull { it.id == review }
    if (open != null) FeedReview(open, loaded[open.id].orEmpty(), picked, { picked = it }, loadingMore, hebrew, lists,
        onBack = { review = null }, onPlayFrom = onPlayFrom, onAdd = { addFor = it; addCard = open; onReviewed(open, it, loaded[open.id].orEmpty().filter { t -> it.none { k -> k.id == t.id } }) },
        onSave = { nameFor = Triple(open, open.title(hebrew), it); onReviewed(open, it, loaded[open.id].orEmpty().filter { t -> it.none { k -> k.id == t.id } }) },
        onMore = {
            if (!loadingMore) { loadingMore = true; round++
                scope.launch {
                    val r = find(open.moreQueries(hebrew, round), 30); loadingMore = false
                    if (r != null) { val have = loaded[open.id].orEmpty(); val ids = have.map { it.id }.toSet(); val fresh = r.filter { it.id !in ids }.take(20); loaded[open.id] = have + fresh; picked = picked + fresh.map { it.id } }
                }
            }
        })
    else Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { BackPill(onBack); Text(stringResource(R.string.feed_title), style = MaterialTheme.typography.headlineSmall) }
        Text(stringResource(R.string.feed_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        BigButton("🔄 " + stringResource(R.string.feed_refresh), onRefresh, Modifier.fillMaxWidth())
        MixLinkBox(clip, onMixLink)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(cards, key = { it.id }) { c ->
                LaunchedEffect(c.id) { if (!loaded.containsKey(c.id)) loaded[c.id] = find(c.queries, 20) }
                val songs = loaded[c.id]; val busy = !loaded.containsKey(c.id)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(if (c.kind == FeedKind.PLAYLIST) R.string.feed_kind_list else R.string.feed_kind_songs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.title(hebrew), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = { onDismiss(c) }, Modifier.heightIn(min = 48.dp)) { Text("✕ " + stringResource(R.string.feed_not_for_me)) }
                        }
                        when {
                            busy -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp); Text(stringResource(R.string.yt_searching)) }
                            songs == null -> Text(stringResource(R.string.yt_failed), color = MaterialTheme.colorScheme.error)
                            songs.isEmpty() -> Text(stringResource(R.string.smart_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> {
                                songs.take(3).forEach { Text("• " + it.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Text(stringResource(R.string.pl_count, songs.size, songs.sumOf { it.durationSec }.div(60).toInt()), style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BigButton("▶ " + stringResource(R.string.menu_play), { onPlay(songs) }, Modifier.weight(1f))
                                    OutlinedBtn("🔀 " + stringResource(R.string.pl_shuffle), { onPlay(songs.shuffled()) }, Modifier.weight(1f))
                                }
                                OutlinedBtn("👁 " + stringResource(R.string.feed_view), { review = c.id; picked = songs.map { it.id }.toSet(); round = 0 }, Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedBtn(stringResource(R.string.feed_add), { addFor = songs; addCard = c }, Modifier.weight(1f))
                                    OutlinedBtn(stringResource(R.string.feed_save), { nameFor = Triple(c, c.title(hebrew), songs) }, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    addFor?.let { list -> PickPlaylistDialog(lists, null, { id -> addFor = null; addCard?.let(onSavedCard); onAddTo(id, list) }, { n -> addFor = null; addCard?.let(onSavedCard); onMake(n, list) }) { addFor = null } }
    nameFor?.let { (card, n, list) -> NameDialog(stringResource(R.string.smart_name_title), stringResource(R.string.pl_new_name_hint), n.take(40), stringResource(R.string.pl_create), { name -> nameFor = null; onSavedCard(card); onMake(name, list) }) { nameFor = null } }
}

/** Looking inside a suggestion before using it: every song with a tick box (all ticked at first), play from any row, select all / none, and "more songs in the same style". */
@Composable
private fun FeedReview(
    card: FeedCard, songs: List<Track>, picked: Set<String>, onPicked: (Set<String>) -> Unit, loadingMore: Boolean, hebrew: Boolean, lists: List<Playlist>,
    onBack: () -> Unit, onPlayFrom: (List<Track>, Int) -> Unit, onAdd: (List<Track>) -> Unit, onSave: (List<Track>) -> Unit, onMore: () -> Unit,
) {
    val chosen = songs.filter { it.id in picked }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { BackPill(onBack); Text(card.title(hebrew), style = MaterialTheme.typography.headlineSmall, maxLines = 2) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.feed_chosen_of, chosen.size, songs.size), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = { onPicked(songs.map { it.id }.toSet()) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_select_all)) }
            TextButton(onClick = { onPicked(emptySet()) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.smart_clear)) }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(songs.size, key = { songs[it].id }) { i ->
                val t = songs[i]; val on = t.id in picked
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = rowColors(on, false), border = rowBorder(on)) {
                    Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(on, { onPicked(if (on) picked - t.id else picked + t.id) }, Modifier.semantics { contentDescription = t.title })
                        val (tw, th) = thumbSize() // the same small picture as in the normal search results
                        Thumb(t.thumb.ifEmpty { "https://i.ytimg.com/vi/${t.id}/mqdefault.jpg" }, Modifier.size(tw, th))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f).clickable { onPicked(if (on) picked - t.id else picked + t.id) }.padding(vertical = 10.dp)) {
                            Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(t.artist, com.ohadsam.osmusic.core.youtube.TrackText.duration(t.durationSec)).filter { it.isNotEmpty() }.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        TextButton(onClick = { onPlayFrom(songs, i) }, Modifier.size(52.dp), contentPadding = PaddingValues(0.dp)) { Text("▶", style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }
        var actions by rememberSaveable { mutableStateOf(true) } // fold the buttons away to give the song list the whole screen
        TextButton(onClick = { actions = !actions }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(if (actions) "▾ " + stringResource(R.string.feed_hide_actions) else "▴ " + stringResource(R.string.feed_show_actions, chosen.size))
        }
        if (actions) {
            OutlinedBtn(if (loadingMore) stringResource(R.string.yt_searching) else "✨ " + stringResource(R.string.feed_more), onMore, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("▶ " + stringResource(R.string.feed_play_chosen, chosen.size), { onPlayFrom(chosen, 0) }, Modifier.weight(1f), enabled = chosen.isNotEmpty())
                OutlinedBtn("🔀 " + stringResource(R.string.pl_shuffle), { onPlayFrom(chosen.shuffled(), 0) }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedBtn(stringResource(R.string.feed_add_chosen, chosen.size), { onAdd(chosen) }, Modifier.weight(1f))
                OutlinedBtn(stringResource(R.string.feed_save_chosen, chosen.size), { onSave(chosen) }, Modifier.weight(1f))
            }
        }
    }
}

/** "Make a playlist from a YouTube Mix": paste (or accept the link found on the clipboard) and open it; a link that is not a mix / playlist says so kindly. */
@Composable
private fun MixLinkBox(clip: String?, onMixLink: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    fun go() { if (com.ohadsam.osmusic.core.youtube.YouTubeLink.listId(text) != null) onMixLink(text.trim()) else if (text.isNotBlank()) bad = true }
    val clipMix = clip?.takeIf { com.ohadsam.osmusic.core.youtube.YouTubeLink.listId(it) != null }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔗 " + stringResource(R.string.mix_box_title), style = MaterialTheme.typography.titleMedium)
            if (clipMix != null && text.isBlank()) BigButton(stringResource(R.string.mix_use_clip), { onMixLink(clipMix) }, Modifier.fillMaxWidth())
            OutlinedTextField(text, { text = it; bad = false }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.mix_box_hint)) }, isError = bad,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { go() }))
            if (bad) Text(stringResource(R.string.mix_bad_link), color = MaterialTheme.colorScheme.error)
            OutlinedBtn(stringResource(R.string.mix_open), { go() }, Modifier.fillMaxWidth())
        }
    }
}
