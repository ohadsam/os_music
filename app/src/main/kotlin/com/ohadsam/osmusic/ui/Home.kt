package com.ohadsam.osmusic.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
fun HomeScreen(updateBanner: String?, onUpdate: () -> Unit, resumeLabel: String? = null, onResume: () -> Unit = {}, onRadio: () -> Unit = {}, onYouTube: () -> Unit = {}, onLibrary: () -> Unit = {}, onPlaylists: () -> Unit = {}, onSchedule: () -> Unit = {}, onSearch: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.home_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val cd = stringResource(R.string.home_search_cd)
            Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onSearch).semantics { contentDescription = cd }, contentAlignment = androidx.compose.ui.Alignment.Center) { Text("🔍", style = MaterialTheme.typography.titleLarge) }
        }
        if (updateBanner != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(updateBanner, Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiary)
                    TextButton(onClick = onUpdate, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.update_banner_go), color = MaterialTheme.colorScheme.onTertiary) }
                }
            }
        }
        if (resumeLabel != null) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(BrandBrush).padding(start = 22.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.resume_title), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    Text(resumeLabel, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 2)
                }
                Box(Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(Color.White).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onResume).padding(horizontal = 20.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(stringResource(R.string.resume_go), color = BrandViolet, fontWeight = FontWeight.Bold)
                }
            }
        }
        val c = androidx.compose.ui.platform.LocalConfiguration.current
        val tiles = listOf(
            Tile(stringResource(R.string.src_radio), "📻", Color(0xFF7C3AED), Color(0xFFC026D3), onRadio),
            Tile(stringResource(R.string.src_youtube), "▶️", Color(0xFFEF4444), Color(0xFFF97316), onYouTube),
            Tile(stringResource(R.string.src_library), "🎵", Color(0xFF0891B2), Color(0xFF3B82F6), onLibrary),
            Tile(stringResource(R.string.playlists_title), "🗂️", Color(0xFF059669), Color(0xFF0EA5E9), onPlaylists),
            Tile(stringResource(R.string.home_schedule), "⏰", Color(0xFFDB2777), Color(0xFF8B5CF6), onSchedule),
        )
        val perRow = if (c.fontScale > 1.4f || c.screenWidthDp < 340) 1 else 2
        tiles.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { SourceTile(it, Modifier.weight(1f)) }
            }
        }
    }
}

private class Tile(val name: String, val glyph: String, val from: Color, val to: Color, val onClick: () -> Unit)

/** A big coloured tile: a gradient, a large symbol and the name. */
@Composable
private fun SourceTile(t: Tile, modifier: Modifier) {
    Column(
        modifier.heightIn(min = 170.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(t.from, t.to)))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = t.onClick).padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(t.glyph, fontSize = 38.sp)
        Text(t.name, style = MaterialTheme.typography.titleLarge, color = Color.White)
    }
}
