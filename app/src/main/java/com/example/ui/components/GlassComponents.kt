package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.util.HapticFeedbackManager
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import java.io.File

data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val transparency: Float = 0.55f,
    val blurDp: Float = 14f,
    val borderGlow: Float = 0.65f
)

val LocalGlassConfig = compositionLocalOf { LiquidGlassConfig() }

@Composable
fun GradientStatusBarScrim(
    baseColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val topAccent = if (isDark) Color(0xCC121216) else baseColor.copy(alpha = 0.94f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        topAccent,
                        baseColor.copy(alpha = 0.72f),
                        baseColor.copy(alpha = 0f)
                    )
                )
            )
            .windowInsetsTopHeight(WindowInsets.statusBars)
    )
}

/**
 * Tunable Liquid Glass container driven by [LocalGlassConfig].
 * Intended strictly for the Home floating dock (+ / Voice) and Shared icons.
 */
@Composable
fun FrostedGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    tintColor: Color = Color(0xA61E1E24),
    borderColor: Color = Color(0x47FFFFFF),
    borderWidth: Dp = 1.dp,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    if (!glass.enabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = tintColor.copy(alpha = 0.94f),
            tonalElevation = 2.dp,
            shadowElevation = (elevation * 0.4f),
            border = BorderStroke(borderWidth, borderColor.copy(alpha = 0.25f))
        ) {
            Box(content = content)
        }
        return
    }

    val effectiveAlpha = (1f - glass.transparency * 0.68f).coerceIn(0.22f, 0.92f)
    val sheenAlpha = ((glass.blurDp / 28f) * 0.20f + 0.06f).coerceIn(0.05f, 0.28f)
    val rimTop = (borderColor.alpha * (0.45f + glass.borderGlow * 1.15f)).coerceIn(0.10f, 0.95f)
    val rimBottom = (borderColor.alpha * (0.15f + glass.borderGlow * 0.40f)).coerceIn(0.05f, 0.55f)
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glass.blurDp > 0.5f) {
        Modifier.blur((glass.blurDp * 0.45f).dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.36f),
                spotColor = Color.Black.copy(alpha = 0.46f)
            )
            .clip(shape)
    ) {
        // Dedicated frosted layer so inner icons/text always remain razor sharp
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenAlpha),
                            tintColor.copy(alpha = effectiveAlpha),
                            tintColor.copy(alpha = (effectiveAlpha * 0.80f).coerceAtLeast(0.18f))
                        )
                    )
                )
        )
        // Specular liquid-glass rim & crisp foreground content
        Box(
            modifier = Modifier
                .border(
                    BorderStroke(
                        borderWidth,
                        Brush.verticalGradient(
                            colors = listOf(
                                borderColor.copy(alpha = rimTop),
                                borderColor.copy(alpha = rimBottom)
                            )
                        )
                    ),
                    shape
                ),
            content = content
        )
    }
}

/**
 * Circular action button with optional liquid glass mode (used ONLY for Shared buttons when useGlass = true).
 * Otherwise renders as a clean, crisp Material 3 tonal icon button.
 */
@Composable
fun CircleIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0x99202026),
    iconColor: Color = Color.White,
    borderColor: Color = Color(0x42FFFFFF),
    visualSize: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    useGlass: Boolean = false,
    testTag: String? = null
) {
    val haptics: HapticFeedbackManager = LocalHaptics.current
    val glass = LocalGlassConfig.current
    val applyGlass = useGlass && glass.enabled

    val bgBrush = if (applyGlass) {
        val effAlpha = (1f - glass.transparency * 0.65f).coerceIn(0.24f, 0.90f)
        val sheen = ((glass.blurDp / 28f) * 0.22f + 0.08f).coerceIn(0.06f, 0.30f)
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = sheen),
                containerColor.copy(alpha = effAlpha),
                containerColor.copy(alpha = (effAlpha * 0.82f).coerceAtLeast(0.18f))
            )
        )
    } else {
        Brush.verticalGradient(listOf(containerColor, containerColor))
    }

    val effectiveBorder = if (applyGlass) {
        val topA = (borderColor.alpha * (0.45f + glass.borderGlow * 1.1f)).coerceIn(0.12f, 0.92f)
        val botA = (borderColor.alpha * (0.16f + glass.borderGlow * 0.38f)).coerceIn(0.06f, 0.50f)
        BorderStroke(
            1.dp,
            Brush.verticalGradient(listOf(borderColor.copy(alpha = topA), borderColor.copy(alpha = botA)))
        )
    } else {
        BorderStroke(1.dp, borderColor.copy(alpha = borderColor.alpha.coerceAtMost(0.28f)))
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize)
            .clip(CircleShape)
            .background(bgBrush)
            .border(effectiveBorder, CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable {
                haptics.tap()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Minimalist Apple iOS-style capsule text action button (e.g., "Save", "Done", "Reset").
 * Always reserves a 48.dp minimum touch target around a crisp compact pill.
 */
@Composable
fun IosPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1C1C1E),
    contentColor: Color = Color.White,
    borderColor: Color = Color.Transparent,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val haptics = LocalHaptics.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(enabled = enabled) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) containerColor else containerColor.copy(alpha = 0.42f),
            border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun AvatarCircle(
    photoRef: String?,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    borderColor: Color = Color(0xFFF5EED8),
    borderWidth: Dp = 2.dp
) {
    val drawableRes = ImageStorageHelper.resolveDrawableRes(photoRef)
    val localFile = photoRef?.takeIf { !it.startsWith("http") && !it.startsWith("drawable:") && it.isNotBlank() }?.let { File(it) }
    val initials = displayName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "B" }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color(0xFF2B2B30),
        border = BorderStroke(borderWidth, borderColor)
    ) {
        when {
            drawableRes != null -> Image(
                painter = painterResource(drawableRes),
                contentDescription = displayName,
                contentScale = ContentScale.Crop
            )
            localFile != null && localFile.exists() -> AsyncImage(
                model = localFile,
                contentDescription = displayName,
                contentScale = ContentScale.Crop
            )
            !photoRef.isNullOrBlank() && photoRef.startsWith("http") -> AsyncImage(
                model = photoRef,
                contentDescription = displayName,
                contentScale = ContentScale.Crop
            )
            else -> Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF5EED8)
                )
            }
        }
    }
}

@Composable
fun RelativeTimeLabel(epochMs: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "Updated ${mins}m ago"
        hours < 24 -> "Updated ${hours}h ago"
        days == 1L -> "Updated yesterday"
        else -> "Updated ${days}d ago"
    }
}
