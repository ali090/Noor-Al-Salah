package com.example.salah

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** ألوان مطابقة لأيقونة التطبيق: أزرق ليلي ملكي مع ذهبي. */
private val NightColors = darkColorScheme(
    primary = Color(0xFFE5C158),
    onPrimary = Color(0xFF2B2000),
    primaryContainer = Color(0xFF162C4E),
    onPrimaryContainer = Color(0xFFFDF2B5),
    secondary = Color(0xFFD4AF37),
    onSecondary = Color(0xFF2B2000),
    secondaryContainer = Color(0xFF102542),
    onSecondaryContainer = Color(0xFFFDF2B5),
    background = Color(0xFF071221),
    onBackground = Color(0xFFEAE6D6),
    surface = Color(0xFF0B1930),
    onSurface = Color(0xFFEAE6D6),
    surfaceVariant = Color(0xFF162C4E),
    onSurfaceVariant = Color(0xFFB9C3D6),
    error = Color(0xFFFF8A80),
)

private val DayColors = lightColorScheme(
    primary = Color(0xFF1B3A66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E0F2),
    onPrimaryContainer = Color(0xFF0B1930),
    secondary = Color(0xFFA0781A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFBEFC4),
    onSecondaryContainer = Color(0xFF3B2A00),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF0B1930),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1930),
    surfaceVariant = Color(0xFFE1E7F1),
    onSurfaceVariant = Color(0xFF41506B),
    error = Color(0xFFB3261E),
)

@Composable
fun SalahTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) NightColors else DayColors, content = content)
}
