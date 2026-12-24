package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
    val month = cal.get(Calendar.MONTH) // 0-indexed: December = 11
    val day = cal.get(Calendar.DAY_OF_MONTH)
    return month == Calendar.DECEMBER && day in 20..27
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
 * Non-blocking multi-depth drifting snow & golden sparkle overlay for the Christmas Easter Egg.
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
        List(46) { idx ->
            Snowflake(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = if (idx % 5 == 0) 4.2f + rng.nextFloat() * 2.5f else 1.8f + rng.nextFloat() * 2.6f,
                speed = 0.055f + rng.nextFloat() * 0.085f,
                driftAmp = 0.012f + rng.nextFloat() * 0.025f,
                driftFreq = 0.8f + rng.nextFloat() * 1.4f,
                alpha = 0.40f + rng.nextFloat() * 0.50f,
                isStar = idx % 7 == 0,
                isGold = idx % 9 == 0
            )
        }
    }

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        var lastNs = 0L
        while (active) {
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
            flakes.forEachIndexed { idx, f ->
                val yNorm = (f.yOffset + timeSec * f.speed) % 1.08f - 0.04f
                val sway = sin(timeSec * f.driftFreq + idx * 0.7f) * f.driftAmp
                val x = ((f.xFrac + sway + 1f) % 1f) * w
                val y = yNorm * h
                val r = f.radiusDp.dp.toPx()
                val tint = if (f.isGold) Color(0xFFFFE28A).copy(alpha = f.alpha)
                else Color.White.copy(alpha = f.alpha)

                if (f.isStar) {
                    // Crisp 6-point snowflake crystal
                    for (arm in 0 until 3) {
                        val angle = Math.toRadians((arm * 60.0) + timeSec * 18.0 * if (idx % 2 == 0) 1 else -1)
                        val dx = (cos(angle) * r * 1.45f).toFloat()
                        val dy = (sin(angle) * r * 1.45f).toFloat()
                        drawLine(
                            color = tint,
                            start = Offset(x - dx, y - dy),
                            end = Offset(x + dx, y + dy),
                            strokeWidth = 1.4.dp.toPx(),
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
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xE8B92D32),
                border = BorderStroke(1.2.dp, Color(0x88FFE28A)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = Color(0xFFFFE28A),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Merry Christmas from Bentoki! Snow brush unlocked",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                    IconButton(
                        onClick = {
                            onDismissBanner()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hide greeting",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
