package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlin.math.sin

/**
 * Liquid Glass bottom dock matching the user's attached icon style:
 * - Left: deep obsidian circle with crisp white `+` icon, orbiting prismatic ring animation & morphing +/× rotation.
 * - Right: charcoal circle with crisp outlined white Mic icon & subtle breathing sonar ring animation.
 */
@Composable
fun InnovativeFloatingDock(
    isDark: Boolean,
    showCreatePicker: Boolean,
    onCreateClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "dock_living_fx")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "create_ring_angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_sonar_pulse"
    )
    val micBreath by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_breath"
    )

    val plusRotation by animateFloatAsState(
        targetValue = if (showCreatePicker) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "plus_morph_rotation"
    )
    val createScale by animateFloatAsState(
        targetValue = if (showCreatePicker) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "create_orb_scale"
    )

    FrostedGlassContainer(
        modifier = modifier,
        shape = CircleShape,
        tintColor = if (isDark) Color(0x9EFFFFFF) else Color(0xC9FFFFFF),
        borderColor = if (isDark) Color(0xD9FFFFFF) else Color(0x8AFFFFFF),
        borderWidth = 1.3.dp,
        elevation = 16.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- 1. Pure Black + Circle with orbiting prismatic ring & morphing +/× ---
            Box(
                modifier = Modifier
                    .scale(createScale)
                    .size(60.dp)
                    .clip(CircleShape)
                    .testTag("fab_create_note")
                    .semantics { contentDescription = "Create note" }
                    .clickable(role = Role.Button, onClick = onCreateClick),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val radius = size.minDimension * 0.5f

                    // Deep obsidian black fill matching the attachment
                    drawCircle(
                        color = Color(0xFF000000),
                        radius = radius - 1.5.dp.toPx()
                    )

                    // Orbiting prismatic animation ring kept cleanly along the rim
                    rotate(degrees = ringAngle) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = if (showCreatePicker) {
                                    listOf(CoralTerracotta, WarmCream, CoralTerracotta, Color(0xFF3A1F1B), CoralTerracotta)
                                } else {
                                    listOf(
                                        SolarYellow.copy(alpha = 0.85f),
                                        CoralTerracotta.copy(alpha = 0.78f),
                                        SageGreen.copy(alpha = 0.75f),
                                        SkyBlue.copy(alpha = 0.78f),
                                        SolarYellow.copy(alpha = 0.85f)
                                    )
                                }
                            ),
                            radius = radius - 1.8.dp.toPx(),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Crisp white + glyph (morphs cleanly into × on open)
                    val arm = 9.dp.toPx()
                    val strokeW = 2.4.dp.toPx()
                    rotate(degrees = plusRotation, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = if (showCreatePicker) CoralTerracotta else Color.White,
                            start = Offset(cx - arm, cy),
                            end = Offset(cx + arm, cy),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = if (showCreatePicker) CoralTerracotta else Color.White,
                            start = Offset(cx, cy - arm),
                            end = Offset(cx, cy + arm),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // --- 2. Muted Charcoal Circle with crisp outlined white Mic icon + sonar pulse animation ---
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .testTag("fab_voice_note")
                    .semantics { contentDescription = "Voice AI note" }
                    .clickable(role = Role.Button, onClick = onVoiceClick),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val radius = size.minDimension * 0.5f

                    // Subtle charcoal circle matching the attachment
                    drawCircle(
                        color = if (isDark) Color(0xFF2D2D34) else Color(0xFF3A3A44),
                        radius = radius - 1.5.dp.toPx()
                    )

                    // Soft animated sonar pulse ring expanding inside the rim
                    val pulseR = radius * (0.56f + 0.38f * pulse)
                    val alphaFade = ((1f - pulse) * 0.45f).coerceIn(0f, 0.45f)
                    drawCircle(
                        color = Color.White.copy(alpha = alphaFade),
                        radius = pulseR,
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Animated subtle shimmer rim ring
                    rotate(degrees = -ringAngle * 0.7f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(cx - radius + 2.dp.toPx(), cy - radius + 2.dp.toPx()),
                            size = Size((radius - 2.dp.toPx()) * 2f, (radius - 2.dp.toPx()) * 2f),
                            style = Stroke(width = 1.3.dp.toPx())
                        )
                    }
                }

                // Crisp outlined white microphone icon matching attachment
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f + 0.08f * sin(ringAngle * 0.05f)),
                    modifier = Modifier
                        .size(26.dp)
                        .scale(micBreath)
                )
            }
        }
    }
}
