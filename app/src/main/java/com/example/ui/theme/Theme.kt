package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MoonshipDarkScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF0A0A0A),
    secondary = WarmCream,
    onSecondary = Color(0xFF1A1A1A),
    tertiary = SolarYellow,
    onTertiary = Color(0xFF1A1A1A),
    background = ObsidianCanvas,
    onBackground = Color.White,
    surface = ObsidianElevated,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = ObsidianMutedText,
    outline = ObsidianBorder,
    outlineVariant = ObsidianInactiveBorder,
    error = Color(0xFFFF6B57),
    onError = Color.Black
)

private val MoonshipLightScheme = lightColorScheme(
    primary = Color(0xFF141414),
    onPrimary = Color.White,
    secondary = CoralTerracotta,
    onSecondary = Color(0xFF1A1A1A),
    tertiary = SolarYellow,
    onTertiary = Color(0xFF1A1A1A),
    background = LightCanvas,
    onBackground = Color(0xFF1A1A1A),
    surface = LightElevated,
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = WarmCream,
    onSurfaceVariant = LightMutedText,
    outline = LightBorder,
    outlineVariant = Color(0xFFE9E2D4),
    error = Color(0xFFB3261E),
    onError = Color.White
)

val MoonshipShapes = Shapes(
    small = RoundedCornerShape(20.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MoonshipTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MoonshipDarkScheme else MoonshipLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = MoonshipShapes,
        content = content
    )
}
