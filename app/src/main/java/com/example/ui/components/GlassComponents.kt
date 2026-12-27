package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.util.HapticFeedbackManager
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch
import java.io.File

data class LiquidGlassConfig(
    val enabled: Boolean = true,
    val transparency: Float = 0.55f,
    val blurDp: Float = 14f,
    val borderGlow: Float = 0.65f,
    val colorMode: String = "white" // "white", "grey", or "black"
) {
    fun resolveTint(defaultTint: Color): Color = when (colorMode) {
        "white" -> Color(0xFFEBEBF0)
        "black" -> Color(0xFF0A0A0D)
        else -> Color(0xFF282830) // sleek frosted grey
    }

    fun resolveBorder(): Color = when (colorMode) {
        "white" -> Color(0x88FFFFFF)
        "black" -> Color(0x38FFFFFF)
        else -> Color(0x47FFFFFF)
    }

    fun resolveForeground(defaultFg: Color): Color = when (colorMode) {
        "white" -> Color(0xFF141418)
        else -> if (defaultFg == Color(0xFF141418)) Color.White else defaultFg
    }
}

val LocalGlassConfig = compositionLocalOf { LiquidGlassConfig() }

enum class IconAnimStyle { BOUNCE, ROTATE, PULSE, SHAKE }

@Composable
fun GradientStatusBarScrim(
    baseColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val topAccent = if (isDark) Color(0xCC0A0A0D) else baseColor.copy(alpha = 0.94f)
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
 * Simple, clean, flat frosted glass container (no heavy 3D bevels or complex glare).
 * Driven smoothly by [LocalGlassConfig] preferences in Settings.
 */
@Composable
fun FrostedGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    tintColor: Color = Color(0xCC1B1B20),
    borderColor: Color = Color(0x2EFFFFFF),
    borderWidth: Dp = 1.dp,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val resolvedTint = glass.resolveTint(tintColor)
    val resolvedBorder = glass.resolveBorder()

    if (!glass.enabled) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = resolvedTint.copy(alpha = 0.96f),
            border = BorderStroke(borderWidth, resolvedBorder.copy(alpha = 0.28f))
        ) {
            Box(content = content)
        }
        return
    }

    val effectiveAlpha = (1f - glass.transparency * 0.56f).coerceIn(0.28f, 0.94f)
    val rimAlpha = (resolvedBorder.alpha * (0.42f + glass.borderGlow * 0.85f)).coerceIn(0.10f, 0.70f)
    // Lightweight frosted glass gradient replaces costly per-widget RenderEffect blur passes
    val frostedBrush = remember(resolvedTint, effectiveAlpha) {
        androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.09f + glass.borderGlow * 0.08f).coerceAtMost(0.20f)),
                resolvedTint.copy(alpha = effectiveAlpha),
                resolvedTint.copy(alpha = (effectiveAlpha + 0.08f).coerceAtMost(0.95f))
            )
        )
    }

    Box(
        modifier = modifier.clip(shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(frostedBrush)
        )
        Box(
            modifier = Modifier.border(
                BorderStroke(borderWidth, resolvedBorder.copy(alpha = rimAlpha)),
                shape
            ),
            content = content
        )
    }
}

/**
 * Tactile animated circular action button.
 * Supports simple frosted glass (when useGlass = true) and spring-animated icon micro-interactions.
 */
@Composable
fun CircleIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1F1F26),
    iconColor: Color = Color.White,
    borderColor: Color = Color(0x28FFFFFF),
    visualSize: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    useGlass: Boolean = false,
    iconAnimStyle: IconAnimStyle = IconAnimStyle.BOUNCE,
    testTag: String? = null
) {
    val haptics: HapticFeedbackManager = LocalHaptics.current
    val glass = LocalGlassConfig.current
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val trigger = remember { Animatable(0f) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "circle_press_scale"
    )

    val applyGlass = useGlass && glass.enabled
    val effAlpha = if (applyGlass) (1f - glass.transparency * 0.58f).coerceIn(0.24f, 0.88f) else containerColor.alpha
    val bgColor = if (applyGlass) glass.resolveTint(containerColor).copy(alpha = effAlpha) else containerColor
    val baseBorder = if (applyGlass) glass.resolveBorder() else borderColor
    val effBorderAlpha = if (applyGlass) (baseBorder.alpha * (0.4f + glass.borderGlow * 0.8f)).coerceIn(0.1f, 0.62f) else borderColor.alpha.coerceAtMost(0.28f)
    val resolvedIconColor = if (applyGlass) {
        if (glass.colorMode == "white") Color(0xFF141418) else iconColor
    } else iconColor

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .size(visualSize)
            .clip(CircleShape)
            .background(bgColor)
            .border(BorderStroke(1.dp, baseBorder.copy(alpha = effBorderAlpha)), CircleShape)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    haptics.tap()
                    scope.launch {
                        trigger.snapTo(1f)
                        trigger.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedIconColor,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val v = trigger.value
                    when (iconAnimStyle) {
                        IconAnimStyle.BOUNCE -> {
                            scaleX = 1f + v * 0.22f
                            scaleY = 1f + v * 0.22f
                        }
                        IconAnimStyle.ROTATE -> rotationZ = v * 28f
                        IconAnimStyle.PULSE -> {
                            scaleX = 1f + v * 0.28f
                            scaleY = 1f + v * 0.28f
                        }
                        IconAnimStyle.SHAKE -> {
                            rotationZ = kotlin.math.sin(v * Math.PI * 3).toFloat() * 14f
                        }
                    }
                }
        )
    }
}

/**
 * Drop-in animated IconButton with spring press scale + micro-animation on every tap.
 */
@Composable
fun AnimatedIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    iconSize: Dp = 21.dp,
    animStyle: IconAnimStyle = IconAnimStyle.BOUNCE,
    enabled: Boolean = true
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val trigger = remember { Animatable(0f) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "anim_icon_press"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true, radius = 22.dp),
                onClick = {
                    scope.launch {
                        trigger.snapTo(1f)
                        trigger.animateTo(0f, tween(340))
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    val v = trigger.value
                    when (animStyle) {
                        IconAnimStyle.BOUNCE -> {
                            scaleX *= (1f + v * 0.24f)
                            scaleY *= (1f + v * 0.24f)
                        }
                        IconAnimStyle.ROTATE -> rotationZ = v * 32f
                        IconAnimStyle.PULSE -> {
                            scaleX *= (1f + v * 0.30f)
                            scaleY *= (1f + v * 0.30f)
                        }
                        IconAnimStyle.SHAKE -> {
                            rotationZ = kotlin.math.sin(v * Math.PI * 4).toFloat() * 16f
                        }
                    }
                }
        )
    }
}

/**
 * Minimalist Apple iOS-style capsule text action button (e.g., "Save", "Done", "Reset").
 * Includes tactile spring press feedback and reserves a 48.dp minimum touch target.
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "ios_pill_press"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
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
            localFile != null && localFile.exists() -> BentoAsyncImage(
                model = localFile,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                maxSide = 320
            )
            !photoRef.isNullOrBlank() && photoRef.startsWith("http") -> BentoAsyncImage(
                model = photoRef,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                maxSide = 320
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
