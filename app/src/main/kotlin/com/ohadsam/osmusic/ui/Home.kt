package com.ohadsam.osmusic.ui

import androidx.compose.foundation.Image
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** Home: "continue where I was" (when there is something), then the three sources. Radio opens since P1; the others are still "coming soon". */
@Composable
fun HomeScreen(updateBanner: String?, onUpdate: () -> Unit, resumeLabel: String? = null, onResume: () -> Unit = {}, dayLabel: String? = null, onDay: () -> Unit = {}, onRadio: () -> Unit = {}, onYouTube: () -> Unit = {}, onLibrary: () -> Unit = {}, onPlaylists: () -> Unit = {}, onSchedule: () -> Unit = {}, onStats: () -> Unit = {}, onSearch: () -> Unit = {}, holiday: com.ohadsam.osmusic.core.calendar.Holiday? = null, hebrew: Boolean = true, onHoliday: (() -> Unit)? = null, dayMix: String? = null, onDayMix: () -> Unit = {}, onKids: () -> Unit = {}, onHistory: () -> Unit = {}, onSuggest: () -> Unit = {}, onDriving: () -> Unit = {}, onStudio: () -> Unit = {}, easy: Boolean = false, onClearResume: () -> Unit = {}, onClearHistory: () -> Unit = {}, shelves: List<Shelf> = emptyList()) {
    var askClearHistory by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Image(painterResource(R.drawable.logo_symbol), contentDescription = null, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)))
            Column(Modifier.weight(1f)) {
                val darkLook = MaterialTheme.colorScheme.background.luminance() < 0.5f
                Image(painterResource(if (darkLook) R.drawable.wordmark_dark else R.drawable.wordmark_light), contentDescription = stringResource(R.string.app_name), modifier = Modifier.height(36.dp), alignment = androidx.compose.ui.Alignment.CenterStart)
                Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.home_sub), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // The search is the first thing people want (like Spotify / YouTube): one wide, big box right under the name.
        val cd = stringResource(R.string.home_search_cd)
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onSearch).padding(horizontal = 18.dp).semantics { contentDescription = cd },
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🔍", style = MaterialTheme.typography.titleLarge); Text(stringResource(R.string.home_search_hint), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
        }
        if (updateBanner != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(updateBanner, Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiary)
                    TextButton(onClick = onUpdate, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.update_banner_go), color = MaterialTheme.colorScheme.onTertiary) }
                }
            }
        }
        if (holiday != null) { // a holiday: its own two colours, a symbol and a greeting (Settings can turn this off)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).then(if (onHoliday != null) Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onHoliday) else Modifier).semantics(mergeDescendants = true) {}.background(Brush.linearGradient(listOf(Color(holiday.color1), Color(holiday.color2)))).padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Image(painterResource(ArtRes.holiday(holiday)), contentDescription = null, modifier = Modifier.size(64.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (hebrew) holiday.he else holiday.en, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                    Text(if (hebrew) holiday.greetHe else holiday.greetEn, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    if (onHoliday != null) Text("▶ " + stringResource(R.string.mix_holiday, if (hebrew) holiday.he else holiday.en), style = MaterialTheme.typography.bodyMedium, color = Color.White)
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
                val clearCd = stringResource(R.string.resume_clear)
                IconButton(onClick = onClearResume, Modifier.size(52.dp).semantics { contentDescription = clearCd }) { Text("✕", style = MaterialTheme.typography.titleLarge, color = Color.White) }
            }
        }
        if (dayMix != null && !easy) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onDayMix).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 48.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🕐", style = MaterialTheme.typography.headlineSmall)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.mix_for_you), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Text(dayMix, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                }
                Text("▶", style = MaterialTheme.typography.titleLarge, color = BrandViolet)
            }
        }
        if (dayLabel != null && !easy) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onDay).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 48.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("✨", style = MaterialTheme.typography.headlineSmall)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.day_title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    Text(dayLabel, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                }
                Text("▶", style = MaterialTheme.typography.titleLarge, color = BrandViolet)
            }
        }
        if (!easy) shelves.forEach { ShelfRow(it) }
        val c = androidx.compose.ui.platform.LocalConfiguration.current
        val tiles = if (easy) listOf(
            Tile(stringResource(R.string.src_radio), "📻", Color(0xFF7C3AED), Color(0xFFC026D3), onRadio),
            Tile(stringResource(R.string.src_library), "🎵", Color(0xFF0891B2), Color(0xFF3B82F6), onLibrary),
            Tile(stringResource(R.string.playlists_title), "🗂️", Color(0xFF059669), Color(0xFF0EA5E9), onPlaylists),
            Tile(stringResource(R.string.feed_title), "✨", Color(0xFFD97706), Color(0xFFDC2626), onSuggest),
            Tile(stringResource(R.string.src_youtube), "▶️", Color(0xFFEF4444), Color(0xFFF97316), onYouTube),
            Tile(stringResource(R.string.home_driving), "🚗", Color(0xFF334155), Color(0xFF0EA5E9), onDriving),
        ) else listOf(
            Tile(stringResource(R.string.src_radio), "📻", Color(0xFF7C3AED), Color(0xFFC026D3), onRadio),
            Tile(stringResource(R.string.src_youtube), "▶️", Color(0xFFEF4444), Color(0xFFF97316), onYouTube),
            Tile(stringResource(R.string.src_library), "🎵", Color(0xFF0891B2), Color(0xFF3B82F6), onLibrary),
            Tile(stringResource(R.string.playlists_title), "🗂️", Color(0xFF059669), Color(0xFF0EA5E9), onPlaylists),
            Tile(stringResource(R.string.home_schedule), "⏰", Color(0xFFDB2777), Color(0xFF8B5CF6), onSchedule),
            Tile(stringResource(R.string.stats_title), "📊", Color(0xFFD97706), Color(0xFFDC2626), onStats),
        )
        val perRow = if (c.fontScale > 1.4f || c.screenWidthDp < 340) 1 else 2
        tiles.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { SourceTile(it, Modifier.weight(1f)) }
            }
        }
        if (!easy) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onStudio).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🎚", style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onKids).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🧸", style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.kids_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onSuggest).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("✨", style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.feed_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onHistory).padding(horizontal = 18.dp, vertical = 12.dp).heightIn(min = 56.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("🕘", style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.history_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            val clearHistCd = stringResource(R.string.history_clear_all)
            IconButton(onClick = { askClearHistory = true }, Modifier.size(48.dp).semantics { contentDescription = clearHistCd }) { Text("✕", style = MaterialTheme.typography.titleMedium) }
        }
        if (askClearHistory) ConfirmDialog(stringResource(R.string.history_clear_confirm), stringResource(R.string.history_clear_all), onClearHistory) { askClearHistory = false }
        }
    }
}

private class Tile(val name: String, val glyph: String, val from: Color, val to: Color, val onClick: () -> Unit)

/** A big coloured tile: a gradient, a giant faint symbol bleeding off the corner, a frosted badge with the symbol, the name; it presses in a little when touched. */
@Composable
private fun SourceTile(t: Tile, modifier: Modifier) {
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val down by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down) 0.96f else 1f, label = "tile")
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier.heightIn(min = if (LiveLook.compact) 112.dp else 170.dp).graphicsLayer { scaleX = scale; scaleY = scale }.shadow(8.dp, shape, ambientColor = t.to, spotColor = t.from).clip(shape)
            .background(Brush.linearGradient(listOf(t.from, t.to)))
            .clickable(interactionSource = press, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = t.onClick),
    ) {
        Text(t.glyph, fontSize = 120.sp, modifier = Modifier.clearAndSetSemantics {}.align(androidx.compose.ui.Alignment.BottomStart).offset(x = (-22).dp, y = 30.dp).graphicsLayer { alpha = 0.16f; rotationZ = -14f })
        Box(Modifier.align(androidx.compose.ui.Alignment.TopEnd).offset(x = 26.dp, y = (-26).dp).size(90.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)))
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = androidx.compose.ui.Alignment.Center) { Text(t.glyph, fontSize = 30.sp, modifier = Modifier.clearAndSetSemantics {}) }
            Text(t.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}
