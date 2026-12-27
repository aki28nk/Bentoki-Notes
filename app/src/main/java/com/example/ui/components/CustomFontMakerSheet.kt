package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import org.json.JSONArray
import org.json.JSONObject

private val FONT_GLYPHS: List<Char> =
    ('A'..'Z').toList() + ('a'..'z').toList() + ('0'..'9').toList()

typealias GlyphStroke = List<Pair<Float, Float>>

fun decodeCustomFontGlyphs(json: String): Map<Char, List<GlyphStroke>> {
    if (json.isBlank()) return emptyMap()
    return try {
        val root = JSONObject(json)
        val out = mutableMapOf<Char, List<GlyphStroke>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k.length != 1) continue
            val ch = k[0]
            val strokesArr = root.optJSONArray(k) ?: continue
            val strokes = mutableListOf<GlyphStroke>()
            for (i in 0 until strokesArr.length()) {
                val ptsArr = strokesArr.optJSONArray(i) ?: continue
                val pts = mutableListOf<Pair<Float, Float>>()
                for (j in 0 until ptsArr.length()) {
                    val pair = ptsArr.optJSONArray(j) ?: continue
                    pts.add(pair.optDouble(0, 0.0).toFloat() to pair.optDouble(1, 0.0).toFloat())
                }
                if (pts.isNotEmpty()) strokes.add(pts)
            }
            if (strokes.isNotEmpty()) out[ch] = strokes
        }
        out
    } catch (_: Exception) {
        emptyMap()
    }
}

fun encodeCustomFontGlyphs(map: Map<Char, List<GlyphStroke>>): String {
    val root = JSONObject()
    map.forEach { (ch, strokes) ->
        if (strokes.isEmpty()) return@forEach
        val sArr = JSONArray()
        strokes.forEach { pts ->
            val pArr = JSONArray()
            pts.forEach { (x, y) ->
                pArr.put(JSONArray().put(String.format(java.util.Locale.US, "%.3f", x).toDouble()).put(String.format(java.util.Locale.US, "%.3f", y).toDouble()))
            }
            sArr.put(pArr)
        }
        root.put(ch.toString(), sArr)
    }
    return root.toString()
}

@Composable
fun CustomFontPreviewRow(
    text: String,
    glyphs: Map<Char, List<GlyphStroke>>,
    ink: Color = WarmCream,
    glyphHeight: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEach { ch ->
            val strokes = glyphs[ch]
            if (ch == ' ') {
                Spacer(modifier = Modifier.width(glyphHeight * 0.45f))
            } else if (!strokes.isNullOrEmpty()) {
                Canvas(modifier = Modifier.size(width = glyphHeight * 0.72f, height = glyphHeight)) {
                    strokes.forEach { pts ->
                        if (pts.size == 1) {
                            drawCircle(ink, radius = 2.dp.toPx(), center = Offset(pts[0].first * size.width, pts[0].second * size.height))
                        } else if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts[0].first * size.width, pts[0].second * size.height)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                }
                            }
                            drawPath(path, color = ink, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            } else {
                Text(text = ch.toString(), color = ink.copy(alpha = 0.7f), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomFontMakerSheet(
    initialJson: String,
    onSaveFontJson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var glyphMap by remember(initialJson) { mutableStateOf(decodeCustomFontGlyphs(initialJson)) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val activeChar = FONT_GLYPHS[currentIndex]
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }
    val currentStrokes = glyphMap[activeChar].orEmpty()

    fun commitStrokes(updated: List<GlyphStroke>) {
        glyphMap = if (updated.isEmpty()) glyphMap - activeChar else glyphMap + (activeChar to updated)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF14141B),
        contentColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Custom Font Maker",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmCream
                    )
                    Text(
                        "Draw each character • ${glyphMap.size}/${FONT_GLYPHS.size} drawn",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageGreen
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close font maker", tint = Color(0xFFB4B4C2))
                }
            }

            // Live preview of drawn handwriting
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1E1E28),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Live Preview", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9E9EAC))
                    CustomFontPreviewRow(
                        text = if (glyphMap.isEmpty()) "Draw A B C" else "Bentoki ${glyphMap.keys.take(8).joinToString("")}",
                        glyphs = glyphMap,
                        ink = SolarYellow,
                        glyphHeight = 30.dp
                    )
                }
            }

            // Character strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FONT_GLYPHS.forEachIndexed { idx, ch ->
                    val selected = idx == currentIndex
                    val hasDrawn = glyphMap.containsKey(ch)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            selected -> SolarYellow
                            hasDrawn -> SageGreen.copy(alpha = 0.28f)
                            else -> Color(0xFF23232E)
                        },
                        border = BorderStroke(1.dp, if (selected) SolarYellow else Color(0x18FFFFFF)),
                        modifier = Modifier
                            .size(width = 38.dp, height = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { currentIndex = idx }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                ch.toString(),
                                color = if (selected) Color(0xFF141416) else WarmCream,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Drawing pad with guide lines
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFFFCF8EE))
                    .border(1.5.dp, Color(0x44FFFFFF), RoundedCornerShape(22.dp))
                    .pointerInput(activeChar, glyphMap) {
                        detectDragGestures(
                            onDragStart = { start ->
                                activePoints.clear()
                                activePoints.add(
                                    (start.x / size.width).coerceIn(0f, 1f) to
                                        (start.y / size.height).coerceIn(0f, 1f)
                                )
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints.add(
                                    (change.position.x / size.width).coerceIn(0f, 1f) to
                                        (change.position.y / size.height).coerceIn(0f, 1f)
                                )
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    commitStrokes(currentStrokes + listOf(activePoints.toList()))
                                    activePoints.clear()
                                }
                            },
                            onDragCancel = { activePoints.clear() }
                        )
                    }
            ) {
                Text(
                    text = activeChar.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Light),
                    color = Color(0x18141416),
                    modifier = Modifier.align(Alignment.Center)
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Baseline + midline guides
                    drawLine(Color(0x28546E7A), Offset(0f, size.height * 0.25f), Offset(size.width, size.height * 0.25f), strokeWidth = 1.dp.toPx())
                    drawLine(Color(0x28546E7A), Offset(0f, size.height * 0.52f), Offset(size.width, size.height * 0.52f), strokeWidth = 1.dp.toPx())
                    drawLine(Color(0x55E05A47), Offset(0f, size.height * 0.78f), Offset(size.width, size.height * 0.78f), strokeWidth = 1.5.dp.toPx())

                    fun drawStroke(pts: GlyphStroke) {
                        if (pts.size == 1) {
                            drawCircle(Color(0xFF141416), radius = 4.dp.toPx(), center = Offset(pts[0].first * size.width, pts[0].second * size.height))
                        } else if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts[0].first * size.width, pts[0].second * size.height)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].first * size.width, pts[i].second * size.height)
                                }
                            }
                            drawPath(path, Color(0xFF141416), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    currentStrokes.forEach { drawStroke(it) }
                    if (activePoints.isNotEmpty()) drawStroke(activePoints.toList())
                }
            }

            // Pad controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { if (currentIndex > 0) currentIndex-- }, enabled = currentIndex > 0) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous letter", tint = WarmCream)
                    }
                    IconButton(onClick = { if (currentIndex < FONT_GLYPHS.lastIndex) currentIndex++ }, enabled = currentIndex < FONT_GLYPHS.lastIndex) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next letter", tint = WarmCream)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { if (currentStrokes.isNotEmpty()) commitStrokes(currentStrokes.dropLast(1)) },
                        enabled = currentStrokes.isNotEmpty()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = WarmCream)
                    }
                    IconButton(onClick = { commitStrokes(emptyList()) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear letter", tint = Color(0xFFE05A47))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmCream)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSaveFontJson(encodeCustomFontGlyphs(glyphMap))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("custom_font_save_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416))
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Font", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
