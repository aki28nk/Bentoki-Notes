package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.util.ImageStorageHelper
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
    var topFrac by remember { mutableFloatStateOf(0f) }
    var bottomFrac by remember { mutableFloatStateOf(1f) }
    var leftFrac by remember { mutableFloatStateOf(0f) }
    var rightFrac by remember { mutableFloatStateOf(1f) }
    var preset by remember { mutableStateOf("Full") }
    var isSaving by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF16161A),
            border = BorderStroke(1.dp, Color(0x33FFFFFF))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Crop Image", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Full", "Top", "Center", "Square").forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = {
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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val drawableRes = ImageStorageHelper.resolveDrawableRes(sourceRef)
                    if (drawableRes != null) {
                        Image(
                            painter = painterResource(drawableRes),
                            contentDescription = "Crop preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(220.dp)
                        )
                    } else {
                        AsyncImage(
                            model = File(sourceRef),
                            contentDescription = "Crop preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(220.dp)
                        )
                    }
                    // Visual crop rectangle hint
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((rightFrac - leftFrac).coerceIn(0.2f, 1f))
                            .height((220f * (bottomFrac - topFrac).coerceIn(0.2f, 1f)).dp)
                            .border(2.dp, Color(0xFFF8D856), RoundedCornerShape(8.dp))
                    )
                }

                Text("Vertical Trim", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA0A0AA))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = topFrac,
                        onValueChange = { topFrac = it.coerceAtMost(bottomFrac - 0.15f) },
                        valueRange = 0f..0.8f,
                        modifier = Modifier.weight(1f)
                    )
                    Slider(
                        value = bottomFrac,
                        onValueChange = { bottomFrac = it.coerceAtLeast(topFrac + 0.15f) },
                        valueRange = 0.2f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B2B31), contentColor = Color.White)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (leftFrac <= 0.01f && topFrac <= 0.01f && rightFrac >= 0.99f && bottomFrac >= 0.99f) {
                                onCropped(sourceRef)
                                return@Button
                            }
                            isSaving = true
                            scope.launch {
                                val out = ImageStorageHelper.saveCroppedBitmap(context, sourceRef, leftFrac, topFrac, rightFrac, bottomFrac)
                                isSaving = false
                                onCropped(out ?: sourceRef)
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF8D856), contentColor = Color(0xFF141414))
                    ) { Text(if (isSaving) "Saving…" else "Save Crop") }
                }
            }
        }
    }
}
