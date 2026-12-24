package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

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

private tailrec fun Context.findActivityWindow(): android.view.Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}

@Composable
fun MoonshipTheme(
    darkTheme: Boolean = true,
    fontKey: String = "jakarta",
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MoonshipDarkScheme else MoonshipLightScheme
    val typography = remember(fontKey) { buildAppTypography(fontKey) }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivityWindow()
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = MoonshipShapes,
        content = content
    )
}
