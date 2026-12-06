package com.ohadsam.osmusic.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.lyrics.Lrc
import com.ohadsam.osmusic.core.lyrics.LrcLine

/** Live (karaoke) lyrics under the player: the line being sung big, the one before and after dim. Off until the person switches it on (it asks lrclib.net about the song). */
@Composable
fun LiveLyricsCard(enabled: Boolean, onEnable: () -> Unit, loading: Boolean, lines: List<LrcLine>?, positionMs: Long) {
    Card(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                !enabled -> {
                    Text(stringResource(R.string.live_lyrics_ask), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    OutlinedBtn(stringResource(R.string.live_lyrics_on), onEnable, Modifier.fillMaxWidth())
                }
                loading -> Text(stringResource(R.string.live_lyrics_loading), color = MaterialTheme.colorScheme.onSurfaceVariant)
                lines.isNullOrEmpty() -> Text(stringResource(R.string.live_lyrics_none), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                else -> {
                    val i = Lrc.indexAt(lines, positionMs)
                    Crossfade(i, label = "lrc") { n ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(lines.getOrNull(n - 1)?.text.orEmpty().ifBlank { " " }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.Center)
                            Text(lines.getOrNull(n)?.text.orEmpty().ifBlank { "♪" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                            Text(lines.getOrNull(n + 1)?.text.orEmpty().ifBlank { " " }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
