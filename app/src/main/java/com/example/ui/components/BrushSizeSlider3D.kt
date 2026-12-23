package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.isDarkSurface

@Composable
fun BrushSizeSlider3D(
    sizePx: Float,
    pageColor: Color,
    accentColor: Color,
    onSizeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = pageColor.isDarkSurface()
    val ink = pageColor.contrastingInk()
    val glassTint = if (isDark) pageColor.copy(alpha = 0.86f) else pageColor.copy(alpha = 0.84f)
    val border = ink.copy(alpha = 0.22f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(999.dp),
        color = glassTint.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, border),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "${sizePx.toInt()} px",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = ink,
                modifier = Modifier.width(48.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSizeChange(1f + frac * 35f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onSizeChange(1f + frac * 35f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cy = size.height / 2f
                    val frac = ((sizePx - 1f) / 35f).coerceIn(0f, 1f)
                    val trackH = 10.dp.toPx()

                    // Smooth recessed curved groove
                    drawRoundRect(
                        color = ink.copy(alpha = 0.16f),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(size.width, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                    // Active filled ribbon
                    val thumbX = frac * size.width
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(accentColor.copy(alpha = 0.7f), accentColor)
                        ),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(thumbX.coerceAtLeast(trackH), trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                    // 3D glossy knob with subtle contact shadow + specular highlight
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = 13.dp.toPx(),
                        center = Offset(thumbX, cy + 2.5.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xFFDCD8CE), Color(0xFF9F998E)),
                            center = Offset(thumbX - 4.dp.toPx(), cy - 4.dp.toPx()),
                            radius = 18.dp.toPx()
                        ),
                        radius = 12.5.dp.toPx(),
                        center = Offset(thumbX, cy)
                    )
                    // Inner brush preview dot
                    drawCircle(
                        color = accentColor,
                        radius = (2f + frac * 6f).dp.toPx().coerceAtMost(8.dp.toPx()),
                        center = Offset(thumbX, cy)
                    )
                }
            }
        }
    }
}
