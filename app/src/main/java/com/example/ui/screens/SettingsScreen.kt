package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.util.UiSoundPlayer
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AppPreferences
import com.example.data.UserProfile
import com.example.data.WhatsNewAnnouncement
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.CustomFontMakerSheet
import com.example.ui.components.DeveloperCatDialog
import com.example.ui.components.FrostedGlassContainer
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.IosPillButton
import com.example.ui.theme.ALL_BENTOKI_FONTS
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.ExportHelper
import com.example.util.LocalHaptics
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private enum class SettingsSubPage(val title: String, val subtitle: String) {
    HUB("Settings", "Profile, appearance, extras & updates"),
    APPEARANCE("Appearance", "Theme, 12 fonts & liquid glass"),
    EXTRA("Extra Settings", "Custom Font Maker & haptics"),
    UPDATES("Updates & About", "Version, updates, what's new & APK"),
    DEVELOPER("Developer Options", "Admin access, diagnostics & tools")
}

private fun folderSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    val children = dir.listFiles() ?: return 0L
    return children.sumOf { folderSizeBytes(it) }
}

private fun clearCacheDirContents(dir: File?): Int {
    if (dir == null || !dir.exists()) return 0
    var deleted = 0
    dir.listFiles()?.forEach { child ->
        if (child.deleteRecursively()) deleted += 1
    }
    return deleted
}

private fun formatByteSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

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
    guestNumericId: String = "G-100001",
    profile: UserProfile? = null,
    onOpenProfile: () -> Unit = {},
    onSaveCustomFontStrokes: (String) -> Unit = {},
    onSetDeveloperModeEnabled: (Boolean) -> Unit = {},
    onResetWelcomeIntro: () -> Unit = {},
    onSimulateUpdateForTesting: (() -> Unit)? = null,
    onClearSimulatedUpdate: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val cs = MaterialTheme.colorScheme

    var activePageName by rememberSaveable { mutableStateOf(SettingsSubPage.HUB.name) }
    val activePage = remember(activePageName) {
        runCatching { SettingsSubPage.valueOf(activePageName) }.getOrDefault(SettingsSubPage.HUB)
    }
    var isExportingApk by remember { mutableStateOf(false) }
    var apkStatus by remember { mutableStateOf("Export installed APK to share or save") }
    var adminCodeInput by remember { mutableStateOf("") }
    var adminCodeFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isClaimingAdmin by remember { mutableStateOf(false) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var showDevCatDialog by remember { mutableStateOf(false) }
    var showCustomFontMaker by remember { mutableStateOf(false) }
    var devActionFeedback by remember { mutableStateOf<String?>(null) }
    var cacheBytes by remember { mutableStateOf(folderSizeBytes(context.cacheDir)) }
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

    fun navigateBack() {
        haptics.tap()
        if (activePage == SettingsSubPage.HUB) {
            onBack()
        } else {
            activePageName = SettingsSubPage.HUB.name
        }
    }

    BackHandler { navigateBack() }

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
            // Top bar updates with current sub-page title like a native phone Settings app
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = if (activePage == SettingsSubPage.HUB) "Back" else "Back to Settings",
                    onClick = { navigateBack() },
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
                    Text(activePage.title, style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                    Text(
                        text = activePage.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            AnimatedContent(
                targetState = activePage,
                transitionSpec = {
                    val forward = targetState != SettingsSubPage.HUB
                    (slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutHorizontally(tween(180)) { if (forward) -it / 5 else it / 5 } + fadeOut(tween(140))
                        )
                },
                label = "settings_subpage",
                modifier = Modifier.weight(1f)
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (page) {
                        SettingsSubPage.HUB -> {
                            // 1. User Profile Header Card
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    onOpenProfile()
                                },
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth().testTag("settings_profile_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AvatarCircle(
                                        photoRef = profile?.photoUrl,
                                        displayName = profile?.displayName ?: if (isGuest) "Guest" else "Bentoki User",
                                        size = 54.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = profile?.displayName?.ifBlank { "Bentoki User" } ?: if (isGuest) "Guest User" else "Bentoki User",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = if (isGuest) "Guest ID: $guestNumericId" else "@${profile?.username?.ifBlank { "set_handle" } ?: "set_handle"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SolarYellow
                                        )
                                        Text(
                                            text = if (isGuest) "Account, cloud sync & profile" else "Edit profile, avatar & handle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open Profile",
                                        tint = cs.onSurfaceVariant
                                    )
                                }
                            }

                            // 2. Main Phone-Style Categorized Menu List
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    val fontLabel = ALL_BENTOKI_FONTS.firstOrNull { it.key.equals(preferences.appFont, true) }?.label ?: "Default"
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.Palette,
                                        iconTint = SolarYellow,
                                        title = "Appearance",
                                        subtitle = "${if (preferences.darkTheme) "Dark" else "Light"} theme • $fontLabel • Glass",
                                        testTag = "settings_menu_appearance",
                                        onClick = {
                                            haptics.tap()
                                            activePageName = SettingsSubPage.APPEARANCE.name
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.Tune,
                                        iconTint = SageGreen,
                                        title = "Extra Settings",
                                        subtitle = "Custom Font Maker • Haptics & sounds",
                                        testTag = "settings_menu_extra",
                                        onClick = {
                                            haptics.tap()
                                            activePageName = SettingsSubPage.EXTRA.name
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    val updatesSubtitle = if (updateInfo?.hasUpdate == true) {
                                        "Update ready: ${updateInfo.latestVersion} • v${BuildConfig.VERSION_NAME}"
                                    } else {
                                        "Version ${BuildConfig.VERSION_NAME} • What's New & APK"
                                    }
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.SystemUpdate,
                                        iconTint = if (updateInfo?.hasUpdate == true) SolarYellow else SkyBlue,
                                        title = "Updates & About",
                                        subtitle = updatesSubtitle,
                                        badgeText = if (updateInfo?.hasUpdate == true) "New" else null,
                                        testTag = "settings_menu_updates",
                                        onClick = {
                                            haptics.tap()
                                            activePageName = SettingsSubPage.UPDATES.name
                                        }
                                    )
                                }
                            }

                            // 3. Optional Developer Options Group (houses Admin Access inside)
                            if (preferences.developerModeEnabled) {
                                Surface(
                                    shape = RoundedCornerShape(26.dp),
                                    color = cs.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAdmin || isPrimaryOwner) SageGreen.copy(alpha = 0.42f) else Color(0xFFA78BFA).copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.BugReport,
                                        iconTint = if (isAdmin || isPrimaryOwner) SageGreen else Color(0xFFC4B5FD),
                                        title = "Developer Options",
                                        subtitle = if (isPrimaryOwner) {
                                            "Owner Admin Center • Diagnostics & tools"
                                        } else if (isAdmin) {
                                            "Admin Center • Diagnostics & tools"
                                        } else {
                                            "Admin access, diagnostics & dev tools"
                                        },
                                        badgeText = if (isPrimaryOwner) "Owner" else if (isAdmin) "Admin" else null,
                                        testTag = "settings_menu_developer",
                                        onClick = {
                                            haptics.tap()
                                            cacheBytes = folderSizeBytes(context.cacheDir)
                                            devActionFeedback = null
                                            activePageName = SettingsSubPage.DEVELOPER.name
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            // Permanent footer signature at the end of Settings
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Made in Chennai",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.4.sp
                                    ),
                                    color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("settings_made_in_chennai_footer")
                                )
                                Text(
                                    text = "Bentoki Notes v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        SettingsSubPage.APPEARANCE -> {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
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
                        }

                        SettingsSubPage.EXTRA -> {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            showCustomFontMaker = true
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = SolarYellow.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth().testTag("settings_custom_font_maker_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Brush, contentDescription = null, tint = SolarYellow)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Custom Font Maker", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                                Text("Draw each alphabet character to create your own font", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                            }
                                            Text("Open", color = SolarYellow, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                        }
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
                                }
                            }
                        }

                        SettingsSubPage.UPDATES -> {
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
                                                Text("Alert when a new update is pushed in Settings", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptics.tick()
                                                    versionTapCount++
                                                    if (versionTapCount >= 3) {
                                                        versionTapCount = 0
                                                        showDevCatDialog = true
                                                    }
                                                }
                                                .padding(vertical = 4.dp)
                                                .testTag("settings_version_tap_label")
                                        ) {
                                            Text("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", color = cs.onSurface, style = MaterialTheme.typography.labelLarge)
                                            val statusLabel = when {
                                                isCheckingUpdate -> "Checking Bentoki Notes updates…"
                                                updateInfo?.hasUpdate == true -> "Update ready: v${updateInfo.latestVersion}"
                                                updateInfo != null -> "Up to date (v${updateInfo.latestVersion})"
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
                                        Button(
                                            onClick = { haptics.tap(); onOpenUpdateDialog() },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("View Update v${updateInfo.latestVersion}", fontWeight = FontWeight.SemiBold)
                                        }
                                    }

                                    // Testing & Simulation Tools Card
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = cs.surfaceContainerHigh.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth().testTag("testing_tools_card")
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.BugReport, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(18.dp))
                                                Text("Update & Audio Testing Tools", style = MaterialTheme.typography.titleSmall, color = cs.onSurface, fontWeight = FontWeight.Bold)
                                            }
                                            Text(
                                                "Simulate update detection on launch or test feline bioacoustic models directly.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = cs.onSurfaceVariant
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        haptics.tap()
                                                        onSimulateUpdateForTesting?.invoke()
                                                        onOpenUpdateDialog()
                                                    },
                                                    shape = CircleShape,
                                                    colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                                                    modifier = Modifier.weight(1f).height(42.dp).testTag("test_simulate_update_button")
                                                ) {
                                                    Text("Simulate v1.9", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                }
                                                if (updateInfo?.source == "testing_mode") {
                                                    OutlinedButton(
                                                        onClick = {
                                                            haptics.tap()
                                                            onClearSimulatedUpdate?.invoke()
                                                        },
                                                        shape = CircleShape,
                                                        modifier = Modifier.weight(1f).height(42.dp)
                                                    ) {
                                                        Text("Clear Test", style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { haptics.tap(); UiSoundPlayer.playCatMeow() },
                                                    shape = CircleShape,
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Text("Meow ♪", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { haptics.snapDelete(); UiSoundPlayer.playCatGrrrr() },
                                                    shape = CircleShape,
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Text("Grrrr…", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { haptics.success(); UiSoundPlayer.playCatBigEye() },
                                                    shape = CircleShape,
                                                    modifier = Modifier.weight(1f).height(38.dp)
                                                ) {
                                                    Text("Big Eye ✦", style = MaterialTheme.typography.labelSmall)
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
                        }

                        SettingsSubPage.DEVELOPER -> {
                            val rt = remember { Runtime.getRuntime() }
                            val usedMemMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(1L)
                            val maxMemMb = (rt.maxMemory() / (1024L * 1024L)).coerceAtLeast(1L)
                            val roleLabel = when {
                                isPrimaryOwner -> "Primary Owner"
                                isAdmin -> "Admin"
                                isGuest -> "Guest ($guestNumericId)"
                                else -> "Signed-in User"
                            }

                            // Status Banner
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = Color(0xFF1A1628),
                                border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().testTag("settings_developer_options_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFA78BFA).copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.BugReport, contentDescription = null, tint = Color(0xFFC4B5FD))
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Developer Mode Active",
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${if (BuildConfig.DEBUG) "DEBUG" else "RELEASE"} • $roleLabel",
                                            color = Color(0xFFD6D2E6),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }

                            // 1. Admin Access / Admin Center (embedded inside Developer Options!)
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isAdmin || isPrimaryOwner) SageGreen.copy(alpha = 0.55f) else SolarYellow.copy(alpha = 0.42f)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("developer_admin_access_card")
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            if (isAdmin || isPrimaryOwner) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Key,
                                            contentDescription = null,
                                            tint = if (isAdmin || isPrimaryOwner) SageGreen else SolarYellow
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isPrimaryOwner) "Admin Center (Owner)" else if (isAdmin) "Admin Center" else "Admin Access",
                                                color = cs.onSurface,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Text(
                                                text = if (isAdmin || isPrimaryOwner) {
                                                    "Manage admins, announcements & remote versions"
                                                } else if (isGuest) {
                                                    "Sign in with Google to claim or verify admin access"
                                                } else {
                                                    "Enter your admin secret code to unlock Admin Center"
                                                },
                                                color = cs.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }

                                    when {
                                        isAdmin || isPrimaryOwner -> {
                                            Button(
                                                onClick = {
                                                    haptics.tap()
                                                    onOpenAdminPanel()
                                                },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = SageGreen,
                                                    contentColor = Color(0xFF141416)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("developer_open_admin_center_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.AdminPanelSettings,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Open Admin Center", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        isGuest -> {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = SolarYellow.copy(alpha = 0.12f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(18.dp))
                                                    Text(
                                                        text = "You're using Guest Mode. Open Profile to sign in with Google before entering an Admin code.",
                                                        color = cs.onSurface,
                                                        style = MaterialTheme.typography.bodySmall
                                                    )
                                                }
                                            }
                                            IosPillButton(
                                                text = "Open Profile",
                                                onClick = {
                                                    haptics.tap()
                                                    onOpenProfile()
                                                },
                                                containerColor = SolarYellow,
                                                contentColor = Color(0xFF141416),
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                        else -> {
                                            OutlinedTextField(
                                                value = adminCodeInput,
                                                onValueChange = {
                                                    adminCodeInput = it
                                                    adminCodeFeedback = null
                                                },
                                                label = { Text("Admin Secret Code") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(16.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = cs.onSurface,
                                                    unfocusedTextColor = cs.onSurface,
                                                    focusedBorderColor = SolarYellow
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("developer_admin_code_input")
                                            )
                                            adminCodeFeedback?.let { (ok, msg) ->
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
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }
                            }

                            // Feedback banner for dev tool actions
                            devActionFeedback?.let { msg ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SageGreen.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        color = SageGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            // 2. Developer Tools & Maintenance
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = cs.surfaceContainer,
                                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.CleaningServices,
                                        iconTint = SkyBlue,
                                        title = "Clear App Cache",
                                        subtitle = "Current cache: ${formatByteSize(cacheBytes)}",
                                        testTag = "dev_clear_cache_row",
                                        onClick = {
                                            val removed = clearCacheDirContents(context.cacheDir)
                                            cacheBytes = folderSizeBytes(context.cacheDir)
                                            haptics.success()
                                            devActionFeedback = "Cleared cache ($removed items removed). Now ${formatByteSize(cacheBytes)}."
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.Refresh,
                                        iconTint = SolarYellow,
                                        title = if (isCheckingUpdate) "Checking Updates…" else "Force Check for Updates",
                                        subtitle = updateError ?: if (updateInfo?.hasUpdate == true) {
                                            "Update available: ${updateInfo.latestVersion}"
                                        } else {
                                            "Query remote version config now"
                                        },
                                        testTag = "dev_force_update_check_row",
                                        onClick = {
                                            haptics.tap()
                                            onCheckForUpdates()
                                            devActionFeedback = "Triggered remote update check."
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.PlayArrow,
                                        iconTint = SageGreen,
                                        title = "Replay Hello Intro",
                                        subtitle = "Show the multilingual welcome animation again",
                                        testTag = "dev_replay_intro_row",
                                        onClick = {
                                            haptics.tap()
                                            onResetWelcomeIntro()
                                            devActionFeedback = "Intro reset — it will play on launch."
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.AutoAwesome,
                                        iconTint = Color(0xFFC4B5FD),
                                        title = "Open Animated ASCII Cat",
                                        subtitle = "Preview the full-screen Neko hatch",
                                        testTag = "dev_preview_cat_row",
                                        onClick = {
                                            haptics.tap()
                                            showDevCatDialog = true
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.RestartAlt,
                                        iconTint = CoralTerracotta,
                                        title = "Reset Glass Effects",
                                        subtitle = "Restore default blur, transparency & glow",
                                        testTag = "dev_reset_glass_row",
                                        onClick = {
                                            haptics.tap()
                                            onResetGlassSettings()
                                            devActionFeedback = "Liquid glass settings restored to defaults."
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.Vibration,
                                        iconTint = SolarYellow,
                                        title = "Test Haptics Feedback",
                                        subtitle = if (preferences.hapticsEnabled) "Haptics enabled — tap to pulse" else "Haptics disabled in Extra Settings",
                                        testTag = "dev_test_haptics_row",
                                        onClick = {
                                            haptics.success()
                                            devActionFeedback = if (preferences.hapticsEnabled) "Success haptic pulse fired." else "Enable haptics in Extra Settings to feel pulses."
                                        }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = cs.outline.copy(alpha = 0.12f))
                                    SettingsMenuRow(
                                        icon = Icons.Rounded.OpenInNew,
                                        iconTint = SkyBlue,
                                        title = "Android App Info",
                                        subtitle = "Permissions, storage & battery settings",
                                        testTag = "dev_app_info_row",
                                        onClick = {
                                            haptics.tap()
                                            runCatching {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }.onFailure {
                                                devActionFeedback = "Could not open system App Info."
                                            }
                                        }
                                    )
                                }
                            }

                            // 3. Live Diagnostics Report
                            val diagnosticsText = buildString {
                                appendLine("App: Bentoki Notes v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                appendLine("Build: ${if (BuildConfig.DEBUG) "DEBUG" else "RELEASE"} | Pkg: ${context.packageName}")
                                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                                appendLine("Role: $roleLabel")
                                appendLine("Memory: $usedMemMb MB / $maxMemMb MB max")
                                appendLine("Cache: ${formatByteSize(cacheBytes)}")
                                appendLine("Prefs: theme=${if (preferences.darkTheme) "dark" else "light"}, font=${preferences.appFont}, sort=${preferences.noteSortOrder}, glass=${preferences.glassEnabled}, haptics=${preferences.hapticsEnabled}")
                                appendLine("Stored: draft=${preferences.draftNoteId.isNotBlank()}, aiHistory=${preferences.aiChatHistoryJson.isNotBlank()}, customFont=${preferences.customFontStrokesJson.isNotBlank()}")
                                append("AI: Firebase AI Logic (App Check enforced) | Cutout: Gemini Image")
                            }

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
                                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = SageGreen)
                                        Text(
                                            text = "Live Diagnostics",
                                            color = cs.onSurface,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Rounded.Info, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }

                                    DevDiagRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                                    DevDiagRow("Build Type", if (BuildConfig.DEBUG) "DEBUG" else "RELEASE")
                                    DevDiagRow("Package", context.packageName)
                                    DevDiagRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                    DevDiagRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
                                    DevDiagRow("Account Role", roleLabel)
                                    DevDiagRow("RAM (JVM)", "$usedMemMb MB / $maxMemMb MB")
                                    DevDiagRow("Cache Size", formatByteSize(cacheBytes))
                                    DevDiagRow("Active Font", preferences.appFont)
                                    DevDiagRow("Sort Order", preferences.noteSortOrder)
                                    DevDiagRow("Custom Font Data", if (preferences.customFontStrokesJson.isNotBlank()) "Saved" else "Empty")
                                    DevDiagRow("AI Chat History", if (preferences.aiChatHistoryJson.isNotBlank()) "Saved" else "Empty")
                                    DevDiagRow("AI Backend", "Firebase AI Logic (App Check)")

                                    Button(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Diagnostics", diagnosticsText))
                                            haptics.success()
                                            devActionFeedback = "Diagnostics report copied to clipboard."
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF312A48),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("dev_copy_diagnostics_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Copy Diagnostics Report", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            // 4. Lock / Hide Developer Mode
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = CoralTerracotta.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CoralTerracotta.copy(alpha = 0.38f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Hide Developer Options", color = cs.onSurface, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                        Text(
                                            "Re-lock with 3 taps on Version in Updates & About",
                                            color = cs.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IosPillButton(
                                        text = "Lock",
                                        onClick = {
                                            haptics.tap()
                                            onSetDeveloperModeEnabled(false)
                                            activePageName = SettingsSubPage.HUB.name
                                        },
                                        containerColor = CoralTerracotta,
                                        contentColor = Color.White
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

    if (showDevCatDialog) {
        DeveloperCatDialog(
            onUnlocked = {
                haptics.success()
                onSetDeveloperModeEnabled(true)
                showDevCatDialog = false
                cacheBytes = folderSizeBytes(context.cacheDir)
                activePageName = SettingsSubPage.DEVELOPER.name
            },
            onDismiss = { showDevCatDialog = false }
        )
    }

    if (showCustomFontMaker) {
        CustomFontMakerSheet(
            initialJson = preferences.customFontStrokesJson,
            onSaveFontJson = { json ->
                haptics.success()
                onSaveCustomFontStrokes(json)
                showCustomFontMaker = false
            },
            onDismiss = { showCustomFontMaker = false }
        )
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    badgeText: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(shape = CircleShape, color = SolarYellow) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF141416),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = cs.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DevDiagRow(
    label: String,
    value: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = cs.onSurface,
            textAlign = TextAlign.End
        )
    }
}
