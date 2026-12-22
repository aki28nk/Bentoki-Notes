package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.DeletedToastItem as UiDeletedToast
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.WarmCream
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class DustParticle(
    val xFrac: Float,
    val yFrac: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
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
        List(72) { idx ->
            val r = Random(triggerKey * 97 + idx)
            val angle = r.nextFloat() * 1.4f - 1.1f // drift right-and-up like Thanos snap
            val speed = 120f + r.nextFloat() * 440f
            DustParticle(
                xFrac = 0.18f + r.nextFloat() * 0.64f,
                yFrac = 0.25f + r.nextFloat() * 0.45f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - r.nextFloat() * 160f,
                radius = 3f + r.nextFloat() * 8f,
                color = if (idx % 3 == 0) dustColor.copy(alpha = 0.9f)
                else if (idx % 3 == 1) Color(0xFFD6C7A3)
                else Color(0xFF8E8E93)
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(980, easing = FastOutSlowInEasing))
        onAnimationDone()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value
            particles.forEachIndexed { idx, p ->
                val delay = (idx / particles.size.toFloat()) * 0.28f
                val localT = ((t - delay) / (1f - delay)).coerceIn(0f, 1f)
                if (localT <= 0f) return@forEachIndexed
                val cx = size.width * p.xFrac + p.vx * localT
                val cy = size.height * p.yFrac + p.vy * localT + 140f * localT * localT
                val alpha = (1f - localT).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius * (1f - localT * 0.55f),
                    center = Offset(cx, cy)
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
            .padding(bottom = 100.dp, start = 20.dp, end = 20.dp)
    ) {
        if (latest != null) {
            FrostedGlassContainer(
                shape = RoundedCornerShape(999.dp),
                tintColor = Color(0xE618181C),
                borderColor = CoralTerracotta.copy(alpha = 0.55f),
                borderWidth = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Trash bin",
                        tint = CoralTerracotta,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (deletedItems.size > 1) "${deletedItems.size} notes dusted" else "Dusted \"${latest.title.take(18)}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmCream
                    )
                    TextButton(onClick = { onUndo(latest.noteId) }) {
                        Text("Undo", color = CoralTerracotta)
                    }
                }
            }
        }
    }
}
