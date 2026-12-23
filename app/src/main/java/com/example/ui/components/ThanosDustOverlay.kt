package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.DeletedToastItem as UiDeletedToast
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.WarmCream
import kotlin.math.sin
import kotlin.random.Random

private data class SnapDustParticle(
    val startXFrac: Float,
    val startYFrac: Float,
    val swirlAmplitude: Float,
    val radius: Float,
    val delay: Float,
    val color: Color
)

@Composable
fun ThanosSnapOverlay(
    triggerKey: Int,
    dustColor: Color,
    onAnimationDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey, dustColor) {
        List(78) { idx ->
            val r = Random(triggerKey * 131 + idx)
            SnapDustParticle(
                startXFrac = 0.16f + r.nextFloat() * 0.68f,
                startYFrac = 0.22f + r.nextFloat() * 0.40f,
                swirlAmplitude = (r.nextFloat() - 0.5f) * 120f,
                radius = 3.0f + r.nextFloat() * 6.2f,
                delay = (idx / 78f) * 0.34f,
                color = when (idx % 4) {
                    0 -> dustColor.copy(alpha = 0.95f)
                    1 -> WarmCream.copy(alpha = 0.85f)
                    2 -> Color.White.copy(alpha = 0.78f)
                    else -> Color(0xFF9C9CA8).copy(alpha = 0.75f)
                }
            )
        }
    }

    // Much slower, deliberate Thanos-snap + trash-can drop animation (~2.8 seconds)
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(2_800, easing = FastOutSlowInEasing))
        onAnimationDone()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value

            // Smaller, sleeker trash can gliding smoothly up from bottom and back down
            val binEnter = (t / 0.20f).coerceIn(0f, 1f)
            val binExit = ((t - 0.80f) / 0.20f).coerceIn(0f, 1f)
            val binRise = (binEnter * (1f - binExit)).coerceIn(0f, 1f)

            val binWidth = 54.dp.toPx()
            val binHeight = 60.dp.toPx()
            val binTargetCenterY = size.height - 126.dp.toPx()
            val hiddenCenterY = size.height + 90.dp.toPx()
            val shakeX = if (t in 0.48f..0.76f) sin((t - 0.48f) * 58f) * 4.5f else 0f
            val binCenterX = size.width * 0.5f + shakeX
            val binCenterY = hiddenCenterY + (binTargetCenterY - hiddenCenterY) * binRise

            // Lid swings open slowly, stays open while dust funnels in, then shuts gently
            val lidOpen = when {
                t < 0.14f -> 0f
                t < 0.28f -> (t - 0.14f) / 0.14f
                t < 0.74f -> 1f
                t < 0.86f -> 1f - (t - 0.74f) / 0.12f
                else -> 0f
            }

            // 1. Slow swirling Thanos dust particles funneling straight into the open trash can
            val targetX = binCenterX
            val targetY = binCenterY - binHeight * 0.34f
            particles.forEach { p ->
                val localT = ((t - p.delay) / 0.54f).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) return@forEach
                val eased = localT * localT
                val sx = size.width * p.startXFrac
                val sy = size.height * p.startYFrac
                val liftX = sin(localT * Math.PI).toFloat() * p.swirlAmplitude
                val liftY = -sin(localT * Math.PI).toFloat() * 58f
                val cx = sx + (targetX - sx) * eased + liftX * (1f - eased * 0.65f)
                val cy = sy + (targetY - sy) * eased + liftY
                val alpha = ((1f - localT * 0.60f) * if (localT < 0.14f) localT / 0.14f else 1f).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - localT * 0.58f),
                    center = Offset(cx, cy)
                )
            }

            // 2. Subtle compact glow ring behind the small trash can
            drawCircle(
                color = CoralTerracotta.copy(alpha = 0.16f * binRise),
                radius = binWidth * 0.85f,
                center = Offset(binCenterX, binCenterY)
            )

            // 3. Compact Material Trash Can Body
            val bodyTop = binCenterY - binHeight * 0.34f
            val bodyLeft = binCenterX - binWidth * 0.42f
            val bodyRight = binCenterX + binWidth * 0.42f
            val bodyBottom = binCenterY + binHeight * 0.46f

            val bodyPath = Path().apply {
                moveTo(bodyLeft, bodyTop)
                lineTo(bodyRight, bodyTop)
                lineTo(bodyRight - binWidth * 0.08f, bodyBottom)
                lineTo(bodyLeft + binWidth * 0.08f, bodyBottom)
                close()
            }
            drawPath(bodyPath, color = Color(0xF51A1A20))
            drawPath(bodyPath, color = Color.White.copy(alpha = 0.42f), style = Stroke(width = 2.2f))

            listOf(-0.18f, 0f, 0.18f).forEach { frac ->
                val xTop = binCenterX + binWidth * frac
                val xBot = binCenterX + binWidth * frac * 0.82f
                drawLine(
                    color = CoralTerracotta.copy(alpha = 0.78f),
                    start = Offset(xTop, bodyTop + 10f),
                    end = Offset(xBot, bodyBottom - 10f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // 4. Compact Hinged Trash Can Lid
            val lidW = binWidth * 0.96f
            val lidH = 7.dp.toPx()
            val hinge = Offset(binCenterX - lidW * 0.5f, bodyTop - 3.dp.toPx())
            rotate(degrees = -58f * lidOpen, pivot = hinge) {
                drawRoundRect(
                    color = Color(0xF526262E),
                    topLeft = Offset(hinge.x, hinge.y - lidH),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.50f),
                    topLeft = Offset(hinge.x, hinge.y - lidH),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 1.8f)
                )
                drawRoundRect(
                    color = CoralTerracotta,
                    topLeft = Offset(hinge.x + lidW * 0.36f, hinge.y - lidH - 5.dp.toPx()),
                    size = Size(lidW * 0.28f, 4.5.dp.toPx()),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
    }
}

@Composable
fun MiniTrashUndoBar(
    deletedItems: List<UiDeletedToast>,
    onUndo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = deletedItems.lastOrNull()
    AnimatedVisibility(
        visible = latest != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 104.dp, start = 20.dp, end = 20.dp)
    ) {
        if (latest != null) {
            // Clean Material 3 bar with minimalist iOS-style Undo capsule button
            Surface(
                shape = CircleShape,
                color = Color(0xF018181E),
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Moved to trash",
                        tint = CoralTerracotta,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (deletedItems.size > 1) "${deletedItems.size} notes trashed" else "Trashed \"${latest.title.take(18)}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmCream
                    )
                    IosPillButton(
                        text = "Undo",
                        onClick = { onUndo(latest.noteId) },
                        containerColor = CoralTerracotta.copy(alpha = 0.20f),
                        contentColor = CoralTerracotta,
                        testTag = "trash_undo_button"
                    )
                }
            }
        }
    }
}
