package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import coil.compose.AsyncImage
import com.example.ui.theme.SolarYellow
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ImageCropDialog(
    sourceRef: String,
    onCropped: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current

    var topFrac by remember { mutableFloatStateOf(0f) }
    var bottomFrac by remember { mutableFloatStateOf(1f) }
    var leftFrac by remember { mutableFloatStateOf(0f) }
    var rightFrac by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var preset by remember { mutableStateOf("Full") }
    var removeBg by remember { mutableStateOf(false) }
    var bgSensitivity by remember { mutableFloatStateOf(0.24f) }
    var cutoutPreview by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessingPreview by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "img_crop_rotation"
    )

    // Live cutout preview whenever Remove BG, sensitivity, or rotation changes
    LaunchedEffect(sourceRef, removeBg, bgSensitivity) {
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color(0xFF16161A),
            border = BorderStroke(1.dp, Color(0x28FFFFFF))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Crop & Cutout", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        text = "${(((rotationDeg % 360f) + 360f) % 360f).toInt()}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = SolarYellow
                    )
                }

                // Crop ratio presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            label = { Text(p) }
                        )
                    }
                }

                // Live rotated & crop-framed preview (checkerboard backdrop when BG removal is on)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (removeBg) {
                        CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
                    }
                    val imgMod = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .graphicsLayer { rotationZ = animatedRotation }
                    val previewBitmap = cutoutPreview?.takeIf { !it.isRecycled }
                    if (removeBg && previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Background removed preview",
                            contentScale = ContentScale.Fit,
                            modifier = imgMod
                        )
                    } else {
                        val drawableRes = ImageStorageHelper.resolveDrawableRes(sourceRef)
                        if (drawableRes != null) {
                            Image(
                                painter = painterResource(drawableRes),
                                contentDescription = "Crop and rotate preview",
                                contentScale = ContentScale.Fit,
                                modifier = imgMod
                            )
                        } else {
                            AsyncImage(
                                model = File(sourceRef),
                                contentDescription = "Crop and rotate preview",
                                contentScale = ContentScale.Fit,
                                modifier = imgMod
                            )
                        }
                    }
                    if (isProcessingPreview) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = SolarYellow,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((rightFrac - leftFrac).coerceIn(0.2f, 1f))
                            .height((220f * (bottomFrac - topFrac).coerceIn(0.2f, 1f)).dp)
                            .border(2.dp, SolarYellow, RoundedCornerShape(10.dp))
                    )
                }

                // Background Removal / Cutout toggle card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (removeBg) Color(0xFF28261A) else Color(0xFF222229),
                    border = BorderStroke(
                        1.dp,
                        if (removeBg) SolarYellow.copy(alpha = 0.6f) else Color(0x22FFFFFF)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = "Remove background",
                                    tint = SolarYellow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Remove Background",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Smart border cutout PNG with edge despill",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFB0B0BA)
                                    )
                                }
                            }
                            Switch(
                                checked = removeBg,
                                onCheckedChange = {
                                    haptics.tap()
                                    removeBg = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF141414),
                                    checkedTrackColor = SolarYellow
                                ),
                                modifier = Modifier.testTag("crop_remove_bg_switch")
                            )
                        }
                        AnimatedVisibility(visible = removeBg) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Cutoff Sensitivity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA0A0AA)
                                    )
                                    Text(
                                        text = "${(bgSensitivity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SolarYellow
                                    )
                                }
                                Slider(
                                    value = bgSensitivity,
                                    onValueChange = { bgSensitivity = it },
                                    valueRange = 0.08f..0.60f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = SolarYellow
                                    ),
                                    modifier = Modifier.testTag("crop_bg_sensitivity_slider")
                                )
                            }
                        }
                    }
                }

                // Rotate Left / Right / Reset buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            rotationDeg -= 90f
                        },
                        shape = CircleShape,
                        color = Color(0xFF26262E),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crop_rotate_left")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left", tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("-90°", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            rotationDeg += 90f
                        },
                        shape = CircleShape,
                        color = Color(0xFF26262E),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("crop_rotate_right")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right", tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+90°", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    AnimatedIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Reset crop and rotation",
                        tint = Color(0xFFB0B0BA),
                        animStyle = IconAnimStyle.ROTATE,
                        onClick = {
                            haptics.tap()
                            leftFrac = 0f; topFrac = 0f; rightFrac = 1f; bottomFrac = 1f
                            rotationDeg = 0f
                            preset = "Full"
                            removeBg = false
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF26262E))
                    )
                }

                Text("Vertical Trim", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = topFrac,
                        onValueChange = { topFrac = it.coerceAtMost(bottomFrac - 0.15f) },
                        valueRange = 0f..0.8f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow),
                        modifier = Modifier.weight(1f)
                    )
                    Slider(
                        value = bottomFrac,
                        onValueChange = { bottomFrac = it.coerceAtLeast(topFrac + 0.15f) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Horizontal Trim", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = leftFrac,
                        onValueChange = { leftFrac = it.coerceAtMost(rightFrac - 0.15f) },
                        valueRange = 0f..0.8f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow),
                        modifier = Modifier.weight(1f)
                    )
                    Slider(
                        value = rightFrac,
                        onValueChange = { rightFrac = it.coerceAtLeast(leftFrac + 0.15f) },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = SolarYellow),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    IosPillButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        containerColor = Color(0xFF2B2B31),
                        contentColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    IosPillButton(
                        text = if (isSaving) "Saving…" else if (removeBg) "Save Cutout" else "Apply",
                        onClick = {
                            val normRot = ((rotationDeg % 360f) + 360f) % 360f
                            val isNoOp = !removeBg && leftFrac <= 0.01f && topFrac <= 0.01f &&
                                rightFrac >= 0.99f && bottomFrac >= 0.99f &&
                                (normRot < 0.5f || normRot > 359.5f)
                            if (isNoOp) {
                                onCropped(sourceRef)
                                return@IosPillButton
                            }
                            isSaving = true
                            scope.launch {
                                val out = ImageStorageHelper.saveCroppedBitmap(
                                    context = context,
                                    sourceRef = sourceRef,
                                    leftFrac = leftFrac,
                                    topFrac = topFrac,
                                    rightFrac = rightFrac,
                                    bottomFrac = bottomFrac,
                                    rotationDegrees = normRot,
                                    removeBg = removeBg,
                                    bgSensitivity = bgSensitivity
                                )
                                isSaving = false
                                haptics.success()
                                onCropped(out ?: sourceRef)
                            }
                        },
                        enabled = !isSaving,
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
