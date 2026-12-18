package com.ohadsam.osmusic.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.audio.EditHistory
import com.ohadsam.osmusic.core.audio.EditPlan
import com.ohadsam.osmusic.core.audio.EditRenderer
import com.ohadsam.osmusic.core.audio.PcmSource
import com.ohadsam.osmusic.core.audio.Waveform
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.edit.DecodeResult
import com.ohadsam.osmusic.edit.EditExporter
import com.ohadsam.osmusic.edit.FilePcm
import com.ohadsam.osmusic.edit.PcmDecoder
import com.ohadsam.osmusic.edit.PlanPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

/** What the editor is doing: opening the song, ready, or saving. */
sealed interface EdStatus {
    data class Loading(val pct: Int) : EdStatus
    data object Ready : EdStatus
    data class Saving(val pct: Int) : EdStatus
    data class Failed(@StringRes val msg: Int) : EdStatus
}

/** One saved piece of an edit: the new file and its length. */
data class EditedPart(val file: File, val seconds: Long)

private const val BINS = 480
private const val MIN_SEL = PcmDecoder.RATE / 10 // the selection never gets shorter than a tenth of a second

/**
 * The editor's state: the song decoded to a temporary private file, the [EditPlan] (what was done), its history for undo, the selection and the playhead.
 * Nothing here changes the original song; "save" writes a new file. The temporary files are deleted in [close].
 */
class EditorModel(private val ctx: Context, private val scope: CoroutineScope, private val source: String, private val key: String) {
    var status by mutableStateOf<EdStatus>(EdStatus.Loading(0)); private set
    var plan by mutableStateOf(EditPlan.of(0, 0)); private set
    var peaks by mutableStateOf(FloatArray(0)); private set
    var selStart by mutableStateOf(0L); private set
    var selEnd by mutableStateOf(0L); private set
    var playhead by mutableStateOf(0L); private set
    var playing by mutableStateOf(false); private set
    var busyJoin by mutableStateOf(false); private set
    val canUndo get() = history?.canUndo == true
    val canRedo get() = history?.canRedo == true
    var version by mutableStateOf(0); private set // bumps on every change so buttons re-read canUndo / canRedo

    private var history: EditHistory? = null
    private val sources = ArrayList<PcmSource>()
    private val files = ArrayList<FilePcm>()
    private val player = PlanPlayer()
    private var peaksJob: Job? = null
    private var loadJob: Job? = null
    private var exportJob: Job? = null
    val frames get() = plan.frames
    val rate = PcmDecoder.RATE

    init {
        loadJob = scope.launch {
            when (val r = PcmDecoder.decode(ctx, source, key) { p -> status = EdStatus.Loading(p) }) {
                is DecodeResult.Ready -> {
                    files += r.pcm; sources += r.pcm
                    val p = EditPlan.of(0, r.pcm.frames)
                    history = EditHistory(p); plan = p
                    selStart = p.frames * 15 / 100; selEnd = p.frames * 85 / 100
                    status = EdStatus.Ready; refreshPeaks()
                }
                DecodeResult.TooLong -> status = EdStatus.Failed(R.string.ed_too_long)
                DecodeResult.NoSpace -> status = EdStatus.Failed(R.string.ed_no_space)
                DecodeResult.Unreadable -> status = EdStatus.Failed(R.string.ed_unreadable)
            }
        }
    }

    private fun refreshPeaks() {
        peaksJob?.cancel()
        val p = plan; val src = sources.toList()
        peaksJob = scope.launch(Dispatchers.Default) {
            val job = coroutineContext[Job]
            val out = Waveform.peaks(p, src, BINS) { job?.isActive == false }
            if (job?.isActive == true) peaks = out
        }
    }

    private fun resetSelection() {
        val f = plan.frames
        selStart = f * 15 / 100; selEnd = (f * 85 / 100).coerceAtLeast(selStart + MIN_SEL).coerceAtMost(f)
        if (selEnd - selStart < MIN_SEL) { selStart = 0; selEnd = f }
        playhead = playhead.coerceIn(0, f)
    }

    /** Applies a change: it is kept for undo, the picture is redrawn and the preview (if playing) stops, as it would be playing the old version. */
    private fun commit(p: EditPlan, resetSel: Boolean = true) {
        if (p == plan) return
        stopPreview()
        history?.push(p); plan = history!!.current; version++
        if (resetSel) resetSelection()
        refreshPeaks()
    }

    fun select(start: Long, end: Long) {
        val f = plan.frames
        val s = start.coerceIn(0, (f - MIN_SEL).coerceAtLeast(0)); val e = end.coerceIn((s + MIN_SEL).coerceAtMost(f), f)
        selStart = s; selEnd = e
    }
    fun nudgeStart(deltaFrames: Long) = select(selStart + deltaFrames, selEnd)
    fun nudgeEnd(deltaFrames: Long) = select(selStart, selEnd + deltaFrames)
    fun startHere() = select(playhead, maxOf(selEnd, playhead + MIN_SEL))
    fun endHere() = select(minOf(selStart, playhead - MIN_SEL), playhead)
    fun seek(frame: Long) { val was = playing; if (was) stopPreview(); playhead = frame.coerceIn(0, plan.frames); if (was) togglePlay() }

    fun trim() = commit(plan.trim(selStart, selEnd))
    fun cut() = commit(plan.cut(selStart, selEnd))
    fun setFades(inSec: Float, outSec: Float) = commit(plan.withFades((inSec * rate).toLong(), (outSec * rate).toLong()), resetSel = false)
    fun setGain(db: Float) = commit(plan.withGain(db), resetSel = false)
    fun normalize() = scope.launch(Dispatchers.Default) { val db = EditRenderer.normalizeGainDb(plan, sources.toList()); scope.launch { commit(plan.withGain(db), resetSel = false) } }
    fun undo() { stopPreview(); history?.undo(); plan = history!!.current; version++; resetSelection(); refreshPeaks() }
    fun redo() { stopPreview(); history?.redo(); plan = history!!.current; version++; resetSelection(); refreshPeaks() }
    val changed get() = canUndo

    /** Adds another song after this one ("paste at the end"). */
    fun join(other: SongEntry, onFail: (Int) -> Unit) {
        val src = other.fileUri ?: other.file ?: return
        busyJoin = true
        scope.launch {
            when (val r = PcmDecoder.decode(ctx, src, "$key-j${sources.size}")) {
                is DecodeResult.Ready -> { files += r.pcm; sources += r.pcm; commit(plan.append(sources.size - 1, r.pcm.frames)) }
                DecodeResult.TooLong -> onFail(R.string.ed_too_long)
                DecodeResult.NoSpace -> onFail(R.string.ed_no_space)
                DecodeResult.Unreadable -> onFail(R.string.ed_unreadable)
            }
            busyJoin = false
        }
    }

    fun togglePlay(selectionOnly: Boolean = false) {
        if (playing) { stopPreview(); return }
        if (plan.frames <= 0) return
        val from = if (selectionOnly) selStart else if (playhead >= plan.frames - rate / 10) 0L else playhead
        playing = true
        player.play(plan, sources.toList(), from, if (selectionOnly) selEnd else Long.MAX_VALUE) { end ->
            scope.launch { if (end >= 0) { playing = false; playhead = if (end >= plan.frames - 1) 0L else end } }
        }
    }
    fun stopPreview() { if (playing || player.playing) { playhead = player.stop().coerceIn(0, plan.frames); playing = false } }
    /** Called a few times a second while playing to move the playhead. */
    fun tick() { if (playing) playhead = player.position.coerceIn(0, plan.frames) }

    /** Saves the whole song as one new file, or (with [splitAt]) as two files cut at that frame. The callback gets the saved files (empty when it did not work). */
    fun save(splitAt: Long?, onDone: (List<EditedPart>) -> Unit) {
        stopPreview()
        val plans = if (splitAt != null) plan.split(splitAt)?.let { listOf(it.first, it.second) } ?: listOf(plan) else listOf(plan)
        status = EdStatus.Saving(0)
        val src = sources.toList(); val stamp = System.currentTimeMillis()
        exportJob = scope.launch {
            val done = ArrayList<EditedPart>()
            for ((i, p) in plans.withIndex()) {
                val f = EditExporter.export(ctx, p, src, "e-$key-$stamp-$i") { pct -> status = EdStatus.Saving((i * 100 + pct) / plans.size) }
                if (f == null) { done.forEach { it.file.delete() }; done.clear(); break }
                done += EditedPart(f, p.frames / rate)
            }
            status = EdStatus.Ready
            onDone(done)
        }
    }
    fun cancelSave() { exportJob?.cancel(); status = EdStatus.Ready }

    /** Stops everything and deletes the temporary sound files. */
    fun close() {
        loadJob?.cancel(); peaksJob?.cancel(); exportJob?.cancel()
        player.stop()
        files.forEach { it.close(); it.file.delete() }
        files.clear(); sources.clear()
    }
}

/** "1:23.4" */
fun editTime(frames: Long, rate: Int = PcmDecoder.RATE): String {
    val tenths = frames * 10 / rate
    return "%d:%02d.%d".format(tenths / 600, tenths / 10 % 60, tenths % 10)
}

/**
 * The song editor. The picture shows the sound of the song AS EDITED (it redraws after every change); drag the two handles (or use the buttons) to choose a part, then keep it, remove it,
 * split the song at the playhead, add another song at the end, fade in and out, make it louder or quieter. Play to hear it before saving. Saving makes a NEW song; the original is not touched.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(song: SongEntry, others: List<SongEntry>, onSaved: (List<EditedPart>, split: Boolean) -> Unit, onFailedToast: (Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val source = song.fileUri ?: song.file
    val model = remember(song.id) { EditorModel(ctx.applicationContext, scope, source ?: "", song.id.filter { it.isLetterOrDigit() }.take(24).ifEmpty { "song" }) }
    DisposableEffect(model) { onDispose { model.close() } }
    LaunchedEffect(model.playing) { while (model.playing) { model.tick(); kotlinx.coroutines.delay(50) } }
    var confirmLeave by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val tryBack = { model.stopPreview(); if (model.changed) confirmLeave = true else onBack() }
    BackHandler(enabled = true, onBack = tryBack)
    val st = model.status
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(tryBack)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ed_title), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                Text(song.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        when (st) {
            is EdStatus.Loading -> Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LinearProgressIndicator(progress = { st.pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth())
                Text(stringResource(R.string.ed_loading, st.pct.coerceIn(0, 100)), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.ed_loading_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is EdStatus.Failed -> Text(stringResource(st.msg), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
            else -> {
                val f = model.frames
                Text(stringResource(R.string.ed_info, editTime(f), editTime(model.selStart), editTime(model.selEnd), editTime(model.selEnd - model.selStart)), style = MaterialTheme.typography.bodyMedium)
                WaveformView(model.peaks, f, model.selStart, model.selEnd, model.playhead, { s, e -> model.select(s, e) }, { model.seek(it) })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BigButton((if (model.playing) "⏸ " + stringResource(R.string.ed_pause) else "▶ " + stringResource(R.string.ed_play)), { model.togglePlay() }, Modifier.weight(1f))
                    OutlinedBtn("▶ " + stringResource(R.string.ed_play_sel), { model.togglePlay(true) }, Modifier.weight(1f))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle(stringResource(R.string.ed_sec_select))
                    NudgeRow(stringResource(R.string.ed_start), editTime(model.selStart), { model.nudgeStart(it * model.rate / 10L) }, stringResource(R.string.ed_start_here), { model.startHere() })
                    NudgeRow(stringResource(R.string.ed_end), editTime(model.selEnd), { model.nudgeEnd(it * model.rate / 10L) }, stringResource(R.string.ed_end_here), { model.endHere() })
                    SectionTitle(stringResource(R.string.ed_sec_cut))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedBtn("✂ " + stringResource(R.string.ed_trim), { model.trim() })
                        OutlinedBtn("🗑 " + stringResource(R.string.ed_cut), { model.cut() })
                        OutlinedBtn(if (model.busyJoin) stringResource(R.string.ed_joining) else "➕ " + stringResource(R.string.ed_join), { if (!model.busyJoin) picking = true })
                        val v = model.version
                        OutlinedBtn("↶ " + stringResource(R.string.ed_undo), { model.undo() }, Modifier.alpha(if (model.canUndo || v < 0) 1f else 0.4f))
                        OutlinedBtn("↷ " + stringResource(R.string.ed_redo), { model.redo() }, Modifier.alpha(if (model.canRedo || v < 0) 1f else 0.4f))
                    }
                    Text(stringResource(R.string.ed_cut_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SectionTitle(stringResource(R.string.ed_sec_fade))
                    FadeSliders(model)
                    SectionTitle(stringResource(R.string.ed_sec_save))
                    Text(stringResource(R.string.ed_save_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BigButton("💾 " + stringResource(R.string.ed_save), { model.save(null) { parts -> if (parts.isEmpty()) onFailedToast(R.string.ed_save_failed) else onSaved(parts, false) } }, Modifier.fillMaxWidth())
                    OutlinedBtn("✂ " + stringResource(R.string.ed_save_split), { val at = model.playhead; if (at <= 0 || at >= model.frames) onFailedToast(R.string.ed_split_where) else model.save(at) { parts -> if (parts.isEmpty()) onFailedToast(R.string.ed_save_failed) else onSaved(parts, true) } }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
    if (st is EdStatus.Saving) AlertDialog(onDismissRequest = {}, title = { Text(stringResource(R.string.ed_saving)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { LinearProgressIndicator(progress = { st.pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth()); Text(stringResource(R.string.karaoke_percent, st.pct.coerceIn(0, 100))) } },
        confirmButton = { TextButton(onClick = { model.cancelSave() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.karaoke_cancel)) } })
    if (confirmLeave) AlertDialog(onDismissRequest = { confirmLeave = false }, title = { Text(stringResource(R.string.ed_leave_title)) }, text = { Text(stringResource(R.string.ed_leave_body)) },
        confirmButton = { TextButton(onClick = { confirmLeave = false; onBack() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ed_leave)) } },
        dismissButton = { TextButton(onClick = { confirmLeave = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ed_stay)) } })
    if (picking) JoinPicker(others.filter { it.id != song.id }, onPick = { picking = false; model.join(it, onFailedToast) }, onClose = { picking = false })
}

@Composable private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 6.dp)) }

/** A label with its time and four small steps (back or forward a second, back or forward a tenth) plus "use the playhead". */
@Composable
private fun NudgeRow(label: String, value: String, onStep: (Int) -> Unit, hereLabel: String, onHere: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("$label  $value", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onHere, Modifier.heightIn(min = 48.dp)) { Text(hereLabel) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((t, d) in listOf("−1s" to -10, "−0.1" to -1, "+0.1" to 1, "+1s" to 10)) {
                FilledTonalButton(onClick = { onStep(d) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 2.dp), shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(t, maxLines = 1) }
            }
        }
    }
}

@Composable
private fun FadeSliders(model: EditorModel) {
    val r = model.rate.toFloat()
    var fin by remember(model.version) { mutableStateOf(model.plan.fadeInFrames / r) }
    var fout by remember(model.version) { mutableStateOf(model.plan.fadeOutFrames / r) }
    var gain by remember(model.version) { mutableStateOf(model.plan.gainDb) }
    val maxFade = (model.frames / r / 2).coerceIn(0.5f, 10f)
    Text(stringResource(R.string.ed_fade_in, "%.1f".format(fin)), style = MaterialTheme.typography.bodyMedium)
    Slider(fin.coerceAtMost(maxFade), { fin = it }, valueRange = 0f..maxFade, onValueChangeFinished = { model.setFades(fin, fout) })
    Text(stringResource(R.string.ed_fade_out, "%.1f".format(fout)), style = MaterialTheme.typography.bodyMedium)
    Slider(fout.coerceAtMost(maxFade), { fout = it }, valueRange = 0f..maxFade, onValueChangeFinished = { model.setFades(fin, fout) })
    Text(stringResource(R.string.ed_gain, "%+.0f".format(gain)), style = MaterialTheme.typography.bodyMedium)
    Slider(gain, { gain = it }, valueRange = -12f..12f, steps = 23, onValueChangeFinished = { model.setGain(gain) })
    OutlinedBtn("🔊 " + stringResource(R.string.ed_normalize), { model.normalize() }, Modifier.fillMaxWidth())
}

@Composable
private fun JoinPicker(list: List<SongEntry>, onPick: (SongEntry) -> Unit, onClose: () -> Unit) {
    val usable = remember(list) { list.filter { it.fileUri != null || it.file != null } }
    AlertDialog(onDismissRequest = onClose, title = { Text(stringResource(R.string.ed_join_title)) },
        text = {
            if (usable.isEmpty()) Text(stringResource(R.string.ed_join_none))
            else LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(usable, key = { it.id }) { s ->
                    Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { onPick(s) }.padding(vertical = 8.dp)) {
                        Text(s.title, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                        if (s.artist.isNotBlank()) Text(s.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.karaoke_cancel)) } })
}

/** The picture of the sound with a selection (two draggable handles), the playhead (tap anywhere to move it) and dimmed sound outside the selection. */
@Composable
fun WaveformView(peaks: FloatArray, frames: Long, selStart: Long, selEnd: Long, playhead: Long, onSelect: (Long, Long) -> Unit, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val on = MaterialTheme.colorScheme.primary; val off = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
    val handle = MaterialTheme.colorScheme.secondary; val head = MaterialTheme.colorScheme.onSurface
    val bg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val total = rememberUpdatedState(frames.coerceAtLeast(1)); val s0 = rememberUpdatedState(selStart); val e0 = rememberUpdatedState(selEnd)
    val desc = stringResource(R.string.ed_wave_desc, editTime(selStart), editTime(selEnd))
    Canvas(modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(12.dp)).semantics { contentDescription = desc }
        .pointerInput(Unit) { detectTapGestures { o -> onSeek((o.x / size.width * total.value).toLong()) } }
        .pointerInput(Unit) {
            var which = 0
            detectDragGestures(
                onDragStart = { o -> val a = s0.value.toFloat() / total.value * size.width; val b = e0.value.toFloat() / total.value * size.width; which = if (kotlin.math.abs(o.x - a) <= kotlin.math.abs(o.x - b)) 0 else 1 },
                onDrag = { ch, _ ->
                    ch.consume()
                    val f = (ch.position.x / size.width * total.value).toLong().coerceIn(0, total.value)
                    if (which == 0) onSelect(f, e0.value) else onSelect(s0.value, f)
                })
        }) {
        val w = size.width; val h = size.height; val mid = h / 2
        drawRect(bg)
        val a = selStart.toFloat() / total.value * w; val b = selEnd.toFloat() / total.value * w
        if (peaks.isNotEmpty()) {
            val step = 3.dp.toPx(); var x = 0f
            while (x < w) {
                val p = peaks[(x / w * peaks.size).toInt().coerceIn(0, peaks.size - 1)]
                val half = (p * mid * 0.92f).coerceAtLeast(1.5f)
                drawLine(if (x in a..b) on else off, Offset(x, mid - half), Offset(x, mid + half), strokeWidth = 2.dp.toPx())
                x += step
            }
        }
        for (x in listOf(a, b)) {
            drawLine(handle, Offset(x, 0f), Offset(x, h), strokeWidth = 3.dp.toPx())
            drawCircle(handle, 11.dp.toPx(), Offset(x, 14.dp.toPx())); drawCircle(handle, 11.dp.toPx(), Offset(x, h - 14.dp.toPx()))
        }
        val px = playhead.toFloat() / total.value * w
        drawLine(head, Offset(px, 0f), Offset(px, h), strokeWidth = 2.dp.toPx())
    }
}
