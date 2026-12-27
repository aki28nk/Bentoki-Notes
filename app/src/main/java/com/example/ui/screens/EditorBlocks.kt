package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.ChecklistItem
import com.example.ui.components.BentoAsyncImage
import com.example.data.NoteBlock
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.parseHexColor
import com.example.util.UiSoundPlayer
import kotlinx.coroutines.launch
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import com.example.util.VoiceNotePlayer
import kotlinx.coroutines.delay
import java.io.File

@Composable
private fun BlockDragHandle(
    tint: Color,
    contentDescription: String,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?
) {
    if (onMoveUp == null && onMoveDown == null) return
    val haptics = LocalHaptics.current
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (dragging) tint.copy(alpha = 0.16f) else Color.Transparent)
            .pointerInput(onMoveUp, onMoveDown) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragAccum = 0f
                        dragging = true
                        haptics.tick()
                    },
                    onDragCancel = {
                        dragAccum = 0f
                        dragging = false
                    },
                    onDragEnd = {
                        dragAccum = 0f
                        dragging = false
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount.y
                        val threshold = 64f
                        if (dragAccum <= -threshold && onMoveUp != null) {
                            dragAccum = 0f
                            haptics.tick()
                            onMoveUp()
                        } else if (dragAccum >= threshold && onMoveDown != null) {
                            dragAccum = 0f
                            haptics.tick()
                            onMoveDown()
                        }
                    }
                )
            }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.DragIndicator,
            contentDescription = contentDescription,
            tint = if (dragging) tint else tint.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun RichChecklistSection(
    items: List<ChecklistItem>,
    ink: Color,
    muted: Color,
    onToggleItem: (String) -> Unit,
    onRenameItem: (String, String) -> Unit,
    onCyclePriority: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddItem: () -> Unit,
    onClearCompleted: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val haptics = LocalHaptics.current
    val doneCount = items.count { it.done }
    val progress = if (items.isEmpty()) 0f else doneCount.toFloat() / items.size
    var editingItemId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BlockDragHandle(
                    tint = muted,
                    contentDescription = "Long press and drag to reorder tasks",
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown
                )
                Text(
                    text = "Tasks  $doneCount/${items.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (doneCount > 0) {
                    Text(
                        text = "Clear done",
                        style = MaterialTheme.typography.labelMedium,
                        color = muted,
                        modifier = Modifier.clickable {
                            haptics.tap()
                            onClearCompleted()
                        }
                    )
                }
                Text(
                    text = "+ Task",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    modifier = Modifier.clickable {
                        haptics.tap()
                        onAddItem()
                    }
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = ink,
            trackColor = ink.copy(alpha = 0.14f)
        )
        items.forEach { item ->
            val isEditing = editingItemId == item.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ink.copy(alpha = 0.06f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (item.done) ink else Color.Transparent)
                        .border(1.5.dp, ink.copy(alpha = 0.75f), CircleShape)
                        .clickable {
                            haptics.toggle()
                            onToggleItem(item.id)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (item.done) {
                        Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color(0xFFF5EED8), modifier = Modifier.size(14.dp))
                    }
                }
                if (isEditing) {
                    OutlinedTextField(
                        value = editingText,
                        onValueChange = { editingText = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = ink,
                            unfocusedTextColor = ink,
                            focusedBorderColor = ink,
                            unfocusedBorderColor = muted.copy(alpha = 0.5f)
                        )
                    )
                    IconButton(onClick = {
                        val trimmed = editingText.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameItem(item.id, trimmed)
                            haptics.success()
                        }
                        editingItemId = null
                    }) {
                        Icon(Icons.Rounded.Check, contentDescription = "Save task name", tint = ink, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { editingItemId = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel rename", tint = muted, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics.tap()
                                editingItemId = item.id
                                editingText = item.text
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.done) muted else ink
                        )
                        if (item.dueLabel.isNotBlank() || item.priority == "high") {
                            Text(
                                text = buildString {
                                    if (item.priority == "high") append("HIGH PRIORITY  ")
                                    if (item.dueLabel.isNotBlank()) append(item.dueLabel)
                                }.trim(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.priority == "high") CoralTerracotta else muted
                            )
                        }
                    }
                    IconButton(onClick = {
                        haptics.tap()
                        editingItemId = item.id
                        editingText = item.text
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Rename task", tint = muted, modifier = Modifier.size(16.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                when (item.priority) {
                                    "high" -> CoralTerracotta.copy(alpha = 0.25f)
                                    "low" -> ink.copy(alpha = 0.08f)
                                    else -> SolarYellow.copy(alpha = 0.35f)
                                }
                            )
                            .clickable {
                                haptics.tick()
                                onCyclePriority(item.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            item.priority.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = ink
                        )
                    }
                    IconButton(onClick = {
                        haptics.tap()
                        onRemoveItem(item.id)
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove task", tint = muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private val IMAGE_EFFECTS = listOf(
    "none" to "Original",
    "warm" to "Warm",
    "bw" to "B&W",
    "vintage" to "Vintage",
    "vivid" to "Vivid",
    "soft_blur" to "Soft",
    "polaroid" to "Polaroid"
)

private fun effectColorFilter(effect: String): ColorFilter? = when (effect) {
    "bw" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    "warm" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.12f, 0f, 0f, 0f, 14f,
                0f, 1.03f, 0f, 0f, 6f,
                0f, 0f, 0.86f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    "vintage" -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.95f, 0.25f, 0.10f, 0f, 10f,
                0.15f, 0.88f, 0.08f, 0f, 6f,
                0.10f, 0.18f, 0.65f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    "vivid" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.45f) })
    else -> null
}

@Composable
fun ImageSlideBlockCard(
    block: NoteBlock,
    ink: Color,
    onCropRequest: (String) -> Unit,
    onEffectChange: (String) -> Unit = {},
    onDelete: () -> Unit,
    onResizeHeight: ((Int) -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onUpdateBlock: ((NoteBlock) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var showTransformPanel by remember(block.id) { mutableStateOf(false) }

    // Dedicated Emoji Sticker renderer with die-cut edge, opacity, tilt, and peeled curl
    if (block.isSticker && block.stickerEmoji.isNotBlank()) {
        val edgeDp = block.stickerEdgePx.coerceIn(0.0, 24.0).toFloat()
        val scale = block.imageScale.coerceIn(0.5, 2.6).toFloat()
        val rotZ = block.imageRotationDeg.coerceIn(-180.0, 180.0).toFloat()
        val tiltX = block.imageTiltX.coerceIn(-32.0, 32.0).toFloat()
        val tiltY = block.imageTiltY.coerceIn(-32.0, 32.0).toFloat()
        val alpha = block.stickerOpacity.coerceIn(0.2, 1.0).toFloat()
        var dragX by remember(block.id, block.posX) { mutableFloatStateOf(block.posX.toFloat()) }
        var dragY by remember(block.id, block.posY) { mutableFloatStateOf(block.posY.toFloat()) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .pointerInput(block.id) {
                        detectDragGestures(
                            onDragStart = { haptics.tick() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x).coerceIn(-150f, 150f)
                                dragY = (dragY + dragAmount.y).coerceIn(-140f, 140f)
                            },
                            onDragEnd = {
                                onUpdateBlock?.invoke(block.copy(posX = dragX.toDouble(), posY = dragY.toDouble()))
                            }
                        )
                    }
                    .clickable { showTransformPanel = !showTransformPanel }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = rotZ
                        rotationX = tiltX
                        rotationY = tiltY
                        cameraDistance = 14f * density.density
                        this.alpha = alpha
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (edgeDp > 0.5f) Color.White else Color.Transparent,
                    shadowElevation = if (block.stickerPeeled) 10.dp else 2.dp,
                    border = if (edgeDp > 0.5f) BorderStroke((edgeDp * 0.25f).coerceIn(1f, 6f).dp, Color.White) else null
                ) {
                    Box(modifier = Modifier.padding((edgeDp * 0.7f + 8f).dp)) {
                        Text(
                            text = block.stickerEmoji,
                            fontSize = 68.sp,
                            textAlign = TextAlign.Center
                        )
                        if (block.stickerPeeled) {
                            Canvas(
                                modifier = Modifier
                                    .size(20.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                val curl = Path().apply {
                                    moveTo(size.width, 0f)
                                    lineTo(0f, size.height)
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(curl, Color.Black.copy(alpha = 0.16f))
                                val lift = Path().apply {
                                    moveTo(size.width, 0f)
                                    lineTo(0f, size.height)
                                    lineTo(0f, 0f)
                                    close()
                                }
                                drawPath(lift, Color.White.copy(alpha = 0.65f))
                            }
                        }
                    }
                }
            }

            if (showTransformPanel) {
                StickerTransformControls(
                    block = block,
                    ink = ink,
                    showEdgeSlider = true,
                    onUpdateBlock = onUpdateBlock,
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown,
                    onDelete = onDelete
                )
            }
        }
        return
    }

    if (block.imageRefs.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { block.imageRefs.size })
    val isPolaroid = block.imageEffect == "polaroid"
    val filter = remember(block.imageEffect) { effectColorFilter(block.imageEffect) }
    val blurMod = if (block.imageEffect == "soft_blur" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(5.dp)
    } else Modifier
    var dragHeightDp by remember(block.id, block.coverHeightDp) {
        mutableFloatStateOf(block.coverHeightDp.toFloat().coerceIn(0f, 560f))
    }
    val imgScale = block.imageScale.coerceIn(0.5, 2.6).toFloat()
    val imgRotZ = block.imageRotationDeg.coerceIn(-180.0, 180.0).toFloat()
    val imgTiltX = block.imageTiltX.coerceIn(-32.0, 32.0).toFloat()
    val imgTiltY = block.imageTiltY.coerceIn(-32.0, 32.0).toFloat()
    val imgAlpha = block.stickerOpacity.coerceIn(0.2, 1.0).toFloat()
    val hasFreeTransform = imgScale != 1f || imgRotZ != 0f || imgTiltX != 0f || imgTiltY != 0f || imgAlpha != 1f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val frameMod = if (isPolaroid) {
            Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFFAF8F2))
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 28.dp)
        } else {
            Modifier.fillMaxWidth()
        }

        Box(
            modifier = frameMod.graphicsLayer {
                if (hasFreeTransform) {
                    scaleX = imgScale
                    scaleY = imgScale
                    rotationZ = imgRotZ
                    rotationX = imgTiltX
                    rotationY = imgTiltY
                    cameraDistance = 14f * density.density
                    alpha = imgAlpha
                }
            }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { idx ->
                val ref = block.imageRefs[idx]
                val drawableRes = ImageStorageHelper.resolveDrawableRes(ref)
                val dataBitmap = remember(ref) {
                    if (ref.startsWith("data:image/")) ImageStorageHelper.decodeDataUrlBitmap(ref) else null
                }
                val heightMod = if (dragHeightDp > 60f) {
                    Modifier.height(dragHeightDp.coerceIn(120f, 560f).dp)
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(heightMod)
                        .clip(RoundedCornerShape(if (isPolaroid) 10.dp else 26.dp))
                        .background(if (block.isSticker) Color.Transparent else ink.copy(alpha = 0.06f))
                        .then(
                            if (block.stickerPeeled) {
                                Modifier.shadow(10.dp, RoundedCornerShape(22.dp))
                            } else Modifier
                        )
                ) {
                    val scaleMode = if (dragHeightDp > 60f) ContentScale.Crop else ContentScale.FillWidth
                    when {
                        drawableRes != null -> Image(
                            painter = painterResource(drawableRes),
                            contentDescription = block.caption.ifBlank { "Note image" },
                            contentScale = scaleMode,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxWidth().then(heightMod).then(blurMod)
                        )
                        dataBitmap != null -> Image(
                            bitmap = dataBitmap.asImageBitmap(),
                            contentDescription = block.caption.ifBlank { "Shared note image" },
                            contentScale = scaleMode,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxWidth().then(heightMod).then(blurMod)
                        )
                        else -> BentoAsyncImage(
                            model = File(ref),
                            contentDescription = block.caption.ifBlank { "Note image" },
                            contentScale = scaleMode,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxWidth().then(heightMod).then(blurMod)
                        )
                    }
                    if (block.stickerPeeled) {
                        Canvas(
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            val curl = Path().apply {
                                moveTo(size.width, 0f)
                                lineTo(0f, size.height)
                                lineTo(size.width, size.height)
                                close()
                            }
                            drawPath(curl, Color.Black.copy(alpha = 0.18f))
                            val flap = Path().apply {
                                moveTo(size.width, 0f)
                                lineTo(0f, size.height)
                                lineTo(0f, 0f)
                                close()
                            }
                            drawPath(flap, Color.White.copy(alpha = 0.55f))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onMoveUp != null || onMoveDown != null) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xCC141418)
                            ) {
                                BlockDragHandle(
                                    tint = Color.White,
                                    contentDescription = "Long press and drag to reorder image",
                                    onMoveUp = onMoveUp,
                                    onMoveDown = onMoveDown
                                )
                            }
                        }
                        if (onUpdateBlock != null) {
                            Surface(
                                shape = CircleShape,
                                color = if (showTransformPanel) SolarYellow else Color(0xCC141418),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        haptics.tick()
                                        showTransformPanel = !showTransformPanel
                                    }
                            ) {
                                Text(
                                    text = "Tilt / Zoom",
                                    color = if (showTransformPanel) Color(0xFF141418) else Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC141418),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onCropRequest(ref) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Crop, contentDescription = "Edit image or sticker", tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Edit", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xCC141418),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onDelete)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete image",
                                tint = CoralTerracotta,
                                modifier = Modifier.padding(7.dp).size(16.dp)
                            )
                        }
                    }

                    // Bottom edge pull-to-resize handle
                    if (onResizeHeight != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .pointerInput(block.id) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            if (dragHeightDp < 60f) dragHeightDp = 240f
                                            haptics.tick()
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            val deltaDp = with(density) { dragAmount.toDp().value }
                                            dragHeightDp = (dragHeightDp + deltaDp).coerceIn(120f, 560f)
                                        },
                                        onDragEnd = {
                                            onResizeHeight(dragHeightDp.roundToInt())
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.85f))
                                    .border(0.8.dp, Color.Black.copy(alpha = 0.35f), CircleShape)
                            )
                        }
                    }
                }
            }
        }

        if (showTransformPanel) {
            StickerTransformControls(
                block = block,
                ink = ink,
                showEdgeSlider = block.isSticker,
                onUpdateBlock = onUpdateBlock,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onDelete = onDelete
            )
        }

        // Soft pill strip for Image Effects
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IMAGE_EFFECTS.forEach { (key, label) ->
                val selected = block.imageEffect == key
                Surface(
                    shape = CircleShape,
                    color = if (selected) SolarYellow else ink.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (selected) SolarYellow else ink.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptics.tick()
                            scope.launch { UiSoundPlayer.playClick() }
                            onEffectChange(key)
                        }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Color(0xFF141418) else ink.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (block.imageRefs.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(block.imageRefs.size) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) ink else ink.copy(alpha = 0.25f))
                    )
                }
            }
        }
    }
}

@Composable
private fun StickerTransformControls(
    block: NoteBlock,
    ink: Color,
    showEdgeSlider: Boolean,
    onUpdateBlock: ((NoteBlock) -> Unit)?,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ink.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BlockDragHandle(
                        tint = ink,
                        contentDescription = "Drag to reorder sticker",
                        onMoveUp = onMoveUp,
                        onMoveDown = onMoveDown
                    )
                    Text("Free Transform", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = ink)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        onUpdateBlock?.invoke(
                            block.copy(
                                imageScale = 1.0,
                                imageRotationDeg = 0.0,
                                imageTiltX = 0.0,
                                imageTiltY = 0.0,
                                stickerOpacity = 1.0
                            )
                        )
                    }) { Text("Reset", color = ink) }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete sticker", tint = CoralTerracotta, modifier = Modifier.size(18.dp))
                    }
                }
            }
            TransformSliderRow("Size", block.imageScale.toFloat(), 0.5f..2.6f, "${(block.imageScale * 100).roundToInt()}%", ink) {
                onUpdateBlock?.invoke(block.copy(imageScale = it.toDouble()))
            }
            TransformSliderRow("Rotate", block.imageRotationDeg.toFloat(), -180f..180f, "${block.imageRotationDeg.roundToInt()}°", ink) {
                onUpdateBlock?.invoke(block.copy(imageRotationDeg = it.toDouble()))
            }
            TransformSliderRow("Tilt X", block.imageTiltX.toFloat(), -32f..32f, "${block.imageTiltX.roundToInt()}°", ink) {
                onUpdateBlock?.invoke(block.copy(imageTiltX = it.toDouble()))
            }
            TransformSliderRow("Tilt Y", block.imageTiltY.toFloat(), -32f..32f, "${block.imageTiltY.roundToInt()}°", ink) {
                onUpdateBlock?.invoke(block.copy(imageTiltY = it.toDouble()))
            }
            TransformSliderRow("Opacity", block.stickerOpacity.toFloat(), 0.2f..1f, "${(block.stickerOpacity * 100).roundToInt()}%", ink) {
                onUpdateBlock?.invoke(block.copy(stickerOpacity = it.toDouble()))
            }
            if (showEdgeSlider) {
                TransformSliderRow("Edge", block.stickerEdgePx.toFloat(), 0f..24f, "${block.stickerEdgePx.roundToInt()}dp", ink) {
                    onUpdateBlock?.invoke(block.copy(stickerEdgePx = it.toDouble()))
                }
            }
            Surface(
                shape = CircleShape,
                color = if (block.stickerPeeled) SolarYellow else ink.copy(alpha = 0.1f),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onUpdateBlock?.invoke(block.copy(stickerPeeled = !block.stickerPeeled)) }
            ) {
                Text(
                    text = if (block.stickerPeeled) "Peeled Edge: On" else "Peeled Edge: Off",
                    color = if (block.stickerPeeled) Color(0xFF141418) else ink,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun TransformSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    ink: Color,
    onChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.8f), modifier = Modifier.width(46.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CoralTerracotta,
                activeTrackColor = CoralTerracotta,
                inactiveTrackColor = ink.copy(alpha = 0.2f)
            ),
            modifier = Modifier.weight(1f).height(28.dp)
        )
        Text(readout, style = MaterialTheme.typography.labelSmall, color = ink, modifier = Modifier.width(44.dp), textAlign = TextAlign.End)
    }
}

private val STICKY_COLORS = listOf(
    "#FFF3A1" to "Butter",
    "#FFCEC4" to "Coral",
    "#C8F0D2" to "Sage",
    "#C8E4FF" to "Sky",
    "#E3D2FF" to "Lavender",
    "#D94A4A" to "Holly"
)

/**
 * Tactile tilted sticky note card embedded right inside a note with translucent washi tape,
 * folded corner shadow, color switcher (including festive Holly Red), and inline text editing.
 */
@Composable
fun StickyNoteWidgetBlock(
    block: NoteBlock,
    onTextChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onDelete: () -> Unit,
    onMoveOffset: ((Float, Float) -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val bgColor = remember(block.stickyColorHex) {
        parseHexColor(block.stickyColorHex.ifBlank { "#FFF3A1" }, Color(0xFFFFF3A1))
    }
    val textInk = bgColor.contrastingInk()
    val tilt = block.stickyRotation.toFloat().coerceIn(-4f, 4f)
    var dragX by remember(block.id, block.posX) { mutableFloatStateOf(block.posX.toFloat()) }
    var dragY by remember(block.id, block.posY) { mutableFloatStateOf(block.posY.toFloat()) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragX.roundToInt(), dragY.roundToInt()) }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .rotate(tilt)
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = 22.dp,
                bottomEnd = 8.dp
            ),
            color = bgColor,
            shadowElevation = 9.dp,
            border = BorderStroke(1.dp, textInk.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 20.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .pointerInput(block.id) {
                                    detectDragGestures(
                                        onDragStart = { haptics.tick() },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragX = (dragX + dragAmount.x).coerceIn(-160f, 160f)
                                            dragY = (dragY + dragAmount.y).coerceIn(-140f, 140f)
                                        },
                                        onDragEnd = {
                                            onMoveOffset?.invoke(dragX, dragY)
                                        }
                                    )
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = "Drag sticky note",
                                tint = textInk.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sticky",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = textInk.copy(alpha = 0.62f)
                            )
                            BlockDragHandle(
                                tint = textInk,
                                contentDescription = "Long press and drag to reorder sticky note",
                                onMoveUp = onMoveUp,
                                onMoveDown = onMoveDown
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            STICKY_COLORS.forEach { (hex, _) ->
                                val c = parseHexColor(hex)
                                val selected = block.stickyColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) textInk else textInk.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            haptics.tick()
                                            scope.launch { UiSoundPlayer.playStickyPop() }
                                            onColorChange(hex)
                                        }
                                )
                            }
                            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize().size(26.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete sticky note",
                                    tint = textInk.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    BasicTextField(
                        value = block.text,
                        onValueChange = onTextChange,
                        textStyle = TextStyle(
                            color = textInk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 23.sp
                        ),
                        cursorBrush = SolidColor(textInk),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                                if (block.text.isEmpty()) {
                                    Text(
                                        text = "Jot a quick reminder or pin a thought…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textInk.copy(alpha = 0.45f)
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Subtle folded bottom-right paper corner
                Canvas(
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    val fold = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(0f, size.height)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(fold, color = Color.Black.copy(alpha = 0.14f))
                    val flap = Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(0f, size.height)
                        lineTo(0f, 0f)
                        close()
                    }
                    drawPath(flap, color = Color.White.copy(alpha = 0.34f))
                }
            }
        }

        // Translucent frosted washi tape strip holding the sticky note on top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-8).dp)
                .rotate(-2f)
                .width(72.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.56f))
                .border(0.8.dp, Color.Black.copy(alpha = 0.08f), RoundedCornerShape(5.dp))
        )
    }
}

@Composable
fun InlineVoiceEqualizerBlock(
    block: NoteBlock,
    ink: Color,
    muted: Color,
    onTranslateRequest: ((String) -> Unit)? = null,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    var isPlaying by remember(block.id) { mutableStateOf(false) }
    var progress by remember(block.id) { mutableFloatStateOf(0f) }
    var speed by remember(block.id) { mutableFloatStateOf(1.0f) }
    var posSec by remember(block.id) { mutableIntStateOf(0) }
    val totalSec = block.voiceDurationSec.coerceAtLeast(1L)

    val player = remember(block.id) {
        VoiceNotePlayer(context) {
            isPlaying = false
            progress = 0f
            posSec = 0
        }
    }
    val hasAudioFile = remember(block.audioPath) { player.hasRealAudio(block.audioPath) }

    DisposableEffect(block.id) {
        onDispose { player.release() }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            if (hasAudioFile) {
                val dur = player.durationMs(block.audioPath).coerceAtLeast(1)
                val cur = player.currentPositionMs()
                progress = (cur.toFloat() / dur).coerceIn(0f, 1f)
                posSec = cur / 1000
                if (!player.isPlaying()) {
                    isPlaying = false
                }
            } else {
                progress = (progress + (0.2f * speed / totalSec.toFloat())).coerceAtMost(1f)
                posSec = (progress * totalSec).toInt()
            }
            delay(180L)
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ink.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ink,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.toggle()
                                if (isPlaying) {
                                    player.pause()
                                    isPlaying = false
                                } else {
                                    val started = player.play(
                                        audioPath = block.audioPath,
                                        transcriptFallback = block.transcript.ifBlank { block.text },
                                        languageTag = block.voiceLanguage.ifBlank { "en-US" },
                                        speed = speed
                                    )
                                    isPlaying = started
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                tint = if (ink == Color.White) Color(0xFF141418) else Color(0xFFF5EED8),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (hasAudioFile) "Voice Note" else "Voice Memo (Read Aloud)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = ink
                        )
                        Text(
                            text = "${String.format("%02d:%02d", posSec / 60, posSec % 60)} / ${String.format("%02d:%02d", totalSec / 60, totalSec % 60)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = muted
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Playback speed chip
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.1f))
                            .clickable {
                                haptics.tick()
                                speed = when (speed) {
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 1.0f
                                }
                                player.setSpeed(speed)
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (speed == 1.0f) "1x" else "${speed}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ink
                        )
                    }
                    if (onTranslateRequest != null && block.transcript.isNotBlank()) {
                        IconButton(onClick = { onTranslateRequest(block.transcript) }) {
                            Icon(Icons.Rounded.Translate, contentDescription = "Translate voice note", tint = ink, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = {
                        player.stop()
                        onDelete()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove voice", tint = muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Interactive waveform progress bars
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            ) {
                val rawWave = if (block.waveform.isNotEmpty()) {
                    block.waveform
                } else {
                    List(36) { 0.16 + kotlin.math.abs(kotlin.math.sin(it * 0.45)) * 0.68 }
                }
                val count = rawWave.size.coerceIn(16, 48)
                val cy = size.height * 0.5f
                val maxHalfH = size.height * 0.44f
                val step = size.width / count.toFloat()
                val barW = (step * 0.52f).coerceIn(2.dp.toPx(), 4.dp.toPx())

                for (i in 0 until count) {
                    val v = rawWave[i % rawWave.size].toFloat().coerceIn(0.08f, 1f)
                    val x = i * step + (step - barW) * 0.5f
                    val halfH = (v * maxHalfH).coerceAtLeast(2.dp.toPx())
                    val played = (i.toFloat() / count.toFloat()) <= progress && (isPlaying || progress > 0f)
                    drawRoundRect(
                        color = if (played) CoralTerracotta else ink.copy(alpha = 0.35f + v * 0.45f),
                        topLeft = Offset(x, cy - halfH),
                        size = Size(barW, halfH * 2f),
                        cornerRadius = CornerRadius(barW, barW)
                    )
                }
            }

            if (hasAudioFile) {
                Slider(
                    value = progress,
                    onValueChange = { p ->
                        progress = p
                        val dur = player.durationMs(block.audioPath)
                        if (dur > 0) {
                            player.seekTo((p * dur).toInt())
                            posSec = ((p * dur) / 1000).toInt()
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = CoralTerracotta,
                        activeTrackColor = CoralTerracotta,
                        inactiveTrackColor = ink.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.fillMaxWidth().height(20.dp)
                )
            }

            if (block.transcript.isNotBlank()) {
                Text(block.transcript, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.88f))
            }
        }
    }
}

@Composable
fun ReminderWidgetBlock(
    block: NoteBlock,
    ink: Color,
    muted: Color,
    onDelete: () -> Unit,
    onUpdate: ((NoteBlock) -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }
    var draftLabel by remember(block.id, block.reminderLabel) { mutableStateOf(block.reminderLabel.ifBlank { "Reminder" }) }
    var draftTimeMs by remember(block.id, block.reminderEpochMs) {
        mutableLongStateOf(
            if (block.reminderEpochMs > 0L) block.reminderEpochMs
            else System.currentTimeMillis() + 3_600_000L
        )
    }
    val dateFmt = remember { SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()) }
    val scheduledLabel = if (block.reminderEpochMs > 0L) dateFmt.format(Date(block.reminderEpochMs)) else "Tap to set date & time"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (block.reminderDone) ink.copy(alpha = 0.06f) else SolarYellow.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.18f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (onUpdate != null) {
                    draftLabel = block.reminderLabel.ifBlank { "Reminder" }
                    draftTimeMs = if (block.reminderEpochMs > 0L) block.reminderEpochMs else System.currentTimeMillis() + 3_600_000L
                    showEditDialog = true
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (block.reminderDone) ink else Color.Transparent)
                        .border(1.5.dp, ink.copy(alpha = 0.7f), CircleShape)
                        .clickable {
                            haptics.toggle()
                            scope.launch { UiSoundPlayer.playClick() }
                            onUpdate?.invoke(block.copy(reminderDone = !block.reminderDone))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (block.reminderDone) {
                        Icon(Icons.Rounded.Check, contentDescription = "Mark reminder done", tint = SolarYellow, modifier = Modifier.size(14.dp))
                    } else {
                        Icon(Icons.Rounded.Alarm, contentDescription = "Reminder", tint = ink, modifier = Modifier.size(14.dp))
                    }
                }
                Column {
                    Text(
                        text = block.reminderLabel.ifBlank { "Reminder" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (block.reminderDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (block.reminderDone) muted else ink
                    )
                    Text(scheduledLabel, style = MaterialTheme.typography.labelSmall, color = muted)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlockDragHandle(
                    tint = muted,
                    contentDescription = "Long press and drag to reorder reminder",
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown
                )
                IconButton(onClick = {
                    if (onUpdate != null) {
                        draftLabel = block.reminderLabel.ifBlank { "Reminder" }
                        draftTimeMs = if (block.reminderEpochMs > 0L) block.reminderEpochMs else System.currentTimeMillis() + 3_600_000L
                        showEditDialog = true
                    }
                }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder", tint = ink, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove reminder", tint = muted, modifier = Modifier.size(17.dp))
                }
            }
        }
    }

    if (showEditDialog && onUpdate != null) {
        val cal = remember(draftTimeMs) { Calendar.getInstance().apply { timeInMillis = draftTimeMs } }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draftLabel,
                        onValueChange = { draftLabel = it },
                        label = { Text("Reminder name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val c = Calendar.getInstance().apply { timeInMillis = draftTimeMs }
                                    c.set(Calendar.YEAR, year)
                                    c.set(Calendar.MONTH, month)
                                    c.set(Calendar.DAY_OF_MONTH, day)
                                    draftTimeMs = c.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Date: ${SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(draftTimeMs))}")
                        }
                    }
                    Surface(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val c = Calendar.getInstance().apply { timeInMillis = draftTimeMs }
                                    c.set(Calendar.HOUR_OF_DAY, hour)
                                    c.set(Calendar.MINUTE, minute)
                                    c.set(Calendar.SECOND, 0)
                                    draftTimeMs = c.timeInMillis
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false
                            ).show()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Time: ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(draftTimeMs))}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    haptics.success()
                    onUpdate(
                        block.copy(
                            reminderLabel = draftLabel.trim().ifBlank { "Reminder" },
                            reminderEpochMs = draftTimeMs
                        )
                    )
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun TimerWidgetBlock(
    block: NoteBlock,
    ink: Color,
    muted: Color,
    onDelete: () -> Unit,
    onUpdate: ((NoteBlock) -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var remaining by remember(block.id, block.timerDurationSec) { mutableLongStateOf(block.timerDurationSec.coerceAtLeast(10L)) }
    var running by remember(block.id) { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var draftName by remember(block.id, block.timerLabel) { mutableStateOf(block.timerLabel.ifBlank { "Focus Timer" }) }
    var draftMin by remember(block.id, block.timerDurationSec) { mutableStateOf((block.timerDurationSec / 60L).coerceAtLeast(0L).toString()) }
    var draftSec by remember(block.id, block.timerDurationSec) { mutableStateOf((block.timerDurationSec % 60L).toString()) }

    LaunchedEffect(running) {
        while (running && remaining > 0L) {
            delay(1000L)
            remaining--
            if (remaining == 0L) {
                running = false
                haptics.success()
                UiSoundPlayer.playAiChime()
            }
        }
    }

    val hrs = remaining / 3600L
    val mins = (remaining % 3600L) / 60L
    val secs = remaining % 60L
    val timeText = if (hrs > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (remaining == 0L) CoralTerracotta.copy(alpha = 0.2f) else ink.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (onUpdate != null && !running) {
                    draftName = block.timerLabel.ifBlank { "Focus Timer" }
                    draftMin = (block.timerDurationSec / 60L).coerceAtLeast(0L).toString()
                    draftSec = (block.timerDurationSec % 60L).toString()
                    showEditDialog = true
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = if (remaining == 0L) CoralTerracotta else ink)
                Column {
                    Text(
                        text = block.timerLabel.ifBlank { "Focus Timer" },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = muted
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = ink
                    )
                    Text(
                        text = if (running) "Running…" else if (remaining == 0L) "Complete!" else "Tap to edit time",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "+1m",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ink.copy(alpha = 0.1f))
                        .clickable {
                            haptics.tick()
                            remaining += 60L
                            onUpdate?.invoke(block.copy(timerDurationSec = (block.timerDurationSec + 60L).coerceAtLeast(remaining)))
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                IconButton(onClick = {
                    haptics.toggle()
                    scope.launch { UiSoundPlayer.playClick() }
                    if (remaining == 0L) remaining = block.timerDurationSec.coerceAtLeast(10L)
                    running = !running
                }, modifier = Modifier.size(34.dp)) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Start/Pause timer", tint = ink)
                }
                IconButton(onClick = {
                    haptics.tap()
                    running = false
                    remaining = block.timerDurationSec.coerceAtLeast(10L)
                }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = muted, modifier = Modifier.size(18.dp))
                }
                BlockDragHandle(
                    tint = muted,
                    contentDescription = "Long press and drag to reorder timer",
                    onMoveUp = onMoveUp,
                    onMoveDown = onMoveDown
                )
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove timer", tint = muted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showEditDialog && onUpdate != null) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Timer name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = draftMin,
                            onValueChange = { draftMin = it.filter(Char::isDigit).take(3) },
                            label = { Text("Minutes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = draftSec,
                            onValueChange = { draftSec = it.filter(Char::isDigit).take(2) },
                            label = { Text("Seconds") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = draftMin.toLongOrNull() ?: 0L
                    val s = (draftSec.toLongOrNull() ?: 0L).coerceIn(0L, 59L)
                    val total = (m * 60L + s).coerceAtLeast(10L)
                    haptics.success()
                    remaining = total
                    onUpdate(block.copy(timerLabel = draftName.trim().ifBlank { "Focus Timer" }, timerDurationSec = total))
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}
