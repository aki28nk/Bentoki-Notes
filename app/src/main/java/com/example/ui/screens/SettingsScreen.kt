package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AppPreferences
import com.example.data.WhatsNewAnnouncement
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.FrostedGlassContainer
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.IosPillButton
import com.example.ui.theme.ALL_BENTOKI_FONTS
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.ExportHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    isGuest: Boolean,
    updateInfo: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    updateError: String?,
    whatsNew: WhatsNewAnnouncement?,
    isAdmin: Boolean,
    isPrimaryOwner: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectAppFont: (String) -> Unit,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onClaimAdminCode: (String, (Boolean, String) -> Unit) -> Unit,
    onToggleGlassEnabled: (Boolean) -> Unit,
    onGlassTransparencyChange: (Float) -> Unit,
    onGlassBlurChange: (Float) -> Unit,
    onGlassBorderGlowChange: (Float) -> Unit,
    onGlassColorModeChange: (String) -> Unit,
    onResetGlassSettings: () -> Unit,
    onBack: () -> Unit,
    onToggleBuiltinKeyboard: (Boolean) -> Unit = {},
    guestNumericId: String = "G-100001"
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val cs = MaterialTheme.colorScheme

    var isExportingApk by remember { mutableStateOf(false) }
    var apkStatus by remember { mutableStateOf("Export installed APK to share or save") }
    var adminCodeInput by remember { mutableStateOf("") }
    var adminCodeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isClaimingAdmin by remember { mutableStateOf(false) }
    var hasNotifPerm by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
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
                    testTag = "settings_back_button"
                )
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                    Text(
                        text = "Appearance, fonts, updates & glass effects",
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
                // Appearance & Haptics
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = SolarYellow)
                                Column {
                                    Text("Dark Obsidian Theme", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text("Turn off for warm light mode", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = SageGreen)
                                Column {
                                    Text("Haptics & UI Sounds", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text("Tactile pulses & audio clicks", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Switch(
                                checked = preferences.hapticsEnabled,
                                onCheckedChange = { onToggleHaptics(it) },
                                modifier = Modifier.testTag("settings_haptics_switch")
                            )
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
                                Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = SolarYellow)
                                Column {
                                    Text("Built-in App Keyboard", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text("Off = Device keyboard (default). On = Bentoki haptic keyboard", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Switch(
                                checked = preferences.useBuiltinKeyboard,
                                onCheckedChange = {
                                    haptics.toggle()
                                    onToggleBuiltinKeyboard(it)
                                },
                                modifier = Modifier.testTag("settings_builtin_keyboard_switch")
                            )
                        }

                        if (isGuest) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Guest ID", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                Surface(shape = CircleShape, color = SolarYellow.copy(alpha = 0.18f)) {
                                    Text(
                                        text = guestNumericId,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = SolarYellow,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // App Font Studio (12 local custom fonts)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.FontDownload, contentDescription = null, tint = SolarYellow)
                            Column {
                                Text("App Font", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                                Text("Applies across the app (12 bundled fonts)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }

                        // 2-column grid of all 12 fonts
                        ALL_BENTOKI_FONTS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { fontOpt ->
                                    val selected = preferences.appFont.equals(fontOpt.key, ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            haptics.tick()
                                            onSelectAppFont(fontOpt.key)
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (selected) SolarYellow.copy(alpha = 0.18f) else cs.surfaceContainerHigh,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) SolarYellow else cs.outline.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .testTag("settings_font_${fontOpt.key}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = fontOpt.label,
                                                fontFamily = fontOpt.family,
                                                fontSize = 15.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) cs.onSurface else cs.onSurface.copy(alpha = 0.88f),
                                                maxLines = 1
                                            )
                                            Text(
                                                text = fontOpt.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) SolarYellow else cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Frosted Glass Controls
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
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
                                    Text("Liquid Glass Effects", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text("Frost on Home dock & Share icons", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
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
                                Text(
                                    "Live Glass Preview",
                                    color = previewFg,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                        }

                        if (preferences.glassEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("grey", "Grey", Color(0xFF555562)),
                                    Triple("white", "White", Color(0xFFEBEBF0)),
                                    Triple("black", "Black", Color(0xFF121216))
                                ).forEach { (mode, label, swatch) ->
                                    val selected = preferences.glassColorMode == mode
                                    Surface(
                                        onClick = { haptics.tick(); onGlassColorModeChange(mode) },
                                        shape = CircleShape,
                                        color = if (selected) cs.surfaceContainerHighest else cs.surfaceContainerHigh,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) SolarYellow else cs.outline.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.weight(1f).height(48.dp)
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
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                                        }
                                    }
                                }
                            }

                            Text("Transparency: ${(preferences.glassTransparency * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Slider(
                                value = preferences.glassTransparency,
                                onValueChange = onGlassTransparencyChange,
                                valueRange = 0.15f..0.95f,
                                colors = SliderDefaults.colors(activeTrackColor = SolarYellow)
                            )

                            Text("Blur: ${preferences.glassBlur.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Slider(
                                value = preferences.glassBlur,
                                onValueChange = onGlassBlurChange,
                                valueRange = 0f..28f,
                                colors = SliderDefaults.colors(activeTrackColor = SolarYellow)
                            )

                            Text("Border Glow: ${(preferences.glassBorderGlow * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                            Slider(
                                value = preferences.glassBorderGlow,
                                onValueChange = onGlassBorderGlowChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(activeTrackColor = SolarYellow)
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IosPillButton(
                                    text = "Reset Glass",
                                    onClick = { haptics.tap(); onResetGlassSettings() },
                                    containerColor = cs.surfaceContainerHigh,
                                    contentColor = cs.onSurface
                                )
                            }
                        }
                    }
                }

                // Updates & Push Notifications Card
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (updateInfo?.hasUpdate == true) SolarYellow.copy(alpha = 0.6f) else cs.outline.copy(alpha = 0.14f)
                    ),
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
                                Icon(
                                    Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (updateInfo?.hasUpdate == true) SolarYellow else cs.onSurface
                                )
                                Column {
                                    Text("Auto-check Updates", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text("Alert when a new GitHub release drops", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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

                        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SolarYellow.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = SolarYellow)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Enable Update Push Alerts", color = cs.onSurface, style = MaterialTheme.typography.labelLarge)
                                        Text("Tap to allow push notifications for new versions", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Installed v${BuildConfig.VERSION_NAME}", color = cs.onSurface, style = MaterialTheme.typography.labelLarge)
                                val statusLabel = when {
                                    isCheckingUpdate -> "Checking GitHub releases…"
                                    updateInfo?.hasUpdate == true -> "Update ready: ${updateInfo.latestVersion}"
                                    updateInfo != null -> "Up to date (${updateInfo.latestVersion})"
                                    !updateError.isNullOrBlank() -> updateError
                                    else -> "Tap Check to look for updates"
                                }
                                Text(
                                    text = statusLabel,
                                    color = if (updateInfo?.hasUpdate == true) SolarYellow else cs.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            IosPillButton(
                                text = if (isCheckingUpdate) "…" else "Check",
                                onClick = { haptics.tap(); onCheckForUpdates() },
                                enabled = !isCheckingUpdate,
                                containerColor = cs.surfaceContainerHigh,
                                contentColor = cs.onSurface,
                                testTag = "settings_check_update_button"
                            )
                        }

                        if (updateInfo?.hasUpdate == true) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { haptics.tap(); onOpenUpdateDialog() },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Update Now", fontWeight = FontWeight.SemiBold)
                                }
                                IosPillButton(
                                    text = "Release",
                                    onClick = {
                                        runCatching {
                                            val uri = Uri.parse(updateInfo.downloadPageUrl)
                                            if (uri.scheme == "https") {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                            }
                                        }
                                    },
                                    containerColor = cs.surfaceContainerHigh,
                                    contentColor = cs.onSurface
                                )
                            }
                        }

                        // Export APK row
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
                                    Text("Export App APK", color = cs.onSurface, style = MaterialTheme.typography.bodyLarge)
                                    Text(apkStatus, color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IosPillButton(
                                text = if (isExportingApk) "…" else "Export",
                                onClick = {
                                    if (!isExportingApk) {
                                        isExportingApk = true
                                        apkStatus = "Preparing APK…"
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
                                contentColor = Color(0xFF141414)
                            )
                        }
                    }
                }

                // What's New
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainer,
                    border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = SolarYellow)
                            Text("What's New", color = cs.onSurface, style = MaterialTheme.typography.titleMedium)
                        }
                        if (whatsNew != null && whatsNew.message.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SolarYellow.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "${whatsNew.version} • ${whatsNew.title}",
                                        color = SolarYellow,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(whatsNew.message, color = cs.onSurface, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        AppUpdateChecker.BUILT_IN_WHATS_NEW.forEach { entry ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "${entry.version} — ${entry.title}",
                                    color = cs.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                entry.highlights.forEach { line ->
                                    Text("• $line", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Admin Access Card
                if (!isGuest) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = cs.surfaceContainer,
                        border = BorderStroke(1.dp, if (isAdmin || isPrimaryOwner) SageGreen.copy(alpha = 0.45f) else cs.outline.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = if (isPrimaryOwner) "Admin Center (Owner)" else if (isAdmin) "Admin Center" else "Admin Access",
                                    color = cs.onSurface,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (isAdmin || isPrimaryOwner) {
                                Button(
                                    onClick = { haptics.tap(); onOpenAdminPanel() },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416)),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Open Admin Center", fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                OutlinedTextField(
                                    value = adminCodeInput,
                                    onValueChange = { adminCodeInput = it },
                                    label = { Text("Admin Secret Code") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = cs.onSurface,
                                        unfocusedTextColor = cs.onSurface,
                                        focusedBorderColor = SolarYellow
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                adminCodeFeedback?.let { (ok, msg) ->
                                    Text(msg, color = if (ok) SageGreen else CoralTerracotta, style = MaterialTheme.typography.labelSmall)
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
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
