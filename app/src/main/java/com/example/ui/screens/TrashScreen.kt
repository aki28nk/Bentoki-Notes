package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NoteDocument
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.IconAnimStyle
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.util.LocalHaptics
import com.example.util.UiSoundPlayer

@Composable
fun TrashScreen(
    trashedNotes: List<NoteDocument>,
    onRestoreNote: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val cs = MaterialTheme.colorScheme
    var confirmEmpty by remember { mutableStateOf(false) }

    BackHandler {
        haptics.tap()
        onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircleIconActionButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        containerColor = cs.surfaceContainerHigh,
                        iconColor = cs.onSurface,
                        borderColor = cs.outline.copy(alpha = 0.25f),
                        visualSize = 42.dp,
                        iconSize = 20.dp,
                        useGlass = false,
                        iconAnimStyle = IconAnimStyle.BOUNCE,
                        testTag = "trash_back_button"
                    )
                    Column {
                        Text("Trash", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                        Text(
                            text = if (trashedNotes.isEmpty()) "No deleted files" else "${trashedNotes.size} deleted item${if (trashedNotes.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                if (trashedNotes.isNotEmpty()) {
                    Button(
                        onClick = {
                            haptics.tap()
                            confirmEmpty = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralTerracotta.copy(alpha = 0.18f),
                            contentColor = CoralTerracotta
                        ),
                        modifier = Modifier.height(48.dp).testTag("trash_empty_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Empty", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (trashedNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Empty trash",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Text(
                            text = "Trash is Empty",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onBackground
                        )
                        Text(
                            text = "Deleted notes and folders stay here so you can restore them anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trashedNotes, key = { it.id }) { note ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainer,
                            border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val isCollection = note.noteType == "collection"
                                    val previewText = note.blocks
                                        .firstOrNull { it.text.isNotBlank() || it.transcript.isNotBlank() }
                                        ?.let { it.text.ifBlank { it.transcript } }
                                        ?: note.checklistItems.firstOrNull { it.text.isNotBlank() }?.text
                                        ?: note.aiSummary
                                        ?: ""
                                    Text(
                                        text = note.title.ifBlank { if (isCollection) "Untitled Folder" else "Untitled Note" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitle = buildString {
                                        append(if (isCollection) "Folder" else note.noteType.replaceFirstChar { it.uppercase() })
                                        if (previewText.isNotBlank()) {
                                            append(" • ")
                                            append(previewText.replace("\n", " ").take(48))
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                AnimatedIconButton(
                                    icon = Icons.Rounded.RestoreFromTrash,
                                    contentDescription = "Restore note",
                                    tint = SageGreen,
                                    animStyle = IconAnimStyle.BOUNCE,
                                    onClick = {
                                        haptics.success()
                                        onRestoreNote(note.id)
                                    },
                                    modifier = Modifier.testTag("trash_restore_${note.id}")
                                )

                                AnimatedIconButton(
                                    icon = Icons.Rounded.DeleteForever,
                                    contentDescription = "Delete permanently",
                                    tint = CoralTerracotta,
                                    animStyle = IconAnimStyle.SHAKE,
                                    onClick = {
                                        haptics.tap()
                                        UiSoundPlayer.playTrashCrumple(context)
                                        onDeleteForever(note.id)
                                    },
                                    modifier = Modifier.testTag("trash_delete_forever_${note.id}")
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Empty Trash?") },
            text = {
                Text("Permanently delete all ${trashedNotes.size} item${if (trashedNotes.size == 1) "" else "s"}? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmEmpty = false
                        haptics.tap()
                        UiSoundPlayer.playTrashCrumple(context)
                        onEmptyTrash(trashedNotes.map { it.id })
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralTerracotta, contentColor = Color.White)
                ) {
                    Text("Empty Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmpty = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
