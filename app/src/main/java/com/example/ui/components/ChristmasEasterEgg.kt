package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Snowflake(
    val xFrac: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speed: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val alpha: Float,
    val isStar: Boolean,
    val isGold: Boolean
)

fun isChristmasSeason(): Boolean {
    val cal = Calendar.getInstance()
    val month = cal.get(Calendar.MONTH)
    val day = cal.get(Calendar.DAY_OF_MONTH)
    return month == Calendar.DECEMBER && day in 20..27
}

fun isChristmasDay(): Boolean {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.MONTH) == Calendar.DECEMBER && cal.get(Calendar.DAY_OF_MONTH) == 25
}

fun isChristmasKeyword(text: String): Boolean {
    val lower = text.lowercase()
    return lower.contains("christmas") ||
        lower.contains("xmas") ||
        lower.contains("santa") ||
        lower.contains("ho ho ho") ||
        lower.contains("jingle")
}

/**
 * Home-screen-only multi-depth drifting snow & golden sparkle overlay.
 * Zero per-frame Path allocations for silky 120Hz performance.
 */
@Composable
fun ChristmasSnowOverlay(
    active: Boolean,
    showGreetingBanner: Boolean,
    onDismissBanner: () -> Unit,
    onDisableSnow: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!active) return

    val flakes = remember {
        val rng = Random(20261225)
        List(38) { idx ->
            Snowflake(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = if (idx % 5 == 0) 4.0f + rng.nextFloat() * 2.2f else 1.8f + rng.nextFloat() * 2.3f,
                speed = 0.055f + rng.nextFloat() * 0.080f,
                driftAmp = 0.012f + rng.nextFloat() * 0.022f,
                driftFreq = 0.8f + rng.nextFloat() * 1.2f,
                alpha = 0.42f + rng.nextFloat() * 0.46f,
                isStar = idx % 8 == 0,
                isGold = idx % 9 == 0
            )
        }
    }

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    timeSec += ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
                lastNs = ns
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokePx = 1.3.dp.toPx()
            val t = timeSec
            flakes.forEachIndexed { idx, f ->
                val yNorm = (f.yOffset + t * f.speed) % 1.08f - 0.04f
                val sway = sin(t * f.driftFreq + idx * 0.7f) * f.driftAmp
                val x = ((f.xFrac + sway + 1f) % 1f) * w
                val y = yNorm * h
                val r = f.radiusDp.dp.toPx()
                val tint = if (f.isGold) Color(0xFFFFE28A).copy(alpha = f.alpha)
                else Color.White.copy(alpha = f.alpha)

                if (f.isStar) {
                    val rot = t * 18.0 * if (idx % 2 == 0) 1.0 else -1.0
                    for (arm in 0 until 3) {
                        val angle = Math.toRadians(arm * 60.0 + rot)
                        val dx = (cos(angle) * r * 1.45f).toFloat()
                        val dy = (sin(angle) * r * 1.45f).toFloat()
                        drawLine(
                            color = tint,
                            start = Offset(x - dx, y - dy),
                            end = Offset(x + dx, y + dy),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    drawCircle(color = tint, radius = r, center = Offset(x, y))
                }
            }
        }

        AnimatedVisibility(
            visible = showGreetingBanner,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xE8B92D32),
                border = BorderStroke(1.2.dp, Color(0x88FFE28A)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = Color(0xFFFFE28A),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Merry Christmas! Tap X to stop snow",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                    IconButton(onClick = onDisableSnow) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Turn off snow",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Illustrated Christmas Tree icon button placed next to "My Notes" on the Home Screen.
 */
@Composable
fun ChristmasTreeIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0x1E22C55E),
        border = BorderStroke(1.dp, Color(0x4434D399)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f

                // Trunk
                drawRoundRect(
                    color = Color(0xFF92400E),
                    topLeft = Offset(cx - w * 0.11f, h * 0.78f),
                    size = Size(w * 0.22f, h * 0.18f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                // Bottom tier
                val t3 = Path().apply {
                    moveTo(cx, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(t3, Color(0xFF15803D))
                // Middle tier
                val t2 = Path().apply {
                    moveTo(cx, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.58f)
                    lineTo(w * 0.22f, h * 0.58f)
                    close()
                }
                drawPath(t2, Color(0xFF16A34A))
                // Top tier
                val t1 = Path().apply {
                    moveTo(cx, h * 0.11f)
                    lineTo(w * 0.69f, h * 0.38f)
                    lineTo(w * 0.31f, h * 0.38f)
                    close()
                }
                drawPath(t1, Color(0xFF22C55E))
                // Golden star
                drawCircle(Color(0xFFFACC15), w * 0.11f, Offset(cx, h * 0.11f))
                // Ornaments
                drawCircle(Color(0xFFEF4444), w * 0.065f, Offset(w * 0.36f, h * 0.48f))
                drawCircle(Color(0xFFFDE047), w * 0.06f, Offset(w * 0.64f, h * 0.52f))
                drawCircle(Color(0xFF38BDF8), w * 0.065f, Offset(w * 0.44f, h * 0.68f))
                drawCircle(Color(0xFFFB7185), w * 0.065f, Offset(w * 0.66f, h * 0.71f))
            }
        }
    }
}
