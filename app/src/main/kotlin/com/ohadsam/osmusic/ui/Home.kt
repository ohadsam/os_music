package com.ohadsam.osmusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** Home: "continue where I was" (when there is something), then the three sources. Radio opens since P1; the others are still "coming soon". */
@Composable
fun HomeScreen(updateBanner: String?, onUpdate: () -> Unit, resumeLabel: String? = null, onResume: () -> Unit = {}, onRadio: () -> Unit = {}, onYouTube: () -> Unit = {}, onLibrary: () -> Unit = {}, onPlaylists: () -> Unit = {}, onSearch: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(72.dp))
            Text(stringResource(R.string.home_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            val cd = stringResource(R.string.home_search_cd)
            IconButton(onClick = onSearch, Modifier.size(52.dp).semantics { contentDescription = cd }) { Text("🔍", style = MaterialTheme.typography.headlineSmall) }
        }
        Text(stringResource(R.string.home_sub), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (updateBanner != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(updateBanner, Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiary)
                    TextButton(onClick = onUpdate, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.update_banner_go), color = MaterialTheme.colorScheme.onTertiary) }
                }
            }
        }
        if (resumeLabel != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.resume_title), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(resumeLabel, style = MaterialTheme.typography.titleLarge)
                    }
                    BigButton(stringResource(R.string.resume_go), onResume)
                }
            }
        }
        SourceCard(stringResource(R.string.src_radio), soon = false, onClick = onRadio)
        SourceCard(stringResource(R.string.src_youtube), soon = false, onClick = onYouTube)
        SourceCard(stringResource(R.string.src_library), soon = false, onClick = onLibrary)
        SourceCard(stringResource(R.string.playlists_title), soon = false, onClick = onPlaylists)
    }
}

@Composable
private fun SourceCard(name: String, soon: Boolean = true, onClick: () -> Unit = {}) {
    val m = if (soon) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
    Card(m, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(20.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text(if (soon) stringResource(R.string.soon) else "▶", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleLarge)
        }
    }
}
