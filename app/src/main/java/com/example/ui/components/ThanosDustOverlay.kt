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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DeletedToastItem as UiDeletedToast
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

/**
 * Slow Thanos dust vortex funneling directly into the clean matte graphite trash can matching image 2.
 */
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
        List(76) { idx ->
            val r = Random(triggerKey * 131 + idx)
            SnapDustParticle(
                startXFrac = 0.16f + r.nextFloat() * 0.68f,
                startYFrac = 0.22f + r.nextFloat() * 0.38f,
                swirlAmplitude = (r.nextFloat() - 0.5f) * 116f,
                radius = 2.8f + r.nextFloat() * 5.6f,
                delay = (idx / 76f) * 0.34f,
                color = when (idx % 4) {
                    0 -> dustColor.copy(alpha = 0.92f)
                    1 -> WarmCream.copy(alpha = 0.85f)
                    2 -> Color.White.copy(alpha = 0.78f)
                    else -> Color(0xFF7D7D86).copy(alpha = 0.75f)
                }
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(2_800, easing = FastOutSlowInEasing))
        onAnimationDone()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value

            val binEnter = (t / 0.20f).coerceIn(0f, 1f)
            val binExit = ((t - 0.80f) / 0.20f).coerceIn(0f, 1f)
            val binRise = (binEnter * (1f - binExit)).coerceIn(0f, 1f)

            val binW = 54.dp.toPx()
            val binH = 60.dp.toPx()
            val targetCenterY = size.height - 150.dp.toPx()
            val hiddenCenterY = size.height + 90.dp.toPx()
            val shakeX = if (t in 0.48f..0.76f) sin((t - 0.48f) * 56f) * 3.8f else 0f
            val cx = size.width * 0.5f + shakeX
            val cy = hiddenCenterY + (targetCenterY - hiddenCenterY) * binRise

            // Lid swings gently open as particles enter, then closes
            val lidOpen = when {
                t < 0.14f -> 0f
                t < 0.28f -> (t - 0.14f) / 0.14f
                t < 0.74f -> 1f
                t < 0.86f -> 1f - (t - 0.74f) / 0.12f
                else -> 0f
            }

            // 1. Slow swirling Thanos dust particles funneling into the open matte trash can
            val targetX = cx
            val targetY = cy - binH * 0.28f
            particles.forEach { p ->
                val localT = ((t - p.delay) / 0.54f).coerceIn(0f, 1f)
                if (localT <= 0f || localT >= 1f) return@forEach
                val eased = localT * localT
                val sx = size.width * p.startXFrac
                val sy = size.height * p.startYFrac
                val liftX = sin(localT * Math.PI).toFloat() * p.swirlAmplitude
                val liftY = -sin(localT * Math.PI).toFloat() * 54f
                val px = sx + (targetX - sx) * eased + liftX * (1f - eased * 0.65f)
                val py = sy + (targetY - sy) * eased + liftY
                val alpha = ((1f - localT * 0.60f) * if (localT < 0.14f) localT / 0.14f else 1f).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - localT * 0.58f),
                    center = Offset(px, py)
                )
            }

            // 2. Matte charcoal rounded trash can body (exact silhouette & 3 gray slots from image 2)
            val bodyW = binW * 0.78f
            val bodyH = binH * 0.66f
            val bodyTop = cy - binH * 0.14f
            val bodyLeft = cx - bodyW * 0.5f
            val bodyCorner = CornerRadius(14.dp.toPx(), 14.dp.toPx())

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF34343B), Color(0xFF1E1E23)),
                    startY = bodyTop,
                    endY = bodyTop + bodyH
                ),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner
            )
            drawRoundRect(
                color = Color(0xFF5D5D66),
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = bodyCorner,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // 3 vertical muted gray pill slots
            val slotW = 4.6.dp.toPx()
            val slotH = bodyH * 0.56f
            val slotTop = bodyTop + (bodyH - slotH) * 0.5f
            val slotGap = 5.6.dp.toPx()
            val slotsStart = cx - slotW * 1.5f - slotGap
            repeat(3) { i ->
                drawRoundRect(
                    color = Color(0xFF63636B),
                    topLeft = Offset(slotsStart + i * (slotW + slotGap), slotTop),
                    size = Size(slotW, slotH),
                    cornerRadius = CornerRadius(slotW, slotW)
                )
            }

            // 3. Detached rounded horizontal lid with small top handle
            val lidW = binW * 0.98f
            val lidH = 9.dp.toPx()
            val lidTop = bodyTop - lidH - 6.dp.toPx()
            val lidLeft = cx - lidW * 0.5f
            val hinge = Offset(lidLeft, lidTop + lidH * 0.5f)
            rotate(degrees = -52f * lidOpen, pivot = hinge) {
                // Small rounded top handle cap
                val handleW = lidW * 0.32f
                val handleH = 5.5.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF42424B), Color(0xFF2B2B32))),
                    topLeft = Offset(cx - handleW * 0.5f, lidTop - handleH + 1.dp.toPx()),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleH, handleH)
                )
                drawRoundRect(
                    color = Color(0xFF5D5D66),
                    topLeft = Offset(cx - handleW * 0.5f, lidTop - handleH + 1.dp.toPx()),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleH, handleH),
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Horizontal lid bar
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF3E3E47), Color(0xFF24242A))),
                    topLeft = Offset(lidLeft, lidTop),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(lidH, lidH)
                )
                drawRoundRect(
                    color = Color(0xFF5D5D66),
                    topLeft = Offset(lidLeft, lidTop),
                    size = Size(lidW, lidH),
                    cornerRadius = CornerRadius(lidH, lidH),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }
}

/**
 * Clean dark rounded pill toast matching image 2: "Note deleted   UNDO".
 */
@Composable
fun MiniTrashUndoBar(
    deletedItems: List<UiDeletedToast>,
    onUndo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val latest = deletedItems.lastOrNull()
    val undoGold = Color(0xFFF5C84B)

    AnimatedVisibility(
        visible = latest != null,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 104.dp, start = 20.dp, end = 20.dp)
    ) {
        if (latest != null) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1D1D21),
                border = BorderStroke(1.dp, Color(0xFF35353C))
            ) {
                Row(
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = if (deletedItems.size > 1) "${deletedItems.size} notes deleted" else "Note deleted",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .testTag("trash_undo_button")
                            .clickable { onUndo(latest.noteId) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "UNDO",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = undoGold
                        )
                    }
                }
            }
        }
    }
}
