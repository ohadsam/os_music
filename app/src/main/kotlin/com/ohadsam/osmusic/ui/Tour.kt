package com.ohadsam.osmusic.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** The first-run welcome as three short steps (what lives here, the player, the look) with Next / Back, so nothing is a wall of text. [onDone] runs on the last step or when it is dismissed. */
@Composable
fun WelcomeTour(onDone: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    val steps = listOf("🎵" to R.string.welcome_body, "🎧" to R.string.tour_player, "👆" to R.string.tour_look)
    val last = step == steps.lastIndex
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(stringResource(R.string.welcome_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedContent(step, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tour") { n ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(steps[n].first, style = MaterialTheme.typography.displaySmall)
                        Text(stringResource(steps[n].second))
                    }
                }
                Text(stringResource(R.string.tour_step, step + 1, steps.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { if (last) onDone() else step++ }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (last) R.string.welcome_ok else R.string.tour_next)) } },
        dismissButton = { if (step > 0) TextButton(onClick = { step-- }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.tour_back)) } },
    )
}
