package com.ohadsam.osmusic.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import coil.compose.AsyncImage
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.ohadsam.osmusic.R
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Shared building blocks: a titled card, a >=48dp button row of choices, and a big button. */
@Composable
fun SectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            content()
        }
    }
}

/** Song and list rows: a calm translucent card; ticked = blue tint, playing = violet tint. */
@Composable
fun rowColors(selected: Boolean, playing: Boolean) = CardDefaults.cardColors(
    containerColor = if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f) else if (playing) BrandViolet.copy(alpha = 0.32f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
fun rowBorder(selected: Boolean) = androidx.compose.foundation.BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))

/** The "back" control of every sub-screen: a soft rounded pill (a big target, clearly a button). */
@Composable
fun BackPill(onBack: () -> Unit, label: String? = null) {
    Box(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
        .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onBack).padding(horizontal = 16.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text("‹ " + (label ?: androidx.compose.ui.res.stringResource(R.string.back)), fontWeight = FontWeight.SemiBold)
    }
}

/** The main button: a violet-to-blue pill with a soft glow (flat grey when disabled). */
@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier.heightIn(min = 52.dp).then(if (enabled) Modifier.shadow(10.dp, shape, ambientColor = BrandViolet, spotColor = BrandViolet) else Modifier).clip(shape)
            .background(if (enabled) BrandBrush else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { Text(text, color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

/** Outlined button whose label keeps full contrast on both themes (the default violet label is too dim on the dark surface). */
@Composable
fun OutlinedBtn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(text, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center) }
}

/** A row of mutually exclusive choices; the selected one is filled. */
@Composable
fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    val stacked = c.fontScale > 1.3f || c.screenWidthDp < 360 || (options.size >= 3 && options.maxOf { it.second.length } > 14) // big text, a narrow phone or a long label: one choice per line, never a word cut in half
    @Composable fun one(key: String, label: String, m: Modifier) {
        val mm = m.heightIn(min = 48.dp)
        if (key == selected) Button(onClick = { onSelect(key) }, modifier = mm, contentPadding = PaddingValues(4.dp), shape = RoundedCornerShape(24.dp)) { Text(label, fontWeight = FontWeight.SemiBold) }
        else FilledTonalButton(onClick = { onSelect(key) }, modifier = mm, contentPadding = PaddingValues(4.dp), colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(label) }
    }
    if (stacked && options.size == 4 && c.fontScale <= 1.3f && c.screenWidthDp >= 360) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { // four long choices: two per line instead of a tall stack
        options.chunked(2).forEach { pair -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pair.forEach { (k, l) -> one(k, l, Modifier.weight(1f)) } } }
    }
    else if (stacked) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { (k, l) -> one(k, l, Modifier.fillMaxWidth()) } }
    else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { options.forEach { (k, l) -> one(k, l, Modifier.weight(1f)) } }
}

/** Opens the system share sheet with plain text. */
fun shareChooser(ctx: android.content.Context, text: String) =
    ctx.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text), null))

/** "Open on YouTube": a plain link the person taps (the YouTube app if installed, else the browser). */
fun openOnYouTube(ctx: android.content.Context, id: String) =
    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(com.ohadsam.osmusic.core.youtube.YouTubeLink.watchUrl(id)))) } catch (_: Exception) {}

/** The illustrated empty/error scenes (ChatGPT art, dark and light versions). */
enum class Scene { Library, Search, Offline, YouTube, Radio, Schedule }

private fun Scene.res(dark: Boolean): Int = when (this) {
    Scene.Library -> if (dark) R.drawable.scene_library_dark else R.drawable.scene_library_light
    Scene.Search -> if (dark) R.drawable.scene_search_dark else R.drawable.scene_search_light
    Scene.Offline -> if (dark) R.drawable.scene_offline_dark else R.drawable.scene_offline_light
    Scene.YouTube -> if (dark) R.drawable.scene_youtube_dark else R.drawable.scene_youtube_light
    Scene.Radio -> if (dark) R.drawable.scene_radio_dark else R.drawable.scene_radio_light
    Scene.Schedule -> if (dark) R.drawable.scene_schedule_dark else R.drawable.scene_schedule_light
}

/** A friendly picture with a short kind sentence under it. The picture is decoration; the sentence says what is going on. */
@Composable
fun EmptyState(scene: Scene, text: String, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Image(painterResource(scene.res(dark)), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).clip(RoundedCornerShape(20.dp)))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** A small search-result picture (16:9); a plain tinted box while it loads, when there is none, or offline. */
/** True on a narrow phone or with a big font: rows drop decoration and let text wrap. */
@Composable
fun crowded(): Boolean {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    return c.screenWidthDp < 360 || c.fontScale > 1.4f
}

/** Picture size for list rows: smaller on a narrow phone or with a big font, so titles keep their room. */
@Composable
fun thumbSize(): Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp> {
    val c = androidx.compose.ui.platform.LocalConfiguration.current
    return if (c.screenWidthDp < 360 || c.fontScale > 1.4f) 56.dp to 32.dp else 96.dp to 54.dp
}

@Composable
fun Thumb(url: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val box = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant)
    if (url.isEmpty()) androidx.compose.foundation.layout.Box(box) else AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = box)
}

/** The app's chip: a soft pill; the chosen one is filled with the brand gradient. */
@Composable
fun AppChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier.heightIn(min = 48.dp).clip(shape)
            .then(if (selected) Modifier.background(BrandBrush) else Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)))
            .selectable(selected = selected, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (selected) Color.White else MaterialTheme.colorScheme.onSurface) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)) { label() }
        }
    }
}

/** Little dancing sound bars: they move while [playing] and rest low when paused. Decorative (no description). The heights are read at draw time, so nothing recomposes per frame. */
@Composable
fun SoundBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t = if (playing) androidx.compose.animation.core.rememberInfiniteTransition(label = "bars") else null
    val periods = listOf(520, 380, 640, 450, 570)
    Row(modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
        periods.forEachIndexed { i, ms ->
            val h = t?.animateFloat(0.25f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(ms, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse, androidx.compose.animation.core.StartOffset(i * 90)), label = "bar$i")
            Box(Modifier.width(4.dp).fillMaxHeight().graphicsLayer { scaleY = h?.value ?: 0.25f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }.clip(RoundedCornerShape(2.dp)).background(color))
        }
    }
}

/** A long one-line title slides sideways a few times instead of being cut (stands still when the phone has animations off). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Modifier.slidingTitle(): Modifier = if (reduceMotion()) this else this.basicMarquee()

/** Swipe the player card sideways for the next or previous song (toward the start edge = next); the card follows the finger and springs back. The buttons stay for everyone who prefers them. */
@Composable
fun Modifier.swipeSongs(enabled: Boolean, hasPrevious: Boolean, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit): Modifier {
    if (!enabled) return this
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val offset = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    val prev by rememberUpdatedState(onPrevious); val next by rememberUpdatedState(onNext)
    val hp by rememberUpdatedState(hasPrevious); val hn by rememberUpdatedState(hasNext)
    return this.offset { androidx.compose.ui.unit.IntOffset(offset.value.toInt(), 0) }.pointerInput(rtl) {
        detectHorizontalDragGestures(
            onDragEnd = {
                val dx = offset.value
                scope.launch { offset.animateTo(0f, androidx.compose.animation.core.spring()) }
                if (kotlin.math.abs(dx) > 90f) { val toNext = (dx < 0) != rtl; if (toNext && hn) next() else if (!toNext && hp) prev() }
            },
            onDragCancel = { scope.launch { offset.animateTo(0f) } },
        ) { _, drag -> scope.launch { offset.snapTo((offset.value + drag * 0.6f).coerceIn(-160f, 160f)) } }
    }
}

/** A list row slides up and fades in, one after another (only the first dozen rows, and only the first time they appear; nothing moves when animations are off). */
@Composable
fun Modifier.listEntry(index: Int): Modifier {
    if (reduceMotion()) return this
    var shown by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(index > 12) }
    val a = remember { androidx.compose.animation.core.Animatable(if (shown) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (!shown) { kotlinx.coroutines.delay(index * 40L); a.animateTo(1f, androidx.compose.animation.core.tween(280)); shown = true } }
    return this.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 28f }
}

/** The favourite heart: it pops when it becomes a favourite (a quick grow and a springy settle; still when animations are off). */
@Composable
fun HeartButton(fav: Boolean, description: String, onClick: () -> Unit) {
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    val still = reduceMotion()
    var first by remember { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(fav) {
        if (first) { first = false; return@LaunchedEffect }
        if (fav && !still) { scale.animateTo(1.45f, androidx.compose.animation.core.tween(110)); scale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f)) }
    }
    TextButton(onClick = onClick, Modifier.size(48.dp).semantics { contentDescription = description }, contentPadding = PaddingValues(0.dp)) {
        Text(if (fav) "♥" else "♡", Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }, style = MaterialTheme.typography.titleLarge, color = if (fav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
    }
}
