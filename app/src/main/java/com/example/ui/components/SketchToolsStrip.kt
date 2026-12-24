package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlin.math.cos
import kotlin.math.sin

data class SketchToolSpec(
    val id: String,
    val label: String,
    val accentHex: Long,
    val isStamp: Boolean = false
)

val ALL_SKETCH_TOOLS: List<SketchToolSpec> = listOf(
    SketchToolSpec("pen", "Pen", 0xFF3B82F6),
    SketchToolSpec("fountain", "Fountain", 0xFF8B5CF6),
    SketchToolSpec("pencil", "Pencil", 0xFF94A3B8),
    SketchToolSpec("marker", "Marker", 0xFFE67550),
    SketchToolSpec("highlighter", "Highlight", 0xFFF8D856),
    SketchToolSpec("spray", "Spray", 0xFF34D399),
    SketchToolSpec("calligraphy", "Ribbon", 0xFFF472B6),
    SketchToolSpec("stamp_stars", "Stars", 0xFFFACC15, isStamp = true),
    SketchToolSpec("stamp_hearts", "Hearts", 0xFFFB7185, isStamp = true),
    SketchToolSpec("stamp_leaves", "Leaves", 0xFF86EFAC, isStamp = true),
    SketchToolSpec("stamp_dots", "Confetti", 0xFF60A5FA, isStamp = true),
    SketchToolSpec("stamp_snow", "Snow", 0xFFBAE6FD, isStamp = true),
    SketchToolSpec("eraser", "Eraser", 0xFFFCA5A5)
)

/**
 * Animated sketch tool & custom stamp brush picker with custom illustrated icons,
 * spring lift selection effects, glow halo, and soft-edge corners.
 */
@Composable
fun SketchToolPickerStrip(
    selectedTip: String,
    brushColor: Color,
    onSelectTip: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ALL_SKETCH_TOOLS.forEach { tool ->
            val selected = selectedTip == tool.id
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.09f else 0.96f,
                animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
                label = "tool_scale_${tool.id}"
            )
            val liftY by animateDpAsState(
                targetValue = if (selected) (-5).dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                label = "tool_lift_${tool.id}"
            )
            val bgColor by animateColorAsState(
                targetValue = if (selected) Color(0xFFFFFFFF) else Color(0xFF26262E),
                label = "tool_bg_${tool.id}"
            )
            val accent = if (tool.id == "eraser") CoralTerracotta else Color(tool.accentHex)

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = bgColor,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accent else Color(0x28FFFFFF)
                ),
                shadowElevation = if (selected) 8.dp else 0.dp,
                modifier = Modifier
                    .offset(y = liftY)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectTip(tool.id) }
                    .testTag("sketch_tool_${tool.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SketchToolIconPreview(
                        tipId = tool.id,
                        tint = if (selected) {
                            if (tool.isStamp) accent else brushColor.takeIf { it != Color.White } ?: accent
                        } else accent,
                        isSelected = selected,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tool.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Color(0xFF141418) else WarmCream
                    )
                }
            }
        }
    }
}

/**
 * Custom illustrated Canvas icon representing each sketch nib, brush, or image stamp.
 */
@Composable
fun SketchToolIconPreview(
    tipId: String,
    tint: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (tipId) {
            "pen" -> {
                val p = Path().apply {
                    moveTo(cx, h * 0.1f)
                    lineTo(w * 0.72f, h * 0.56f)
                    lineTo(w * 0.62f, h * 0.9f)
                    lineTo(w * 0.38f, h * 0.9f)
                    lineTo(w * 0.28f, h * 0.56f)
                    close()
                }
                drawPath(p, color = tint)
                drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(cx, h * 0.52f))
            }
            "fountain" -> {
                val nib = Path().apply {
                    moveTo(cx, h * 0.08f)
                    lineTo(w * 0.78f, h * 0.55f)
                    lineTo(w * 0.64f, h * 0.92f)
                    lineTo(w * 0.36f, h * 0.92f)
                    lineTo(w * 0.22f, h * 0.55f)
                    close()
                }
                drawPath(nib, color = tint)
                drawLine(Color.White, Offset(cx, h * 0.12f), Offset(cx, h * 0.56f), strokeWidth = 1.6.dp.toPx())
                drawCircle(Color.White, radius = w * 0.07f, center = Offset(cx, h * 0.58f))
            }
            "pencil" -> {
                // Warm wooden pencil body + sharp tip
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.30f, h * 0.22f),
                    size = Size(w * 0.40f, h * 0.58f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                val tip = Path().apply {
                    moveTo(w * 0.30f, h * 0.24f)
                    lineTo(cx, h * 0.05f)
                    lineTo(w * 0.70f, h * 0.24f)
                    close()
                }
                drawPath(tip, color = Color(0xFFEBD2A9))
                drawCircle(Color(0xFF1E293B), radius = w * 0.08f, center = Offset(cx, h * 0.09f))
                drawRect(Color(0xFFFB7185), Offset(w * 0.30f, h * 0.78f), Size(w * 0.40f, h * 0.15f))
            }
            "marker" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.25f),
                    size = Size(w * 0.56f, h * 0.65f),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                val chisel = Path().apply {
                    moveTo(w * 0.30f, h * 0.25f)
                    lineTo(w * 0.38f, h * 0.08f)
                    lineTo(w * 0.72f, h * 0.16f)
                    lineTo(w * 0.68f, h * 0.25f)
                    close()
                }
                drawPath(chisel, color = tint.copy(alpha = 0.85f))
            }
            "highlighter" -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.12f, h * 0.62f),
                    size = Size(w * 0.76f, h * 0.26f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.28f, h * 0.62f),
                    end = Offset(w * 0.68f, h * 0.14f),
                    strokeWidth = 5.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            "spray" -> {
                val dots = listOf(
                    Offset(0.5f, 0.5f) to 0.14f,
                    Offset(0.28f, 0.28f) to 0.09f,
                    Offset(0.75f, 0.30f) to 0.08f,
                    Offset(0.24f, 0.68f) to 0.07f,
                    Offset(0.72f, 0.72f) to 0.10f,
                    Offset(0.52f, 0.18f) to 0.06f,
                    Offset(0.50f, 0.82f) to 0.07f
                )
                dots.forEach { (pos, r) ->
                    drawCircle(tint.copy(alpha = if (isSelected) 0.9f else 0.75f), r * w, Offset(pos.x * w, pos.y * h))
                }
            }
            "calligraphy" -> {
                val ribbon = Path().apply {
                    moveTo(w * 0.15f, h * 0.76f)
                    cubicTo(w * 0.3f, h * 0.15f, w * 0.7f, h * 0.85f, w * 0.85f, h * 0.22f)
                }
                drawPath(ribbon, color = tint, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            }
            "stamp_stars" -> {
                val star = Path()
                for (i in 0 until 10) {
                    val ang = Math.toRadians((i * 36 - 90).toDouble())
                    val rad = if (i % 2 == 0) w * 0.44f else w * 0.19f
                    val px = cx + (cos(ang) * rad).toFloat()
                    val py = cy + (sin(ang) * rad).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = tint)
            }
            "stamp_hearts" -> {
                val heart = Path().apply {
                    moveTo(cx, h * 0.82f)
                    cubicTo(w * 0.06f, h * 0.52f, w * 0.12f, h * 0.16f, cx, h * 0.34f)
                    cubicTo(w * 0.88f, h * 0.16f, w * 0.94f, h * 0.52f, cx, h * 0.82f)
                }
                drawPath(heart, color = tint)
            }
            "stamp_leaves" -> {
                val leaf = Path().apply {
                    moveTo(w * 0.18f, h * 0.82f)
                    quadraticTo(w * 0.18f, h * 0.18f, w * 0.84f, h * 0.16f)
                    quadraticTo(w * 0.82f, h * 0.82f, w * 0.18f, h * 0.82f)
                }
                drawPath(leaf, color = tint)
                drawLine(Color.White.copy(alpha = 0.7f), Offset(w * 0.22f, h * 0.78f), Offset(w * 0.72f, h * 0.28f), strokeWidth = 1.4.dp.toPx())
            }
            "stamp_dots" -> {
                drawCircle(Color(0xFFF87171), w * 0.18f, Offset(w * 0.30f, h * 0.34f))
                drawCircle(Color(0xFFFACC15), w * 0.16f, Offset(w * 0.72f, h * 0.30f))
                drawCircle(Color(0xFF60A5FA), w * 0.19f, Offset(w * 0.52f, h * 0.68f))
            }
            "stamp_snow" -> {
                for (arm in 0 until 3) {
                    val ang = Math.toRadians((arm * 60).toDouble())
                    val dx = (cos(ang) * w * 0.42f).toFloat()
                    val dy = (sin(ang) * h * 0.42f).toFloat()
                    drawLine(tint, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
                drawCircle(Color.White, w * 0.10f, Offset(cx, cy))
            }
            "eraser" -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.28f),
                    size = Size(w * 0.68f, h * 0.44f),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
                drawRect(Color.White.copy(alpha = 0.8f), Offset(w * 0.16f, h * 0.52f), Size(w * 0.68f, h * 0.20f))
            }
        }
    }
}

/**
 * Soft-rounded live Brush Control Card showing both Size AND Transparency/Opacity
 * with a live preview stroke ribbon!
 */
@Composable
fun BrushControlPanel(
    brushTip: String,
    brushSizePx: Float,
    brushOpacity: Float,
    brushColor: Color,
    pageColor: Color,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEraser = brushTip == "eraser"
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xF0191922),
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("sketch_control_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live stroke preview strip over subtle page tint
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(pageColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 18.dp)) {
                    val path = Path().apply {
                        moveTo(0f, size.height * 0.65f)
                        cubicTo(
                            size.width * 0.28f, size.height * 0.05f,
                            size.width * 0.68f, size.height * 0.95f,
                            size.width, size.height * 0.35f
                        )
                    }
                    val previewColor = (if (isEraser) CoralTerracotta else brushColor).copy(alpha = brushOpacity.coerceIn(0.1f, 1f))
                    drawPath(
                        path = path,
                        color = previewColor,
                        style = Stroke(
                            width = brushSizePx.coerceIn(1.5f, 26f),
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            // Size Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Brush Size", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB8B8C4))
                Text("${brushSizePx.toInt()} px", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = SolarYellow)
            }
            Slider(
                value = brushSizePx,
                onValueChange = onSizeChange,
                valueRange = 2f..34f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = if (isEraser) CoralTerracotta else brushColor.takeIf { it != Color.Black } ?: SolarYellow,
                    inactiveTrackColor = Color(0xFF3A3A44)
                ),
                modifier = Modifier.fillMaxWidth().testTag("sketch_size_slider")
            )

            // Transparency / Intensity Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isEraser) "Eraser Intensity" else "Transparency / Opacity",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFB8B8C4)
                )
                Text(
                    "${(brushOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isEraser) CoralTerracotta else SolarYellow
                )
            }
            Slider(
                value = brushOpacity,
                onValueChange = onOpacityChange,
                valueRange = 0.1f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = if (isEraser) CoralTerracotta else SolarYellow,
                    inactiveTrackColor = Color(0xFF3A3A44)
                ),
                modifier = Modifier.fillMaxWidth().testTag("sketch_opacity_slider")
            )
        }
    }
}
