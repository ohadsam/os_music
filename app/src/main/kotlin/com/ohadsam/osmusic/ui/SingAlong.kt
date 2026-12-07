package com.ohadsam.osmusic.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.lyrics.Lrc
import com.ohadsam.osmusic.core.lyrics.LrcLine

/** The font sizes of the sing-along lyrics (sp) and the next bigger / smaller one. Pure helper kept here because it is only about this screen. */
internal val SING_SIZES = listOf(30, 38, 46, 56, 68)
internal fun singStep(current: Int, delta: Int) = SING_SIZES[(SING_SIZES.indexOf(current).takeIf { it >= 0 } ?: 2).plus(delta).coerceIn(0, SING_SIZES.lastIndex)]

/**
 * Sing along: the synced lyrics full screen, the line being sung huge and the next one dim, the screen stays on, with A- / A+ buttons for the size.
 * Without synced lyrics it says so and offers a karaoke version search instead.
 */
@Composable
fun SingAlongScreen(
    title: String, artist: String, enabled: Boolean, loading: Boolean, lines: List<LrcLine>?, positionMs: Long,
    onEnable: () -> Unit, onKaraoke: () -> Unit, onBack: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(Unit) { val old = view.keepScreenOn; view.keepScreenOn = true; onDispose { view.keepScreenOn = old } }
    var size by remember { mutableIntStateOf(46) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(onBack)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                if (artist.isNotBlank()) Text(artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            val smaller = stringResource(R.string.sing_smaller); val bigger = stringResource(R.string.sing_bigger)
            OutlinedBtn("A−", { size = singStep(size, -1) }, Modifier.widthIn(min = 64.dp).semantics { contentDescription = smaller })
            OutlinedBtn("A+", { size = singStep(size, 1) }, Modifier.widthIn(min = 64.dp).semantics { contentDescription = bigger })
        }
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            when {
                !enabled -> {
                    Text(stringResource(R.string.live_lyrics_ask), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp)); BigButton(stringResource(R.string.live_lyrics_on), onEnable, Modifier.fillMaxWidth())
                }
                loading -> Text(stringResource(R.string.live_lyrics_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                lines.isNullOrEmpty() -> {
                    Text(stringResource(R.string.live_lyrics_none), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp)); BigButton("🎤 " + stringResource(R.string.sing_find_karaoke), onKaraoke, Modifier.fillMaxWidth())
                }
                else -> {
                    val i = Lrc.indexAt(lines, positionMs)
                    Crossfade(i, label = "sing") { n ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(lines.getOrNull(n)?.text.orEmpty().ifBlank { "♪" }, fontSize = size.sp, lineHeight = (size * 1.2f).sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                            Text(lines.getOrNull(n + 1)?.text.orEmpty().ifBlank { " " }, fontSize = (size * 0.6f).sp, lineHeight = (size * 0.72f).sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}
