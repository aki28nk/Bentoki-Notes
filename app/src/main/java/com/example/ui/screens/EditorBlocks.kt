package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ChecklistItem
import com.example.data.NoteBlock
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import com.example.util.VoiceNotePlayer
import kotlinx.coroutines.delay
import java.io.File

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
    onClearCompleted: () -> Unit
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
            Text(
                text = "Tasks  $doneCount/${items.size}",
                style = MaterialTheme.typography.labelLarge,
                color = muted
            )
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

@Composable
fun ImageSlideBlockCard(
    block: NoteBlock,
    ink: Color,
    onCropRequest: (String) -> Unit,
    onDelete: () -> Unit
) {
    if (block.imageRefs.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { block.imageRefs.size })
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { idx ->
            val ref = block.imageRefs[idx]
            val drawableRes = ImageStorageHelper.resolveDrawableRes(ref)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ink.copy(alpha = 0.06f))
            ) {
                if (drawableRes != null) {
                    Image(
                        painter = painterResource(drawableRes),
                        contentDescription = block.caption.ifBlank { "Note image" },
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AsyncImage(
                        model = File(ref),
                        contentDescription = block.caption.ifBlank { "Note image" },
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC141418),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onCropRequest(ref) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Crop, contentDescription = "Crop and rotate", tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Crop / Rotate", color = Color.White, style = MaterialTheme.typography.labelSmall)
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
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SolarYellow.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Alarm, contentDescription = "Reminder", tint = ink)
                Column {
                    Text(block.reminderLabel.ifBlank { "Reminder" }, style = MaterialTheme.typography.titleMedium, color = ink)
                    Text("Scheduled in Bentoki Notes", style = MaterialTheme.typography.labelSmall, color = muted)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove reminder", tint = muted)
            }
        }
    }
}

@Composable
fun TimerWidgetBlock(
    block: NoteBlock,
    ink: Color,
    muted: Color,
    onDelete: () -> Unit
) {
    val haptics = LocalHaptics.current
    var remaining by remember(block.id) { mutableLongStateOf(block.timerDurationSec.coerceAtLeast(10L)) }
    var running by remember(block.id) { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remaining > 0L) {
            delay(1000L)
            remaining--
            if (remaining == 0L) {
                running = false
                haptics.success()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ink.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, ink.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = ink)
                Column {
                    Text(
                        text = String.format("%02d:%02d", remaining / 60, remaining % 60),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = ink
                    )
                    Text(
                        text = if (running) "Focus timer running" else if (remaining == 0L) "Complete!" else "Paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    haptics.toggle()
                    running = !running
                }) {
                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Start/Pause timer", tint = ink)
                }
                IconButton(onClick = {
                    haptics.tap()
                    running = false
                    remaining = block.timerDurationSec.coerceAtLeast(10L)
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = muted)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove timer", tint = muted)
                }
            }
        }
    }
}
