package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohadsam.osmusic.R

/** What the words screen is showing. */
enum class WordsState { ASK, LOADING, FOUND, NONE, OFFLINE }

/**
 * The words of the song on a screen of their own, and only the words (no times, no player): big readable text you can select and copy.
 * [ASK] first asks once before anything is sent to the lyrics service; [NONE] and [OFFLINE] explain and let the person fix the name and search again or search the web.
 */
@Composable
fun WordsScreen(title: String, artist: String, state: WordsState, text: String, query: String, onQuery: (String) -> Unit, onEnable: () -> Unit, onSearch: () -> Unit, onWeb: () -> Unit, onBack: () -> Unit) {
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackPill(onBack)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                if (artist.isNotBlank()) Text(artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        when (state) {
            WordsState.ASK -> {
                Text(stringResource(R.string.words_consent), style = MaterialTheme.typography.bodyLarge)
                BigButton("📝 " + stringResource(R.string.words_find), onEnable, Modifier.fillMaxWidth())
            }
            WordsState.LOADING -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(28.dp)); Spacer(Modifier.width(12.dp)); Text(stringResource(R.string.words_loading))
            }
            WordsState.FOUND -> {
                SelectionContainer { Text(text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 20.sp, lineHeight = 32.sp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) }
                OutlinedBtn(if (copied) stringResource(R.string.words_copied) else "📋 " + stringResource(R.string.words_copy), { clip.setText(AnnotatedString(text)); copied = true }, Modifier.fillMaxWidth())
                Text(stringResource(R.string.words_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            WordsState.NONE -> Text(stringResource(R.string.words_none), style = MaterialTheme.typography.bodyLarge)
            WordsState.OFFLINE -> Text(stringResource(R.string.words_offline), style = MaterialTheme.typography.bodyLarge)
        }
        if (state != WordsState.ASK) {
            OutlinedTextField(query, onQuery, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.words_query)) }, singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { if (query.isNotBlank() && state != WordsState.LOADING) onSearch() }))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigButton("🔎 " + stringResource(R.string.words_search), onSearch, Modifier.weight(1f), enabled = query.isNotBlank() && state != WordsState.LOADING)
                OutlinedBtn("🌐 " + stringResource(R.string.words_web), onWeb, Modifier.weight(1f))
            }
        }
    }
}
