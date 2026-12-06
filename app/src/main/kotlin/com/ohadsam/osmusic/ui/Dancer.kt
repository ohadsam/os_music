package com.ohadsam.osmusic.ui

import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.core.dance.Anim
import com.ohadsam.osmusic.core.dance.Choreography
import com.ohadsam.osmusic.core.dance.DanceClock
import com.ohadsam.osmusic.core.dance.DanceStyle
import com.ohadsam.osmusic.core.dance.Dancers
import com.ohadsam.osmusic.player.BeatBus

/** Small cache of decoded sprite sheets (1024x512, about 2 MB each): the 4-5 in use stay, the rest are dropped. */
private object Sprites {
    private val cache = object : LinkedHashMap<String, ImageBitmap>(8, 0.75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, ImageBitmap>) = size > 5 }
    @Synchronized fun get(ctx: android.content.Context, path: String): ImageBitmap? = cache[path] ?: runCatching {
        ctx.assets.open(path).use { BitmapFactory.decodeStream(it).asImageBitmap() }
    }.getOrNull()?.also { cache[path] = it }
}

/** One frame (0..7) of a dancer's loop. Pure drawing, so screenshot tests can show any frame. The feet sit on the same line in every frame. */
@Composable
fun DancerSprite(dancer: String, anim: Anim, frame: Int, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val sheet = remember(dancer, anim) { Sprites.get(ctx, Dancers.sprite(dancer, anim)) }
    Canvas(modifier.size(size)) {
        val s = sheet ?: return@Canvas
        val f = frame.coerceIn(0, 7)
        drawImage(s, srcOffset = IntOffset((f % 4) * 256, (f / 4) * 256), srcSize = IntSize(256, 256), dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()), filterQuality = FilterQuality.Medium)
    }
}

/** True when the system asked for no animations (then the stage shows a still frame). */
@Composable
fun reduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** Polls the music analysis once per screen frame while [playing]; calls [onFrame] with the new analysis and the time since the last one. Does nothing when idle (no battery use). */
@Composable
private fun BeatLoop(playingNow: Boolean, still: Boolean, onFrame: (com.ohadsam.osmusic.core.dance.BeatFrame, Boolean, Long) -> Unit) {
    // Only while the app is on screen: with the screen off nothing is analysed or drawn.
    val owner = LocalContext.current as? androidx.lifecycle.LifecycleOwner
    var resumed by remember { mutableStateOf(owner == null || owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumed = true else if (e == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) resumed = false }
        owner?.lifecycle?.addObserver(obs); onDispose { owner?.lifecycle?.removeObserver(obs) }
    }
    val playing = playingNow && resumed
    DisposableEffect(playing, still) { BeatBus.enabled = playing && !still; onDispose { BeatBus.enabled = false } }
    LaunchedEffect(playing, still) {
        if (!playing || still) return@LaunchedEffect
        var last = 0L; var seen = BeatBus.frame.beats
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                val f = BeatBus.frame
                val dt = if (last == 0L) 16 else ((t - last) / 1_000_000).coerceAtMost(100)
                last = t
                onFrame(f, f.beats != seen, dt); seen = f.beats
            }
        }
    }
}

/** The dancer on the player screen: picks a loop that fits the music's tempo and lands its steps on the beat. */
@Composable
fun LiveDancer(dancer: String, playing: Boolean, size: Dp, modifier: Modifier = Modifier, style: DanceStyle = DanceStyle.NEUTRAL) {
    val still = reduceMotion()
    val clock = remember { DanceClock() }
    var anim by remember { mutableStateOf(Anim.IDLE) }
    var frame by remember { mutableIntStateOf(0) }
    var sinceChange by remember { mutableLongStateOf(0L) }
    var silentMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(playing) { if (!playing) { anim = Anim.IDLE; clock.reset(); frame = 0; silentMs = 0 } }
    BeatLoop(playing, still) { f, beat, dt ->
        sinceChange += dt
        silentMs = if (f.level < Choreography.SILENCE_LEVEL) silentMs + dt else 0L
        val next = Choreography.pick(anim, true, f.bpm, f.level, sinceChange, style, silentMs)
        if (next != anim) { anim = next; sinceChange = 0; clock.reset() }
        val fr = clock.tick(dt, beat, f.bpm)
        if (fr != frame) frame = fr
    }
    DancerSprite(dancer, if (playing && !still) anim else Anim.IDLE, if (playing && !still) frame else 0, size, modifier)
}

/** Bars (one per band) with a soft violet-to-cyan fill and an amber peak dot. Pure drawing. */
@Composable
fun EqualizerBars(levels: FloatArray, modifier: Modifier = Modifier, peaks: FloatArray = levels) {
    Canvas(modifier) {
        val n = levels.size
        val gap = size.width / (n * 4f); val w = (size.width - gap * (n - 1)) / n
        val r = CornerRadius(w / 2, w / 2)
        for (i in 0 until n) {
            val h = (levels[i].coerceIn(0f, 1f) * size.height).coerceAtLeast(w)
            val x = i * (w + gap)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF22D3EE), Color(0xFF7C3AED)), startY = size.height - h, endY = size.height), Offset(x, size.height - h), Size(w, h), r)
            val py = size.height - (peaks[i].coerceIn(0f, 1f) * size.height).coerceAtLeast(w) - w * 1.6f
            if (py > 0) drawCircle(Color(0xFFFBBF24), w * 0.35f, Offset(x + w / 2, py))
        }
    }
}

/** The equalizer on the player screen: bars rise fast and fall slowly; peak dots drift down. */
@Composable
fun LiveEqualizer(playing: Boolean, modifier: Modifier = Modifier, mode: String = "real") {
    val still = reduceMotion()
    var levels by remember { mutableStateOf(FloatArray(12) { if (still) 0.2f else 0.05f }) }
    var peaks by remember { mutableStateOf(FloatArray(12) { 0.05f }) }
    LaunchedEffect(playing) { if (!playing) { levels = FloatArray(12) { 0.05f }; peaks = FloatArray(12) { 0.05f } } }
    var clock by remember { mutableLongStateOf(0L) }
    var lastReal by remember { mutableLongStateOf(0L) }
    var lastFrame by remember { mutableStateOf<com.ohadsam.osmusic.core.dance.BeatFrame?>(null) }
    LaunchedEffect(playing) { lastReal = clock }
    BeatLoop(playing, still) { f, _, dt ->
        clock += dt
        if (f !== lastFrame) { lastFrame = f; lastReal = clock } // the player measured new sound
        val b = if (com.ohadsam.osmusic.core.dance.EqSource.useDemo(mode, true, clock - lastReal)) com.ohadsam.osmusic.core.dance.EqSource.demo(clock, 12) else f.bands
        levels = FloatArray(12) { i -> val v = b.getOrElse(i) { 0f }; if (v > levels[i]) v else levels[i] * 0.88f + v * 0.12f }
        peaks = FloatArray(12) { i -> if (levels[i] > peaks[i]) levels[i] else (peaks[i] - 0.012f).coerceAtLeast(levels[i]) }
    }
    EqualizerBars(levels, modifier, peaks)
}

/** Dancer on top, equalizer underneath; either can be off. */
@Composable
fun PlayerStage(dancers: List<String>, visualizer: Boolean, playing: Boolean, eqMode: String = "real", style: DanceStyle = DanceStyle.NEUTRAL) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (dancers.isNotEmpty()) { // one big dancer, or a crew side by side (smaller so they always fit, even on a narrow phone)
            val size = when (dancers.size) { 1 -> 200.dp; 2 -> 130.dp; else -> 96.dp }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) { dancers.forEach { LiveDancer(it, playing, size, style = style) } }
        }
        if (visualizer) LiveEqualizer(playing, Modifier.size(width = 280.dp, height = 56.dp), eqMode)
    }
}

/** The music's loudness, smoothed, 0..1 (0 when nothing plays, the screen is off or animations are off). Read it only while drawing, so the screen does not recompose every frame. */
@Composable
fun rememberBeatLevel(playing: Boolean): androidx.compose.runtime.State<Float> {
    val still = reduceMotion()
    val level = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) { if (!playing) level.floatValue = 0f }
    BeatLoop(playing, still) { f, _, _ -> level.floatValue = level.floatValue * 0.85f + f.level * 0.15f }
    return level
}
