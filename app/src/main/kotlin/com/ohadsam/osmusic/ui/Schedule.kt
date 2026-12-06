package com.ohadsam.osmusic.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.schedule.Schedule
import com.ohadsam.osmusic.core.schedule.ScheduleMath
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/** What the person can pick as the thing to play: a label and the stored key (`radio:..`, `mix:..`, `list:..`). */
class ScheduleSource(val key: String, val label: String)

class ScheduleActions(val onChange: (List<Schedule>, List<String>) -> Unit = { _, _ -> }, val onBack: () -> Unit = {}, val newId: () -> String = { "s" + System.nanoTime() })

private val DAY_ORDER = listOf(DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)

@Composable
private fun daysText(days: Int, locale: Locale): String = when (days) {
    0 -> stringResource(R.string.sched_once)
    Schedule.EVERY_DAY -> stringResource(R.string.sched_every_day)
    Schedule.WEEKDAYS -> stringResource(R.string.sched_weekdays)
    else -> DAY_ORDER.filter { days and Schedule.dayBit(it) != 0 }.joinToString(" ") { it.getDisplayName(TextStyle.SHORT, locale) }
}

private fun two(n: Int) = n.toString().padStart(2, '0')

/** The list of scheduled plays: a time, what plays, when, and an on/off switch. Tap a row to edit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleScreen(items: List<Schedule>, sources: List<ScheduleSource>, locale: Locale, a: ScheduleActions, now: Long = System.currentTimeMillis(), shabbatSongKey: String? = null) {
    var edit by remember { mutableStateOf<Schedule?>(null) }
    var creating by remember { mutableStateOf(false) }
    var shabbat by remember { mutableStateOf(false) }
    var songKind by remember { mutableStateOf("") } // "alarm" or "shabbat": the two song presets
    val firstSong = sources.firstOrNull { it.key.startsWith("song:") }?.key
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BackPill(a.onBack)
            Text(stringResource(R.string.sched_title), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        }
        BigButton("＋ " + stringResource(R.string.sched_new), { creating = true }, Modifier.fillMaxWidth())
        OutlinedBtn("🕯 " + stringResource(R.string.sched_shabbat), { shabbat = true; creating = true }, Modifier.fillMaxWidth())
        if (firstSong != null) {
            OutlinedBtn("⏰ " + stringResource(R.string.sched_song_alarm), { songKind = "alarm"; creating = true }, Modifier.fillMaxWidth())
            OutlinedBtn("🎶 " + stringResource(R.string.sched_shabbat_song), { songKind = "shabbat"; creating = true }, Modifier.fillMaxWidth())
        }
        if (items.isEmpty()) EmptyState(Scene.Schedule, stringResource(R.string.sched_empty))
        else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items.sortedWith(compareBy({ it.hour }, { it.minute })), key = { it.id }) { s ->
                val next = ScheduleMath.next(s, now, ZoneId.systemDefault())
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)).clickable(role = Role.Button) { edit = s }.padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("${two(s.hour)}:${two(s.minute)}", style = MaterialTheme.typography.headlineMedium, color = if (s.enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(s.name.ifEmpty { sources.firstOrNull { it.key == s.source }?.label ?: "" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(daysText(s.days, locale), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (next != null) Text(stringResource(R.string.sched_next, java.time.Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).let { it.dayOfWeek.getDisplayName(TextStyle.SHORT, locale) + " " + two(it.hour) + ":" + two(it.minute) }), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    val cd = stringResource(R.string.sched_on_cd)
                    Switch(checked = s.enabled, onCheckedChange = { on -> a.onChange(items.map { if (it.id == s.id) it.copy(enabled = on) else it }, emptyList()) }, Modifier.semantics { contentDescription = cd })
                }
            }
        }
    }
    val shabbatName = stringResource(R.string.sched_shabbat)
    val alarmName = stringResource(R.string.sched_song_alarm); val shabbatSongName = stringResource(R.string.sched_shabbat_song)
    val target = edit ?: if (creating) { if (songKind == "alarm") Schedule.alarm(a.newId(), alarmName, firstSong.orEmpty()) else if (songKind == "shabbat") Schedule.shabbatSong(a.newId(), shabbatSongName, shabbatSongKey ?: firstSong.orEmpty()) else if (shabbat) Schedule.shabbatEve(a.newId(), shabbatName, sources.firstOrNull()?.key.orEmpty()) else Schedule(a.newId(), source = sources.firstOrNull()?.key.orEmpty(), days = Schedule.WEEKDAYS) } else null
    if (target != null) ScheduleDialog(target, isNew = edit == null, sources, locale,
        onSave = { s -> a.onChange(if (items.any { it.id == s.id }) items.map { if (it.id == s.id) s else it } else items + s, emptyList()); edit = null; creating = false; shabbat = false; songKind = "" },
        onDelete = { a.onChange(items.filter { it.id != target.id }, listOf(target.id)); edit = null; creating = false; shabbat = false; songKind = "" },
        onClose = { edit = null; creating = false; shabbat = false; songKind = "" })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleDialog(initial: Schedule, isNew: Boolean, sources: List<ScheduleSource>, locale: Locale, onSave: (Schedule) -> Unit, onDelete: () -> Unit, onClose: () -> Unit) {
    var s by remember { mutableStateOf(initial.sane().copy(enabled = true)) }
    val min = stringResource(R.string.bed_min)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(if (isNew) R.string.sched_new else R.string.sched_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(s.name, { s = s.copy(name = it.take(40)) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.sched_name)) })
                Text(stringResource(R.string.sched_time), style = MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Stepper(two(s.hour), { s = s.copy(hour = (s.hour + 1) % 24) }, { s = s.copy(hour = (s.hour + 23) % 24) }, stringResource(R.string.sched_hour))
                    Text(" : ", style = MaterialTheme.typography.headlineMedium)
                    Stepper(two(s.minute), { s = s.copy(minute = (s.minute + 5) % 60) }, { s = s.copy(minute = (s.minute + 55) % 60) }, stringResource(R.string.sched_minute))
                }
                Text(stringResource(R.string.sched_days), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DAY_ORDER.forEach { d -> AppChip(s.days and Schedule.dayBit(d) != 0, { s = s.copy(days = s.days xor Schedule.dayBit(d)) }, { Text(d.getDisplayName(TextStyle.SHORT, locale)) }) }
                }
                Text(daysText(s.days, locale), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.sched_source), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sources.forEach { src -> AppChip(s.source == src.key, { s = s.copy(source = src.key) }, { Text(src.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }) }
                }
                Text(stringResource(R.string.sched_fade), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Schedule.FADES.forEach { m -> AppChip(s.fadeInMin == m, { s = s.copy(fadeInMin = m) }, { Text(if (m == 0) stringResource(R.string.sched_none) else min.format(m)) }) }
                }
                Text(stringResource(R.string.sched_stop), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Schedule.STOPS.forEach { m -> AppChip(s.stopAfterMin == m, { s = s.copy(stopAfterMin = m) }, { Text(if (m == 0) stringResource(R.string.sched_never) else min.format(m)) }) }
                }
                Text(stringResource(R.string.sched_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(s.sane()) }, enabled = s.source.isNotEmpty(), modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.sched_save)) } },
        dismissButton = {
            Row {
                if (!isNew) TextButton(onClick = onDelete, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.sched_delete), color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bed_close)) }
            }
        },
    )
}

/** A number with a big plus above and minus below (hours and minutes). */
@Composable
private fun Stepper(text: String, up: () -> Unit, down: () -> Unit, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = up, Modifier.size(52.dp).semantics { contentDescription = "$label +" }, contentPadding = PaddingValues(0.dp)) { Text("▲") }
        Text(text, style = MaterialTheme.typography.headlineLarge)
        TextButton(onClick = down, Modifier.size(52.dp).semantics { contentDescription = "$label -" }, contentPadding = PaddingValues(0.dp)) { Text("▼") }
    }
}
