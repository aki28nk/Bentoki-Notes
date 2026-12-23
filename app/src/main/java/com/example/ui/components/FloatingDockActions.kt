package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Simple flat frosted glass bottom dock matching image 1:
 * - Left: pure black circle with animated white +/× glyph.
 * - Right: matte charcoal circle with animated outlined white Mic glyph & subtle pulse ring.
 */
@Composable
fun InnovativeFloatingDock(
    isDark: Boolean,
    showCreatePicker: Boolean,
    onCreateClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "dock_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_pulse"
    )
    val micScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_breath"
    )

    val createInteraction = remember { MutableInteractionSource() }
    val createPressed by createInteraction.collectIsPressedAsState()
    val voiceInteraction = remember { MutableInteractionSource() }
    val voicePressed by voiceInteraction.collectIsPressedAsState()

    val plusRotation by animateFloatAsState(
        targetValue = if (showCreatePicker) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "plus_rotation"
    )
    val createScale by animateFloatAsState(
        targetValue = if (createPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "create_press_scale"
    )
    val voiceScale by animateFloatAsState(
        targetValue = if (voicePressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "voice_press_scale"
    )

    // Simple, clean frosted glass capsule driven by user's White (default) / Grey / Black setting
    FrostedGlassContainer(
        modifier = modifier,
        shape = CircleShape,
        tintColor = if (isDark) Color(0xFFEBEBF0) else Color(0xFFEBEBF0),
        borderColor = if (isDark) Color(0x88FFFFFF) else Color(0x33000000),
        borderWidth = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: pure black circle + crisp morphing white + icon
            Box(
                modifier = Modifier
                    .scale(createScale)
                    .size(58.dp)
                    .clip(CircleShape)
                    .testTag("fab_create_note")
                    .semantics { contentDescription = "Create note" }
                    .clickable(
                        interactionSource = createInteraction,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        role = Role.Button,
                        onClick = onCreateClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    drawCircle(color = Color(0xFF000000))

                    val arm = 9.dp.toPx()
                    rotate(degrees = plusRotation, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = Color.White,
                            start = Offset(cx - arm, cy),
                            end = Offset(cx + arm, cy),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(cx, cy - arm),
                            end = Offset(cx, cy + arm),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // Right: charcoal circle + animated outlined white Mic icon
            Box(
                modifier = Modifier
                    .scale(voiceScale)
                    .size(58.dp)
                    .clip(CircleShape)
                    .testTag("fab_voice_note")
                    .semantics { contentDescription = "Voice AI note" }
                    .clickable(
                        interactionSource = voiceInteraction,
                        indication = androidx.compose.material3.ripple(bounded = true),
                        role = Role.Button,
                        onClick = onVoiceClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = size.minDimension * 0.5f
                    drawCircle(color = Color(0xFF2D2D34))
                    val pulseR = radius * (0.54f + 0.40f * pulse)
                    drawCircle(
                        color = Color.White.copy(alpha = ((1f - pulse) * 0.34f).coerceIn(0f, 0.34f)),
                        radius = pulseR,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(25.dp)
                        .scale(micScale)
                )
            }
        }
    }
}
