package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.auth.GoogleSignInButton
import com.example.data.AppPreferences
import com.example.data.NoteDocument
import com.example.data.UserProfile
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    profile: UserProfile?,
    preferences: AppPreferences,
    trashedNotes: List<NoteDocument>,
    isGuest: Boolean = false,
    onAuthSuccess: () -> Unit = {},
    onSaveProfile: (displayName: String, username: String, bio: String, photoUrl: String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var username by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio ?: "") }
    var photoUrl by remember(profile?.photoUrl) { mutableStateOf(profile?.photoUrl ?: "") }
    var updateStatus by remember { mutableStateOf("Version ${BuildConfig.VERSION_NAME} • Up to date") }
    var guestAuthError by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ImageStorageHelper.importImageFromUri(context, uri, prefix = "avatar")
                if (saved != null) {
                    photoUrl = saved
                    haptics.success()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Settings & Profile", style = MaterialTheme.typography.headlineMedium, color = Color.White)

            if (isGuest) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SolarYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Guest Mode • Local Only",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarYellow
                        )
                        Text(
                            text = "Your notes live only in this session. Sign in with Google to sync across devices and share with collaborators.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmCream.copy(alpha = 0.85f)
                        )
                        if (guestAuthError != null) {
                            Text(
                                text = guestAuthError!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralTerracotta
                            )
                        }
                        GoogleSignInButton(
                            onAuthSuccess = {
                                guestAuthError = null
                                onAuthSuccess()
                            },
                            onAuthError = { guestAuthError = it }
                        )
                    }
                }
            }

            // Profile Card with Gallery Photo Picker
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            AvatarCircle(photoRef = photoUrl, displayName = displayName.ifBlank { "Bentoki" }, size = 64.dp)
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(SolarYellow)
                                    .align(Alignment.BottomEnd),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "Pick avatar", tint = Color.Black, modifier = Modifier.size(14.dp))
                            }
                        }
                        Column {
                            Text(displayName.ifBlank { "Set up profile" }, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text("@${username.ifBlank { "handle" }}", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelMedium)
                            Text("Tap avatar to pick from gallery", color = SolarYellow, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().replace(" ", "_") },
                        label = { Text("Public @username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Button(
                        onClick = {
                            haptics.success()
                            onSaveProfile(displayName, username, bio, photoUrl)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_save_profile"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141414))
                    ) { Text("Save Profile") }
                }
            }

            // Theme & Haptics toggles
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = SolarYellow)
                            Column {
                                Text("Dark Obsidian Theme", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text("Turn off for warm light mode", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(
                            checked = preferences.darkTheme,
                            onCheckedChange = {
                                haptics.toggle()
                                onToggleDarkTheme(it)
                            },
                            modifier = Modifier.testTag("settings_theme_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = SageGreen)
                            Column {
                                Text("Haptic Feedback", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text("Tactile pulse on taps & gestures", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(
                            checked = preferences.hapticsEnabled,
                            onCheckedChange = {
                                onToggleHaptics(it)
                            },
                            modifier = Modifier.testTag("settings_haptics_switch")
                        )
                    }
                }
            }

            // Auto-draft status & Updates
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = WarmCream)
                            Column {
                                Text("App Updates", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text(updateStatus, color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Button(
                            onClick = {
                                haptics.tap()
                                updateStatus = "You're on the latest Bentoki Notes build (${BuildConfig.VERSION_NAME})"
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D2D36), contentColor = WarmCream)
                        ) { Text("Check") }
                    }
                    if (preferences.draftNoteJson.isNotBlank()) {
                        Text(
                            "Last auto-draft saved: ${preferences.draftNoteJson}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarYellow
                        )
                    }
                }
            }

            // Trash / Soft-deleted Notes
            if (trashedNotes.isNotEmpty()) {
                Text("Recently Deleted (${trashedNotes.size})", style = MaterialTheme.typography.labelLarge, color = CoralTerracotta)
                trashedNotes.forEach { n ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1D1D24))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(n.title.ifBlank { "Untitled" }, color = Color.White, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRestoreNote(n.id) }) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = SageGreen)
                        }
                        IconButton(onClick = { onDeleteForever(n.id) }) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete forever", tint = CoralTerracotta)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptics.tap()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_sign_out"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = CoralTerracotta.copy(alpha = 0.2f), contentColor = CoralTerracotta)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGuest) "Exit Guest Mode" else "Sign Out")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
