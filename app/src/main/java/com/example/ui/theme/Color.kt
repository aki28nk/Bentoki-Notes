package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Dashboard Dark Mode Tokens
val ObsidianCanvas = Color(0xFF0A0A0A)
val ObsidianElevated = Color(0xFF161618)
val ObsidianBorder = Color(0xFF2A2A2E)
val ObsidianInactiveBorder = Color(0xFF2C2C2E)
val ObsidianMutedText = Color(0xFF8E8E93)
val KeyboardBarSurface = Color(0xFF141414)
val KeyboardKeycap = Color(0xFF262626)

// Light Mode Dashboard Tokens
val LightCanvas = Color(0xFFF6F4EE)
val LightElevated = Color(0xFFFFFFFF)
val LightBorder = Color(0xFFE3DDD0)
val LightMutedText = Color(0xFF6E6856)

// Note Card Pastel Themes
val CoralTerracotta = Color(0xFFE67550)
val CoralCompletedText = Color(0xFF6B3828)
val SolarYellow = Color(0xFFF8D856)
val SolarTimestamp = Color(0xFF5E5118)
val WarmCream = Color(0xFFF5EED8)
val WarmCreamSecondary = Color(0xFF6E6856)
val SageGreen = Color(0xFFB8E068)
val SkyBlue = Color(0xFF9EC5E5)
val HighlightMarker = Color(0xFFFDE047)

// Extended Aesthetic Page Backgrounds
val LavenderMist = Color(0xFFDED4F5)
val RoseClay = Color(0xFFF2C6C2)
val MintCream = Color(0xFFCDEEE2)
val WarmSand = Color(0xFFE8DAC3)
val PeachSorbet = Color(0xFFF7CFA8)
val IvoryPaper = Color(0xFFFAF7F0)
val SlateNight = Color(0xFF23262E)
val DeepForest = Color(0xFF1E2D24)
val MidnightPlum = Color(0xFF2B2133)

// Toolbar Glass Base
val CreamToolbarGlass = Color(0xB8DAD2B9)

data class NotePaletteOption(
    val name: String,
    val hex: String,
    val color: Color,
    val isDark: Boolean = false
)

val MoonshipPagePalettes: List<NotePaletteOption> = listOf(
    NotePaletteOption("Cream", "#F5EED8", WarmCream),
    NotePaletteOption("Ivory", "#FAF7F0", IvoryPaper),
    NotePaletteOption("Coral", "#E67550", CoralTerracotta),
    NotePaletteOption("Solar", "#F8D856", SolarYellow),
    NotePaletteOption("Sage", "#B8E068", SageGreen),
    NotePaletteOption("Sky", "#9EC5E5", SkyBlue),
    NotePaletteOption("Lavender", "#DED4F5", LavenderMist),
    NotePaletteOption("Rose", "#F2C6C2", RoseClay),
    NotePaletteOption("Mint", "#CDEEE2", MintCream),
    NotePaletteOption("Sand", "#E8DAC3", WarmSand),
    NotePaletteOption("Peach", "#F7CFA8", PeachSorbet),
    NotePaletteOption("Slate", "#23262E", SlateNight, isDark = true),
    NotePaletteOption("Forest", "#1E2D24", DeepForest, isDark = true),
    NotePaletteOption("Plum", "#2B2133", MidnightPlum, isDark = true)
)

fun parseHexColor(hex: String, fallback: Color = WarmCream): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = when (cleaned.length) {
            6 -> cleaned.toLong(16) or 0xFF000000L
            8 -> cleaned.toLong(16)
            else -> return fallback
        }
        Color(value)
    } catch (_: Exception) {
        fallback
    }
}

fun Color.toHexString(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

fun Color.isDarkSurface(): Boolean {
    val luminance = 0.2126f * red + 0.7152f * green + 0.0722f * blue
    return luminance < 0.45f
}

fun Color.contrastingInk(): Color = if (isDarkSurface()) Color(0xFFF5F3EE) else Color(0xFF1A1A1A)

fun Color.contrastingMutedInk(): Color =
    if (isDarkSurface()) Color(0xB3F5F3EE) else Color(0xFF5E5847)

fun Color.tintedControlSurface(alpha: Float = 0.14f): Color =
    if (isDarkSurface()) Color.White.copy(alpha = alpha) else Color(0xFF1A1A1A).copy(alpha = alpha * 0.65f)
