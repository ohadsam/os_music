package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.suggest.SuggestKind
import com.ohadsam.osmusic.core.suggest.Suggestion

private fun SuggestKind.icon() = when (this) { SuggestKind.ARTIST -> "🎤"; SuggestKind.SIMILAR -> "🔎"; SuggestKind.STYLE -> "🎸"; SuggestKind.MOOD -> "💫"; SuggestKind.TOPIC -> "🏷"; SuggestKind.LANGUAGE -> "🌐"; SuggestKind.VERSION -> "🎤" }

/** A titled row of "see similar things" chips (same artist, style, mood, topic, language). Tapping one runs its search. Nothing shows when there are none. */
@Composable
fun SuggestRow(items: List<Suggestion>, hebrew: Boolean, onPick: (Suggestion) -> Unit, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.sug_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.query }) { s -> AssistChip(onClick = { onPick(s) }, label = { Text(s.kind.icon() + " " + s.label(hebrew)) }, modifier = Modifier.heightIn(min = 48.dp)) }
        }
    }
}
