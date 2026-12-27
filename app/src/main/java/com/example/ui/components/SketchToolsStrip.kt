package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

data class SketchToolSpec(
    val id: String,
    val label: String,
    val accentHex: Long,
    val isStamp: Boolean = false
)

val ALL_SKETCH_TOOLS: List<SketchToolSpec> = listOf(
    SketchToolSpec("pen", "Pen", 0xFF1E293B),
    SketchToolSpec("pencil", "Pencil", 0xFF475569),
    SketchToolSpec("fineliner", "Fineliner", 0xFF111827),
    SketchToolSpec("marker", "Marker", 0xFFE67550),
    SketchToolSpec("highlighter", "Highlighter", 0xFFFACC15),
    SketchToolSpec("eraser", "Eraser", 0xFFF18D8D),
    SketchToolSpec("lasso", "Lasso", 0xFF64748B),
    SketchToolSpec("ruler", "Ruler", 0xFF94A3B8),
    SketchToolSpec("color_pencil", "Color Pencil", 0xFF0A84FF),
    SketchToolSpec("crayon", "Crayon", 0xFFEF4444),
    SketchToolSpec("fountain", "Fountain", 0xFF334155),
    SketchToolSpec("magic_pen", "Magic Pen", 0xFFA855F7),
    SketchToolSpec("spray", "Spray", 0xFF34C759),
    SketchToolSpec("stamp_stars", "Stars", 0xFFF59E0B, isStamp = true),
    SketchToolSpec("stamp_hearts", "Hearts", 0xFFFB7185, isStamp = true),
    SketchToolSpec("stamp_leaves", "Leaves", 0xFF22C55E, isStamp = true),
    SketchToolSpec("stamp_dots", "Confetti", 0xFF3B82F6, isStamp = true),
    SketchToolSpec("stamp_snow", "Snow", 0xFF38BDF8, isStamp = true)
)

private val QUICK_DOCK_COLORS = listOf(
    Color(0xFF0B0B0F), // Black
    Color(0xFF0A84FF), // Blue
    Color(0xFF34C759), // Green
    Color(0xFFFFD60A), // Yellow
    Color(0xFFFF3B30)  // Red
)

/**
 * Floating pill-shaped realistic PencilKit-inspired tool dock inspired by the reference image:
 * - Left: Undo / Redo circular buttons
 * - Center (SINGLE horizontalScroll — zero nested scroll bugs!): vertically-standing shaded white-barrel instruments
 * - Right: Vertical hairline, 2x3 quick color grid with double-ring Black & rainbow wheel, Shapes/Options/Done
 */
@Composable
fun PencilKitFloatingDock(
    selectedTip: String,
    brushColor: Color,
    canUndo: Boolean,
    canRedo: Boolean,
    showRuler: Boolean,
    showBrushPanel: Boolean,
    showShapePicker: Boolean,
    onSelectTip: (String) -> Unit,
    onToggleRuler: () -> Unit,
    onSelectColor: (Color) -> Unit,
    onOpenColorWheel: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleBrushPanel: () -> Unit,
    onToggleShapePicker: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    brushSizePx: Float = 8f,
    brushOpacity: Float = 0.92f,
    onSizeChange: (Float) -> Unit = {},
    onOpacityChange: (Float) -> Unit = {},
    onClearPageStrokes: (() -> Unit)? = null
) {
    val activeToolSpec = ALL_SKETCH_TOOLS.firstOrNull {
        if (showRuler && selectedTip == "ruler") it.id == "ruler" else it.id == selectedTip
    }
    val isEraser = selectedTip == "eraser"
    val undoSpin = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val redoSpin = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val panelInk = if (isDark) Color.White else Color(0xFF141416)
    val panelMuted = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    if (isDark) 0.dp else 14.dp,
                    RoundedCornerShape(24.dp),
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.16f)
                ),
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) Color(0xF50A0A0D) else Color(0xFCF8F8FA),
            border = BorderStroke(1.dp, if (isDark) Color(0xFF2A2A32) else Color(0xFFE4E6EB))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Row 1: Undo/Redo • Tool chip • Quick Colors + Picker • Shapes • Close X
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                if (canUndo) {
                                    scope.launch {
                                        undoSpin.snapTo(0f)
                                        undoSpin.animateTo(
                                            targetValue = -360f,
                                            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
                                        )
                                        undoSpin.snapTo(0f)
                                    }
                                    onUndo()
                                }
                            },
                            enabled = canUndo,
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF1F1F26) else Color(0xFFEEEEF1),
                            modifier = Modifier.size(34.dp).testTag("editor_draw_undo")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo stroke",
                                    tint = if (canUndo) panelInk else (if (isDark) Color(0xFF555562) else Color(0xFFB4B8C2)),
                                    modifier = Modifier
                                        .size(17.dp)
                                        .graphicsLayer { rotationZ = undoSpin.value }
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                if (canRedo) {
                                    scope.launch {
                                        redoSpin.snapTo(0f)
                                        redoSpin.animateTo(
                                            targetValue = 360f,
                                            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
                                        )
                                        redoSpin.snapTo(0f)
                                    }
                                    onRedo()
                                }
                            },
                            enabled = canRedo,
                            shape = CircleShape,
                            color = if (isDark) Color(0xFF1F1F26) else Color(0xFFEEEEF1),
                            modifier = Modifier.size(34.dp).testTag("editor_draw_redo")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Redo,
                                    contentDescription = "Redo stroke",
                                    tint = if (canRedo) panelInk else (if (isDark) Color(0xFF555562) else Color(0xFFB4B8C2)),
                                    modifier = Modifier
                                        .size(17.dp)
                                        .graphicsLayer { rotationZ = redoSpin.value }
                                )
                            }
                        }
                    }

                    // Compact quick color dots + Rainbow Color Picker
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QUICK_DOCK_COLORS.forEach { col ->
                            val displayCol = if (isDark && col == Color(0xFF0B0B0F)) Color.White else col
                            DockColorDot(
                                color = displayCol,
                                selected = colorsClose(brushColor, displayCol),
                                isDark = isDark,
                                onClick = { onSelectColor(displayCol) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFF3B30),
                                            Color(0xFFFFD60A),
                                            Color(0xFF34C759),
                                            Color(0xFF32ADE6),
                                            Color(0xFF0A84FF),
                                            Color(0xFFBF5AF2),
                                            Color(0xFFFF3B30)
                                        )
                                    )
                                )
                                .border(1.2.dp, Color.White, CircleShape)
                                .clickable(onClick = onOpenColorWheel)
                                .testTag("dock_color_wheel")
                        )
                    }

                    // Shapes, Full Options & prominent Close button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleShapePicker,
                            shape = CircleShape,
                            color = if (showShapePicker) {
                                if (isDark) SolarYellow else Color(0xFF141416)
                            } else {
                                if (isDark) Color(0xFF1F1F26) else Color(0xFFEEEEF1)
                            },
                            modifier = Modifier.size(30.dp).testTag("dock_shapes_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Category,
                                    contentDescription = "Shapes",
                                    tint = if (showShapePicker) {
                                        if (isDark) Color(0xFF141416) else Color.White
                                    } else {
                                        panelMuted
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onToggleBrushPanel,
                            shape = CircleShape,
                            color = if (showBrushPanel) {
                                if (isDark) SolarYellow else Color(0xFF141416)
                            } else {
                                if (isDark) Color(0xFF1F1F26) else Color(0xFFEEEEF1)
                            },
                            modifier = Modifier.size(30.dp).testTag("dock_options_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.MoreHoriz,
                                    contentDescription = "More brush options",
                                    tint = if (showBrushPanel) {
                                        if (isDark) Color(0xFF141416) else Color.White
                                    } else {
                                        panelMuted
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onDone,
                            shape = CircleShape,
                            color = CoralTerracotta,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("editor_draw_done")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close draw menu",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Row 2: Compact SINGLE horizontal scrollable tool strip (much shorter!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    ALL_SKETCH_TOOLS.forEach { tool ->
                        val isRuler = tool.id == "ruler"
                        val selected = if (isRuler) showRuler else selectedTip == tool.id
                        val liftY by animateDpAsState(
                            targetValue = if (selected) (-6).dp else 2.dp,
                            animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
                            label = "dock_lift_${tool.id}"
                        )
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.12f else 0.92f,
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                            label = "dock_scale_${tool.id}"
                        )
                        val inkColorForTool = when {
                            tool.id == "eraser" -> Color(0xFFF18D8D)
                            tool.id == "highlighter" -> Color(0xFFFACC15)
                            tool.id in setOf("color_pencil", "crayon", "pen", "fountain", "fineliner", "marker", "spray", "magic_pen") && selected -> brushColor
                            else -> Color(tool.accentHex)
                        }
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color(0x220A84FF) else Color.Transparent)
                                .clickable {
                                    if (isRuler) onToggleRuler() else onSelectTip(tool.id)
                                }
                                .testTag("sketch_tool_${tool.id}"),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .offset(y = liftY)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            ) {
                                RealisticVerticalInstrument(
                                    tipId = tool.id,
                                    inkColor = inkColorForTool,
                                    isSelected = selected,
                                    modifier = Modifier.width(24.dp).height(44.dp)
                                )
                            }
                        }
                    }
                }

                // Row 3: Compact inline Size & Opacity/Intensity sliders right inside the dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${activeToolSpec?.label ?: "Pen"} · ${brushSizePx.toInt()}px",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = panelInk,
                        maxLines = 1
                    )
                    Slider(
                        value = brushSizePx,
                        onValueChange = onSizeChange,
                        valueRange = 2f..34f,
                        colors = SliderDefaults.colors(
                            thumbColor = panelInk,
                            activeTrackColor = if (isEraser) CoralTerracotta else if (isDark) SolarYellow else (brushColor.takeIf { it != Color.White } ?: Color(0xFF0A84FF)),
                            inactiveTrackColor = if (isDark) Color(0xFF2C2C34) else Color(0xFFE5E7EB)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .testTag("dock_inline_size_slider")
                    )
                    Text(
                        text = "${(brushOpacity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isEraser) CoralTerracotta else panelMuted,
                        maxLines = 1
                    )
                    Slider(
                        value = brushOpacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0.1f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = panelInk,
                            activeTrackColor = if (isEraser) CoralTerracotta else SolarYellow,
                            inactiveTrackColor = if (isDark) Color(0xFF2C2C34) else Color(0xFFE5E7EB)
                        ),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(24.dp)
                            .testTag("dock_inline_opacity_slider")
                    )
                    if (onClearPageStrokes != null) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CoralTerracotta,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onClearPageStrokes)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun colorsClose(a: Color, b: Color): Boolean =
    kotlin.math.abs(a.red - b.red) < 0.08f &&
        kotlin.math.abs(a.green - b.green) < 0.08f &&
        kotlin.math.abs(a.blue - b.blue) < 0.08f

@Composable
private fun DockColorDot(
    color: Color,
    selected: Boolean,
    isDark: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(22.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) (if (isDark) Color.White else Color(0xFF141416)) else Color.Transparent,
                shape = CircleShape
            )
            .padding(if (selected) 2.dp else 0.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.5.dp, if (isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.08f), CircleShape)
            .clickable(onClick = onClick)
    )
}

/**
 * Custom Canvas-drawn 3D-shaded white cylindrical PencilKit instruments modeled directly
 * after the user's reference image (pen with "A", wood pencil, needle fineliner, chisel marker
 * with "80", pink eraser cap, hatched lasso, tick ruler, color pencil, crayon, fountain nib,
 * airbrush spray, and playful stamp brushes).
 */
@Composable
fun RealisticVerticalInstrument(
    tipId: String,
    inkColor: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        val barrelBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFE2E5EC), Color(0xFFFFFFFF), Color(0xFFF6F7FA), Color(0xFFD5DAE3)),
            startX = w * 0.22f,
            endX = w * 0.78f
        )
        val barrelStroke = Color(0x28000000)

        fun drawWhiteBarrel(topY: Float, leftFrac: Float = 0.23f, rightFrac: Float = 0.77f) {
            val l = w * leftFrac
            val r = w * rightFrac
            drawRoundRect(
                brush = barrelBrush,
                topLeft = Offset(l, topY),
                size = Size(r - l, h - topY + 6f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawLine(barrelStroke, Offset(l, topY), Offset(l, h), strokeWidth = 0.8.dp.toPx())
            drawLine(barrelStroke, Offset(r, topY), Offset(r, h), strokeWidth = 0.8.dp.toPx())
        }

        when (tipId) {
            "pen" -> {
                // Ballpoint pen with silver cone tip & "A" monogram
                drawWhiteBarrel(h * 0.42f)
                val cone = Path().apply {
                    moveTo(cx - 1.5f, h * 0.14f)
                    lineTo(cx + 1.5f, h * 0.14f)
                    lineTo(w * 0.76f, h * 0.43f)
                    lineTo(w * 0.24f, h * 0.43f)
                    close()
                }
                drawPath(
                    cone,
                    Brush.horizontalGradient(listOf(Color(0xFF9CA3AF), Color(0xFFE5E7EB), Color(0xFF6B7280)))
                )
                drawCircle(inkColor, w * 0.08f, Offset(cx, h * 0.14f))
                drawRect(inkColor, Offset(w * 0.23f, h * 0.56f), Size(w * 0.54f, h * 0.045f))
                val p = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#374151")
                    textSize = w * 0.34f
                    textAlign = android.graphics.Paint.Align.CENTER
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                }
                drawContext.canvas.nativeCanvas.drawText("A", cx, h * 0.84f, p)
            }
            "pencil" -> {
                // Sharp conical wood/graphite sketch pencil
                drawWhiteBarrel(h * 0.38f)
                val wood = Path().apply {
                    moveTo(cx, h * 0.06f)
                    lineTo(w * 0.77f, h * 0.39f)
                    lineTo(w * 0.23f, h * 0.39f)
                    close()
                }
                drawPath(
                    wood,
                    Brush.horizontalGradient(listOf(Color(0xFFD6C7B2), Color(0xFFF3E9DC), Color(0xFFC2B29C)))
                )
                val lead = Path().apply {
                    moveTo(cx, h * 0.05f)
                    lineTo(w * 0.59f, h * 0.16f)
                    lineTo(w * 0.41f, h * 0.16f)
                    close()
                }
                drawPath(lead, Color(0xFF1F2937))
                drawRect(Color(0xFF1E293B), Offset(w * 0.23f, h * 0.38f), Size(w * 0.54f, h * 0.045f))
            }
            "magic_pen" -> {
                // Glowing Magic Pen wand barrel with purple-gold shimmer tip
                drawWhiteBarrel(h * 0.40f)
                val tipGrad = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFDE047), Color(0xFFC084FC), Color(0xFF7E22CE)),
                    startY = h * 0.06f,
                    endY = h * 0.42f
                )
                val wand = Path().apply {
                    moveTo(cx, h * 0.06f)
                    lineTo(w * 0.72f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.40f)
                    close()
                }
                drawPath(wand, tipGrad)
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.85f), w * 0.16f, Offset(cx, h * 0.09f))
                drawCircle(Color.White, w * 0.07f, Offset(cx, h * 0.09f))
                drawRect(Color(0xFFA855F7), Offset(w * 0.23f, h * 0.52f), Size(w * 0.54f, h * 0.07f))
            }
            "fineliner" -> {
                // Needle-tip technical pen
                drawWhiteBarrel(h * 0.42f)
                drawRoundRect(
                    brush = barrelBrush,
                    topLeft = Offset(w * 0.31f, h * 0.27f),
                    size = Size(w * 0.38f, h * 0.16f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRect(Color(0xFF6B7280), Offset(w * 0.44f, h * 0.18f), Size(w * 0.12f, h * 0.10f))
                drawLine(inkColor, Offset(cx, h * 0.10f), Offset(cx, h * 0.19f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawRect(Color(0xFF111827), Offset(w * 0.23f, h * 0.45f), Size(w * 0.54f, h * 0.04f))
            }
            "marker", "highlighter" -> {
                // Chisel-tip marker with "80" band
                drawWhiteBarrel(h * 0.36f, 0.21f, 0.79f)
                drawRoundRect(
                    brush = barrelBrush,
                    topLeft = Offset(w * 0.28f, h * 0.25f),
                    size = Size(w * 0.44f, h * 0.12f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                val chisel = Path().apply {
                    moveTo(w * 0.34f, h * 0.25f)
                    lineTo(w * 0.36f, h * 0.12f)
                    lineTo(w * 0.66f, h * 0.08f)
                    lineTo(w * 0.66f, h * 0.25f)
                    close()
                }
                drawPath(chisel, if (tipId == "highlighter") Color(0xFFFACC15) else inkColor)
                drawRect(if (tipId == "highlighter") Color(0xFFFACC15) else Color(0xFF111827), Offset(w * 0.21f, h * 0.48f), Size(w * 0.58f, h * 0.08f))
                val p = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#374151")
                    textSize = w * 0.26f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(if (tipId == "highlighter") "HL" else "80", cx, h * 0.78f, p)
            }
            "eraser" -> {
                // White barrel with signature soft pink rounded eraser cap!
                drawWhiteBarrel(h * 0.34f, 0.22f, 0.78f)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFE07A7A), Color(0xFFFCA5A5), Color(0xFFE88686))
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.12f),
                    size = Size(w * 0.56f, h * 0.24f),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawRect(Color(0xFFD1D5DB), Offset(w * 0.22f, h * 0.33f), Size(w * 0.56f, h * 0.045f))
            }
            "lasso" -> {
                // Diagonal-hatched cone lasso tool
                drawWhiteBarrel(h * 0.40f)
                val cone = Path().apply {
                    moveTo(cx, h * 0.09f)
                    lineTo(w * 0.77f, h * 0.41f)
                    lineTo(w * 0.23f, h * 0.41f)
                    close()
                }
                drawPath(cone, Color(0xFFF3F4F6))
                drawPath(cone, Color(0xFF9CA3AF), style = Stroke(width = 0.9.dp.toPx()))
                for (i in 0..4) {
                    val y = h * (0.19f + i * 0.045f)
                    val span = (y - h * 0.09f) * 0.72f
                    drawLine(
                        Color(0xFF6B7280),
                        Offset(cx - span, y + 3f),
                        Offset(cx + span, y - 5f),
                        strokeWidth = 0.9.dp.toPx()
                    )
                }
            }
            "ruler" -> {
                // Clean vertical white ruler with crisp mm ticks!
                val l = w * 0.16f
                val r = w * 0.84f
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFF1F5F9), Color.White, Color(0xFFE2E8F0))),
                    topLeft = Offset(l, h * 0.08f),
                    size = Size(r - l, h * 0.98f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRoundRect(
                    color = if (isSelected) Color(0xFF0A84FF) else Color(0xFFCBD5E1),
                    topLeft = Offset(l, h * 0.08f),
                    size = Size(r - l, h * 0.98f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                    style = Stroke(width = if (isSelected) 1.5.dp.toPx() else 0.8.dp.toPx())
                )
                var ty = h * 0.16f
                var idx = 0
                while (ty < h * 0.98f) {
                    val tickLen = if (idx % 3 == 0) (r - l) * 0.42f else (r - l) * 0.24f
                    drawLine(Color(0xFF475569), Offset(l, ty), Offset(l + tickLen, ty), strokeWidth = 1.dp.toPx())
                    ty += h * 0.075f
                    idx++
                }
            }
            "color_pencil" -> {
                drawWhiteBarrel(h * 0.39f)
                val wood = Path().apply {
                    moveTo(cx, h * 0.06f)
                    lineTo(w * 0.77f, h * 0.40f)
                    lineTo(w * 0.23f, h * 0.40f)
                    close()
                }
                drawPath(wood, Color(0xFFF3E9DC))
                val tip = Path().apply {
                    moveTo(cx, h * 0.06f)
                    lineTo(w * 0.62f, h * 0.20f)
                    lineTo(w * 0.38f, h * 0.20f)
                    close()
                }
                drawPath(tip, inkColor)
                drawRect(inkColor, Offset(w * 0.23f, h * 0.46f), Size(w * 0.54f, h * 0.055f))
            }
            "crayon" -> {
                drawWhiteBarrel(h * 0.36f, 0.22f, 0.78f)
                val wax = Path().apply {
                    moveTo(w * 0.41f, h * 0.11f)
                    lineTo(w * 0.59f, h * 0.11f)
                    lineTo(w * 0.76f, h * 0.37f)
                    lineTo(w * 0.24f, h * 0.37f)
                    close()
                }
                drawPath(wax, inkColor)
                drawRect(inkColor, Offset(w * 0.22f, h * 0.50f), Size(w * 0.56f, h * 0.07f))
            }
            "fountain" -> {
                // Classic silver split fountain nib!
                drawWhiteBarrel(h * 0.45f)
                val nib = Path().apply {
                    moveTo(cx, h * 0.07f)
                    cubicTo(w * 0.78f, h * 0.24f, w * 0.80f, h * 0.38f, w * 0.72f, h * 0.46f)
                    lineTo(w * 0.28f, h * 0.46f)
                    cubicTo(w * 0.20f, h * 0.38f, w * 0.22f, h * 0.24f, cx, h * 0.07f)
                    close()
                }
                drawPath(
                    nib,
                    Brush.horizontalGradient(listOf(Color(0xFF9CA3AF), Color(0xFFE5E7EB), Color(0xFF6B7280)))
                )
                drawLine(Color(0xFF1F2937), Offset(cx, h * 0.08f), Offset(cx, h * 0.30f), strokeWidth = 1.dp.toPx())
                drawCircle(Color(0xFF1F2937), w * 0.06f, Offset(cx, h * 0.31f))
                drawRect(inkColor, Offset(w * 0.23f, h * 0.53f), Size(w * 0.54f, h * 0.05f))
            }
            "spray" -> {
                drawWhiteBarrel(h * 0.40f, 0.22f, 0.78f)
                drawRoundRect(inkColor, Offset(w * 0.32f, h * 0.26f), Size(w * 0.36f, h * 0.14f), CornerRadius(3.dp.toPx()))
                val mist = listOf(0.28f to 0.18f, 0.50f to 0.10f, 0.74f to 0.17f, 0.38f to 0.15f, 0.62f to 0.13f)
                mist.forEach { (mx, my) -> drawCircle(inkColor.copy(alpha = 0.75f), 2.dp.toPx(), Offset(w * mx, h * my)) }
            }
            else -> {
                // Cute white-barrel custom stamp tool with stamp emblem floating on top!
                drawWhiteBarrel(h * 0.42f, 0.25f, 0.75f)
                drawRect(inkColor, Offset(w * 0.25f, h * 0.42f), Size(w * 0.50f, h * 0.06f))
                val emY = h * 0.22f
                when (tipId) {
                    "stamp_stars" -> {
                        val star = Path()
                        for (i in 0 until 10) {
                            val ang = Math.toRadians((i * 36 - 90).toDouble())
                            val rr = if (i % 2 == 0) w * 0.34f else w * 0.15f
                            val px = cx + (cos(ang) * rr).toFloat()
                            val py = emY + (sin(ang) * rr).toFloat()
                            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                        }
                        star.close()
                        drawPath(star, inkColor)
                    }
                    "stamp_hearts" -> {
                        val r = w * 0.28f
                        val heart = Path().apply {
                            moveTo(cx, emY + r * 0.8f)
                            cubicTo(cx - r * 1.1f, emY + r * 0.1f, cx - r * 0.9f, emY - r * 0.9f, cx, emY - r * 0.25f)
                            cubicTo(cx + r * 0.9f, emY - r * 0.9f, cx + r * 1.1f, emY + r * 0.1f, cx, emY + r * 0.8f)
                        }
                        drawPath(heart, inkColor)
                    }
                    "stamp_leaves" -> {
                        val r = w * 0.28f
                        val leaf = Path().apply {
                            moveTo(cx - r * 0.7f, emY + r * 0.7f)
                            quadraticTo(cx - r * 0.6f, emY - r * 0.7f, cx + r * 0.8f, emY - r * 0.7f)
                            quadraticTo(cx + r * 0.65f, emY + r * 0.7f, cx - r * 0.7f, emY + r * 0.7f)
                        }
                        drawPath(leaf, inkColor)
                    }
                    "stamp_snow" -> {
                        val r = w * 0.30f
                        for (arm in 0 until 3) {
                            val ang = Math.toRadians((arm * 60).toDouble())
                            val dx = (cos(ang) * r).toFloat()
                            val dy = (sin(ang) * r).toFloat()
                            drawLine(inkColor, Offset(cx - dx, emY - dy), Offset(cx + dx, emY + dy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                        drawCircle(Color.White, 2.dp.toPx(), Offset(cx, emY))
                    }
                    else -> {
                        drawCircle(Color(0xFFEF4444), w * 0.12f, Offset(cx - w * 0.16f, emY))
                        drawCircle(Color(0xFFFACC15), w * 0.11f, Offset(cx + w * 0.16f, emY - 4f))
                        drawCircle(Color(0xFF3B82F6), w * 0.12f, Offset(cx, emY + 7f))
                    }
                }
            }
        }
    }
}

/**
 * Compact standalone Canvas emblem (kept for compatibility with other views).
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
            "stamp_stars" -> {
                val star = Path()
                for (i in 0 until 10) {
                    val ang = Math.toRadians((i * 36 - 90).toDouble())
                    val rad = if (i % 2 == 0) w * 0.42f else w * 0.18f
                    val px = cx + (cos(ang) * rad).toFloat()
                    val py = cy + (sin(ang) * rad).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, tint)
            }
            "stamp_hearts" -> {
                val heart = Path().apply {
                    moveTo(cx, h * 0.80f)
                    cubicTo(w * 0.08f, h * 0.50f, w * 0.14f, h * 0.18f, cx, h * 0.34f)
                    cubicTo(w * 0.86f, h * 0.18f, w * 0.92f, h * 0.50f, cx, h * 0.80f)
                }
                drawPath(heart, tint)
            }
            "stamp_snow" -> {
                for (arm in 0 until 3) {
                    val ang = Math.toRadians((arm * 60).toDouble())
                    val dx = (cos(ang) * w * 0.38f).toFloat()
                    val dy = (sin(ang) * h * 0.38f).toFloat()
                    drawLine(tint, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            else -> {
                drawCircle(tint.copy(alpha = if (isSelected) 0.9f else 0.7f), w * 0.25f, Offset(cx, cy))
            }
        }
    }
}

/**
 * Soft-rounded live Brush Control Card showing both Size AND Transparency/Opacity
 * with a live preview stroke ribbon and Clear button!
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
    onClearPageStrokes: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val isEraser = brushTip == "eraser"
    val toolLabel = ALL_SKETCH_TOOLS.firstOrNull { it.id == brushTip }?.label ?: "Brush"
    val panelInk = if (isDark) Color.White else Color(0xFF141416)
    val panelMuted = if (isDark) Color(0xFFA1A1AA) else Color(0xFF4B5563)
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = if (isDark) Color(0xFF0A0A0D) else Color(0xFCFFFFFF),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF2A2A32) else Color(0xFFE5E7EB)),
        shadowElevation = if (isDark) 0.dp else 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("sketch_control_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = toolLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = panelInk
                )
                if (onClearPageStrokes != null) {
                    Text(
                        text = "Clear Ink",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = CoralTerracotta,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClearPageStrokes)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Live stroke preview strip over subtle page tint
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (pageColor == Color.White) Color(0xFFF3F4F6) else pageColor),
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
                Text("Size", style = MaterialTheme.typography.labelLarge, color = panelMuted)
                Text("${brushSizePx.toInt()} px", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = panelInk)
            }
            Slider(
                value = brushSizePx,
                onValueChange = onSizeChange,
                valueRange = 2f..34f,
                colors = SliderDefaults.colors(
                    thumbColor = panelInk,
                    activeTrackColor = if (isEraser) CoralTerracotta else if (isDark) SolarYellow else (brushColor.takeIf { it != Color.White } ?: Color(0xFF0A84FF)),
                    inactiveTrackColor = if (isDark) Color(0xFF2C2C34) else Color(0xFFE5E7EB)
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
                    if (isEraser) "Eraser Intensity" else "Opacity",
                    style = MaterialTheme.typography.labelLarge,
                    color = panelMuted
                )
                Text(
                    "${(brushOpacity * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isEraser) CoralTerracotta else panelInk
                )
            }
            Slider(
                value = brushOpacity,
                onValueChange = onOpacityChange,
                valueRange = 0.1f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = panelInk,
                    activeTrackColor = if (isEraser) CoralTerracotta else SolarYellow,
                    inactiveTrackColor = if (isDark) Color(0xFF2C2C34) else Color(0xFFE5E7EB)
                ),
                modifier = Modifier.fillMaxWidth().testTag("sketch_opacity_slider")
            )
        }
    }
}
