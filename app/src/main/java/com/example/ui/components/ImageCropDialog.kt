package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ai.AiRepository
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private val STICKER_SHAPES = listOf(
    "none" to "Original",
    "die_cut" to "Die-Cut",
    "circle" to "Circle",
    "rounded" to "Rounded",
    "heart" to "Heart",
    "star" to "Star"
)

@Composable
fun ImageCropDialog(
    sourceRef: String,
    onCropped: (String) -> Unit,
    onDismiss: () -> Unit,
    onCroppedWithMeta: ((path: String, scale: Float, rotationDeg: Float, tiltX: Float, tiltY: Float, opacity: Float, edgePx: Float, peeled: Boolean, isSticker: Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val aiRepo = remember { AiRepository() }

    var topFrac by remember { mutableFloatStateOf(0f) }
    var bottomFrac by remember { mutableFloatStateOf(1f) }
    var leftFrac by remember { mutableFloatStateOf(0f) }
    var rightFrac by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var imageScale by remember { mutableFloatStateOf(1f) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var opacity by remember { mutableFloatStateOf(1f) }
    var preset by remember { mutableStateOf("Full") }
    var removeBg by remember { mutableStateOf(false) }
    var bgSensitivity by remember { mutableFloatStateOf(0.24f) }
    var stickerShape by remember { mutableStateOf("none") }
    var stickerOutlinePx by remember { mutableFloatStateOf(18f) }
    var stickerShadow by remember { mutableStateOf(true) }
    var stickerPeeled by remember { mutableStateOf(false) }

    var aiCutoutBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRunningAiCutout by remember { mutableStateOf(false) }
    var aiCutoutError by remember { mutableStateOf<String?>(null) }

    var cutoutPreview by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessingPreview by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "img_crop_rotation"
    )

    // Live local cutout preview when Remove BG is toggled without Gemini AI cutout
    LaunchedEffect(sourceRef, removeBg, bgSensitivity, aiCutoutBitmap) {
        if (aiCutoutBitmap != null) {
            cutoutPreview = aiCutoutBitmap
            isProcessingPreview = false
            return@LaunchedEffect
        }
        if (!removeBg) {
            cutoutPreview = null
            isProcessingPreview = false
            return@LaunchedEffect
        }
        isProcessingPreview = true
        delay(140)
        val result = withContext(Dispatchers.IO) {
            try {
                val loaded = ImageStorageHelper.loadBitmap(context, sourceRef, maxSide = 960) ?: return@withContext null
                val out = ImageStorageHelper.removeBackgroundBitmap(loaded, bgSensitivity)
                if (out != loaded) loaded.recycle()
                out
            } catch (_: OutOfMemoryError) {
                null
            } catch (_: Exception) {
                null
            }
        }
        cutoutPreview = result
        isProcessingPreview = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF141418),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .systemBarsPadding()
                .heightIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Image, Cutout & Stickers",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Rotate ${(((rotationDeg % 360f) + 360f) % 360f).toInt()}° • Sticker: ${STICKER_SHAPES.firstOrNull { it.first == stickerShape }?.second ?: "Original"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarYellow
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close image editor", tint = Color(0xFFB5B5C0))
                    }
                }

                // Scrollable Body (never chops off on small screens!)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Preview Box with checkerboard backdrop when cutout/sticker is active
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (removeBg || stickerShape != "none") {
                            CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
                        }
                        val imgMod = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(if (stickerShape != "none") 10.dp else 0.dp)
                            .graphicsLayer {
                                scaleX = imageScale
                                scaleY = imageScale
                                rotationZ = animatedRotation
                                rotationX = tiltX
                                rotationY = tiltY
                                alpha = opacity
                                cameraDistance = 12f * density
                            }
                        val previewBitmap = cutoutPreview?.takeIf { !it.isRecycled }
                        if ((removeBg || aiCutoutBitmap != null) && previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Cutout preview",
                                contentScale = ContentScale.Fit,
                                modifier = imgMod
                            )
                        } else {
                            val drawableRes = ImageStorageHelper.resolveDrawableRes(sourceRef)
                            if (drawableRes != null) {
                                Image(
                                    painter = painterResource(drawableRes),
                                    contentDescription = "Crop preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = imgMod
                                )
                            } else {
                                AsyncImage(
                                    model = File(sourceRef),
                                    contentDescription = "Crop preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = imgMod
                                )
                            }
                        }
                        if (isProcessingPreview || isRunningAiCutout) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.56f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(color = SolarYellow, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                                    Text(
                                        text = if (isRunningAiCutout) "Gemini AI isolating subject…" else "Processing cutout…",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((rightFrac - leftFrac).coerceIn(0.2f, 1f))
                                .height((200f * (bottomFrac - topFrac).coerceIn(0.2f, 1f)).dp)
                                .border(2.dp, SolarYellow.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                        )
                    }

                    // Crop Presets (horizontally scrollable so chips NEVER clip!)
                    Text("Crop Frame", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Full", "Top", "Center", "Square").forEach { p ->
                            FilterChip(
                                selected = preset == p,
                                onClick = {
                                    haptics.tick()
                                    preset = p
                                    when (p) {
                                        "Full" -> { leftFrac = 0f; topFrac = 0f; rightFrac = 1f; bottomFrac = 1f }
                                        "Top" -> { leftFrac = 0f; topFrac = 0f; rightFrac = 1f; bottomFrac = 0.55f }
                                        "Center" -> { leftFrac = 0.1f; topFrac = 0.2f; rightFrac = 0.9f; bottomFrac = 0.8f }
                                        "Square" -> { leftFrac = 0.1f; topFrac = 0.1f; rightFrac = 0.9f; bottomFrac = 0.9f }
                                    }
                                },
                                label = { Text(p) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarYellow,
                                    selectedLabelColor = Color(0xFF141416),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    // Gemini AI Smart Cutout Card + Local Sensitivity fallback
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (removeBg || aiCutoutBitmap != null) Color(0xFF28261A) else Color(0xFF1F1F26),
                        border = BorderStroke(
                            1.dp,
                            if (removeBg || aiCutoutBitmap != null) SolarYellow.copy(alpha = 0.6f) else Color(0x22FFFFFF)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("Remove Background", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        Text("Local fast cutout or Gemini AI isolate", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB0B0BA))
                                    }
                                }
                                Switch(
                                    checked = removeBg,
                                    onCheckedChange = {
                                        haptics.tap()
                                        removeBg = it
                                        if (!it) aiCutoutBitmap = null
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF141414), checkedTrackColor = SolarYellow),
                                    modifier = Modifier.testTag("crop_remove_bg_switch")
                                )
                            }

                            Button(
                                onClick = {
                                    if (isRunningAiCutout) return@Button
                                    haptics.tap()
                                    aiCutoutError = null
                                    isRunningAiCutout = true
                                    scope.launch {
                                        val loaded = withContext(Dispatchers.IO) {
                                            ImageStorageHelper.loadBitmap(context, sourceRef, maxSide = 1024)
                                        }
                                        if (loaded == null) {
                                            aiCutoutError = "Could not decode image."
                                            isRunningAiCutout = false
                                            return@launch
                                        }
                                        aiRepo.generateGeminiCutout(loaded)
                                            .onSuccess { rawOut ->
                                                val transparent = withContext(Dispatchers.IO) {
                                                    ImageStorageHelper.removeBackgroundBitmap(rawOut, 0.16f)
                                                }
                                                aiCutoutBitmap = transparent
                                                removeBg = true
                                                haptics.success()
                                            }
                                            .onFailure { err ->
                                                aiCutoutError = err.localizedMessage ?: "Gemini AI cutout failed."
                                            }
                                        isRunningAiCutout = false
                                    }
                                },
                                enabled = !isRunningAiCutout,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow.copy(alpha = 0.22f), contentColor = SolarYellow),
                                border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("crop_gemini_cutout_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRunningAiCutout) "Isolating with Nano Banana…" else "Nano Banana AI Cutout (Best Quality)", fontWeight = FontWeight.SemiBold)
                            }

                            val errText = aiCutoutError
                            if (!errText.isNullOrBlank()) {
                                Text(errText, color = CoralTerracotta, style = MaterialTheme.typography.labelSmall)
                            }

                            AnimatedVisibility(visible = removeBg && aiCutoutBitmap == null) {
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Cutoff Sensitivity", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                                        Text("${(bgSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                                    }
                                    Slider(
                                        value = bgSensitivity,
                                        onValueChange = { bgSensitivity = it },
                                        valueRange = 0.08f..0.60f,
                                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow)
                                    )
                                }
                            }
                        }
                    }

                    // Sticker Options (Die-Cut outline, Shape masks, Soft shadow)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1F1F26),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Sticker Style", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                STICKER_SHAPES.forEach { (key, label) ->
                                    FilterChip(
                                        selected = stickerShape == key,
                                        onClick = {
                                            haptics.tick()
                                            stickerShape = key
                                        },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color.White,
                                            selectedLabelColor = Color(0xFF141416),
                                            labelColor = Color.White
                                        )
                                    )
                                }
                            }
                            if (stickerShape != "none") {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("White Border Thickness", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                                    Text("${stickerOutlinePx.toInt()} px", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                                }
                                Slider(
                                    value = stickerOutlinePx,
                                    onValueChange = { stickerOutlinePx = it },
                                    valueRange = 0f..36f,
                                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Soft Sticker Shadow", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    Switch(checked = stickerShadow, onCheckedChange = { stickerShadow = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Subtle Peeled-Edge Look", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    Switch(checked = stickerPeeled, onCheckedChange = { stickerPeeled = it })
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Opacity", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                                Text("${(opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                            }
                            Slider(
                                value = opacity,
                                onValueChange = { opacity = it },
                                valueRange = 0.2f..1f,
                                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow)
                            )
                        }
                    }

                    // Rotate Left / Right / Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { haptics.tap(); rotationDeg -= 90f },
                            shape = CircleShape,
                            color = Color(0xFF26262E),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("crop_rotate_left")
                        ) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left", tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("-90°", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            onClick = { haptics.tap(); rotationDeg += 90f },
                            shape = CircleShape,
                            color = Color(0xFF26262E),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("crop_rotate_right")
                        ) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right", tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("+90°", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        AnimatedIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Reset edits",
                            tint = Color(0xFFB0B0BA),
                            animStyle = IconAnimStyle.ROTATE,
                            onClick = {
                                haptics.tap()
                                leftFrac = 0f; topFrac = 0f; rightFrac = 1f; bottomFrac = 1f
                                rotationDeg = 0f
                                imageScale = 1f
                                tiltX = 0f
                                tiltY = 0f
                                opacity = 1f
                                preset = "Full"
                                removeBg = false
                                stickerShape = "none"
                                stickerPeeled = false
                                aiCutoutBitmap = null
                                aiCutoutError = null
                            },
                            modifier = Modifier.clip(CircleShape).background(Color(0xFF26262E))
                        )
                    }

                    // Free-angle rotation, zoom, and perspective tilt controls
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Free Angle", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                        Text("${rotationDeg.toInt()}°", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                    }
                    Slider(
                        value = rotationDeg,
                        onValueChange = { rotationDeg = it },
                        valueRange = -180f..180f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Zoom / Size", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                        Text("${String.format(java.util.Locale.US, "%.2fx", imageScale)}", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                    }
                    Slider(
                        value = imageScale,
                        onValueChange = { imageScale = it },
                        valueRange = 0.5f..2.6f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tilt X (${tiltX.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                            Slider(value = tiltX, onValueChange = { tiltX = it }, valueRange = -32f..32f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tilt Y (${tiltY.toInt()}°)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA0A0AA))
                            Slider(value = tiltY, onValueChange = { tiltY = it }, valueRange = -32f..32f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow))
                        }
                    }

                    Text("Vertical Trim", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Slider(value = topFrac, onValueChange = { topFrac = it.coerceAtMost(bottomFrac - 0.15f) }, valueRange = 0f..0.8f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow), modifier = Modifier.weight(1f))
                        Slider(value = bottomFrac, onValueChange = { bottomFrac = it.coerceAtLeast(topFrac + 0.15f) }, valueRange = 0.2f..1f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow), modifier = Modifier.weight(1f))
                    }

                    Text("Horizontal Trim", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Slider(value = leftFrac, onValueChange = { leftFrac = it.coerceAtMost(rightFrac - 0.15f) }, valueRange = 0f..0.8f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow), modifier = Modifier.weight(1f))
                        Slider(value = rightFrac, onValueChange = { rightFrac = it.coerceAtLeast(leftFrac + 0.15f) }, valueRange = 0.2f..1f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow), modifier = Modifier.weight(1f))
                    }
                }

                // Pinned Footer Action Bar (never chopped off!)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1A1A20))
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    IosPillButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        containerColor = Color(0xFF2B2B31),
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IosPillButton(
                        text = if (isSaving) "Saving…" else if (stickerShape != "none") "Save Sticker" else if (removeBg) "Save Cutout" else "Apply",
                        onClick = {
                            isSaving = true
                            scope.launch {
                                val normRot = ((rotationDeg % 360f) + 360f) % 360f
                                val savedPath = withContext(Dispatchers.IO) {
                                    val basePath = if (aiCutoutBitmap != null) {
                                        saveBitmapToCache(context, aiCutoutBitmap!!)
                                    } else {
                                        ImageStorageHelper.saveCroppedBitmap(
                                            context = context,
                                            sourceRef = sourceRef,
                                            leftFrac = leftFrac,
                                            topFrac = topFrac,
                                            rightFrac = rightFrac,
                                            bottomFrac = bottomFrac,
                                            rotationDegrees = 0f,
                                            removeBg = removeBg,
                                            bgSensitivity = bgSensitivity
                                        )
                                    }
                                    if (basePath != null && stickerShape != "none") {
                                        val bmp = ImageStorageHelper.loadBitmap(context, basePath, maxSide = 1024)
                                        if (bmp != null) {
                                            val styled = applyStickerStyle(bmp, stickerShape, stickerOutlinePx, stickerShadow)
                                            saveBitmapToCache(context, styled) ?: basePath
                                        } else basePath
                                    } else basePath
                                }
                                isSaving = false
                                haptics.success()
                                val finalRef = savedPath ?: sourceRef
                                val metaCb = onCroppedWithMeta
                                if (metaCb != null) {
                                    metaCb(
                                        finalRef,
                                        imageScale,
                                        rotationDeg,
                                        tiltX,
                                        tiltY,
                                        opacity,
                                        if (stickerShape != "none") stickerOutlinePx else 0f,
                                        stickerPeeled,
                                        stickerShape != "none" || removeBg
                                    )
                                } else {
                                    onCropped(finalRef)
                                }
                            }
                        },
                        enabled = !isSaving && !isRunningAiCutout,
                        containerColor = SolarYellow,
                        contentColor = Color(0xFF141414),
                        modifier = Modifier.weight(1f),
                        testTag = "crop_apply_button"
                    )
                }
            }
        }
    }
}

private fun saveBitmapToCache(context: android.content.Context, bmp: Bitmap): String? = runCatching {
    val dir = File(context.filesDir, "note_images").apply { mkdirs() }
    val outFile = File(dir, "sticker_${UUID.randomUUID()}.png")
    FileOutputStream(outFile).use { fos ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    outFile.absolutePath
}.getOrNull()

private fun applyStickerStyle(src: Bitmap, shape: String, outlinePx: Float, addShadow: Boolean): Bitmap {
    val pad = (outlinePx * 1.4f + if (addShadow) 16f else 6f).toInt().coerceAtLeast(16)
    val outW = src.width + pad * 2
    val outH = src.height + pad * 2
    val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(result)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    val maskPath = when (shape) {
        "circle" -> AndroidPath().apply {
            val r = minOf(src.width, src.height) / 2f
            addCircle(outW / 2f, outH / 2f, r, AndroidPath.Direction.CW)
        }
        "rounded" -> AndroidPath().apply {
            val rect = RectF(pad.toFloat(), pad.toFloat(), (pad + src.width).toFloat(), (pad + src.height).toFloat())
            addRoundRect(rect, minOf(src.width, src.height) * 0.16f, minOf(src.width, src.height) * 0.16f, AndroidPath.Direction.CW)
        }
        "heart" -> AndroidPath().apply {
            val cx = outW / 2f
            val w = src.width.toFloat()
            val h = src.height.toFloat()
            val top = pad + h * 0.18f
            moveTo(cx, pad + h * 0.92f)
            cubicTo(cx - w * 0.56f, pad + h * 0.58f, cx - w * 0.52f, top - h * 0.16f, cx, top + h * 0.12f)
            cubicTo(cx + w * 0.52f, top - h * 0.16f, cx + w * 0.56f, pad + h * 0.58f, cx, pad + h * 0.92f)
            close()
        }
        "star" -> AndroidPath().apply {
            val cx = outW / 2f
            val cy = outH / 2f
            val outer = minOf(src.width, src.height) * 0.49f
            val inner = outer * 0.46f
            for (i in 0 until 10) {
                val ang = Math.toRadians((i * 36 - 90).toDouble())
                val rr = if (i % 2 == 0) outer else inner
                val px = cx + (kotlin.math.cos(ang) * rr).toFloat()
                val py = cy + (kotlin.math.sin(ang) * rr).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        else -> null
    }

    if (maskPath != null) {
        if (outlinePx > 0f) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL_AND_STROKE
                strokeWidth = outlinePx * 1.8f
                strokeJoin = Paint.Join.ROUND
                if (addShadow) setShadowLayer(12f, 0f, 6f, android.graphics.Color.argb(110, 0, 0, 0))
            }
            canvas.drawPath(maskPath, borderPaint)
        }
        val layer = canvas.saveLayer(0f, 0f, outW.toFloat(), outH.toFloat(), null)
        canvas.drawPath(maskPath, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, pad.toFloat(), pad.toFloat(), paint)
        paint.xfermode = null
        canvas.restoreToCount(layer)
    } else {
        // Die-cut white silhouette border around alpha cutout
        if (outlinePx > 0f) {
            val alphaMask = src.extractAlpha()
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                if (addShadow) setShadowLayer(10f, 0f, 5f, android.graphics.Color.argb(110, 0, 0, 0))
            }
            val steps = 12
            for (i in 0 until steps) {
                val ang = (2.0 * Math.PI * i) / steps
                val dx = (kotlin.math.cos(ang) * outlinePx).toFloat()
                val dy = (kotlin.math.sin(ang) * outlinePx).toFloat()
                canvas.drawBitmap(alphaMask, pad + dx, pad + dy, whitePaint)
            }
            alphaMask.recycle()
        }
        canvas.drawBitmap(src, pad.toFloat(), pad.toFloat(), paint)
    }
    return result
}

@Composable
private fun CheckerboardBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = 12.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        val light = Color(0xFF3E3E46)
        val dark = Color(0xFF26262C)
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
    }
}
