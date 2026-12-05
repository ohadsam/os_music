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
import com.ohadsam.osmusic.core.sleep.SleepPlan

/** The bedtime dialog: how long until the music ends, how slowly the volume falls, how low it goes (silence or a quiet level) and what happens at the end. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BedtimeDialog(initial: SleepPlan, running: Boolean, onStart: (SleepPlan) -> Unit, onCancelTimer: () -> Unit, onClose: () -> Unit, onAtEnd: (Boolean) -> Unit = {}) {
    var plan by remember { mutableStateOf(initial.sane()) }
    fun set(p: SleepPlan) { plan = p.sane() }
    val min = stringResource(R.string.bed_min)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.bed_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { // the two quick ones: no minutes to choose
                    AppChip(false, { onAtEnd(true); onClose() }, { Text("⏹ " + stringResource(R.string.sleep_end_song)) })
                    AppChip(false, { onAtEnd(false); onClose() }, { Text("⏹ " + stringResource(R.string.sleep_end_list)) })
                }
                Text(stringResource(R.string.bed_total), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SleepPlan.MINUTES.forEach { m -> AppChip(plan.minutes == m, { set(plan.copy(minutes = m)) }, { Text(min.format(m)) }) } }
                Text(stringResource(R.string.bed_fade), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (SleepPlan.FADES.filter { it < plan.minutes } + plan.minutes).distinct().forEach { m ->
                        AppChip(plan.fadeMinutes == m, { set(plan.copy(fadeMinutes = m)) }, { Text(if (m == plan.minutes) stringResource(R.string.bed_whole) else min.format(m)) })
                    }
                }
                Text(stringResource(R.string.bed_floor), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SleepPlan.FLOORS.forEach { f -> AppChip(plan.floorPct == f, { set(plan.copy(floorPct = f)) }, { Text(if (f == 0) stringResource(R.string.bed_silence) else stringResource(R.string.bed_percent, f)) }) } }
                Text(stringResource(R.string.bed_end), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppChip(plan.stopAtEnd, { set(plan.copy(stopAtEnd = true)) }, { Text(stringResource(R.string.bed_end_stop)) })
                    AppChip(!plan.stopAtEnd, { set(plan.copy(stopAtEnd = false)) }, { Text(stringResource(R.string.bed_end_keep)) })
                }
                val low = if (plan.floorPct == 0) stringResource(R.string.bed_silence) else stringResource(R.string.bed_percent, plan.floorPct)
                Text(stringResource(if (plan.stopAtEnd) R.string.bed_sum_stop else R.string.bed_sum_keep, plan.fadeMinutes, low, plan.minutes), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onStart(plan); onClose() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bed_start)) } },
        dismissButton = {
            Row { if (running) TextButton(onClick = { onCancelTimer(); onClose() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bed_cancel)) }
                TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bed_close)) } }
        },
    )
}

/** Quick volume buttons: mute / unmute and three fixed levels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickVolume(volume: Float, onVolume: (Float) -> Unit) {
    var before by rememberSaveable { mutableStateOf(0.5f) }
    val muted = volume <= 0.001f
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppChip(muted, { if (muted) onVolume(before) else { before = volume; onVolume(0f) } }, { Text("🔇 " + stringResource(if (muted) R.string.unmute else R.string.mute)) })
        listOf(0.25f, 0.5f, 1f).forEach { v -> AppChip(!muted && kotlin.math.abs(volume - v) < 0.02f, { onVolume(v) }, { Text(stringResource(R.string.bed_percent, (v * 100).toInt())) }) }
    }
}
