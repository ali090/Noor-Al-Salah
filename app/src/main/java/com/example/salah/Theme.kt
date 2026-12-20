package com.example.salah

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** الوضع الليلي: خلفية خضراء غامقة جداً، أخضر زمردي، وذهبي للتمييز. */
private val NightColors = darkColorScheme(
    primary = Color(0xFF4CC9A0),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF14574A),
    onPrimaryContainer = Color(0xFFD5F5EA),
    secondary = Color(0xFFFFD54F),
    onSecondary = Color(0xFF3B2F00),
    secondaryContainer = Color(0xFF1E3B38),
    onSecondaryContainer = Color(0xFFFFE9A8),
    background = Color(0xFF0E1A1B),
    onBackground = Color(0xFFE3EEEC),
    surface = Color(0xFF162526),
    onSurface = Color(0xFFE3EEEC),
    surfaceVariant = Color(0xFF1E3234),
    onSurfaceVariant = Color(0xFFB5CBC7),
    error = Color(0xFFFF8A80),
)

private val DayColors = lightColorScheme(
    primary = Color(0xFF1F7A63),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEFE3),
    onPrimaryContainer = Color(0xFF0B3B2F),
    secondary = Color(0xFFB8860B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF1C4),
    onSecondaryContainer = Color(0xFF3B2F00),
    background = Color(0xFFF3F7F6),
    onBackground = Color(0xFF10211E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF10211E),
    surfaceVariant = Color(0xFFE2ECE9),
    onSurfaceVariant = Color(0xFF3C504B),
    error = Color(0xFFB3261E),
)

@Composable
fun SalahTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) NightColors else DayColors, content = content)
}
