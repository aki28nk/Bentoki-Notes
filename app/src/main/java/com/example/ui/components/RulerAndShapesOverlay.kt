package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.ShapeData
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.parseHexColor
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InteractiveRulerOverlay(
    accentColor: Color,
    pageColor: Color,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(40f) }
    var offsetY by remember { mutableFloatStateOf(420f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    val ink = pageColor.contrastingInk()

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .rotate(rotation)
                .width(340.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(pageColor.copy(alpha = 0.78f))
                .border(1.5.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, _, rot ->
                        offsetX += pan.x
                        offsetY += pan.y
                        rotation = (rotation + rot) % 360f
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paint = android.graphics.Paint().apply {
                    color = ink.toArgb()
                    textSize = 22f
                    isAntiAlias = true
                }
                val step = size.width / 20f
                for (i in 0..20) {
                    val x = i * step
                    val tickH = when {
                        i % 5 == 0 -> 26.dp.toPx()
                        i % 2 == 0 -> 18.dp.toPx()
                        else -> 11.dp.toPx()
                    }
                    drawLine(
                        color = if (i % 5 == 0) accentColor else ink.copy(alpha = 0.7f),
                        start = Offset(x, 0f),
                        end = Offset(x, tickH),
                        strokeWidth = if (i % 5 == 0) 2.5f else 1.5f
                    )
                    if (i % 5 == 0 && i in 1..19) {
                        drawContext.canvas.nativeCanvas.drawText(
                            "${i / 2}cm",
                            x - 16f,
                            48.dp.toPx(),
                            paint
                        )
                    }
                }
                drawLine(
                    color = accentColor.copy(alpha = 0.85f),
                    start = Offset(0f, size.height - 2f),
                    end = Offset(size.width, size.height - 2f),
                    strokeWidth = 3f
                )
            }
        }
    }
}

@Composable
fun ShapesOverlayLayer(
    shapes: List<ShapeData>,
    modifier: Modifier = Modifier,
    useWidthRefHeight: Boolean = false
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val refH = if (useWidthRefHeight) (size.width * 1.6f).coerceAtLeast(1f) else size.height
        shapes.forEach { s ->
            val color = parseHexColor(s.colorHex)
            val p1 = Offset((s.x1 * size.width).toFloat(), (s.y1 * refH).toFloat())
            val p2 = Offset((s.x2 * size.width).toFloat(), (s.y2 * refH).toFloat())
            val style = if (s.filled) Fill else Stroke(
                width = s.strokePx.toFloat().coerceAtLeast(2f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            when (s.type) {
                "line" -> drawLine(color, p1, p2, strokeWidth = s.strokePx.toFloat().coerceAtLeast(2f), cap = StrokeCap.Round)
                "arrow" -> {
                    val sw = s.strokePx.toFloat().coerceAtLeast(2.5f)
                    drawLine(color, p1, p2, strokeWidth = sw, cap = StrokeCap.Round)
                    val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                    val len = 26f
                    val a1 = angle + Math.toRadians(150.0)
                    val a2 = angle - Math.toRadians(150.0)
                    drawLine(color, p2, Offset(p2.x + (cos(a1) * len).toFloat(), p2.y + (sin(a1) * len).toFloat()), sw, StrokeCap.Round)
                    drawLine(color, p2, Offset(p2.x + (cos(a2) * len).toFloat(), p2.y + (sin(a2) * len).toFloat()), sw, StrokeCap.Round)
                }
                "circle" -> {
                    drawOval(
                        color = color,
                        topLeft = Offset(minOf(p1.x, p2.x), minOf(p1.y, p2.y)),
                        size = androidx.compose.ui.geometry.Size(kotlin.math.abs(p2.x - p1.x), kotlin.math.abs(p2.y - p1.y)),
                        style = style
                    )
                }
                "triangle" -> {
                    val path = Path().apply {
                        moveTo((p1.x + p2.x) / 2f, minOf(p1.y, p2.y))
                        lineTo(minOf(p1.x, p2.x), maxOf(p1.y, p2.y))
                        lineTo(maxOf(p1.x, p2.x), maxOf(p1.y, p2.y))
                        close()
                    }
                    drawPath(path, color = color, style = style)
                }
                else -> {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(minOf(p1.x, p2.x), minOf(p1.y, p2.y)),
                        size = androidx.compose.ui.geometry.Size(kotlin.math.abs(p2.x - p1.x), kotlin.math.abs(p2.y - p1.y)),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
                        style = style
                    )
                }
            }
        }
    }
}

@Composable
fun ShapePickerStrip(
    accentColor: Color,
    pageColor: Color,
    onInsertShape: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = pageColor.contrastingInk()
    val items = listOf(
        "line" to Icons.Rounded.HorizontalRule,
        "arrow" to Icons.AutoMirrored.Rounded.ArrowForward,
        "rect" to Icons.Rounded.Rectangle,
        "circle" to Icons.Rounded.Circle,
        "triangle" to Icons.Rounded.ChangeHistory
    )
    Surface(
        modifier = modifier.padding(horizontal = 20.dp),
        shape = RoundedCornerShape(999.dp),
        color = pageColor.copy(alpha = 0.96f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Shape", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            items.forEach { (key, icon) ->
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onInsertShape(key) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = "Insert $key", tint = accentColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
