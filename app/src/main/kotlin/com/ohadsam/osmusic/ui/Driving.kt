package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.player.PlayerUi

/**
 * Driving mode: nothing but the song name and three huge buttons (previous, play/pause, next), plus volume. No small targets, no menus, no scrolling.
 * The screen stays on while it is open. (It is a layout for a glance, not a promise of safety: the owner decides when it is right to touch the phone.)
 */
@Composable
fun DrivingScreen(player: PlayerUi, volume: Float, actions: PlayerActions, onExit: () -> Unit) {
    val view = LocalView.current
    DisposableEffect(Unit) { val old = view.keepScreenOn; view.keepScreenOn = true; onDispose { view.keepScreenOn = old } }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth()) { BackPill(onExit, label = stringResource(R.string.drive_exit)) }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(player.title.ifEmpty { stringResource(R.string.drive_nothing) }, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center, maxLines = 4)
            val sub = if (player.isSong) player.artist else stateText(player)
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val big = minOf(160.dp, maxWidth * 0.42f); val side = minOf(100.dp, maxWidth * 0.26f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    if (player.isSong) DriveButton("⏮", stringResource(R.string.cd_previous), side, actions.previous, enabled = player.hasPrevious)
                    DriveButton(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), big, actions.toggle, main = true)
                    if (player.isSong) DriveButton("⏭", stringResource(R.string.cd_next), side, actions.next, enabled = player.hasNext)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            WideButton("−  " + stringResource(R.string.drive_quieter), Modifier.weight(1f)) { actions.volume((volume - 0.15f).coerceAtLeast(0f)); actions.volumeDone() }
            WideButton("+  " + stringResource(R.string.drive_louder), Modifier.weight(1f)) { actions.volume((volume + 0.15f).coerceAtMost(1f)); actions.volumeDone() }
        }
        Spacer(Modifier.height(8.dp))
    }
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
private fun WideButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(modifier.heightIn(min = 72.dp).clip(RoundedCornerShape(36.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)).clickable(role = Role.Button, onClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onClick() }), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
    }
}
