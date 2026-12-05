package com.ohadsam.osmusic.ui

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil.request.ImageRequest
import com.ohadsam.osmusic.player.PlayerUi

/**
 * The colours of the playing song: taken from its YouTube picture (the average colour, made livelier) and shown as a glow behind the player;
 * while the picture loads, offline, or for phone files and radio, a stable pair from the song id (`accentOf`). The change fades in.
 */
@Composable
fun rememberAmbient(player: PlayerUi): Pair<Color, Color> {
    val ctx = LocalContext.current
    val base = accentOf(player.mediaId.orEmpty())
    val vid = player.videoId
    var picked by remember { mutableStateOf<Color?>(null) } // the last picture colour stays until the next one is ready: no flash of the fallback between songs
    LaunchedEffect(vid) {
        picked = vid?.let { id ->
            val req = ImageRequest.Builder(ctx).data("https://i.ytimg.com/vi/$id/mqdefault.jpg").size(24, 24).allowHardware(false).build()
            (ctx.imageLoader.execute(req).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap?.let { withContext(Dispatchers.Default) { averageColor(it) } }
        }
    }
    val first by animateColorAsState(picked ?: base.first, label = "ambient1")
    val second by animateColorAsState(picked?.let { shift(it) } ?: base.second, label = "ambient2")
    return first to second
}

/** Average of the picture's pixels, with saturation and brightness pulled into a range that looks good on the dark and light themes. */
internal fun averageColor(b: Bitmap): Color {
    var r = 0L; var g = 0L; var bl = 0L; var n = 0
    for (x in 0 until b.width) for (y in 0 until b.height) { val p = b.getPixel(x, y); r += (p shr 16) and 255; g += (p shr 8) and 255; bl += p and 255; n++ }
    if (n == 0) return BrandViolet
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (bl / n).toInt(), hsv)
    hsv[1] = hsv[1].coerceIn(0.45f, 0.9f); hsv[2] = hsv[2].coerceIn(0.55f, 0.9f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** The second colour of the pair: the same colour turned 40 degrees round the wheel. */
private fun shift(c: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    hsv[0] = (hsv[0] + 40f) % 360f
    return Color(android.graphics.Color.HSVToColor(hsv))
}
