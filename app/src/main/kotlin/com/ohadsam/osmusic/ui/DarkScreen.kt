package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.player.PlayerUi

private val DarkText = Color(0xFF9CA3AF)
private val DarkFill = Color(0xFF1F2937)

/**
 * Screen-off look: a pure black screen (an OLED pixel that is black is off), the brightness turned right down, three big dim buttons and the song name.
 * For falling asleep to music or driving at night. The screen stays on while it is open; leaving restores the brightness.
 */
@Composable
fun DarkScreen(player: PlayerUi, actions: PlayerActions, onExit: () -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current
    DisposableEffect(Unit) {
        val w = (ctx as? android.app.Activity)?.window
        val old = w?.attributes?.screenBrightness ?: -1f; val keep = view.keepScreenOn
        w?.attributes = w?.attributes?.also { it.screenBrightness = 0.02f }; view.keepScreenOn = true
        onDispose { w?.attributes = w?.attributes?.also { it.screenBrightness = old }; view.keepScreenOn = keep }
    }
    Column(Modifier.fillMaxSize().background(Color.Black).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.heightIn(min = 52.dp).clip(CircleShape).background(DarkFill).clickable(role = Role.Button, onClick = onExit).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Text("✕  " + stringResource(R.string.dark_exit), color = DarkText, style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(player.title.ifEmpty { stringResource(R.string.drive_nothing) }, color = DarkText, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 3)
            if (player.isSong && player.artist.isNotEmpty()) Text(player.artist, color = DarkText.copy(alpha = 0.75f), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, maxLines = 1)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (player.isSong) DarkButton("⏮", stringResource(R.string.cd_previous), 88.dp, actions.previous, player.hasPrevious)
                DarkButton(if (player.isPlaying) "❚❚" else "▶", stringResource(if (player.isPlaying) R.string.cd_pause else R.string.cd_play), 116.dp, actions.toggle, true)
                if (player.isSong) DarkButton("⏭", stringResource(R.string.cd_next), 88.dp, actions.next, player.hasNext)
            }
        }
    }
}

@Composable
private fun DarkButton(glyph: String, description: String, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit, enabled: Boolean) {
    Box(Modifier.size(size).clip(CircleShape).background(DarkFill).then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Text(glyph, color = if (enabled) DarkText else DarkText.copy(alpha = 0.35f), style = MaterialTheme.typography.headlineMedium)
    }
}
