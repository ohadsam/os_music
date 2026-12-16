package com.ohadsam.osmusic.ui

import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.playlist.Selection
import com.ohadsam.osmusic.core.search.SearchEntry
import com.ohadsam.osmusic.core.search.Versions
import com.ohadsam.osmusic.core.youtube.SearchRules
import com.ohadsam.osmusic.core.youtube.SearchSort
import com.ohadsam.osmusic.core.youtube.Track
import com.ohadsam.osmusic.core.youtube.TrackText
import com.ohadsam.osmusic.player.PlayerUi

private fun SearchSort.label(): Int = when (this) {
    SearchSort.RELEVANCE -> R.string.sort_relevance; SearchSort.NEWEST -> R.string.sort_newest; SearchSort.OLDEST -> R.string.sort_oldest
    SearchSort.SHORTEST -> R.string.sort_shortest; SearchSort.LONGEST -> R.string.sort_longest; SearchSort.MOST_VIEWED -> R.string.sort_views
}

private fun verLabel(k: String) = when (k) {
    "live" -> R.string.ver_live; "acoustic" -> R.string.ver_acoustic; "remix" -> R.string.ver_remix; "cover" -> R.string.ver_cover
    "lyrics" -> R.string.ver_lyrics; "instrumental" -> R.string.ver_instrumental; else -> R.string.ver_official
}

/** Songs from YouTube: search or paste a link, then sort and narrow the results on the phone. Each result has a picture, length, upload date and one menu for every action. Plain state in, lambdas out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YouTubeScreen(
    query: String, onQuery: (String) -> Unit, results: List<Track>, loading: Boolean, message: Int?, player: PlayerUi,
    savedIds: Set<String>, sort: SearchSort, onSort: (SearchSort) -> Unit, narrow: String, onNarrow: (String) -> Unit,
    onSearch: () -> Unit, onPlay: (List<Track>, Int) -> Unit, onMenu: (Track) -> Unit, onBack: () -> Unit,
    sel: Selection = Selection(), onSel: (Selection) -> Unit = {}, onBulk: (String, Set<String>) -> Unit = { _, _ -> },
    recent: List<SearchEntry> = emptyList(), often: List<SearchEntry> = emptyList(), suggest: List<SearchEntry> = emptyList(),
    onPickHistory: (String) -> Unit = {}, onRemoveHistory: (String) -> Unit = {}, onClearHistory: () -> Unit = {},
    local: List<SongEntry>? = null, onPlayLocal: (SongEntry) -> Unit = {}, onSearchAnyway: () -> Unit = {}, versionsOf: Track? = null, onVoice: (String) -> Unit = {},
    suggestions: List<com.ohadsam.osmusic.core.suggest.Suggestion> = emptyList(), hebrew: Boolean = true, onSuggest: (com.ohadsam.osmusic.core.suggest.Suggestion) -> Unit = {},
    year: Int = 0, onYear: (Int) -> Unit = {}, minViews: Long = 0, onMinViews: (Long) -> Unit = {}, canQueue: Boolean = false, popularFirst: Boolean = false, onPopularFirst: (Boolean) -> Unit = {}, onReadYears: () -> Unit = {}, clipLink: String? = null, onPasteLink: () -> Unit = {}, onQueue: (Track) -> Unit = {}, videosFirst: Boolean = false, onVideosFirst: (Boolean) -> Unit = {}, canMore: Boolean = false, moreLoading: Boolean = false, onMore: () -> Unit = {}, dating: Boolean = false,
) {
    val shown = remember(results, narrow, sort, year, minViews) { SearchRules.apply(results, narrow, sort, year, minViews) }
    val linkTrack = if (com.ohadsam.osmusic.core.youtube.YouTubeLink.looksLikeLink(query) && results.size == 1) results[0] else null
    // The search part is the first item of the results list, so the whole screen scrolls (down to the last result); the arrow folds or opens it.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    var manual by remember(results) { mutableStateOf<Boolean?>(null) }
    val collapsed = results.isNotEmpty() && !sel.active && (manual ?: false)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (sel.active) SelectionBar(sel.keepVisible(shown.map { it.id }), shown.map { it.id }, listOf(Bulk.PLAYLIST to stringResource(R.string.bulk_playlist), Bulk.TAG to stringResource(R.string.bulk_tag), Bulk.FOLDER to stringResource(R.string.bulk_folder), Bulk.QUEUE to stringResource(R.string.bulk_queue)), onSel) { k -> onBulk(k, sel.keepVisible(shown.map { it.id }).ids) }
        else Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(onBack)
            Text(if (collapsed && query.isNotBlank()) query else stringResource(R.string.src_youtube), style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (results.isNotEmpty()) {
                val cd = stringResource(if (collapsed) R.string.search_open_cd else R.string.search_fold_cd)
                IconButton(onClick = { manual = !collapsed }, Modifier.size(52.dp).semantics { contentDescription = cd }) { Text(if (collapsed) "⌄" else "⌃", style = MaterialTheme.typography.headlineSmall) }
            }
        }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "top") { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AnimatedVisibility(!collapsed, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (versionsOf != null) Text(stringResource(R.string.ver_banner, versionsOf.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        SearchTextField(query, onQuery, stringResource(R.string.yt_search_hint), Modifier.fillMaxWidth(), onVoice = onVoice, onSearch = { onSearch() })
        BigButton(stringResource(R.string.yt_search), onSearch, Modifier.fillMaxWidth(), enabled = !loading && query.isNotBlank())
        OutlinedBtn("📋 " + stringResource(R.string.yt_paste), onPasteLink, Modifier.fillMaxWidth())
        if (clipLink != null && query.isBlank() && results.isEmpty() && !loading) Card(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onPasteLink), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp)) {
                Text(stringResource(R.string.yt_clip_found), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                Text(clipLink, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.yt_clip_use), style = MaterialTheme.typography.labelLarge)
            }
        }
        FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { // wraps instead of squeezing the last chip into a tall sliver
            Text(stringResource(R.string.yt_order), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppChip(!videosFirst, { onVideosFirst(false) }, { Text("🎵 " + stringResource(R.string.yt_order_songs)) })
            AppChip(videosFirst, { onVideosFirst(true) }, { Text("🎬 " + stringResource(R.string.yt_order_videos)) })
            AppChip(popularFirst, { onPopularFirst(!popularFirst) }, { Text("🔥 " + stringResource(R.string.yt_popular_first)) })
        }
        if (suggest.isNotEmpty() && !loading) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(suggest.size) { i -> AssistChip(onClick = { onPickHistory(suggest[i].query) }, label = { Text(suggest[i].query) }) } }
        if (suggestions.isNotEmpty() && !loading) SuggestRow(suggestions, hebrew, onSuggest)
        } }
        if (local != null) LocalMatches(local, onPlayLocal, onSearchAnyway)
        else if (results.isEmpty() && !loading && message == null && sel.count == 0) HistoryBlock(recent, often, onPickHistory, onRemoveHistory, onClearHistory)
        when {
            local != null -> {}
            loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp); Text(stringResource(R.string.yt_searching))
            }
            message != null -> EmptyState(if (message == R.string.yt_failed) Scene.Offline else Scene.Search, stringResource(message))
            results.isEmpty() -> Text(stringResource(R.string.yt_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (results.size > 1) AnimatedVisibility(!collapsed, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(narrow, onNarrow, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.yt_narrow_hint)) })
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                items(SearchSort.entries.size) { i ->
                    val s = SearchSort.entries[i]
                    AppChip(selected = sort == s, onClick = { onSort(s) }, label = { Text(stringResource(s.label())) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item { AppChip(year == 0, { onYear(0) }, { Text("📅 " + stringResource(R.string.yt_year_all)) }) }
                val ys = SearchRules.years(results)
                items(ys.size) { i -> AppChip(year == ys[i], { onYear(ys[i]) }, { Text(ys[i].toString()) }) }
                if (results.any { it.uploadedMs <= 0 }) item { AppChip(false, onReadYears, { Text(stringResource(R.string.yt_year_read)) }) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item { AppChip(minViews == 0L, { onMinViews(0) }, { Text("🔥 " + stringResource(R.string.yt_pop_any)) }) }
                items(SearchRules.POPULAR_STEPS.size) { i -> val v = SearchRules.POPULAR_STEPS[i]; AppChip(minViews == v, { onMinViews(v) }, { Text(SearchRules.views(v) + "+") }) }
            }
            if (dating) Text(stringResource(R.string.yt_dating), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Text(if (shown.size == results.size) stringResource(R.string.yt_count, results.size) else stringResource(R.string.yt_count_of, shown.size, results.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } }
        if (linkTrack != null) Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    thumbSize().let { (w, h) -> Thumb(linkTrack.thumb, Modifier.width(w).height(h)) }
                    Column(Modifier.weight(1f)) {
                        Text(linkTrack.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(listOf(linkTrack.artist, TrackText.duration(linkTrack.durationSec), SearchRules.year(linkTrack.uploadedMs)).filter { it.isNotEmpty() }.joinToString("  ·  "), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton("▶ " + stringResource(R.string.menu_play), { onPlay(listOf(linkTrack), 0) }, Modifier.weight(1f))
                    OutlinedBtn("➕ " + stringResource(R.string.yt_link_queue), { onQueue(linkTrack) }, Modifier.weight(1f))
                }
                OutlinedBtn("⋮ " + stringResource(R.string.yt_link_more), { onMenu(linkTrack) }, Modifier.fillMaxWidth())
            }
        }
            } }
            itemsIndexed(if (linkTrack != null) emptyList() else shown, key = { _, t -> t.id }) { i, t -> // a pasted link is the card above, not a second row
                val mine = player.mediaId == t.mediaId
                val on = t.id in sel.ids
                Card(
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
                    colors = rowColors(on, mine), border = rowBorder(on),
                ) {
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (sel.active) Checkbox(on, { onSel(sel.toggle(t.id)) }, Modifier.semantics { contentDescription = t.title })
                        Row(Modifier.weight(1f).tapOrSelect(sel, t.id, onSel) { onPlay(shown, i) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!crowded()) thumbSize().let { (w, h) -> Thumb(t.thumb, Modifier.width(w).height(h)) }
                            Column(Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (t.artist.isNotEmpty()) Text(t.artist, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOf(Versions.label(t.title).takeIf { it.isNotEmpty() }?.let { stringResource(verLabel(it)) }.orEmpty(), TrackText.duration(t.durationSec), SearchRules.year(t.uploadedMs), SearchRules.flames(t.views).takeIf { it.isNotEmpty() }.orEmpty(), SearchRules.views(t.views).takeIf { it.isNotEmpty() }?.let { stringResource(R.string.yt_views, it) }.orEmpty(), if (t.id in savedIds) stringResource(R.string.yt_saved) else "").filter { it.isNotEmpty() }
                                if (meta.isNotEmpty()) Text(meta.joinToString("  ·  "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (crowded()) 3 else 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (canQueue && !sel.active) { val q = stringResource(R.string.yt_link_queue); IconButton(onClick = { onQueue(t) }, Modifier.size(48.dp).semantics { contentDescription = q }) { Text("➕", style = MaterialTheme.typography.titleLarge) } }
                        val more = stringResource(R.string.cd_more_options)
                        IconButton(onClick = { onMenu(t) }, Modifier.size(52.dp).semantics { contentDescription = more }) {
                            Text("⋮", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
            if (canMore && !sel.active) item(key = "more") {
                if (moreLoading) Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp) }
                else BigButton(stringResource(R.string.yt_more), onMore, Modifier.fillMaxWidth())
            }
        }
    }
}
