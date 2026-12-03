package com.ohadsam.osmusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** Home: the three sources. Placeholders in P0 (marked "coming soon"); they open in P1-P3. */
@Composable
fun HomeScreen(updateBanner: String?, onUpdate: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(72.dp))
            Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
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
        listOf(R.string.src_radio, R.string.src_youtube, R.string.src_library).forEach { SourceCard(stringResource(it)) }
    }
}

@Composable
private fun SourceCard(name: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(20.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.soon), color = MaterialTheme.colorScheme.secondary)
        }
    }
}
