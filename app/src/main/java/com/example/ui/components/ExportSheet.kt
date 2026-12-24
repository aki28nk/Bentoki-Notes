package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NoteDocument
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.ExportHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    note: NoteDocument,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var busyLabel by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Export Note", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(
                "Create a read-only flattened PDF or high-resolution paged images preserving your page color, images, and freehand sketches.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFA0A0AC)
            )

            Button(
                onClick = {
                    busyLabel = "pdf"
                    statusMessage = null
                    scope.launch {
                        ExportHelper.exportNoteAsPdf(context, note)
                            .onSuccess { file ->
                                haptics.success()
                                ExportHelper.shareFile(context, file, "application/pdf", note.title)
                                statusMessage = "PDF generated & ready to share!"
                            }
                            .onFailure { statusMessage = "PDF export failed: ${it.localizedMessage}" }
                        busyLabel = null
                    }
                },
                enabled = busyLabel == null,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_pdf_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = CoralTerracotta, contentColor = Color(0xFF141414))
            ) {
                if (busyLabel == "pdf") CircularProgressIndicator(color = Color(0xFF141414))
                else {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Uneditable PDF")
                }
            }

            Button(
                onClick = {
                    busyLabel = "images"
                    statusMessage = null
                    scope.launch {
                        ExportHelper.exportNoteAsPagedImages(context, note)
                            .onSuccess { files ->
                                haptics.success()
                                ExportHelper.shareMultipleImages(context, files, note.title)
                                statusMessage = "Exported ${files.size} PNG page(s)!"
                            }
                            .onFailure { statusMessage = "Image export failed: ${it.localizedMessage}" }
                        busyLabel = null
                    }
                },
                enabled = busyLabel == null,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("export_images_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141414))
            ) {
                if (busyLabel == "images") CircularProgressIndicator(color = Color(0xFF141414))
                else {
                    Icon(Icons.Rounded.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Paged Images (PNG)")
                }
            }

            val msg = statusMessage
            if (msg != null) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = WarmCream)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
