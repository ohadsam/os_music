package com.ohadsam.osmusic.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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

/** [mode] is "dark" | "light" | "system". */
@Composable
fun OsMusicTheme(mode: String, content: @Composable () -> Unit) {
    val dark = when (mode) { "light" -> false; "system" -> isSystemInDarkTheme(); else -> true }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
