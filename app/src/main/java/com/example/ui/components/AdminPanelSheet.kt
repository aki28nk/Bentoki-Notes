package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AdminConfig
import com.example.data.AdminMember
import com.example.data.NoteDocument
import com.example.data.WhatsNewAnnouncement
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import java.security.SecureRandom

private fun generateStrongCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val rng = SecureRandom()
    val raw = (1..8).map { alphabet[rng.nextInt(alphabet.length)] }.joinToString("")
    return "BNK-${raw.take(4)}-${raw.drop(4)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelSheet(
    isPrimaryOwner: Boolean,
    currentUserId: String,
    adminConfig: AdminConfig?,
    admins: List<AdminMember>,
    allNotes: List<NoteDocument>,
    publicUserCount: Int,
    whatsNew: WhatsNewAnnouncement?,
    onRefresh: () -> Unit,
    onSetOrRotateCode: (String, (Boolean, String) -> Unit) -> Unit,
    onDisableCode: ((Boolean, String) -> Unit) -> Unit,
    onRevokeAdmin: (String) -> Unit,
    onPublishWhatsNew: (version: String, title: String, message: String, (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var secretCodeDraft by remember { mutableStateOf("") }
    var lastIssuedCode by remember { mutableStateOf<String?>(null) }
    var codeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var annVersion by remember(whatsNew?.version) { mutableStateOf(whatsNew?.version ?: "v${BuildConfig.VERSION_NAME}") }
    var annTitle by remember(whatsNew?.title) { mutableStateOf(whatsNew?.title ?: "What's New in Bentoki Notes") }
    var annMessage by remember(whatsNew?.message) { mutableStateOf(whatsNew?.message ?: "") }
    var annFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(Unit) { onRefresh() }

    val activeNotes = allNotes.filter { !it.isTrashed() }
    val sharedCount = activeNotes.count { it.isSharedWithOthers() }
    val voiceCount = activeNotes.count { it.noteType == "voice" || it.blocks.any { b -> b.type == "voice" } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF121216),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = SolarYellow)
                    Column {
                        Text("Admin Center", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            if (isPrimaryOwner) "Primary Owner • Full Rights" else "Verified Admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = SageGreen
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close admin panel", tint = Color(0xFFB5B5BE))
                }
            }

            // Stats Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatCard("Notes", "${activeNotes.size}", WarmCream, Modifier.weight(1f))
                AdminStatCard("Shared", "$sharedCount", SolarYellow, Modifier.weight(1f))
                AdminStatCard("Voice", "$voiceCount", SageGreen, Modifier.weight(1f))
                AdminStatCard("Users", "$publicUserCount", CoralTerracotta, Modifier.weight(1f))
            }

            // Secret Code Manager (hashed with SHA-256 before writing to Firestore!)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF1B1B22),
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(18.dp))
                        Text("Shared Admin Secret Code", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Text(
                        text = if (adminConfig?.active == true) {
                            "Active code (${adminConfig.codeHint}). Anyone who enters this code in Settings gets admin rights."
                        } else {
                            "No active secret code yet. Create one below to share admin access safely."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9C9CA8)
                    )

                    if (lastIssuedCode != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SageGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val issuedCode = lastIssuedCode.orEmpty()
                                Column {
                                    Text("Copy & share now (stored hashed)", style = MaterialTheme.typography.labelSmall, color = SageGreen)
                                    Text(
                                        issuedCode,
                                        fontFamily = JetBrainsMono,
                                        color = WarmCream,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                IconButton(onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Admin Code", issuedCode))
                                    haptics.success()
                                    codeFeedback = true to "Code copied to clipboard"
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy secret code", tint = WarmCream)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = secretCodeDraft,
                        onValueChange = { secretCodeDraft = it },
                        label = { Text("New secret code (6+ chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_new_code_input"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SolarYellow,
                            unfocusedBorderColor = Color(0xFF34343D)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                secretCodeDraft = generateStrongCode()
                                haptics.tick()
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = WarmCream)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate", color = WarmCream)
                        }
                        Button(
                            onClick = {
                                val candidate = secretCodeDraft.trim()
                                onSetOrRotateCode(candidate) { ok, msg ->
                                    codeFeedback = ok to msg
                                    if (ok) {
                                        lastIssuedCode = candidate
                                        secretCodeDraft = ""
                                    }
                                }
                            },
                            enabled = secretCodeDraft.trim().length >= 6,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                            modifier = Modifier.weight(1f).testTag("admin_save_code_button")
                        ) {
                            Text("Activate Code", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (adminConfig?.active == true) {
                        OutlinedButton(
                            onClick = {
                                onDisableCode { ok, msg ->
                                    codeFeedback = ok to msg
                                    if (ok) lastIssuedCode = null
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Revoke / Disable Active Code", color = CoralTerracotta)
                        }
                    }
                    val cFeedback = codeFeedback
                    if (cFeedback != null) {
                        Text(
                            text = cFeedback.second,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cFeedback.first) SageGreen else CoralTerracotta
                        )
                    }
                }
            }

            // Live What's New Broadcast
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF1B1B22),
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = SageGreen, modifier = Modifier.size(18.dp))
                        Text("Push Update & What's New", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    OutlinedTextField(
                        value = annVersion,
                        onValueChange = { annVersion = it },
                        label = { Text("Version Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = annTitle,
                        onValueChange = { annTitle = it },
                        label = { Text("Announcement Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = annMessage,
                        onValueChange = { annMessage = it },
                        label = { Text("Release notes / highlights") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Button(
                        onClick = {
                            onPublishWhatsNew(annVersion, annTitle, annMessage) { ok, msg ->
                                annFeedback = ok to msg
                            }
                        },
                        enabled = annMessage.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Push Update to Phones (Settings)", fontWeight = FontWeight.SemiBold)
                    }
                    val aFeedback = annFeedback
                    if (aFeedback != null) {
                        Text(
                            text = aFeedback.second,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (aFeedback.first) SageGreen else CoralTerracotta
                        )
                    }
                }
            }

            // Granted Admins List
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF1B1B22),
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Admins (${admins.size + 1})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("• Primary Owner (permanent full rights)", style = MaterialTheme.typography.bodySmall, color = SolarYellow)
                    if (admins.isEmpty()) {
                        Text("No additional admins yet.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF9C9CA8))
                    } else {
                        admins.forEach { member ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.displayName.ifBlank { "Admin" }, color = WarmCream, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "@${member.username.ifBlank { member.userId.take(6) }} • ${member.grantedBy}",
                                        color = Color(0xFF9C9CA8),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (isPrimaryOwner || member.userId != currentUserId) {
                                    IconButton(onClick = { onRevokeAdmin(member.userId) }) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = "Revoke admin", tint = CoralTerracotta)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1B1B22),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9C9CA8))
        }
    }
}
