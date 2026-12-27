package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

@Composable
fun LiveCameraDialog(
    onPhotoCaptured: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()

    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Opening camera…") }

    val systemCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingUri
        if (success && uri != null) {
            isImporting = true
            statusText = "Saving photo…"
            scope.launch {
                val saved = ImageStorageHelper.importImageFromUri(context, uri, prefix = "cam")
                isImporting = false
                if (saved != null) {
                    haptics.success()
                    onPhotoCaptured(saved)
                } else {
                    statusText = "Could not save captured photo. Try again."
                    Toast.makeText(context, "Could not save photo", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            statusText = "No photo taken. Tap Open Camera to try again."
        }
    }

    fun launchNativeCamera() {
        try {
            val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
            val file = File(dir, "photo_${UUID.randomUUID()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingUri = uri
            statusText = "Waiting for camera…"
            systemCameraLauncher.launch(uri)
        } catch (e: Exception) {
            statusText = "Camera unavailable: ${e.localizedMessage ?: "No camera app found"}"
            Toast.makeText(context, "Camera unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        launchNativeCamera()
    }

    Dialog(onDismissRequest = { if (!isImporting) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF141418),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF202028),
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isImporting) {
                            CircularProgressIndicator(
                                color = SolarYellow,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Camera",
                                tint = SolarYellow,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Camera Capture",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB5B2A8),
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { haptics.tap(); onDismiss() },
                        enabled = !isImporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("live_camera_close"),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmCream)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { haptics.tap(); launchNativeCamera() },
                        enabled = !isImporting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("live_camera_shutter"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarYellow,
                            contentColor = Color(0xFF121212)
                        )
                    ) {
                        Text("Open Camera", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
