package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteDocument
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.delay

fun generateSuperShareCode(length: Int = 8): String {
    val pool = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*?"
    return buildString {
        repeat(length.coerceIn(4, 10)) {
            append(pool.random())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperShareSheet(
    notes: List<NoteDocument>,
    folders: List<NoteDocument>,
    isSignedIn: Boolean,
    initialModeSend: Boolean = true,
    onSendSuperShare: (code: String, kind: String, title: String, noteIds: List<String>, onResult: (Result<String>) -> Unit) -> Unit,
    onReceiveSuperShare: (code: String, onResult: (Result<String>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var tab by remember { mutableIntStateOf(if (initialModeSend) 0 else 1) } // 0 = Send, 1 = Receive
    var shareCode by remember { mutableStateOf(generateSuperShareCode(8)) }
    var receiveCode by remember { mutableStateOf("") }
    var selectedItemId by remember { mutableStateOf(notes.firstOrNull()?.id.orEmpty()) }
    var selectedIsFolder by remember { mutableStateOf(false) }

    // Transfer animation state: idle, transferring, done, error
    var transferState by remember { mutableStateOf("idle") }
    var transferStatusText by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1800)
            copiedFeedback = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF111118),
        contentColor = WarmCream,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = SkyBlue.copy(alpha = 0.2f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.WifiTethering, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column {
                        Text(
                            "Super Share",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = WarmCream
                        )
                        Text(
                            "AirDrop-style note & folder transfer with 10-char codes",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9E9EAC)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("super_share_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Super Share", tint = Color(0xFFB4B4C2))
                }
            }

            // Send / Receive segmented switch
            Surface(
                shape = CircleShape,
                color = Color(0xFF1C1C26),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Send", "Receive").forEachIndexed { idx, label ->
                        val active = tab == idx
                        Surface(
                            shape = CircleShape,
                            color = if (active) WarmCream else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    tab = idx
                                    transferState = "idle"
                                    transferStatusText = ""
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    color = if (active) Color(0xFF141416) else Color(0xFFC5C5D2),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            if (transferState == "transferring" || transferState == "done") {
                SuperSharePulseStage(
                    isComplete = transferState == "done",
                    title = if (transferState == "done") {
                        if (tab == 0) "Ready to Receive!" else "Received!"
                    } else {
                        if (tab == 0) "Beaming..." else "Receiving..."
                    },
                    subtitle = transferStatusText,
                    code = if (tab == 0) shareCode else receiveCode
                )
                if (transferState == "done") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        if (tab == 0) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(shareCode))
                                    copiedFeedback = true
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmCream)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (copiedFeedback) "Copied!" else "Copy Code")
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416))
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (!isSignedIn) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF231E18),
                    border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Sign in with Google to send and claim Super Share codes across devices in real time.",
                        color = WarmCream,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (tab == 0) {
                // --- SEND MODE ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = shareCode,
                        onValueChange = { shareCode = it.take(10) },
                        label = { Text("Code (max 10 chars, letters/nums/symbols)") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        modifier = Modifier.weight(1f).testTag("super_share_code_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SolarYellow,
                            unfocusedTextColor = WarmCream,
                            focusedBorderColor = SolarYellow,
                            unfocusedBorderColor = Color(0x33FFFFFF)
                        )
                    )
                    IconButton(
                        onClick = { shareCode = generateSuperShareCode(8) },
                        modifier = Modifier.size(48.dp).testTag("super_share_random_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Generate code", tint = SolarYellow)
                    }
                }

                Text(
                    "Choose a note or folder to beam",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFB4B4C2)
                )

                val allItems = remember(notes, folders) {
                    folders.map { it to true } + notes.filter { it.noteType != "collection" && !it.isTrashed() }.map { it to false }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allItems, key = { it.first.id }) { (item, isFolder) ->
                        val isSelected = selectedItemId == item.id && selectedIsFolder == isFolder
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) Color(0xFF25322C) else Color(0xFF1A1A23),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) SageGreen else Color(0x18FFFFFF)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedItemId = item.id
                                    selectedIsFolder = isFolder
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFolder) Icons.Rounded.Folder else Icons.Rounded.Note,
                                    contentDescription = null,
                                    tint = if (isFolder) SolarYellow else SkyBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title.ifBlank { if (isFolder) "Untitled Folder" else "Untitled Note" },
                                        color = WarmCream,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        if (isFolder) "Folder" else "${item.blocks.size} blocks • ${item.checklistItems.size} tasks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF8E8EA0)
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SageGreen, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }

                if (transferState == "error" && transferStatusText.isNotBlank()) {
                    Text(transferStatusText, color = Color(0xFFFFA79E), style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val chosen = allItems.firstOrNull { it.first.id == selectedItemId && it.second == selectedIsFolder }
                        if (chosen == null) {
                            transferState = "error"
                            transferStatusText = "Select a note or folder to send."
                            return@Button
                        }
                        if (shareCode.trim().length < 3) {
                            transferState = "error"
                            transferStatusText = "Code must be 3–10 characters."
                            return@Button
                        }
                        transferState = "transferring"
                        transferStatusText = "Sharing '${chosen.first.title.ifBlank { "Item" }}'..."
                        val kind = if (chosen.second) "folder" else "note"
                        onSendSuperShare(shareCode.trim(), kind, chosen.first.title, listOf(chosen.first.id)) { res ->
                            res.onSuccess { code ->
                                transferState = "done"
                                transferStatusText = "Ask your friend to enter '$code' in Super Share → Receive."
                            }.onFailure { err ->
                                transferState = "error"
                                transferStatusText = err.message ?: "Super Share failed."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("super_share_send_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue, contentColor = Color(0xFF141416))
                ) {
                    Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Beam with Super Share", fontWeight = FontWeight.Bold)
                }
            } else {
                // --- RECEIVE MODE ---
                OutlinedTextField(
                    value = receiveCode,
                    onValueChange = { receiveCode = it.take(10) },
                    label = { Text("Enter sender's code (up to 10 chars)") },
                    placeholder = { Text("e.g. A7#kP2!z") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("super_share_receive_input"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SageGreen,
                        unfocusedTextColor = WarmCream,
                        focusedBorderColor = SageGreen,
                        unfocusedBorderColor = Color(0x33FFFFFF)
                    )
                )
                Text(
                    "Supports uppercase, lowercase, numbers, and symbols.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9E9EAC)
                )

                if (transferState == "error" && transferStatusText.isNotBlank()) {
                    Text(transferStatusText, color = Color(0xFFFFA79E), style = MaterialTheme.typography.bodySmall)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val code = receiveCode.trim()
                        if (code.length < 3) {
                            transferState = "error"
                            transferStatusText = "Enter a 3–10 character Super Share code."
                            return@Button
                        }
                        transferState = "transferring"
                        transferStatusText = "Connecting to Super Share beam..."
                        onReceiveSuperShare(code) { res ->
                            res.onSuccess { msg ->
                                transferState = "done"
                                transferStatusText = msg
                            }.onFailure { err ->
                                transferState = "error"
                                transferStatusText = err.message ?: "Couldn't find that code."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("super_share_receive_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416))
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Receive Item", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SuperSharePulseStage(
    isComplete: Boolean,
    title: String,
    subtitle: String,
    code: String
) {
    val inf = rememberInfiniteTransition(label = "super_share_wave")
    val wave1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "w1"
    )
    val wave2 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, delayMillis = 500, easing = LinearEasing), RepeatMode.Restart),
        label = "w2"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "p"
    )
    val accent = if (isComplete) SageGreen else SkyBlue

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(176.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(176.dp)) {
                val maxR = size.minDimension * 0.48f
                val waves = if (isComplete) listOf(0.82f) else listOf(wave1, wave2)
                waves.forEach { progress ->
                    val radius = (0.28f + progress * 0.72f) * maxR
                    val alpha = if (isComplete) 0.45f else (1f - progress).coerceIn(0f, 1f) * 0.75f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = alpha * 0.4f), Color.Transparent)
                        ),
                        radius = radius
                    )
                    drawCircle(
                        color = accent.copy(alpha = alpha),
                        radius = radius,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.2f),
                border = BorderStroke(2.dp, accent),
                modifier = Modifier.size((76 * if (isComplete) 1f else pulse).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isComplete) Icons.Rounded.CheckCircle else Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
        Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = WarmCream)
        if (code.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1F222C),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
            ) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFC5C5D2)
        )
    }
}
