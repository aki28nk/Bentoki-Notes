package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.UserProfile
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.IosPillButton
import com.example.ui.components.LiveCameraDialog
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isGuest: Boolean,
    isAdmin: Boolean,
    isPrimaryOwner: Boolean,
    notesCount: Int,
    sharedCount: Int,
    lastSyncedLabel: String,
    onAuthSuccess: () -> Unit,
    onSaveProfile: (displayName: String, username: String, bio: String, photoUrl: String) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val cs = MaterialTheme.colorScheme

    var displayName by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
    var username by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio ?: "") }
    var photoUrl by remember(profile?.photoUrl) { mutableStateOf(profile?.photoUrl ?: "") }
    var authError by remember { mutableStateOf<String?>(null) }
    var showLiveCamera by remember { mutableStateOf(false) }
    var savedBanner by remember { mutableStateOf(false) }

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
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
                    testTag = "profile_back_button"
                )
                Column {
                    Text("Profile", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                    Text(
                        text = if (isGuest) "Guest • Local only" else "Cloud account & identity",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Profile Identity Card
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            AvatarCircle(
                                photoRef = photoUrl,
                                displayName = displayName.ifBlank { "Bentoki" },
                                size = 96.dp
                            )
                            Surface(
                                shape = CircleShape,
                                color = SolarYellow,
                                border = BorderStroke(2.dp, cs.surfaceContainer),
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.CameraAlt,
                                        contentDescription = "Change avatar",
                                        tint = Color(0xFF141414),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = displayName.ifBlank { if (isGuest) "Guest User" else "Bentoki Creator" },
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onSurface
                            )
                            if (isPrimaryOwner || isAdmin) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = "Admin verified",
                                    tint = SageGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Text(
                            text = "@${username.ifBlank { "creator" }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarYellow
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    showLiveCamera = true
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("profile_live_camera_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera")
                            }
                        }

                        // Quick stats row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatPill(label = "Notes", value = notesCount.toString())
                            ProfileStatPill(label = "Shared", value = sharedCount.toString())
                            ProfileStatPill(
                                label = "Role",
                                value = when {
                                    isPrimaryOwner -> "Owner"
                                    isAdmin -> "Admin"
                                    isGuest -> "Guest"
                                    else -> "Member"
                                }
                            )
                        }
                    }
                }

                // Cloud Sync Status / Google Sign-In Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isGuest) SolarYellow.copy(alpha = 0.12f) else cs.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isGuest) SolarYellow.copy(alpha = 0.5f) else SageGreen.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isGuest) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (isGuest) SolarYellow else SageGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = if (isGuest) "Cloud Sync Off (Guest Mode)" else "Firebase Cloud Connected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (isGuest) {
                                        "Sign in with Google to sync notes across devices & share."
                                    } else {
                                        "${profile?.email?.ifBlank { "Google account" } ?: "Google account"} • $lastSyncedLabel"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        val err = authError
                        if (err != null) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralTerracotta
                            )
                        }

                        if (isGuest) {
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    authError = null
                                    onAuthSuccess()
                                },
                                onAuthError = { authError = it }
                            )
                        }
                    }
                }

                // Edit Profile Form
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Edit Profile", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)

                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = cs.onSurface,
                            unfocusedTextColor = cs.onSurface,
                            focusedBorderColor = SolarYellow,
                            unfocusedBorderColor = cs.outline.copy(alpha = 0.35f)
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it; savedBanner = false },
                            label = { Text("Display Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.lowercase().replace(" ", "_"); savedBanner = false },
                            label = { Text("Public @username") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_username_input")
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it; savedBanner = false },
                            label = { Text("Bio") },
                            maxLines = 3,
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_bio_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (savedBanner) "Profile saved!" else "",
                                color = SageGreen,
                                style = MaterialTheme.typography.labelMedium
                            )
                            IosPillButton(
                                text = "Save Changes",
                                onClick = {
                                    haptics.success()
                                    onSaveProfile(displayName, username, bio, photoUrl)
                                    savedBanner = true
                                },
                                containerColor = SolarYellow,
                                contentColor = Color(0xFF141414),
                                testTag = "profile_save_button"
                            )
                        }
                    }
                }

                // Sign Out
                Button(
                    onClick = {
                        haptics.tap()
                        onSignOut()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralTerracotta.copy(alpha = 0.18f),
                        contentColor = CoralTerracotta
                    ),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isGuest) "Exit Guest Mode" else "Sign Out", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showLiveCamera) {
        LiveCameraDialog(
            onPhotoCaptured = { path ->
                photoUrl = path
                showLiveCamera = false
                savedBanner = false
            },
            onDismiss = { showLiveCamera = false }
        )
    }
}

@Composable
private fun ProfileStatPill(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
