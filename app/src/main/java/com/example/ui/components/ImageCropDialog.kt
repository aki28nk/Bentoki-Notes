package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.launch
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
    var isSaving by remember { mutableStateOf(false) }

    val animatedRotation by animateFloatAsState(
        targetValue = rotationDeg,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "img_crop_rotation"
    )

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
                    Text("Crop & Rotate", style = MaterialTheme.typography.titleLarge, color = Color.White)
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

                // Live rotated & crop-framed preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val drawableRes = ImageStorageHelper.resolveDrawableRes(sourceRef)
                    val imgMod = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .graphicsLayer { rotationZ = animatedRotation }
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
                    // Visual crop rectangle overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((rightFrac - leftFrac).coerceIn(0.2f, 1f))
                            .height((210f * (bottomFrac - topFrac).coerceIn(0.2f, 1f)).dp)
                            .border(2.dp, SolarYellow, RoundedCornerShape(8.dp))
                    )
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
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF26262E))
                    )
                }

                // Vertical & Horizontal trim sliders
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
                        text = if (isSaving) "Saving…" else "Apply",
                        onClick = {
                            val normRot = ((rotationDeg % 360f) + 360f) % 360f
                            val isNoOp = leftFrac <= 0.01f && topFrac <= 0.01f &&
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
                                    rotationDegrees = normRot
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
