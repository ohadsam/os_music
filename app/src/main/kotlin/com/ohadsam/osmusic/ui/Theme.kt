package com.ohadsam.osmusic.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

// Tokens from docs/DESIGN_LANGUAGE.md. Dark is the default theme.
private val Dark = darkColorScheme(
    primary = Color(0xFF7C3AED), onPrimary = Color.White,
    secondary = Color(0xFF22D3EE), onSecondary = Color(0xFF0B0A1F),
    tertiary = Color(0xFFFBBF24), onTertiary = Color(0xFF0B0A1F),
    background = Color(0xFF0B0A1F), onBackground = Color(0xFFF4F1FF),
    surface = Color(0xFF17153A), onSurface = Color(0xFFF4F1FF),
    surfaceVariant = Color(0xFF17153A), onSurfaceVariant = Color(0xFFD9D4F5),
    error = Color(0xFFFB7185),
)
private val Light = lightColorScheme(
    primary = Color(0xFF6D28D9), onPrimary = Color.White,
    secondary = Color(0xFF0891B2), onSecondary = Color.White,
    tertiary = Color(0xFFD97706), onTertiary = Color.White,
    background = Color(0xFFF7F5FF), onBackground = Color(0xFF1B1740),
    surface = Color.White, onSurface = Color(0xFF1B1740),
    surfaceVariant = Color(0xFFEDE9FE), onSurfaceVariant = Color(0xFF3B3566),
    error = Color(0xFFE11D48),
)

// Stronger contrast: pure black / white grounds and text, brighter accents.
private val DarkHigh = Dark.copy(background = Color.Black, surface = Color(0xFF101010), surfaceVariant = Color(0xFF1C1C1C), onBackground = Color.White, onSurface = Color.White, onSurfaceVariant = Color.White, primary = Color(0xFFA78BFA), secondary = Color(0xFF67E8F9))
private val LightHigh = Light.copy(background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFEFEFEF), onBackground = Color.Black, onSurface = Color.Black, onSurfaceVariant = Color.Black, primary = Color(0xFF4C1D95), secondary = Color(0xFF0E5E73))

/** [mode] is "dark" | "light" | "system". */
@Composable
fun OsMusicTheme(mode: String, content: @Composable () -> Unit) {
    var hour by remember { mutableIntStateOf(java.time.LocalTime.now().hour) }
    if (mode == "time") LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); hour = java.time.LocalTime.now().hour } } // the look follows the clock while the app is open
    val dark = com.ohadsam.osmusic.core.theme.ThemeRule.isDark(mode, hour, isSystemInDarkTheme())
    val scheme = if (LiveLook.contrast) (if (dark) DarkHigh else LightHigh) else if (dark) Dark else Light
    val d = androidx.compose.ui.platform.LocalDensity.current
    val scaled = androidx.compose.ui.unit.Density(d.density, d.fontScale * LiveLook.textScale) // the person's own text size on top of the phone's
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides scaled) { MaterialTheme(colorScheme = scheme, shapes = AppShapes, typography = AppType, content = content) }
}

private val AppShapes = Shapes(small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp))
private val base = Typography()
private val AppType = base.copy(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold), headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold), titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

/** The brand colours of the new look: violet into blue (buttons, hero cards), and the gradient that fills every screen. */
val BrandViolet = Color(0xFF7C3AED); val BrandBlue = Color(0xFF3B82F6)
val BrandBrush: Brush get() = Brush.linearGradient(listOf(BrandViolet, BrandBlue))

/** Fills the screen with a soft top glow that fades into the base colour (all screens sit on it). */
@Composable
fun AppBackdrop(tint: Color? = null, content: @Composable () -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val dark = bg.luminance() < 0.5f
    val base = backdropGlow(LiveLook.backdrop, dark)
    var minute by remember { androidx.compose.runtime.mutableIntStateOf(java.time.LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(LiveLook.timeGlow) { // "by the hour": the glow glides through the day, refreshed every minute
        if (!LiveLook.timeGlow) return@LaunchedEffect
        while (true) { java.time.LocalTime.now().let { minute = it.hour * 60 + it.minute }; kotlinx.coroutines.delay(60_000) }
    }
    val shade = tint ?: if (LiveLook.timeGlow) Color(com.ohadsam.osmusic.core.theme.ThemeRule.dayTint(minute)) else null // a holiday (or the hour) tints the glow at the top of every screen
    val glow = if (shade == null) base else androidx.compose.ui.graphics.lerp(base, shade, if (dark) 0.40f else 0.22f)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to glow, 0.45f to bg, 1f to bg))) { content() }
    }
}

/** Six lively gradient pairs; the same key always gets the same pair (a playlist cover, a song's player card). */
private val Accents = listOf(
    Color(0xFF7C3AED) to Color(0xFFC026D3), Color(0xFFEF4444) to Color(0xFFF97316), Color(0xFF0891B2) to Color(0xFF3B82F6),
    Color(0xFF059669) to Color(0xFF0EA5E9), Color(0xFFDB2777) to Color(0xFF8B5CF6), Color(0xFFD97706) to Color(0xFFDC2626),
)
fun accentOf(key: String): Pair<Color, Color> = Accents[(key.hashCode() and 0x7fffffff) % Accents.size]

/** The glow colour of each background family, for the dark and the light look. */
fun backdropGlow(id: String, dark: Boolean): Color = when (id) {
    "ocean" -> if (dark) Color(0xFF0B3A5B) else Color(0xFFD6F0FF)
    "sunset" -> if (dark) Color(0xFF5A2A1A) else Color(0xFFFFE3D1)
    "forest" -> if (dark) Color(0xFF0F4A33) else Color(0xFFD9F5E6)
    else -> if (dark) Color(0xFF241A63) else Color(0xFFE4DBFF)
}
