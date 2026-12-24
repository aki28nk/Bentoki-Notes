package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MoonshipPagePalettes
import com.example.ui.theme.toHexString
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun ColorWheelDialog(
    initialColor: Color,
    title: String = "Choose Color",
    showPagePalettes: Boolean = true,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(initialColor.toArgb(), hsv)
        hsv
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.2f)) }

    val selectedColor = remember(hue, sat, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFF17171B),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF23232B),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(selectedColor.toHexString(), style = MaterialTheme.typography.labelSmall, color = Color(0xFFD0D0DA))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(selectedColor)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }

                // Interactive HSV Color Wheel
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = minOf(cx, cy)
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                hue = angle
                                sat = (dist / radius).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val radius = minOf(cx, cy)
                                val dx = change.position.x - cx
                                val dy = change.position.y - cy
                                val dist = hypot(dx, dy).coerceAtMost(radius)
                                val angle = ((atan2(dy, dx) * 180f / PI.toFloat()) + 360f) % 360f
                                hue = angle
                                sat = (dist / radius).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val sweepColors = List(13) { i ->
                            Color(AndroidColor.HSVToColor(floatArrayOf(i * 30f % 360f, 1f, value)))
                        }
                        drawCircle(
                            brush = Brush.sweepGradient(sweepColors, center),
                            radius = radius,
                            center = center
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(AndroidColor.HSVToColor(floatArrayOf(0f, 0f, value))), Color.Transparent),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                        val rad = Math.toRadians(hue.toDouble())
                        val thumbOffset = Offset(
                            center.x + (cos(rad) * sat * radius).toFloat(),
                            center.y + (sin(rad) * sat * radius).toFloat()
                        )
                        drawCircle(Color.White, radius = 12.dp.toPx(), center = thumbOffset, style = Stroke(width = 3.dp.toPx()))
                        drawCircle(selectedColor, radius = 9.dp.toPx(), center = thumbOffset)
                    }
                }

                // Brightness Slider
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Brightness", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0.12f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = selectedColor,
                            activeTrackColor = selectedColor
                        )
                    )
                }

                if (showPagePalettes) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MoonshipPagePalettes.forEach { pal ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(pal.color)
                                    .border(1.5.dp, Color(0x66FFFFFF), CircleShape)
                                    .clickable {
                                        val hsv = FloatArray(3)
                                        AndroidColor.colorToHSV(pal.color.toArgb(), hsv)
                                        hue = hsv[0]
                                        sat = hsv[1]
                                        value = hsv[2]
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B31), contentColor = Color.White)
                    ) { Text("Cancel") }
                    Button(
                        onClick = { onColorSelected(selectedColor) },
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5EED8), contentColor = Color(0xFF141414))
                    ) { Text("Apply") }
                }
            }
        }
    }
}
