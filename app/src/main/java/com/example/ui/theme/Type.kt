package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val InterFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val DmSansFont = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val OutfitFont = FontFamily(
    Font(R.font.outfit, FontWeight.Normal),
    Font(R.font.outfit, FontWeight.Medium),
    Font(R.font.outfit, FontWeight.Bold)
)

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlayfairDisplay = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val LoraFont = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.Bold)
)

val MerriweatherFont = FontFamily(
    Font(R.font.merriweather, FontWeight.Normal),
    Font(R.font.merriweather, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val CaveatFont = FontFamily(
    Font(R.font.caveat, FontWeight.Normal),
    Font(R.font.caveat, FontWeight.Bold)
)

val PatrickHandFont = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal)
)

val PacificoFont = FontFamily(
    Font(R.font.pacifico, FontWeight.Normal)
)

val SacramentoFont = FontFamily(
    Font(R.font.sacramento, FontWeight.Normal)
)

val NotoSansTamilFont = FontFamily(
    Font(R.font.noto_sans_tamil, FontWeight.Normal),
    Font(R.font.noto_sans_tamil, FontWeight.Medium)
)

data class BentokiFontOption(
    val key: String,
    val label: String,
    val category: String,
    val family: FontFamily
)

val ALL_BENTOKI_FONTS: List<BentokiFontOption> = listOf(
    BentokiFontOption("jakarta", "Jakarta", "Sans", PlusJakartaSans),
    BentokiFontOption("inter", "Inter", "Sans", InterFont),
    BentokiFontOption("dmsans", "DM Sans", "Sans", DmSansFont),
    BentokiFontOption("outfit", "Outfit", "Modern", OutfitFont),
    BentokiFontOption("space", "Space Grotesk", "Modern", SpaceGroteskFont),
    BentokiFontOption("serif", "Playfair", "Serif", PlayfairDisplay),
    BentokiFontOption("lora", "Lora", "Serif", LoraFont),
    BentokiFontOption("merriweather", "Merriweather", "Serif", MerriweatherFont),
    BentokiFontOption("mono", "JetBrains Mono", "Mono", JetBrainsMono),
    BentokiFontOption("caveat", "Caveat", "Handwriting", CaveatFont),
    BentokiFontOption("patrick", "Patrick Hand", "Handwriting", PatrickHandFont),
    BentokiFontOption("pacifico", "Pacifico", "Script", PacificoFont)
)

fun editorFontFamily(style: String): FontFamily = when (style.lowercase()) {
    "inter" -> InterFont
    "dmsans", "dm_sans" -> DmSansFont
    "outfit" -> OutfitFont
    "space", "space_grotesk" -> SpaceGroteskFont
    "serif", "playfair" -> PlayfairDisplay
    "lora" -> LoraFont
    "merriweather" -> MerriweatherFont
    "mono", "jetbrains" -> JetBrainsMono
    "caveat", "handwriting" -> CaveatFont
    "patrick", "patrick_hand" -> PatrickHandFont
    "pacifico", "script" -> PacificoFont
    else -> PlusJakartaSans
}

fun buildAppTypography(fontKey: String): Typography {
    val primary = editorFontFamily(fontKey)
    val body = if (fontKey.lowercase() in setOf("pacifico", "caveat")) primary else editorFontFamily(fontKey)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 42.sp,
            lineHeight = 44.sp,
            letterSpacing = (-1.2).sp
        ),
        displayMedium = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.Normal,
            fontSize = 36.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.7).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.4).sp
        ),
        titleLarge = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 23.sp,
            letterSpacing = (-0.2).sp
        ),
        titleMedium = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 21.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        labelLarge = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 18.sp
        ),
        labelMedium = TextStyle(
            fontFamily = primary,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    )
}

val AppTypography = buildAppTypography("jakarta")
