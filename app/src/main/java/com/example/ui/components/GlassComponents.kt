package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun GradientStatusBarScrim(
    baseColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val topAccent = if (isDark) Color(0xFF1D1A2B) else baseColor.copy(alpha = 0.96f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        topAccent,
                        baseColor.copy(alpha = 0.85f),
                        baseColor.copy(alpha = 0f)
                    )
                )
            )
            .windowInsetsTopHeight(WindowInsets.statusBars)
    )
}

@Composable
fun FrostedGlassContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    tintColor: Color = Color(0xCC1B1B1F),
    borderColor: Color = Color(0x38FFFFFF),
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tintColor.copy(alpha = (tintColor.alpha + 0.08f).coerceAtMost(0.95f)),
                        tintColor.copy(alpha = (tintColor.alpha - 0.08f).coerceAtLeast(0.45f))
                    )
                )
            )
            .border(BorderStroke(borderWidth, borderColor), shape),
        content = content
    )
}

@Composable
fun CircleIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1A1A1E),
    iconColor: Color = Color.White,
    borderColor: Color = Color(0xFF2E2E33),
    visualSize: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    testTag: String? = null
) {
    val haptics: HapticFeedbackManager = LocalHaptics.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize)
            .clip(CircleShape)
            .background(containerColor)
            .border(BorderStroke(1.dp, borderColor), CircleShape)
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
        .ifBlank { "M" }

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
