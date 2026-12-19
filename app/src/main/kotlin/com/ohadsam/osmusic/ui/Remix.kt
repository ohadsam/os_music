package com.ohadsam.osmusic.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.audio.History
import com.ohadsam.osmusic.core.audio.MixRenderer
import com.ohadsam.osmusic.core.audio.MultiTrack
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

private const val MAX_TRACKS = 8
private const val MAX_SOURCES = 12
private val LANE = 72.dp
private val RULER = 26.dp
private val LABEL_W = 88.dp

/** The state of the multi-track mix screen: songs decoded to temporary private files, the [MultiTrack] and its history, what is selected, the playhead and the view (zoom and scroll). */
class RemixModel(private val ctx: Context, private val scope: CoroutineScope, private val key: String) {
    var status by mutableStateOf<EdStatus>(EdStatus.Ready); private set
    var mt by mutableStateOf(MultiTrack()); private set
    var draft by mutableStateOf<MultiTrack?>(null); private set
    val shown: MultiTrack get() = draft ?: mt
    var selClip by mutableStateOf(-1); var selTrack by mutableStateOf(-1)
    var playhead by mutableStateOf(0L); private set
    var playing by mutableStateOf(false); private set
    var version by mutableStateOf(0); private set
    var pxPerSec by mutableStateOf(24f)         // dp per second
    var scroll by mutableStateOf(0L)            // frame at the left edge
    var viewDp by mutableStateOf(300f)
    val peaks = mutableStateMapOf<Int, FloatArray>()
    val titles = mutableStateMapOf<Int, String>()
    val rate = PcmDecoder.RATE
    val canUndo get() = history.canUndo
    val canRedo get() = history.canRedo

    private val history = History(MultiTrack())
    private val sources = ArrayList<PcmSource>()
    private val files = ArrayList<FilePcm>()
    private val player = PlanPlayer()
    private var exportJob: Job? = null
    val sourceCount get() = sources.size

    private fun commit(m: MultiTrack) { stopPreview(); history.push(m); mt = history.current; draft = null; version++ }
    fun undo() { stopPreview(); history.undo(); mt = history.current; draft = null; version++; fixSelection() }
    fun redo() { stopPreview(); history.redo(); mt = history.current; draft = null; version++; fixSelection() }
    private fun fixSelection() { if (mt.clip(selClip) == null) selClip = -1; if (mt.track(selTrack) == null) selTrack = -1 }

    fun fit() { val sec = (mt.frames.toFloat() / rate).coerceAtLeast(5f); pxPerSec = ((viewDp - 8f) / sec).coerceIn(4f, 400f); scroll = 0 }
    fun zoom(factor: Float) { pxPerSec = (pxPerSec * factor).coerceIn(4f, 400f) }
    fun seek(frame: Long) { val was = playing; if (was) stopPreview(); playhead = frame.coerceIn(0, maxOf(mt.frames, 0)); if (was) togglePlay() }

    /** Adds a song (decoded to a private temporary file): on a new track at the start, or on the selected track at the white line. */
    fun addSong(song: SongEntry, newTrack: Boolean, onFail: (Int) -> Unit) {
        val src = song.fileUri ?: song.file ?: return
        if (status !is EdStatus.Ready) return
        if (sources.size >= MAX_SOURCES) { onFail(R.string.rx_limit); return }
        if (newTrack && mt.tracks.size >= MAX_TRACKS) { onFail(R.string.rx_limit); return }
        status = EdStatus.Loading(0)
        scope.launch {
            when (val r = PcmDecoder.decode(ctx, src, "$key-t${sources.size}") { p -> status = EdStatus.Loading(p) }) {
                is DecodeResult.Ready -> {
                    files += r.pcm; sources += r.pcm
                    val idx = sources.size - 1; titles[idx] = song.title
                    val pk = kotlinx.coroutines.withContext(Dispatchers.Default) { Waveform.peaks(r.pcm, 1200) }
                    peaks[idx] = pk
                    var m = mt; var tid = selTrack
                    if (newTrack || m.track(tid) == null) { val (m2, t) = m.addTrack(song.title.take(24)); m = m2; tid = t }
                    val at = if (newTrack || mt.tracks.isEmpty()) 0L else playhead
                    val (m3, cid) = m.addClip(tid, idx, r.pcm.frames, at)
                    commit(m3); selTrack = tid; selClip = cid
                    if (mt.tracks.size == 1 && mt.clips.size == 1) fit()
                }
                DecodeResult.TooLong -> onFail(R.string.ed_too_long)
                DecodeResult.NoSpace -> onFail(R.string.ed_no_space)
                DecodeResult.Unreadable -> onFail(R.string.ed_unreadable)
            }
            status = EdStatus.Ready
        }
    }

    // ---- live dragging: the draft shows at once; letting go makes it one undo step
    fun setDraft(m: MultiTrack) { draft = m }
    fun endDrag() { draft?.let { if (it != mt) commit(it) }; draft = null }

    fun edit(f: (MultiTrack) -> MultiTrack?) { val n = f(mt); if (n != null) commit(n) }
    fun removeSelectedClip() { if (selClip >= 0) { edit { it.removeClip(selClip) }; selClip = -1 } }
    fun removeSelectedTrack() { if (selTrack >= 0) { edit { it.removeTrack(selTrack) }; selTrack = -1; selClip = -1 } }

    fun togglePlay() {
        if (playing) { stopPreview(); return }
        val m = mt; if (m.frames <= 0) return
        val from = if (playhead >= m.frames - rate / 10) 0L else playhead
        val src = sources.toList()
        playing = true
        player.playRender(m.frames, from, Long.MAX_VALUE, { f, stop, sink -> MixRenderer.render(m, src, f, stop, sink) }) { end -> scope.launch { if (end >= 0) { playing = false; playhead = if (end >= m.frames - 1) 0L else end } } }
    }
    fun stopPreview() { if (playing || player.playing) { playhead = player.stop().coerceIn(0, mt.frames); playing = false } }
    fun tick() { if (playing) playhead = player.position.coerceIn(0, mt.frames) }

    fun save(onDone: (EditedPart?) -> Unit) {
        stopPreview()
        val m = mt; val src = sources.toList()
        status = EdStatus.Saving(0)
        exportJob = scope.launch {
            val f = EditExporter.exportRender(ctx, m.frames, "x-$key-${System.currentTimeMillis()}", { p -> status = EdStatus.Saving(p) }) { stop, sink -> MixRenderer.render(m, src, 0, stop, sink) }
            status = EdStatus.Ready
            onDone(f?.let { EditedPart(it, m.frames / rate) })
        }
    }
    fun cancelSave() { exportJob?.cancel(); status = EdStatus.Ready }
    fun normalize() { scope.launch { val db = kotlinx.coroutines.withContext(Dispatchers.Default) { MixRenderer.normalizeDb(mt, sources.toList()) }; edit { it.setMaster(db) } } }
    val changed get() = history.canUndo

    fun close() { exportJob?.cancel(); player.stop(); files.forEach { it.close(); it.file.delete() }; files.clear(); sources.clear() }
}

@Composable
private fun laneColor(i: Int): Color = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary, Color(0xFFE57373), Color(0xFF4DB6AC), Color(0xFFFFB74D), Color(0xFF9575CD), Color(0xFF81C784))[i % 8]

/**
 * The multi-track mix: lanes (one per track) of clips from different songs on one timeline. Drag a clip to move it (also to another lane), drag its edges to trim it, drag empty space to scroll,
 * tap the ruler to put the white line there; each clip and each lane has its own volume, lanes can be muted or soloed. Saving mixes everything into a NEW song.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemixScreen(first: SongEntry, others: List<SongEntry>, onSaved: (EditedPart) -> Unit, onFailedToast: (Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val model = remember(first.id) { RemixModel(ctx.applicationContext, scope, first.id.filter { it.isLetterOrDigit() }.take(20).ifEmpty { "mix" }) }
    DisposableEffect(model) { onDispose { model.close() } }
    LaunchedEffect(first.id) { model.addSong(first, true, onFailedToast) }
    LaunchedEffect(model.playing) { while (model.playing) { model.tick(); kotlinx.coroutines.delay(50) } }
    var picking by remember { mutableStateOf<Boolean?>(null) } // null = closed, true = new track, false = onto the selected track
    var confirmLeave by remember { mutableStateOf(false) }
    val tryBack = { model.stopPreview(); if (model.changed) confirmLeave = true else onBack() }
    BackHandler(enabled = true, onBack = tryBack)
    val m = model.shown
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(tryBack)
            Text(stringResource(R.string.rx_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1)
            val v = model.version
            TextButton({ model.undo() }, Modifier.heightIn(min = 48.dp).alpha(if (model.canUndo || v < 0) 1f else 0.4f)) { Text("↶") }
            TextButton({ model.redo() }, Modifier.heightIn(min = 48.dp).alpha(if (model.canRedo || v < 0) 1f else 0.4f)) { Text("↷") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BigButton(if (model.playing) "⏸ " + stringResource(R.string.ed_pause) else "▶ " + stringResource(R.string.ed_play), { model.togglePlay() }, Modifier.weight(1f))
            OutlinedBtn("⏮", { model.seek(0) })
            OutlinedBtn("−", { model.zoom(1f / 1.5f) }); OutlinedBtn("+", { model.zoom(1.5f) }); OutlinedBtn(stringResource(R.string.rx_fit), { model.fit() })
        }
        Text(stringResource(R.string.rx_time, editTime(model.playhead), editTime(m.frames)), style = MaterialTheme.typography.bodyMedium)
        if (m.tracks.isEmpty()) Text(stringResource(R.string.rx_empty), style = MaterialTheme.typography.bodyLarge)
        else Row(Modifier.fillMaxWidth()) {
            Column(Modifier.width(LABEL_W)) {
                Spacer(Modifier.height(RULER))
                m.tracks.forEachIndexed { i, t ->
                    Column(Modifier.height(LANE).fillMaxWidth().clickable { model.selTrack = t.id; model.selClip = -1 }.background(if (t.id == model.selTrack) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f) else Color.Transparent).padding(2.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(t.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = laneColor(i))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MiniToggle("M", t.mute, stringResource(R.string.rx_mute)) { model.edit { it.setMute(t.id, !t.mute) } }
                            MiniToggle("S", t.solo, stringResource(R.string.rx_solo)) { model.edit { it.setSolo(t.id, !t.solo) } }
                        }
                    }
                }
            }
            Timeline(model, Modifier.weight(1f))
        }
        Text(stringResource(R.string.rx_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedBtn("➕ " + stringResource(R.string.rx_add_track), { picking = true })
            if (model.selTrack >= 0) OutlinedBtn("➕ " + stringResource(R.string.rx_add_here), { picking = false })
        }
        (model.status as? EdStatus.Loading)?.let { LinearProgressIndicator(progress = { it.pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth()); Text(stringResource(R.string.ed_loading, it.pct.coerceIn(0, 100)), style = MaterialTheme.typography.bodySmall) }
        val clip = m.clip(model.selClip); val track = m.track(model.selTrack)
        if (clip != null) ClipPanel(model, clip)
        if (track != null) TrackPanel(model, track)
        SectionTitle(stringResource(R.string.rx_master))
        var master by remember(model.version) { mutableStateOf(m.masterDb) }
        Text(stringResource(R.string.ed_gain, "%+.0f".format(master)), style = MaterialTheme.typography.bodyMedium)
        Slider(master, { master = it }, valueRange = -24f..12f, steps = 35, onValueChangeFinished = { model.edit { it.setMaster(master) } })
        OutlinedBtn("🔊 " + stringResource(R.string.ed_normalize), { model.normalize() }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.ed_save_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BigButton("💾 " + stringResource(R.string.rx_save), { if (m.frames > 0) model.save { p -> if (p == null) onFailedToast(R.string.ed_save_failed) else onSaved(p) } }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
    val st = model.status
    if (st is EdStatus.Saving) AlertDialog(onDismissRequest = {}, title = { Text(stringResource(R.string.ed_saving)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { LinearProgressIndicator(progress = { st.pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth()); Text(stringResource(R.string.karaoke_percent, st.pct.coerceIn(0, 100))) } },
        confirmButton = { TextButton(onClick = { model.cancelSave() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.karaoke_cancel)) } })
    if (confirmLeave) AlertDialog(onDismissRequest = { confirmLeave = false }, title = { Text(stringResource(R.string.ed_leave_title)) }, text = { Text(stringResource(R.string.ed_leave_body)) },
        confirmButton = { TextButton(onClick = { confirmLeave = false; onBack() }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ed_leave)) } },
        dismissButton = { TextButton(onClick = { confirmLeave = false }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.ed_stay)) } })
    picking?.let { newTrack -> RemixPicker(others, onPick = { picking = null; model.addSong(it, newTrack, onFailedToast) }, onClose = { picking = null }) }
}

@Composable private fun SectionTitle(text: String) { Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 6.dp)) }

@Composable
private fun MiniToggle(label: String, on: Boolean, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(width = 38.dp, height = 34.dp).clip(RoundedCornerShape(8.dp)).background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
        .clickable(role = androidx.compose.ui.semantics.Role.Switch, onClick = onClick).semantics { contentDescription = desc }, contentAlignment = Alignment.Center) {
        Text(label, color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StepRow(steps: List<Pair<String, Int>>, onStep: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((t, d) in steps) FilledTonalButton(onClick = { onStep(d) }, Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = 2.dp), shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(t, maxLines = 1) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipPanel(model: RemixModel, c: com.ohadsam.osmusic.core.audio.Clip) {
    var g by remember(model.version, c.id) { mutableStateOf(c.gainDb) }
    val maxFade = (c.frames / model.rate.toFloat() / 2f).coerceIn(0.2f, 8f)
    var fi by remember(model.version, c.id) { mutableStateOf(c.fadeIn / model.rate.toFloat()) }
    var fo by remember(model.version, c.id) { mutableStateOf(c.fadeOut / model.rate.toFloat()) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.rx_clip, model.titles[c.src].orEmpty(), editTime(c.at), editTime(c.frames)), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.ed_gain, "%+.0f".format(g)), style = MaterialTheme.typography.bodySmall)
        Slider(g, { g = it }, valueRange = -24f..12f, steps = 35, onValueChangeFinished = { model.edit { it.setClipGain(c.id, g) } })
        Text(stringResource(R.string.ed_fade_in, "%.1f".format(fi)), style = MaterialTheme.typography.bodySmall)
        Slider(fi.coerceAtMost(maxFade), { fi = it }, valueRange = 0f..maxFade, onValueChangeFinished = { model.edit { it.setClipFades(c.id, (fi * model.rate).toLong(), (fo * model.rate).toLong()) } })
        Text(stringResource(R.string.ed_fade_out, "%.1f".format(fo)), style = MaterialTheme.typography.bodySmall)
        Slider(fo.coerceAtMost(maxFade), { fo = it }, valueRange = 0f..maxFade, onValueChangeFinished = { model.edit { it.setClipFades(c.id, (fi * model.rate).toLong(), (fo * model.rate).toLong()) } })
        Text(stringResource(R.string.rx_move), style = MaterialTheme.typography.bodySmall)
        StepRow(listOf("−1s" to -1000, "−0.1" to -100, "+0.1" to 100, "+1s" to 1000)) { ms -> model.edit { it.moveClip(c.id, c.at + ms.toLong() * model.rate / 1000) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedBtn("✂ " + stringResource(R.string.rx_split), { model.edit { it.splitClip(c.id, model.playhead) } })
            OutlinedBtn("⧉ " + stringResource(R.string.rx_dup), { model.edit { it.duplicateClip(c.id) } })
            OutlinedBtn("🗑 " + stringResource(R.string.rx_remove_clip), { model.removeSelectedClip() })
        }
    }
}

@Composable
private fun TrackPanel(model: RemixModel, t: com.ohadsam.osmusic.core.audio.Track) {
    var g by remember(model.version, t.id) { mutableStateOf(t.gainDb) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.rx_track, t.name), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(R.string.ed_gain, "%+.0f".format(g)), style = MaterialTheme.typography.bodySmall)
        Slider(g, { g = it }, valueRange = -24f..12f, steps = 35, onValueChangeFinished = { model.edit { it.setTrackGain(t.id, g) } })
        OutlinedBtn("🗑 " + stringResource(R.string.rx_remove_track), { model.removeSelectedTrack() }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun RemixPicker(list: List<SongEntry>, onPick: (SongEntry) -> Unit, onClose: () -> Unit) {
    val usable = remember(list) { list.filter { it.fileUri != null || it.file != null } }
    AlertDialog(onDismissRequest = onClose, title = { Text(stringResource(R.string.rx_pick)) },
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

/** The drawing and the touch of the lanes: tap = select / move the white line (on the ruler); drag a clip = move; drag its edge = trim; drag empty space = scroll. */
@Composable
private fun Timeline(model: RemixModel, modifier: Modifier) {
    val density = LocalDensity.current
    val colors = (0 until 8).map { laneColor(it) }
    val onSurface = MaterialTheme.colorScheme.onSurface; val sel = MaterialTheme.colorScheme.onSurface; val head = MaterialTheme.colorScheme.error
    val lanes = model.shown.tracks.size
    val desc = stringResource(R.string.rx_timeline_desc, lanes)
    Canvas(modifier.height(RULER + LANE * lanes).clip(RoundedCornerShape(8.dp)).semantics { contentDescription = desc }
        .onSizeChanged { model.viewDp = with(density) { it.width.toDp().value } }
        .pointerInput(Unit) {
            fun ppf() = with(density) { model.pxPerSec.dp.toPx() } / model.rate
            fun frameAt(x: Float) = model.scroll + (x / ppf()).toLong()
            val rulerPx = with(density) { RULER.toPx() }; val lanePx = with(density) { LANE.toPx() }
            detectTapGestures { o ->
                if (o.y < rulerPx) model.seek(frameAt(o.x))
                else {
                    val lane = ((o.y - rulerPx) / lanePx).toInt().coerceIn(0, (model.shown.tracks.size - 1).coerceAtLeast(0))
                    val t = model.shown.tracks.getOrNull(lane); val f = frameAt(o.x)
                    model.selTrack = t?.id ?: -1
                    model.selClip = t?.clips?.firstOrNull { f >= it.at && f < it.end }?.id ?: -1
                }
            }
        }
        .pointerInput(Unit) {
            fun ppf() = with(density) { model.pxPerSec.dp.toPx() } / model.rate
            fun frameAt(x: Float) = model.scroll + (x / ppf()).toLong()
            val rulerPx = with(density) { RULER.toPx() }; val lanePx = with(density) { LANE.toPx() }; val edgePx = with(density) { 16.dp.toPx() }
            var mode = 0; var id = -1; var grab = 0L; var base = MultiTrack()
            detectDragGestures(
                onDragStart = { o ->
                    mode = 0; id = -1; base = model.mt
                    val lane = ((o.y - rulerPx) / lanePx).toInt()
                    val t = base.tracks.getOrNull(lane)
                    val f = frameAt(o.x)
                    val c = if (o.y >= rulerPx) t?.clips?.firstOrNull { f >= it.at - (edgePx / ppf()).toLong() && f <= it.end + (edgePx / ppf()).toLong() } else null
                    if (c != null) {
                        id = c.id; model.selClip = c.id; model.selTrack = t!!.id
                        mode = when { kotlin.math.abs(o.x - (c.at - model.scroll) * ppf()) <= edgePx -> 2; kotlin.math.abs(o.x - (c.end - model.scroll) * ppf()) <= edgePx -> 3; else -> 1 }
                        grab = f - c.at
                    }
                },
                onDrag = { ch, d ->
                    ch.consume()
                    val within = (with(density) { 12.dp.toPx() } / ppf()).toLong()
                    val f = frameAt(ch.position.x)
                    val targets = base.snapTargets(id, listOf(model.playhead))
                    when (mode) {
                        0 -> model.scroll = (model.scroll - (d.x / ppf()).toLong()).coerceIn(0, maxOf(base.frames, 0))
                        1 -> {
                            val c = base.clip(id)!!
                            val raw = f - grab
                            val a = base.snap(raw, targets, within); val b = base.snap(raw + c.frames, targets, within) - c.frames
                            val at = if (kotlin.math.abs(a - raw) <= kotlin.math.abs(b - raw)) a else b
                            val lane = ((ch.position.y - rulerPx) / lanePx).toInt().coerceIn(0, base.tracks.size - 1)
                            model.setDraft(base.moveClip(id, at, base.tracks[lane].id))
                        }
                        2 -> model.setDraft(base.trimStart(id, base.snap(f, targets, within)))
                        3 -> model.setDraft(base.trimEnd(id, base.snap(f, targets, within)))
                    }
                },
                onDragEnd = { model.endDrag() }, onDragCancel = { model.endDrag() })
        }) {
        val ppf = model.pxPerSec.dp.toPx() / model.rate
        val m = model.shown
        val rulerH = RULER.toPx(); val laneH = LANE.toPx()
        // ruler: a tick every 1, 2, 5, 10, 30 or 60 seconds, whichever is not too crowded
        val stepSec = listOf(1, 2, 5, 10, 30, 60, 120, 300).firstOrNull { it * model.pxPerSec.dp.toPx() >= 56.dp.toPx() } ?: 600
        val paint = android.graphics.Paint().apply { color = onSurface.copy(alpha = 0.7f).toArgb(); textSize = 10.sp.toPx(); isAntiAlias = true }
        var s = (model.scroll / model.rate / stepSec) * stepSec
        while (true) {
            val x = (s * model.rate - model.scroll) * ppf
            if (x > size.width) break
            if (x >= 0) { drawLine(onSurface.copy(alpha = 0.3f), Offset(x, rulerH * 0.55f), Offset(x, rulerH), 1.dp.toPx()); drawContext.canvas.nativeCanvas.drawText("%d:%02d".format(s / 60, s % 60), x + 3.dp.toPx(), rulerH * 0.5f, paint) }
            s += stepSec
        }
        m.tracks.forEachIndexed { i, t ->
            val top = rulerH + i * laneH
            drawRect(onSurface.copy(alpha = if (i % 2 == 0) 0.05f else 0.09f), Offset(0f, top), Size(size.width, laneH))
            val col = colors[i % 8]; val dim = if (t.mute || (m.tracks.any { it.solo } && !t.solo)) 0.35f else 1f
            for (c in t.clips) {
                val x0 = (c.at - model.scroll) * ppf; val x1 = (c.end - model.scroll) * ppf
                if (x1 < 0 || x0 > size.width) continue
                val l = x0.coerceAtLeast(0f); val r = x1.coerceAtMost(size.width)
                drawRoundRect(col.copy(alpha = 0.28f * dim), Offset(l, top + 3.dp.toPx()), Size(r - l, laneH - 6.dp.toPx()), CornerRadius(6.dp.toPx()))
                val pk = model.peaks[c.src]
                if (pk != null && pk.isNotEmpty()) {
                    var x = l; val mid = top + laneH / 2; val half = laneH / 2 - 8.dp.toPx()
                    while (x < r) {
                        val srcFrame = c.from + ((x - x0) / ppf).toLong()
                        val p = pk[(srcFrame * pk.size / c.srcLen).toInt().coerceIn(0, pk.size - 1)]
                        val h = (p * half).coerceAtLeast(1f)
                        drawLine(col.copy(alpha = dim), Offset(x, mid - h), Offset(x, mid + h), 2.dp.toPx())
                        x += 3.dp.toPx()
                    }
                }
                if (c.id == model.selClip) drawRoundRect(sel, Offset(l, top + 3.dp.toPx()), Size(r - l, laneH - 6.dp.toPx()), CornerRadius(6.dp.toPx()), style = Stroke(2.5f.dp.toPx()))
            }
        }
        val px = (model.playhead - model.scroll) * ppf
        if (px in 0f..size.width) drawLine(head, Offset(px, 0f), Offset(px, size.height), 2.dp.toPx())
    }
}
