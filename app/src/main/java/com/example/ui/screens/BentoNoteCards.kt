package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteDocument
import com.example.ui.components.BentoAsyncImage
import com.example.ui.components.RelativeTimeLabel
import com.example.ui.theme.CoralCompletedText
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.contrastingMutedInk
import com.example.ui.theme.isDarkSurface
import com.example.ui.theme.parseHexColor
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import com.example.util.UiSoundPlayer
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollectionBannerCard(
    note: NoteDocument,
    itemCount: Int,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteSnap: () -> Unit,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onEnterSelection: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    val bg = parseHexColor(note.colorTheme)
    val ink = bg.contrastingInk()
    val muted = bg.contrastingMutedInk()
    val pressSource = remember { MutableInteractionSource() }
    val pressed by pressSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.965f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "col_select_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .testTag("collection_card_${note.id}")
            .clip(RoundedCornerShape(32.dp))
            .combinedClickable(
                interactionSource = pressSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    if (isSelectionMode) {
                        haptics.tick()
                        onToggleSelect()
                    } else {
                        haptics.tap()
                        onOpen()
                    }
                },
                onLongClick = {
                    haptics.toggle()
                    if (isSelectionMode) onToggleSelect() else onEnterSelection()
                }
            ),
        shape = RoundedCornerShape(32.dp),
        color = bg,
        border = if (isSelected) BorderStroke(2.5.dp, Color(0xFFF8D856)) else null
    ) {
        Column {
            // Subtle top handle notch echoing the reference
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .width(26.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.25f))
                    .align(Alignment.CenterHorizontally)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (bg.isDarkSurface()) 0.14f else 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(note.emojiBadge ?: "📁", fontSize = 24.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$itemCount Items",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                    Text(
                        text = note.title.ifBlank { "Folder" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSelectionMode) {
                    SelectionCheckBadge(selected = isSelected, ink = ink)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        DeleteBadgeButton(
                            ink = ink,
                            testTag = "delete_card_${note.id}",
                            onClick = {
                                haptics.snapDelete()
                                onDeleteSnap()
                            }
                        )
                        HeartBadgeButton(
                            favorite = note.favorite,
                            ink = ink,
                            onClick = {
                                haptics.toggle()
                                onToggleFavorite()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BentoNoteCard(
    note: NoteDocument,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteSnap: () -> Unit,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onEnterSelection: () -> Unit = {},
    customCoverHeightDp: Int? = null,
    onCoverHeightChange: ((Int) -> Unit)? = null,
    isDragging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val bg = parseHexColor(note.colorTheme)
    val ink = bg.contrastingInk()
    val muted = bg.contrastingMutedInk()
    val isCoral = note.colorTheme.equals("#E67550", ignoreCase = true)
    val pressSource = remember { MutableInteractionSource() }
    val pressed by pressSource.collectIsPressedAsState()
    val baseHeightDp = remember(customCoverHeightDp, note.customCoverHeightDp) {
        val candidate = customCoverHeightDp ?: note.customCoverHeightDp.roundToInt()
        if (candidate >= 132) candidate.coerceIn(132, 420).toFloat() else 196f
    }
    var dragHeightDp by remember(note.id, baseHeightDp) { mutableFloatStateOf(baseHeightDp) }
    val cardScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.04f
            pressed -> 0.96f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "note_select_scale"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(dragHeightDp.coerceIn(132f, 420f).dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
                shadowElevation = if (isDragging) 18f else 0f
            }
            .testTag("note_card_${note.id}")
            .clip(RoundedCornerShape(28.dp))
            .combinedClickable(
                interactionSource = pressSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    if (isSelectionMode) {
                        haptics.tick()
                        onToggleSelect()
                    } else {
                        haptics.tap()
                        onOpen()
                    }
                },
                onLongClick = {
                    haptics.toggle()
                    if (isSelectionMode) onToggleSelect() else onEnterSelection()
                }
            ),
        shape = RoundedCornerShape(28.dp),
        color = bg,
        border = when {
            isSelected -> BorderStroke(2.5.dp, Color(0xFFF8D856))
            isDragging -> BorderStroke(2.dp, ink.copy(alpha = 0.45f))
            else -> null
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle cover paper style matching the note's internal page style
            if (note.paperStyle != "default" && note.paperStyle != "a4_unruled") {
                val patternColor = ink.copy(alpha = if (bg.isDarkSurface()) 0.14f else 0.12f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (note.paperStyle) {
                        "a4_ruled" -> {
                            val step = 22.dp.toPx()
                            var y = 44.dp.toPx()
                            while (y < size.height - 14.dp.toPx()) {
                                drawLine(patternColor, Offset(14.dp.toPx(), y), Offset(size.width - 14.dp.toPx(), y), strokeWidth = 1.dp.toPx())
                                y += step
                            }
                            drawLine(
                                color = Color(0xFFD96459).copy(alpha = 0.25f),
                                start = Offset(28.dp.toPx(), 0f),
                                end = Offset(28.dp.toPx(), size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        "dotted_32", "dotted_64" -> {
                            val step = if (note.paperStyle == "dotted_64") 12.dp.toPx() else 20.dp.toPx()
                            var y = 16.dp.toPx()
                            while (y < size.height - 10.dp.toPx()) {
                                var x = 14.dp.toPx()
                                while (x < size.width - 10.dp.toPx()) {
                                    drawCircle(patternColor, radius = 1.3.dp.toPx(), center = Offset(x, y))
                                    x += step
                                }
                                y += step
                            }
                        }
                        "graph_small", "graph_big" -> {
                            val step = if (note.paperStyle == "graph_small") 12.dp.toPx() else 22.dp.toPx()
                            var y = step
                            while (y < size.height) {
                                drawLine(patternColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                                y += step
                            }
                            var x = step
                            while (x < size.width) {
                                drawLine(patternColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7.dp.toPx())
                                x += step
                            }
                        }
                    }
                }
            }
            Column(modifier = Modifier.fillMaxSize()) {
                // Subtle top handle notch matching visual reference
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .width(24.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(ink.copy(alpha = 0.22f))
                        .align(Alignment.CenterHorizontally)
                )

            // Title + Heart row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 6.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                    Text(
                        text = note.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (note.pinned) {
                            Icon(Icons.Rounded.PushPin, contentDescription = "Pinned", tint = muted, modifier = Modifier.size(11.dp))
                        }
                        if (note.important) {
                            Icon(Icons.Rounded.Star, contentDescription = "Important", tint = ink, modifier = Modifier.size(12.dp))
                        }
                        if (note.isSharedWithOthers()) {
                            Icon(Icons.Rounded.Group, contentDescription = "Shared", tint = muted, modifier = Modifier.size(12.dp))
                        }
                        val ms = note.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        Text(
                            text = RelativeTimeLabel(ms),
                            style = MaterialTheme.typography.labelSmall,
                            color = muted,
                            maxLines = 1
                        )
                    }
                }
                if (isSelectionMode) {
                    SelectionCheckBadge(selected = isSelected, ink = ink)
                } else {
                    HeartBadgeButton(
                        favorite = note.favorite,
                        ink = ink,
                        onClick = {
                            haptics.toggle()
                            onToggleFavorite()
                        }
                    )
                }
            }

            val hasImage = !note.coverImageRef.isNullOrBlank() || note.blocks.any { it.imageRefs.isNotEmpty() }
            when {
                note.checklistItems.isNotEmpty() -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        note.checklistItems.take(4).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.toggle()
                                        onToggleChecklistItem(item.id)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(if (item.done) ink.copy(alpha = 0.25f) else Color.Transparent)
                                        .border(1.4.dp, ink.copy(alpha = if (item.done) 0.35f else 0.8f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.done) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Done", tint = ink, modifier = Modifier.size(12.dp))
                                    }
                                }
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.done && isCoral) CoralCompletedText else if (item.done) muted else ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                hasImage -> {
                    val imgRef = note.coverImageRef ?: note.blocks.firstNotNullOfOrNull { it.imageRefs.firstOrNull() }
                    Spacer(modifier = Modifier.height(8.dp))
                    val drawableRes = ImageStorageHelper.resolveDrawableRes(imgRef)
                    val dataBitmap = remember(imgRef) {
                        if (imgRef != null && imgRef.startsWith("data:image/")) ImageStorageHelper.decodeDataUrlBitmap(imgRef) else null
                    }
                    val localFile = imgRef?.takeIf { !it.startsWith("drawable:") && !it.startsWith("http") && !it.startsWith("data:") }?.let { File(it) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    ) {
                        when {
                            drawableRes != null -> Image(
                                painter = painterResource(drawableRes),
                                contentDescription = note.title,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize()
                            )
                            dataBitmap != null -> Image(
                                bitmap = dataBitmap.asImageBitmap(),
                                contentDescription = note.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            localFile != null && localFile.exists() -> BentoAsyncImage(
                                model = localFile,
                                contentDescription = note.title,
                                contentScale = ContentScale.Crop,
                                maxSide = 720,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 6.dp)
                        ) {
                            DeleteBadgeButton(
                                ink = Color.White,
                                containerAlpha = 0.45f,
                                containerColor = Color.Black,
                                testTag = "delete_card_${note.id}",
                                onClick = {
                                    haptics.snapDelete()
                                    onDeleteSnap()
                                }
                            )
                        }
                    }
                }

                note.noteType == "voice" -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = "Voice note", tint = ink, modifier = Modifier.size(18.dp))
                            val heights = listOf(10, 20, 14, 24, 18, 12, 22, 16, 10)
                            heights.forEach { h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(h.dp)
                                        .clip(CircleShape)
                                        .background(ink.copy(alpha = 0.72f))
                                )
                            }
                        }
                        Text(
                            text = note.aiSummary ?: note.blocks.firstOrNull()?.transcript ?: "Voice memo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ink.copy(alpha = 0.85f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                else -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    val preview = note.blocks.firstOrNull { it.text.isNotBlank() }?.text
                        ?: note.aiSummary
                        ?: "Tap to write or sketch"
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ink.copy(alpha = 0.82f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp)
                    )
                }
            }

            if (note.isSharedWithOthers()) {
                Box(modifier = Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 2.dp)) {
                    SharedToAvatarStrip(
                        note = note,
                        ink = ink,
                        ringColor = bg,
                        onShareClick = onOpen
                    )
                }
            }

            if (note.checklistItems.isNotEmpty() || !hasImage) {
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DeleteBadgeButton(
                        ink = ink,
                        testTag = "delete_card_${note.id}",
                        onClick = {
                            haptics.snapDelete()
                            onDeleteSnap()
                        }
                    )
                }
            }
            }

            // Draggable bottom cover resize handle (only resizes cover when user drags!)
            if (onCoverHeightChange != null && !isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(64.dp)
                        .height(18.dp)
                        .pointerInput(note.id) {
                            detectVerticalDragGestures(
                                onDragStart = { haptics.tick() },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val deltaDp = with(density) { dragAmount.toDp().value }
                                    dragHeightDp = (dragHeightDp + deltaDp).coerceIn(132f, 420f)
                                },
                                onDragEnd = {
                                    onCoverHeightChange(dragHeightDp.roundToInt())
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckBadge(
    selected: Boolean,
    ink: Color
) {
    val popScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.94f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "selection_check_scale"
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFFF8D856) else Color.White.copy(alpha = 0.2f))
            .border(
                width = if (selected) 0.dp else 1.8.dp,
                color = if (selected) Color.Transparent else ink.copy(alpha = 0.65f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = Color(0xFF141414),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun HeartBadgeButton(
    favorite: Boolean,
    ink: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val popScale = remember { Animatable(1f) }
    val burstProgress = remember { Animatable(0f) }
    var showBurst by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "heart_press_scale"
    )
    var prevFavorite by remember { mutableStateOf(favorite) }
    LaunchedEffect(favorite) {
        if (favorite != prevFavorite) {
            prevFavorite = favorite
            popScale.snapTo(if (favorite) 1.45f else 0.84f)
            popScale.animateTo(1f, spring(dampingRatio = 0.40f, stiffness = Spring.StiffnessMedium))
            if (favorite) {
                showBurst = true
                burstProgress.snapTo(0f)
                burstProgress.animateTo(1f, tween(480))
                showBurst = false
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center
    ) {
        if (showBurst) {
            Canvas(modifier = Modifier.size(56.dp)) {
                val p = burstProgress.value
                val radius = (size.minDimension * 0.46f) * p
                val alpha = (1f - p).coerceIn(0f, 1f)
                val colors = listOf(Color(0xFFFF4D6D), SolarYellow, Color(0xFFFF85A1), Color(0xFFFB7185))
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val cx = center.x + (cos(ang) * radius).toFloat()
                    val cy = center.y + (sin(ang) * radius).toFloat()
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = alpha),
                        radius = (3.4.dp.toPx() * (1f - p * 0.45f)).coerceAtLeast(1f),
                        center = Offset(cx, cy)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .size(32.dp)
                .clip(CircleShape)
                .background(if (favorite) Color(0xFFFF4D6D).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.22f))
                .border(BorderStroke(1.dp, if (favorite) Color(0xFFFF4D6D).copy(alpha = 0.55f) else ink.copy(alpha = 0.22f)), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = {
                        if (!favorite) {
                            UiSoundPlayer.playLikePop()
                        }
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (favorite) "Unfavorite" else "Favorite",
                tint = if (favorite) Color(0xFFFF4D6D) else ink.copy(alpha = 0.85f),
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    }
            )
        }
    }
}

@Composable
private fun DeleteBadgeButton(
    ink: Color,
    testTag: String,
    onClick: () -> Unit,
    containerColor: Color = Color.White,
    containerAlpha: Float = 0.18f
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shake = remember { Animatable(0f) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "delete_press_scale"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .size(32.dp)
            .clip(CircleShape)
            .background(containerColor.copy(alpha = containerAlpha))
            .border(BorderStroke(1.dp, ink.copy(alpha = 0.24f)), CircleShape)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = {
                    scope.launch {
                        shake.snapTo(1f)
                        shake.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow))
                    }
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete note",
            tint = ink.copy(alpha = 0.90f),
            modifier = Modifier
                .size(15.dp)
                .graphicsLayer {
                    rotationZ = kotlin.math.sin(shake.value * Math.PI * 3).toFloat() * 14f
                }
        )
    }
}

