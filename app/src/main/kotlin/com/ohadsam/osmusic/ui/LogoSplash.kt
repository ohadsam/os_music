package com.ohadsam.osmusic.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ohadsam.osmusic.R

private object SplashState { var done = false }

private val BarRes = listOf(R.drawable.logo_bar_1, R.drawable.logo_bar_2, R.drawable.logo_bar_3, R.drawable.logo_bar_4, R.drawable.logo_bar_5, R.drawable.logo_bar_6)

/**
 * The opening animation: the symbol fades and grows in (0.4 s), its six sound bars bounce out of phase to a calm beat for about a second, then settle.
 * Shown once per app start, about 1.5 s, a tap skips it, and not at all when the system asks for no animations. No flash faster than about 1.2 times a second.
 */
@Composable
fun LogoSplash() {
    val still = reduceMotion()
    val play = remember { val s = !SplashState.done && !still; SplashState.done = true; s }
    var show by remember { mutableStateOf(play) }
    if (!show) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(1500, easing = LinearEasing)); show = false }
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0A1F)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { show = false }, contentAlignment = Alignment.Center) {
        LogoFrame(t.value, 200.dp)
    }
}

/** One frame of the splash for progress [p] in 0..1 (pure drawing, so a screenshot test can show any moment). */
@Composable
fun LogoFrame(p: Float, size: Dp, modifier: Modifier = Modifier) {
    val intro = (p / 0.27f).coerceIn(0f, 1f)
    val settle = if (p < 0.8f) 1f else ((1f - p) / 0.2f).coerceIn(0f, 1f) // the bounce fades out over the last fifth
    val seconds = (p - 0.27f).coerceAtLeast(0f) * 1.5f
    Box(modifier.size(size).alpha(intro).graphicsLayer { val s = 0.85f + 0.15f * intro; scaleX = s; scaleY = s }) {
        Image(painterResource(R.drawable.logo_base), contentDescription = null, modifier = Modifier.fillMaxSize())
        BarRes.forEachIndexed { i, res ->
            val wave = kotlin.math.sin(2.0 * Math.PI * seconds / 0.8 + i * 0.9).toFloat()
            Image(painterResource(res), contentDescription = null, modifier = Modifier.fillMaxSize().graphicsLayer { scaleY = 1f + 0.32f * settle * wave })
        }
    }
}
