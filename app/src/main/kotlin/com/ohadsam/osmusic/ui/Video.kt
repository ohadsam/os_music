package com.ohadsam.osmusic.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ohadsam.osmusic.R
import com.ohadsam.osmusic.core.audio.EditPlan
import com.ohadsam.osmusic.core.audio.Piece
import com.ohadsam.osmusic.core.library.SongEntry
import com.ohadsam.osmusic.core.video.VideoAudio
import com.ohadsam.osmusic.core.video.VideoClip
import com.ohadsam.osmusic.core.video.VideoPlan
import com.ohadsam.osmusic.edit.DecodeResult
import com.ohadsam.osmusic.edit.EditExporter
import com.ohadsam.osmusic.edit.PcmDecoder
import com.ohadsam.osmusic.edit.VideoExporter
import com.ohadsam.osmusic.edit.VideoResult
import com.ohadsam.osmusic.log.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

sealed interface VidStatus {
    data object Ready : VidStatus
    data object Reading : VidStatus
    data class Working(val pct: Int) : VidStatus
}

/** The film editor's state: the plan (clips, sound), small pictures of each clip's two ends, and the export. */
class VideoModel(private val ctx: Context, private val scope: CoroutineScope) {
    var plan by mutableStateOf(VideoPlan()); private set
    var status by mutableStateOf<VidStatus>(VidStatus.Ready); private set
    /** Pictures keyed by "address@time" (shown at the start and the end of each clip). */
    var pics by mutableStateOf<Map<String, Bitmap>>(emptyMap()); private set
    private var job: Job? = null

    private fun key(src: String, us: Long) = "$src@$us"
    private fun loadPics(c: VideoClip) = scope.launch {
        for (us in listOf(c.inUs, (c.outUs - 200_000).coerceAtLeast(c.inUs))) {
            val k = key(c.source, us); if (pics.containsKey(k)) continue
            VideoExporter.frame(ctx, c.source, us)?.let { b -> pics = pics + (k to b) }
        }
    }
    fun pic(c: VideoClip, end: Boolean): Bitmap? = pics[key(c.source, if (end) (c.outUs - 200_000).coerceAtLeast(c.inUs) else c.inUs)]

    fun addFilm(uri: String, onFail: (Int) -> Unit) {
        status = VidStatus.Reading
        scope.launch {
            val info = VideoExporter.info(ctx, uri)
            status = VidStatus.Ready
            if (info == null || info.durationUs < VideoPlan.MIN_US) { onFail(R.string.vid_unreadable); return@launch }
            val next = plan.add(VideoClip(uri, info.durationUs)); if (next == plan) { onFail(R.string.vid_too_many); return@launch }
            plan = next; loadPics(plan.clips.last())
        }
    }
    fun trim(i: Int, a: Long, b: Long) { plan = plan.trim(i, a, b); plan.clips.getOrNull(i)?.let { loadPics(it) } }
    fun remove(i: Int) { plan = plan.remove(i) }
    fun move(i: Int, d: Int) { plan = plan.move(i, d) }
    fun setAudio(mode: VideoAudio, song: String = plan.musicSong, gain: Float = plan.musicGainDb) { plan = plan.withAudio(mode, song, gain) }
    val busy get() = status !is VidStatus.Ready
    fun cancel() { job?.cancel(); job = null; status = VidStatus.Ready }

    /** Makes the film (first the music track when the sound is a song, then the copy). [onDone] gets the result on the main thread. */
    fun export(songs: List<SongEntry>, onDone: (VideoResult) -> Unit) {
        if (busy || !plan.canExport) return
        status = VidStatus.Working(0)
        job = scope.launch {
            var music: File? = null
            val result = try {
                if (plan.audio == VideoAudio.MUSIC) {
                    val song = songs.firstOrNull { it.id == plan.musicSong }; val src = song?.fileUri ?: song?.file
                    val dec = if (src == null) DecodeResult.Unreadable else PcmDecoder.decode(ctx, src, "vm") { p -> status = VidStatus.Working(p / 4) }
                    if (dec !is DecodeResult.Ready) VideoResult.Failed else {
                        val pcm = dec.pcm
                        try {
                            val need = plan.totalUs * PcmDecoder.RATE / 1_000_000L
                            val loops = (need / pcm.frames.coerceAtLeast(1) + 1).toInt().coerceIn(1, 200)
                            val ep = EditPlan(List(loops) { Piece(0, 0, pcm.frames) }).trim(0, need).withGain(plan.musicGainDb).withFades(0, minOf(need / 2, PcmDecoder.RATE * 3L / 2))
                            music = EditExporter.export(ctx, ep, listOf(pcm), "vmusic") { p -> status = VidStatus.Working(25 + p / 4) }
                        } finally { pcm.close(); pcm.file.delete() }
                        if (music == null) VideoResult.Failed else VideoExporter.export(ctx, plan, music, "film-" + System.currentTimeMillis() / 1000) { p -> status = VidStatus.Working(50 + p / 2) }
                    }
                } else VideoExporter.export(ctx, plan, null, "film-" + System.currentTimeMillis() / 1000) { p -> status = VidStatus.Working(p) }
            } catch (e: kotlin.coroutines.cancellation.CancellationException) { music?.delete(); throw e }
            music?.delete()
            val saved = (result as? VideoResult.Done)?.let { VideoExporter.saveToGallery(ctx, it.file) } ?: false
            AppLog.i("video", "export ${result::class.simpleName} gallery=$saved")
            status = VidStatus.Ready; job = null
            onDone(if (result is VideoResult.Done && saved) result.copy(inGallery = true) else result)
        }
    }
}

private fun fmt(us: Long): String { val s = us / 1_000_000; val tenth = (us / 100_000) % 10; return "%d:%02d.%d".format(s / 60, s % 60, tenth) }

/**
 * The film editor: pick one or more films from the phone, set where each starts and ends (a cut starts at the key picture just before the chosen start),
 * choose the sound (keep, mute, or a song of the library) and make a new film. Nothing is re-encoded, so it is quick and keeps the quality; films that are joined must
 * have the same size and turn.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VideoScreen(songs: List<SongEntry>, onFailedToast: (Int) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val model = remember { VideoModel(ctx.applicationContext, scope) }
    var picking by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<VideoResult.Done?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> u?.let { model.addFilm(it.toString(), onFailedToast) } }
    val leave = { model.cancel(); onBack() }
    BackHandler(enabled = true, onBack = leave)
    val usable = remember(songs) { songs.filter { it.fileUri != null || it.file != null } }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackPill(leave)
            Column(Modifier.weight(1f)) { Text("🎬 " + stringResource(R.string.vid_title), style = MaterialTheme.typography.titleLarge, maxLines = 1); Text(stringResource(R.string.vid_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val plan = model.plan
            if (plan.clips.isEmpty()) Text(stringResource(R.string.vid_empty), style = MaterialTheme.typography.bodyLarge)
            plan.clips.forEachIndexed { i, c ->
                var range by remember(c.source, c.durationUs) { mutableStateOf(c.inUs.toFloat()..c.outUs.toFloat()) }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.vid_clip, i + 1, fmt(c.lengthUs)), style = MaterialTheme.typography.titleSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (end in listOf(false, true)) {
                            val b = model.pic(c, end)
                            Box(Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                if (b != null) Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Text("🎞", style = MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                    Text(stringResource(R.string.vid_range, fmt(range.start.toLong()), fmt(range.endInclusive.toLong())), style = MaterialTheme.typography.bodyMedium)
                    val cd = stringResource(R.string.vid_range_cd)
                    RangeSlider(range, { range = it }, Modifier.semantics { contentDescription = cd }, valueRange = 0f..c.durationUs.toFloat(), onValueChangeFinished = { model.trim(i, range.start.toLong(), range.endInclusive.toLong()) })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedBtn("⬆ " + stringResource(R.string.vid_earlier), { model.move(i, -1) })
                        OutlinedBtn("⬇ " + stringResource(R.string.vid_later), { model.move(i, 1) })
                        OutlinedBtn("🗑 " + stringResource(R.string.vid_remove), { model.remove(i) })
                    }
                }
            }
            OutlinedBtn(if (model.status is VidStatus.Reading) stringResource(R.string.vid_reading) else "➕ " + stringResource(R.string.vid_add), { if (!model.busy) pick.launch(arrayOf("video/*")) }, Modifier.fillMaxWidth())
            Text(stringResource(R.string.vid_hint_cut), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.vid_sound), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(plan.audio == VideoAudio.KEEP, { model.setAudio(VideoAudio.KEEP) }, { Text(stringResource(R.string.vid_audio_keep)) }, Modifier.heightIn(min = 48.dp))
                FilterChip(plan.audio == VideoAudio.MUTE, { model.setAudio(VideoAudio.MUTE) }, { Text(stringResource(R.string.vid_audio_mute)) }, Modifier.heightIn(min = 48.dp))
                FilterChip(plan.audio == VideoAudio.MUSIC, { model.setAudio(VideoAudio.MUSIC) }, { Text("🎵 " + stringResource(R.string.vid_audio_music)) }, Modifier.heightIn(min = 48.dp))
            }
            if (plan.audio == VideoAudio.MUSIC) {
                val name = usable.firstOrNull { it.id == plan.musicSong }?.title
                OutlinedBtn(name ?: stringResource(R.string.vid_pick_song), { picking = true }, Modifier.fillMaxWidth())
                Text(stringResource(R.string.vid_gain, "%+.0f".format(plan.musicGainDb)), style = MaterialTheme.typography.bodyMedium)
                Slider(plan.musicGainDb, { model.setAudio(VideoAudio.MUSIC, gain = it) }, valueRange = -24f..6f)
                Text(stringResource(R.string.vid_music_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(R.string.vid_hint_join), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val st = model.status
        if (st is VidStatus.Working) {
            LinearProgressIndicator(progress = { st.pct.coerceIn(0, 100) / 100f }, Modifier.fillMaxWidth())
            Text(stringResource(R.string.vid_exporting, st.pct.coerceIn(0, 100)), style = MaterialTheme.typography.bodyMedium)
            OutlinedBtn(stringResource(R.string.karaoke_cancel), { model.cancel() }, Modifier.fillMaxWidth())
        } else BigButton("🎬 " + stringResource(R.string.vid_make), {
            model.export(songs) { r -> when (r) { is VideoResult.Done -> done = r; VideoResult.NotJoinable -> onFailedToast(R.string.vid_not_joinable); VideoResult.Failed -> onFailedToast(R.string.vid_failed); VideoResult.Cancelled -> {} } }
        }, Modifier.fillMaxWidth(), enabled = model.plan.canExport && !model.busy)
    }
    if (picking) JoinPicker(usable, onPick = { picking = false; model.setAudio(VideoAudio.MUSIC, it.id) }, onClose = { picking = false }, title = R.string.vid_pick_song)
    done?.let { d ->
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", d.file)
        AlertDialog(onDismissRequest = { done = null }, title = { Text(stringResource(R.string.vid_done_title)) },
            text = { Text(stringResource(if (d.inGallery) R.string.vid_done_gallery else R.string.vid_done_local)) },
            confirmButton = { TextButton(onClick = { done = null; ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, Modifier.heightIn(min = 48.dp)) { Text("▶ " + stringResource(R.string.vid_play)) } },
            dismissButton = { Row { TextButton(onClick = { done = null; ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.vid_share)) }
                TextButton(onClick = { done = null }, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.vid_close)) } } })
    }
}
