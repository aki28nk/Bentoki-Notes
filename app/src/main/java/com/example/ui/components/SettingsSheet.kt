package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.roundToInt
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
import com.example.data.WhatsNewAnnouncement
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.ExportHelper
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
    updateInfo: AppUpdateInfo? = null,
    isCheckingUpdate: Boolean = false,
    updateError: String? = null,
    whatsNew: WhatsNewAnnouncement? = null,
    isAdmin: Boolean = false,
    isPrimaryOwner: Boolean = false,
    onAuthSuccess: () -> Unit = {},
    onSaveProfile: (displayName: String, username: String, bio: String, photoUrl: String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onClaimAdminCode: (String, (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onToggleGlassEnabled: (Boolean) -> Unit = {},
    onGlassTransparencyChange: (Float) -> Unit = {},
    onGlassBlurChange: (Float) -> Unit = {},
    onGlassBorderGlowChange: (Float) -> Unit = {},
    onGlassColorModeChange: (String) -> Unit = {},
    onResetGlassSettings: () -> Unit = {},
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
    var isExportingApk by remember { mutableStateOf(false) }
    var apkStatus by remember { mutableStateOf("Export installed APK to share or save") }
    var guestAuthError by remember { mutableStateOf<String?>(null) }
    var adminCodeInput by remember { mutableStateOf("") }
    var adminCodeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isClaimingAdmin by remember { mutableStateOf(false) }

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
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pinned top header so the Back button stays visible at all times while scrolling
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onDismiss,
                    containerColor = Color(0xFF23232A),
                    iconColor = Color.White,
                    borderColor = Color(0x28FFFFFF),
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    useGlass = false,
                    iconAnimStyle = IconAnimStyle.BOUNCE,
                    testTag = "settings_back_button"
                )
                Text("Settings & Profile", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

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
                        val err = guestAuthError
                        if (err != null) {
                            Text(
                                text = err,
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
                    IosPillButton(
                        text = "Save Profile",
                        onClick = {
                            haptics.success()
                            onSaveProfile(displayName, username, bio, photoUrl)
                        },
                        containerColor = WarmCream,
                        contentColor = Color(0xFF141414),
                        modifier = Modifier.align(Alignment.End),
                        testTag = "settings_save_profile"
                    )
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

            // Frosted Glass Effects tuning card (applies strictly to Home +/Voice dock & Share icons)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BlurOn, contentDescription = null, tint = Color(0xFFB3D9FF))
                            Column {
                                Text("Frosted Glass Effects", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text("Simple frost on Home +/Voice & Share icons", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(
                            checked = preferences.glassEnabled,
                            onCheckedChange = {
                                haptics.toggle()
                                onToggleGlassEnabled(it)
                            },
                            modifier = Modifier.testTag("settings_glass_switch")
                        )
                    }

                    // Live preview pill over a subtle color gradient so users see transparency, blur & rim glow live
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        CoralTerracotta.copy(alpha = 0.55f),
                                        SolarYellow.copy(alpha = 0.48f),
                                        SageGreen.copy(alpha = 0.52f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewFg = if (preferences.glassColorMode == "white") Color(0xFF141418) else Color.White
                        FrostedGlassContainer(
                            shape = CircleShape,
                            tintColor = Color(0xFF282830),
                            borderColor = Color(0x47FFFFFF),
                            borderWidth = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(Icons.Rounded.Group, contentDescription = null, tint = if (preferences.glassColorMode == "white") Color(0xFF141418) else SolarYellow, modifier = Modifier.size(18.dp))
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = previewFg, modifier = Modifier.size(18.dp))
                                Text("Live Preview", color = previewFg, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium))
                            }
                        }
                    }

                    if (preferences.glassEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Glass Color", color = WarmCream, style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val options = listOf(
                                    Triple("grey", "Grey", Color(0xFF3A3A44)),
                                    Triple("white", "White", Color(0xFFEBEBF0)),
                                    Triple("black", "Black", Color(0xFF0E0E12))
                                )
                                options.forEach { (mode, label, swatch) ->
                                    val selected = preferences.glassColorMode == mode
                                    Surface(
                                        onClick = {
                                            haptics.tick()
                                            onGlassColorModeChange(mode)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_glass_color_$mode"),
                                        shape = CircleShape,
                                        color = if (selected) Color(0xFF2D2D36) else Color(0xFF17171D),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color(0x28FFFFFF)
                                        )
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = if (selected) Color.White else Color(0xFF9C9CA8)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Transparency", color = WarmCream, style = MaterialTheme.typography.labelLarge)
                                Text("${(preferences.glassTransparency * 100).roundToInt()}%", color = SolarYellow, style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = preferences.glassTransparency,
                                onValueChange = onGlassTransparencyChange,
                                valueRange = 0.15f..0.95f,
                                colors = SliderDefaults.colors(thumbColor = WarmCream, activeTrackColor = SolarYellow),
                                modifier = Modifier.testTag("settings_glass_transparency_slider")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Blur", color = WarmCream, style = MaterialTheme.typography.labelLarge)
                                Text("${preferences.glassBlur.roundToInt()} dp", color = SolarYellow, style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = preferences.glassBlur,
                                onValueChange = onGlassBlurChange,
                                valueRange = 0f..28f,
                                colors = SliderDefaults.colors(thumbColor = WarmCream, activeTrackColor = SolarYellow),
                                modifier = Modifier.testTag("settings_glass_blur_slider")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Border", color = WarmCream, style = MaterialTheme.typography.labelLarge)
                                Text("${(preferences.glassBorderGlow * 100).roundToInt()}%", color = SolarYellow, style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = preferences.glassBorderGlow,
                                onValueChange = onGlassBorderGlowChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(thumbColor = WarmCream, activeTrackColor = SolarYellow),
                                modifier = Modifier.testTag("settings_glass_border_slider")
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IosPillButton(
                                text = "Reset Glass",
                                onClick = {
                                    haptics.tap()
                                    onResetGlassSettings()
                                },
                                containerColor = Color(0xFF2B2B34),
                                contentColor = WarmCream,
                                testTag = "settings_glass_reset_button"
                            )
                        }
                    }
                }
            }

            // Auto Update Check & APK Export
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, if (updateInfo?.hasUpdate == true) SolarYellow.copy(alpha = 0.6f) else Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = if (updateInfo?.hasUpdate == true) SolarYellow else WarmCream)
                            Column {
                                Text("Auto-check Updates", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "Check for new GitHub releases on launch",
                                    color = Color(0xFF9C9CA8),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Switch(
                            checked = preferences.autoCheckUpdates,
                            onCheckedChange = {
                                haptics.toggle()
                                onToggleAutoCheckUpdates(it)
                            },
                            modifier = Modifier.testTag("settings_auto_update_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Installed v${BuildConfig.VERSION_NAME}",
                                color = WarmCream,
                                style = MaterialTheme.typography.labelLarge
                            )
                            val statusLabel = when {
                                isCheckingUpdate -> "Checking GitHub releases…"
                                updateInfo?.hasUpdate == true -> "Update available: ${updateInfo.latestVersion}"
                                updateInfo != null -> "Up to date (${updateInfo.latestVersion})"
                                !updateError.isNullOrBlank() -> updateError
                                else -> "Tap Check to look for updates"
                            }
                            Text(
                                text = statusLabel,
                                color = if (updateInfo?.hasUpdate == true) SolarYellow else Color(0xFF9C9CA8),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IosPillButton(
                            text = if (isCheckingUpdate) "…" else "Check",
                            onClick = {
                                haptics.tap()
                                onCheckForUpdates()
                            },
                            enabled = !isCheckingUpdate,
                            containerColor = Color(0xFF2D2D36),
                            contentColor = WarmCream,
                            testTag = "settings_check_update_button"
                        )
                    }

                    if (updateInfo?.hasUpdate == true) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SolarYellow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "New Version ${updateInfo.latestVersion} Ready",
                                    color = SolarYellow,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                if (updateInfo.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = updateInfo.releaseNotes.take(260),
                                        color = WarmCream,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            haptics.tap()
                                            onOpenUpdateDialog()
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                                        modifier = Modifier.height(48.dp).testTag("settings_view_update_button")
                                    ) {
                                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Update Now")
                                    }
                                    IosPillButton(
                                        text = "Release",
                                        onClick = {
                                            haptics.tap()
                                            runCatching {
                                                val uri = Uri.parse(updateInfo.downloadPageUrl)
                                                if (uri.scheme == "https") {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                                }
                                            }
                                        },
                                        containerColor = Color(0xFF2D2D36),
                                        contentColor = WarmCream,
                                        testTag = "settings_open_release_button"
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = SageGreen)
                            Column {
                                Text("Export App APK", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                Text(apkStatus, color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IosPillButton(
                            text = if (isExportingApk) "…" else "Export",
                            onClick = {
                                if (!isExportingApk) {
                                    isExportingApk = true
                                    apkStatus = "Preparing BentokiNotes-v${BuildConfig.VERSION_NAME}.apk…"
                                    haptics.tap()
                                    scope.launch {
                                        ExportHelper.exportInstalledApk(context)
                                            .onSuccess { file ->
                                                apkStatus = "Ready (${(file.length() / (1024 * 1024)).coerceAtLeast(1)} MB)"
                                                ExportHelper.shareFile(
                                                    context = context,
                                                    file = file,
                                                    mimeType = "application/vnd.android.package-archive",
                                                    title = "Share Bentoki Notes APK"
                                                )
                                                haptics.success()
                                            }
                                            .onFailure { err ->
                                                apkStatus = err.localizedMessage ?: "Failed to export APK"
                                            }
                                        isExportingApk = false
                                    }
                                }
                            },
                            enabled = !isExportingApk,
                            containerColor = SageGreen,
                            contentColor = Color(0xFF141414),
                            testTag = "settings_export_apk_button"
                        )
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

            // What's New Section
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth().testTag("settings_whats_new_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = SolarYellow)
                        Text("What's New", color = Color.White, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (whatsNew != null && whatsNew.message.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SolarYellow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${whatsNew.version} • ${whatsNew.title}",
                                    color = SolarYellow,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(whatsNew.message, color = WarmCream, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    AppUpdateChecker.BUILT_IN_WHATS_NEW.forEach { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${entry.version} — ${entry.title}",
                                color = WarmCream,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                            entry.highlights.forEach { line ->
                                Text(
                                    text = "• $line",
                                    color = Color(0xFFB5B5C0),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // Admin Center & Secret Code Unlock Card
            if (!isGuest) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1D1D24),
                    border = BorderStroke(1.dp, if (isAdmin || isPrimaryOwner) SageGreen.copy(alpha = 0.45f) else Color(0x1FFFFFFF)),
                    modifier = Modifier.fillMaxWidth().testTag("settings_admin_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (isAdmin || isPrimaryOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Key,
                                contentDescription = null,
                                tint = if (isAdmin || isPrimaryOwner) SageGreen else SolarYellow
                            )
                            Column {
                                Text(
                                    text = if (isPrimaryOwner) "Admin Center (Owner)" else if (isAdmin) "Admin Center" else "Admin Access",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (isAdmin || isPrimaryOwner) {
                                        "Manage secret code, What's New & admin members"
                                    } else {
                                        "Enter a shared secret code to unlock admin rights"
                                    },
                                    color = Color(0xFF9C9CA8),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        if (isAdmin || isPrimaryOwner) {
                            Button(
                                onClick = {
                                    haptics.tap()
                                    onOpenAdminPanel()
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416)),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_admin_panel")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Admin Center", fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            OutlinedTextField(
                                value = adminCodeInput,
                                onValueChange = { adminCodeInput = it },
                                label = { Text("Admin Secret Code") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("settings_admin_code_input"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = SolarYellow,
                                    unfocusedBorderColor = Color(0xFF34343D)
                                )
                            )
                            val codeFeedback = adminCodeFeedback
                            if (codeFeedback != null) {
                                val (ok, msg) = codeFeedback
                                Text(
                                    text = msg,
                                    color = if (ok) SageGreen else CoralTerracotta,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            IosPillButton(
                                text = if (isClaimingAdmin) "Verifying…" else "Unlock Admin",
                                onClick = {
                                    if (!isClaimingAdmin && adminCodeInput.isNotBlank()) {
                                        isClaimingAdmin = true
                                        onClaimAdminCode(adminCodeInput.trim()) { ok, msg ->
                                            isClaimingAdmin = false
                                            adminCodeFeedback = ok to msg
                                            if (ok) {
                                                adminCodeInput = ""
                                                haptics.success()
                                            }
                                        }
                                    }
                                },
                                enabled = !isClaimingAdmin && adminCodeInput.isNotBlank(),
                                containerColor = SolarYellow,
                                contentColor = Color(0xFF141416),
                                modifier = Modifier.align(Alignment.End),
                                testTag = "settings_unlock_admin_button"
                            )
                        }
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
                        AnimatedIconButton(
                            icon = Icons.Rounded.RestoreFromTrash,
                            contentDescription = "Restore",
                            onClick = { onRestoreNote(n.id) },
                            tint = SageGreen,
                            animStyle = IconAnimStyle.BOUNCE
                        )
                        AnimatedIconButton(
                            icon = Icons.Rounded.DeleteForever,
                            contentDescription = "Delete forever",
                            onClick = { onDeleteForever(n.id) },
                            tint = CoralTerracotta,
                            animStyle = IconAnimStyle.SHAKE
                        )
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
}
