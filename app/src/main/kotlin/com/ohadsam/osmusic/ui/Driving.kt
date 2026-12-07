package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.player.PlayerUi

/**
 * Driving mode: big, simple controls and nothing else. Previous / play / next are huge; below them skip back 10 s and forward 30 s, save (heart), shuffle, quieter and louder.
 * Swiping the song name sideways also skips. The screen stays on while it is open (can be switched off), and can be dimmed for night driving. In landscape the song is on one side and the buttons on the other.
 * (It is a layout for a glance, not a promise of safety: the person decides when it is right to touch the phone.)
 */
@Composable
fun DrivingScreen(
    player: PlayerUi, volume: Float, actions: PlayerActions, onExit: () -> Unit,
    saved: Boolean = false, awake: Boolean = true, onAwake: (Boolean) -> Unit = {}, dim: Boolean = false, onDim: (Boolean) -> Unit = {},
) {
    val view = LocalView.current
    DisposableEffect(awake) { val old = view.keepScreenOn; view.keepScreenOn = awake; onDispose { view.keepScreenOn = old } }
    DisposableEffect(dim) { // night driving: the screen is dimmed while this screen is open, then restored
        val w = (view.context as? android.app.Activity)?.window; val old = w?.attributes?.screenBrightness ?: -1f
        if (dim) w?.attributes = w?.attributes?.also { it.screenBrightness = 0.12f }
        onDispose { w?.attributes = w?.attributes?.also { it.screenBrightness = old } }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackPill(onExit, label = stringResource(R.string.drive_exit))
                Spacer(Modifier.weight(1f))
                DriveToggle("☀", stringResource(R.string.drive_awake), awake) { onAwake(!awake) }
                DriveToggle("🌙", stringResource(R.string.drive_dim), dim) { onDim(!dim) }
            }
            if (wide) Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Title(player, actions, Modifier.weight(0.9f).fillMaxHeight())
                Controls(player, volume, actions, saved, Modifier.weight(1.1f).fillMaxHeight(), compact = true)
            } else {
                Title(player, actions, Modifier.weight(1f).fillMaxWidth())
                Controls(player, volume, actions, saved, Modifier.fillMaxWidth(), compact = false)
            }
        }
    }
}

/** The song name and artist, large; a sideways swipe skips (left = next, right = previous, whatever the language direction). */
@Composable
private fun Title(player: PlayerUi, actions: PlayerActions, modifier: Modifier) {
    var drag by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    Column(modifier.pointerInput(player.isSong) {
        detectHorizontalDragGestures(onDragEnd = { if (player.isSong) { if (drag < -120f) actions.next() else if (drag > 120f) actions.previous() }; drag = 0f }, onDragCancel = { drag = 0f }) { _, d -> drag += d }
    }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(player.title.ifEmpty { stringResource(R.string.drive_nothing) }, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, maxLines = 4)
        val sub = if (player.isSong) player.artist else stateText(player)
        if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
        if (player.isSong) Text(stringResource(R.string.drive_swipe), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Controls(player: PlayerUi, volume: Float, actions: PlayerActions, saved: Boolean, modifier: Modifier, compact: Boolean) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val big = minOf(if (compact) 120.dp else 160.dp, maxWidth * 0.42f); val side = minOf(if (compact) 80.dp else 100.dp, maxWidth * 0.26f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (player.isSong) DriveButton("⏮", stringResource(R.string.cd_previous), side, actions.previous, enabled = player.hasPrevious)
                    DriveButton(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), big, actions.toggle, main = true)
                    if (player.isSong) DriveButton("⏭", stringResource(R.string.cd_next), side, actions.next, enabled = player.hasNext)
                }
            }
        }
        if (player.isSong) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WideButton("⏪ 10", Modifier.weight(1f), onClick = actions.back10)
            WideButton("30 ⏩", Modifier.weight(1f), onClick = actions.forward30)
        }
        if (player.isSong) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WideButton(if (saved) "♥" else "♡", Modifier.weight(1f), on = saved, description = stringResource(if (saved) R.string.lib_saved else R.string.lib_save), onClick = actions.save)
            WideButton("🔀", Modifier.weight(1f), on = player.shuffle, description = stringResource(R.string.cd_shuffle), onClick = actions.shuffle)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WideButton("−  " + stringResource(R.string.drive_quieter), Modifier.weight(1f)) { actions.volume((volume - 0.15f).coerceAtLeast(0f)); actions.volumeDone() }
            WideButton("+  " + stringResource(R.string.drive_louder), Modifier.weight(1f)) { actions.volume((volume + 0.15f).coerceAtMost(1f)); actions.volumeDone() }
        }
    }
}

/** A round on/off switch at the top (stay awake, dim). 56 dp so it is easy to hit. */
@Composable
private fun DriveToggle(glyph: String, description: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(56.dp).clip(CircleShape).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
        .clickable(role = Role.Switch, onClick = onClick).semantics { contentDescription = description; stateDescription = if (on) "on" else "off" }, contentAlignment = Alignment.Center) { Text(glyph, style = MaterialTheme.typography.titleLarge) }
}

@Composable
private fun DriveButton(glyph: String, description: String, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit, enabled: Boolean = true, main: Boolean = false) {
    val base = Modifier.size(size).then(if (main) Modifier.shadow(14.dp, CircleShape, ambientColor = BrandViolet, spotColor = BrandViolet) else Modifier).clip(CircleShape)
        .background(if (main) BrandBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 0.14f else 0.05f)))
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current // a firm tick: in the car you feel the press without looking
    Box(base.clickable(enabled = enabled, role = Role.Button, onClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onClick() }).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Text(glyph, style = if (main) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineLarge, color = if (main) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

@Composable
private fun WideButton(text: String, modifier: Modifier, on: Boolean = false, description: String? = null, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(36.dp)).background(if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f))
        .clickable(role = Role.Button, onClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onClick() }).then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    }
}
