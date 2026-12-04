package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

/** The in-app user guide: short collapsible sections (one line each when closed). Grows with every feature. */
@Composable
fun GuideScreen() {
    val sections = listOf(
        R.string.guide_1_title to R.string.guide_1_body, R.string.guide_2_title to R.string.guide_2_body,
        R.string.guide_3_title to R.string.guide_3_body, R.string.guide_4_title to R.string.guide_4_body,
        R.string.guide_5_title to R.string.guide_5_body, R.string.guide_6_title to R.string.guide_6_body, R.string.guide_7_title to R.string.guide_7_body, R.string.guide_8_title to R.string.guide_8_body, R.string.guide_9_title to R.string.guide_9_body, R.string.guide_10_title to R.string.guide_10_body, R.string.guide_11_title to R.string.guide_11_body, R.string.guide_12_title to R.string.guide_12_body, R.string.guide_13_title to R.string.guide_13_body, R.string.guide_14_title to R.string.guide_14_body, R.string.guide_15_title to R.string.guide_15_body, R.string.guide_16_title to R.string.guide_16_body, R.string.guide_17_title to R.string.guide_17_body, R.string.guide_18_title to R.string.guide_18_body, R.string.guide_19_title to R.string.guide_19_body, R.string.guide_20_title to R.string.guide_20_body, R.string.guide_21_title to R.string.guide_21_body,
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.guide_title), style = MaterialTheme.typography.headlineSmall)
        sections.forEachIndexed { i, (t, b) ->
            var open by rememberSaveable { mutableStateOf(i == 0) }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    TextButton(onClick = { open = !open }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(t), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(if (open) "−" else "+", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    if (open) Text(stringResource(b), Modifier.padding(bottom = 16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
