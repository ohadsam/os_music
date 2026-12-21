package com.ohadsam.osmusic.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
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
import com.ohadsam.osmusic.core.audio.Fx
import com.ohadsam.osmusic.core.audio.Layer
import com.ohadsam.osmusic.core.audio.Silence
import com.ohadsam.osmusic.core.audio.TimeStretch
import com.ohadsam.osmusic.core.audio.PcmSource
import com.ohadsam.osmusic.core.audio.Waveform
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.edit.DecodeResult
import com.ohadsam.osmusic.edit.EditExporter
import com.ohadsam.osmusic.edit.FilePcm
import com.ohadsam.osmusic.edit.MicRecorder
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
    var stretching by mutableStateOf(false); private set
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
    private val names = HashMap<Int, String>()
    private var mic: MicRecorder? = null
    private var micFile: File? = null
    private var recStart = 0L
    var recording by mutableStateOf(false); private set
    /** What a layer is called (the song it came from, or "My voice"). */
    fun layerName(src: Int) = names[src].orEmpty()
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
        if (p == plan || recording) return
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
    fun reverse() = commit(plan.reverse(selStart, selEnd))
    /** Shortens every quiet stretch (under -45 dB for 0.4 s) to 0.15 s; [onResult] gets how many were found (0 = none). */
    fun removeSilences(onResult: (Int) -> Unit) = scope.launch(Dispatchers.Default) {
        val found = Silence.ranges(plan, sources.toList())
        if (found.isEmpty()) { scope.launch { onResult(0) }; return@launch }
        val next = Silence.shorten(plan, found, rate * 15L / 100)
        scope.launch { commit(next); onResult(found.size) }
    }
    fun setFades(inSec: Float, outSec: Float) = commit(plan.withFades((inSec * rate).toLong(), (outSec * rate).toLong()), resetSel = false)
    fun setFx(fx: Fx) = commit(plan.withFx(fx), resetSel = false)
    fun setGain(db: Float) = commit(plan.withGain(db), resetSel = false)
    fun normalize() = scope.launch(Dispatchers.Default) { val db = EditRenderer.normalizeGainDb(plan, sources.toList()); scope.launch { commit(plan.withGain(db), resetSel = false) } }
    fun undo() { if (recording) return; stopPreview(); history?.undo(); plan = history!!.current; version++; resetSelection(); refreshPeaks() }
    fun redo() { if (recording) return; stopPreview(); history?.redo(); plan = history!!.current; version++; resetSelection(); refreshPeaks() }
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
        if (recording) return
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
        finishRecording(); stopPreview()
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
    /** Puts another library song under this one, starting at the white line (quieter by 6 dB to begin with). */
    fun addSongLayer(other: SongEntry, onFail: (Int) -> Unit) {
        val src = other.fileUri ?: other.file ?: return
        if (recording) return
        busyJoin = true
        scope.launch {
            when (val r = PcmDecoder.decode(ctx, src, "$key-l${sources.size}")) {
                is DecodeResult.Ready -> { files += r.pcm; sources += r.pcm; names[sources.size - 1] = other.title; commit(plan.addLayer(Layer(sources.size - 1, playhead, -6f)), resetSel = false) }
                DecodeResult.TooLong -> onFail(R.string.ed_too_long)
                DecodeResult.NoSpace -> onFail(R.string.ed_no_space)
                DecodeResult.Unreadable -> onFail(R.string.ed_unreadable)
            }
            busyJoin = false
        }
    }
    fun setLayerGain(i: Int, db: Float) { plan.layers.getOrNull(i)?.let { commit(plan.withLayer(i, it.copy(gainDb = db.coerceIn(-24f, 12f))), resetSel = false) } }
    fun moveLayer(i: Int, deltaMs: Int) { plan.layers.getOrNull(i)?.let { commit(plan.withLayer(i, it.copy(atFrame = it.atFrame + deltaMs.toLong() * rate / 1000)), resetSel = false) } }
    fun removeLayer(i: Int) = commit(plan.removeLayer(i), resetSel = false)

    /** Starts the microphone and, at the same moment, plays the song from the white line (so the person can sing along). The caller has checked the permission. */
    fun startRecording(voiceName: String, onFail: (Int) -> Unit) {
        if (recording || plan.frames <= 0) return
        stopPreview()
        if (ctx.cacheDir.usableSpace < 100_000_000L) { onFail(R.string.ed_no_space); return }
        val from = if (playhead >= plan.frames - rate) 0L else playhead
        val f = File(PcmDecoder.dir(ctx), "$key-mic${System.nanoTime()}.pcm")
        val m = MicRecorder(f)
        if (!m.start(plan.frames - from) { scope.launch { finishRecording(voiceName) } }) { f.delete(); onFail(R.string.ed_mic_failed); return }
        mic = m; micFile = f; recStart = from; recording = true; pendingName = voiceName
        playing = true
        player.play(plan, sources.toList(), from) { end -> scope.launch { if (end >= 0) playing = false } }
    }
    private var pendingName = ""
    fun stopRecording() = finishRecording(pendingName)
    private fun finishRecording(name: String = pendingName) {
        if (!recording) return
        recording = false
        val n = mic?.stop() ?: 0L; mic = null
        stopPreview()
        val f = micFile; micFile = null
        if (f == null) return
        if (n >= rate / 5) {
            val pcm = FilePcm(f); files += pcm; sources += pcm; names[sources.size - 1] = name
            commit(plan.addLayer(Layer(sources.size - 1, recStart, 0f)), resetSel = false)
        } else f.delete()
    }

    /**
     * Changes the speed without changing the pitch ([speed] 1.25 = 25 % faster). Everything is mixed first (cuts, layers, fades, volume, effects) into one new temporary sound, which is then
     * stretched into another; the plan becomes just that sound, so it is one undo step back to what it was before.
     */
    fun changeSpeed(speed: Float, onFail: (Int) -> Unit) {
        if (recording || stretching || speed <= 0f || kotlin.math.abs(speed - 1f) < 0.01f) return
        stopPreview(); stretching = true
        val p = plan; val src = sources.toList(); val ratio = 1.0 / speed; val idx = sources.size
        scope.launch {
            val job = coroutineContext[Job]
            val res = kotlinx.coroutines.withContext(Dispatchers.IO) {
                val need = p.frames * 4 * (1 + ratio) * 1.2 + 50_000_000
                if (ctx.cacheDir.usableSpace < need) return@withContext -1
                val mixFile = File(PcmDecoder.dir(ctx), "$key-mix$idx.pcm"); val outFile = File(PcmDecoder.dir(ctx), "$key-st$idx.pcm")
                var ok = false
                try {
                    java.io.BufferedOutputStream(mixFile.outputStream(), 1 shl 16).use { os ->
                        EditRenderer.render(p, src, 0, stop = { job?.isActive == false }) { b, n -> val by = ByteArray(n * 4); for (i in 0 until n * 2) { by[i * 2] = b[i].toByte(); by[i * 2 + 1] = (b[i].toInt() shr 8).toByte() }; os.write(by) }
                    }
                    if (job?.isActive == false) return@withContext -2
                    val mixed = FilePcm(mixFile)
                    try {
                        java.io.BufferedOutputStream(outFile.outputStream(), 1 shl 16).use { os ->
                            TimeStretch.run(mixed, ratio, stop = { job?.isActive == false }) { b, n -> val by = ByteArray(n * 4); for (i in 0 until n * 2) { by[i * 2] = b[i].toByte(); by[i * 2 + 1] = (b[i].toInt() shr 8).toByte() }; os.write(by) }
                        }
                    } finally { mixed.close() }
                    if (job?.isActive == false) return@withContext -2
                    ok = true; 0
                } catch (e: Exception) { -3 } finally { mixFile.delete(); if (!ok) outFile.delete() }
            }
            if (res == 0) {
                val pcm = FilePcm(File(PcmDecoder.dir(ctx), "$key-st$idx.pcm")); files += pcm; sources += pcm
                commit(EditPlan.of(sources.size - 1, pcm.frames))
            } else if (res == -1) onFail(R.string.ed_no_space) else if (res == -3) onFail(R.string.ed_save_failed)
            stretching = false
        }
    }

    fun cancelSave() { exportJob?.cancel(); status = EdStatus.Ready }

    /** Stops everything and deletes the temporary sound files. */
    fun close() {
        loadJob?.cancel(); peaksJob?.cancel(); exportJob?.cancel()
        recording = false; mic?.stop(); micFile?.delete()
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
fun EditorScreen(song: SongEntry, others: List<SongEntry>, onSaved: (List<EditedPart>, split: Boolean) -> Unit, onFailedToast: (Int) -> Unit, onBack: () -> Unit, showEffects: Boolean = true) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val source = song.fileUri ?: song.file
    val model = remember(song.id) { EditorModel(ctx.applicationContext, scope, source ?: "", song.id.filter { it.isLetterOrDigit() }.take(24).ifEmpty { "song" }) }
    DisposableEffect(model) { onDispose { model.close() } }
    LaunchedEffect(model.playing) { while (model.playing) { model.tick(); kotlinx.coroutines.delay(50) } }
    var confirmLeave by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var pickingLayer by remember { mutableStateOf(false) }
    var recTip by remember { mutableStateOf(false) }
    val voiceName = stringResource(R.string.ed_my_voice)
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) model.startRecording(voiceName, onFailedToast) else onFailedToast(R.string.ed_mic_denied) }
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
                        OutlinedBtn("⏪ " + stringResource(R.string.ed_reverse), { model.reverse() })
                        OutlinedBtn("🔇 " + stringResource(R.string.ed_rm_silence), { model.removeSilences { n -> onFailedToast(if (n == 0) R.string.ed_no_silence else R.string.ed_silence_done) } })
                        OutlinedBtn(if (model.busyJoin) stringResource(R.string.ed_joining) else "➕ " + stringResource(R.string.ed_join), { if (!model.busyJoin) picking = true })
                        val v = model.version
                        OutlinedBtn("↶ " + stringResource(R.string.ed_undo), { model.undo() }, Modifier.alpha(if (model.canUndo || v < 0) 1f else 0.4f))
                        OutlinedBtn("↷ " + stringResource(R.string.ed_redo), { model.redo() }, Modifier.alpha(if (model.canRedo || v < 0) 1f else 0.4f))
                    }
                    Text(stringResource(R.string.ed_cut_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SectionTitle(stringResource(R.string.ed_sec_fade))
                    FadeSliders(model)
                    SectionTitle(stringResource(R.string.ed_sec_layers))
                    Text(stringResource(R.string.ed_layer_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (model.recording) BigButton("⏹ " + stringResource(R.string.ed_stop_rec), { model.stopRecording() })
                        else OutlinedBtn("🎤 " + stringResource(R.string.ed_record), { recTip = true })
                        OutlinedBtn(if (model.busyJoin) stringResource(R.string.ed_joining) else "🎵 " + stringResource(R.string.ed_add_layer), { if (!model.busyJoin && !model.recording) pickingLayer = true })
                    }
                    if (model.recording) Text("🔴 " + stringResource(R.string.ed_recording), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    model.plan.layers.forEachIndexed { i, l -> LayerRow(model.layerName(l.src), l.atFrame, l.gainDb, { model.setLayerGain(i, it) }, { model.moveLayer(i, it) }, { model.removeLayer(i) }) }
                    if (model.plan.layers.any { model.layerName(it.src) == voiceName }) Text(stringResource(R.string.ed_voice_late), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (showEffects) {
                        SectionTitle(stringResource(R.string.ed_sec_fx))
                        var fxOpen by remember { mutableStateOf(model.plan.fx != Fx()) }
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.ed_fx_toggle), Modifier.weight(1f).padding(end = 12.dp))
                            Switch(checked = fxOpen, onCheckedChange = { fxOpen = it })
                        }
                        if (fxOpen) FxControls(model, onFailedToast) else if (!model.plan.fx.isOff) Text(stringResource(R.string.ed_fx_active), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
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
    if (recTip) AlertDialog(onDismissRequest = { recTip = false }, title = { Text(stringResource(R.string.ed_rec_title)) }, text = { Text(stringResource(R.string.ed_rec_body)) },
        confirmButton = { TextButton(onClick = { recTip = false; if (ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) model.startRecording(voiceName, onFailedToast) else micLauncher.launch(android.Manifest.permission.RECORD_AUDIO) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ed_rec_start)) } },
        dismissButton = { TextButton(onClick = { recTip = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.karaoke_cancel)) } })
    if (pickingLayer) JoinPicker(others.filter { it.id != song.id }, onPick = { pickingLayer = false; model.addSongLayer(it, onFailedToast) }, onClose = { pickingLayer = false }, title = R.string.ed_layer_title)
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

/** One extra sound on top of the song: its name, where it starts, its volume, small moves in time (for lining up a recorded voice) and remove. */
@Composable
private fun LayerRow(name: String, at: Long, gainDb: Float, onGain: (Float) -> Unit, onMove: (Int) -> Unit, onRemove: () -> Unit) {
    var g by remember(gainDb) { mutableStateOf(gainDb) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(stringResource(R.string.ed_layer_at, if (at < 0) "-" + editTime(-at) else editTime(at)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onRemove, Modifier.heightIn(min = 48.dp)) { Text("✕ " + stringResource(R.string.ed_layer_remove)) }
        }
        Text(stringResource(R.string.ed_gain, "%+.0f".format(g)), style = MaterialTheme.typography.bodySmall)
        Slider(g, { g = it }, valueRange = -24f..12f, steps = 35, onValueChangeFinished = { onGain(g) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((t, d) in listOf("−0.5s" to -500, "−0.05" to -50, "+0.05" to 50, "+0.5s" to 500)) {
                FilledTonalButton(onClick = { onMove(d) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 2.dp), shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(t, maxLines = 1) }
            }
        }
    }
}

/** Echo, reverb, bass and treble: each slider applies when let go (so it can be undone and heard with Play). */
@Composable
private fun FxControls(model: EditorModel, onFail: (Int) -> Unit) {
    val fx = model.plan.fx
    var speed by remember(model.version) { mutableStateOf(1f) }
    var echo by remember(model.version) { mutableStateOf(fx.echoMix) }; var ms by remember(model.version) { mutableStateOf(fx.echoMs.toFloat()) }; var rep by remember(model.version) { mutableStateOf(fx.echoFeedback) }
    var rev by remember(model.version) { mutableStateOf(fx.reverbMix) }; var room by remember(model.version) { mutableStateOf(fx.reverbRoom) }
    var pitch by remember(model.version) { mutableStateOf(fx.pitchSemis) }
    var even by remember(model.version) { mutableStateOf(fx.evenOut) }
    var bass by remember(model.version) { mutableStateOf(fx.bassDb) }; var treble by remember(model.version) { mutableStateOf(fx.trebleDb) }
    fun apply() = model.setFx(Fx(echo, ms.toInt(), rep, rev, room, bass, treble, pitch, even))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(R.string.ed_pitch, "%+.0f".format(pitch)), style = MaterialTheme.typography.bodyMedium)
        Slider(pitch, { pitch = it }, valueRange = -12f..12f, steps = 23, onValueChangeFinished = { apply() })
        Text(stringResource(R.string.ed_echo, (echo * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
        Slider(echo, { echo = it }, valueRange = 0f..1f, onValueChangeFinished = { apply() })
        if (echo > 0f) {
            Text(stringResource(R.string.ed_echo_ms, ms.toInt()), style = MaterialTheme.typography.bodySmall)
            Slider(ms, { ms = it }, valueRange = 100f..800f, onValueChangeFinished = { apply() })
            Text(stringResource(R.string.ed_echo_rep, (rep * 100).toInt()), style = MaterialTheme.typography.bodySmall)
            Slider(rep, { rep = it }, valueRange = 0f..0.7f, onValueChangeFinished = { apply() })
        }
        Text(stringResource(R.string.ed_reverb, (rev * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
        Slider(rev, { rev = it }, valueRange = 0f..1f, onValueChangeFinished = { apply() })
        if (rev > 0f) {
            Text(stringResource(R.string.ed_room, (room * 100).toInt()), style = MaterialTheme.typography.bodySmall)
            Slider(room, { room = it }, valueRange = 0f..1f, onValueChangeFinished = { apply() })
        }
        Text(stringResource(R.string.ed_bass, "%+.0f".format(bass)), style = MaterialTheme.typography.bodyMedium)
        Slider(bass, { bass = it }, valueRange = -12f..12f, steps = 23, onValueChangeFinished = { apply() })
        Text(stringResource(R.string.ed_treble, "%+.0f".format(treble)), style = MaterialTheme.typography.bodyMedium)
        Slider(treble, { treble = it }, valueRange = -12f..12f, steps = 23, onValueChangeFinished = { apply() })
        Text(stringResource(R.string.ed_even, (even * 100).toInt()), style = MaterialTheme.typography.bodyMedium)
        Slider(even, { even = it }, valueRange = 0f..1f, onValueChangeFinished = { apply() })
        OutlinedBtn(stringResource(R.string.ed_fx_off), { model.setFx(Fx()) }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.ed_speed, (speed * 100).toInt(), editTime((model.frames / speed).toLong())), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
        Slider(speed, { speed = it }, valueRange = 0.5f..2f)
        OutlinedBtn(if (model.stretching) stringResource(R.string.ed_speed_busy) else "⏱ " + stringResource(R.string.ed_speed_apply), { if (!model.stretching) model.changeSpeed(speed, onFail = onFail) }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.ed_speed_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.ed_fx_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun JoinPicker(list: List<SongEntry>, onPick: (SongEntry) -> Unit, onClose: () -> Unit, title: Int = R.string.ed_join_title) {
    val usable = remember(list) { list.filter { it.fileUri != null || it.file != null } }
    AlertDialog(onDismissRequest = onClose, title = { Text(stringResource(title)) },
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
