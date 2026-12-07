package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
) {
    val loaded = remember(cards) { mutableStateMapOf<String, List<Track>?>() } // null value = the search failed
    var addFor by remember { mutableStateOf<List<Track>?>(null) }
    var nameFor by remember { mutableStateOf<Pair<String, List<Track>>?>(null) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { BackPill(onBack); Text(stringResource(R.string.feed_title), style = MaterialTheme.typography.headlineSmall) }
        Text(stringResource(R.string.feed_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        BigButton("🔄 " + stringResource(R.string.feed_refresh), onRefresh, Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(cards, key = { it.id }) { c ->
                LaunchedEffect(c.id) { if (!loaded.containsKey(c.id)) loaded[c.id] = smartFind(c.queries, 20) }
                val songs = loaded[c.id]; val busy = !loaded.containsKey(c.id)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(if (c.kind == FeedKind.PLAYLIST) R.string.feed_kind_list else R.string.feed_kind_songs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(c.title(hebrew), style = MaterialTheme.typography.titleLarge)
                        when {
                            busy -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp); Text(stringResource(R.string.yt_searching)) }
                            songs == null -> Text(stringResource(R.string.yt_failed), color = MaterialTheme.colorScheme.error)
                            songs.isEmpty() -> Text(stringResource(R.string.smart_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> {
                                songs.take(3).forEach { Text("• " + it.title, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Text(stringResource(R.string.pl_count, songs.size, songs.sumOf { it.durationSec }.div(60).toInt()), style = MaterialTheme.typography.labelMedium)
                                BigButton("▶ " + stringResource(R.string.menu_play), { onPlay(songs) }, Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedBtn(stringResource(R.string.feed_add), { addFor = songs }, Modifier.weight(1f))
                                    OutlinedBtn(stringResource(R.string.feed_save), { nameFor = c.title(hebrew) to songs }, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    addFor?.let { list -> PickPlaylistDialog(lists, null, { id -> addFor = null; onAddTo(id, list) }, { n -> addFor = null; onMake(n, list) }) { addFor = null } }
    nameFor?.let { (n, list) -> NameDialog(stringResource(R.string.smart_name_title), stringResource(R.string.pl_new_name_hint), n.take(40), stringResource(R.string.pl_create), { name -> nameFor = null; onMake(name, list) }) { nameFor = null } }
}
