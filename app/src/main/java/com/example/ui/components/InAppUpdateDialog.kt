package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.ApkInstallerHelper
import com.example.util.AppUpdateInfo
import com.example.util.DownloadState
import com.example.util.LocalHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppUpdateDialog(
    updateInfo: AppUpdateInfo,
    onOpenSettings: () -> Unit = {},
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var copied by remember { mutableStateOf(false) }
    var downloadState by remember { mutableStateOf<DownloadState>(DownloadState.Idle) }
    var activeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var installErrorMessage by remember { mutableStateOf<String?>(null) }

    // Check if an existing downloaded APK matching this target version already exists in cache
    val existingApkFile = remember(updateInfo.latestVersion) {
        val f = ApkInstallerHelper.getDownloadedApkFile(context, updateInfo.latestVersion)
        if (ApkInstallerHelper.isValidApkFile(f)) f else null
    }

    LaunchedEffect(existingApkFile) {
        if (existingApkFile != null && downloadState is DownloadState.Idle) {
            downloadState = DownloadState.Completed(existingApkFile)
        }
    }

    fun startDownload(url: String) {
        haptics.tap()
        installErrorMessage = null
        activeDownloadJob?.cancel()

        if (updateInfo.source == "testing_mode" && url.isBlank()) {
            // Simulated download progression for test environments
            activeDownloadJob = scope.launch {
                val total = 10_240_000L
                for (pct in listOf(10, 30, 55, 80, 100)) {
                    val downloaded = (total * pct) / 100
                    downloadState = DownloadState.Progress(downloaded, total, pct)
                    delay(250)
                }
                val dummyFile = ApkInstallerHelper.getDownloadedApkFile(context, updateInfo.latestVersion)
                runCatching {
                    dummyFile.parentFile?.mkdirs()
                    if (!dummyFile.exists()) dummyFile.writeText("simulated_apk_payload")
                }
                downloadState = DownloadState.Completed(dummyFile)
                haptics.success()
            }
            return
        }

        activeDownloadJob = scope.launch {
            ApkInstallerHelper.downloadApkStream(
                context = context,
                downloadUrl = url,
                targetVersion = updateInfo.latestVersion
            ).collect { state ->
                downloadState = state
                if (state is DownloadState.Completed) {
                    haptics.success()
                    // Prompt user immediately with the system Package Installer chooser
                    val res = ApkInstallerHelper.launchPackageInstaller(context, state.file)
                    if (res.isFailure) {
                        installErrorMessage = res.exceptionOrNull()?.localizedMessage
                            ?: "Unable to open Package Installer on this device."
                    }
                } else if (state is DownloadState.Error) {
                    haptics.error()
                }
            }
        }
    }

    fun triggerInstaller(file: File) {
        haptics.tap()
        installErrorMessage = null
        val res = ApkInstallerHelper.launchPackageInstaller(context, file)
        if (res.isFailure) {
            installErrorMessage = res.exceptionOrNull()?.localizedMessage
                ?: "Unable to open Package Installer on this device."
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            activeDownloadJob?.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SolarYellow.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "Update available",
                        tint = SolarYellow,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (updateInfo.releaseTitle.isNotBlank()) updateInfo.releaseTitle else "Update Available",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = buildString {
                            append("Bentoki Notes")
                            if (updateInfo.publishedAt.isNotBlank()) append(" • ${updateInfo.publishedAt}")
                            updateInfo.formattedApkSize()?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF9C9CA8)
                    )
                }
            }

            if (updateInfo.source == "testing_mode") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SolarYellow.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("in_app_update_test_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = SolarYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Testing Mode Simulation • Tap Download to test in-app installer",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarYellow
                        )
                    }
                }
            }

            // Version transition badge
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Installed", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9C9CA8))
                        Text(
                            "v${updateInfo.currentVersion}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmCream
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Updating to",
                        tint = SolarYellow
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text("New Release", style = MaterialTheme.typography.labelSmall, color = SageGreen)
                        Text(
                            "v${updateInfo.latestVersion}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SolarYellow
                        )
                    }
                }
            }

            // Scrollable release notes
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1D1D24),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = SolarYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "What's New in v${updateInfo.latestVersion}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = updateInfo.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmCream.copy(alpha = 0.88f)
                    )
                    if (updateInfo.apkAssetName.isNotBlank()) {
                        Text(
                            text = "Package: ${updateInfo.apkAssetName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9C9CA8)
                        )
                    }
                }
            }

            // In-app Download Progress & Status Section
            when (val state = downloadState) {
                is DownloadState.Progress -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1D1D24),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("in_app_download_progress_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = SolarYellow,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "Downloading APK update…",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                                if (state.percent >= 0) {
                                    Text(
                                        text = "${state.percent}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SolarYellow
                                    )
                                }
                            }

                            if (state.percent >= 0) {
                                LinearProgressIndicator(
                                    progress = { state.percent / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = SolarYellow,
                                    trackColor = Color(0x33FFFFFF)
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = SolarYellow,
                                    trackColor = Color(0x33FFFFFF)
                                )
                            }

                            val mbDownloaded = state.bytesDownloaded.toDouble() / (1024.0 * 1024.0)
                            val mbTotal = state.totalBytes.toDouble() / (1024.0 * 1024.0)
                            val sizeText = if (state.totalBytes > 0L) {
                                String.format("%.1f MB / %.1f MB", mbDownloaded, mbTotal)
                            } else {
                                String.format("%.1f MB downloaded", mbDownloaded)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sizeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9C9CA8)
                                )
                                TextButton(
                                    onClick = {
                                        activeDownloadJob?.cancel()
                                        downloadState = DownloadState.Idle
                                        haptics.tap()
                                    }
                                ) {
                                    Text("Cancel", color = Color(0xFFE57373), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                is DownloadState.Completed -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SageGreen.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("in_app_download_completed_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = SageGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "APK Download Complete",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "Select Package Installer to apply update in-place.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SageGreen
                                )
                            }
                        }
                    }
                }

                is DownloadState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF2A1515),
                        border = BorderStroke(1.dp, Color(0xFFE57373).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("in_app_download_error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFE57373),
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Download Failed",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFE57373)
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmCream.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                DownloadState.Idle -> {
                    // Security note
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = SageGreen,
                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                        )
                        Text(
                            text = "Bentoki Notes will download the official APK update and open the Android Package Installer chooser so you can install without visiting a web browser.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9C9CA8)
                        )
                    }
                }
            }

            installErrorMessage?.let { errMsg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF2A1515),
                    border = BorderStroke(1.dp, Color(0xFFE57373).copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE57373),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Unknown sources permission reminder if needed
            if (!ApkInstallerHelper.canRequestPackageInstalls(context)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF202028),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Install Permission",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                "Allow Bentoki Notes to install APK updates in Android Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF9C9CA8)
                            )
                        }
                        TextButton(
                            onClick = {
                                haptics.tap()
                                ApkInstallerHelper.openUnknownAppSourcesSettings(context)
                            }
                        ) {
                            Text("Enable", color = SolarYellow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            val hasDirectApk = updateInfo.apkDownloadUrl.isNotBlank() || updateInfo.source == "testing_mode"
            val directApkUrl = updateInfo.apkDownloadUrl

            // Primary Action Buttons
            when (val state = downloadState) {
                is DownloadState.Completed -> {
                    Button(
                        onClick = { triggerInstaller(state.file) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarYellow,
                            contentColor = Color(0xFF141416)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("in_app_update_install_button")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Package Installer", fontWeight = FontWeight.Bold)
                    }
                }

                is DownloadState.Progress -> {
                    Button(
                        onClick = { /* Already downloading */ },
                        enabled = false,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            disabledContainerColor = Color(0xFF2D2D36),
                            disabledContentColor = Color(0xFF9C9CA8)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("in_app_update_downloading_button")
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = SolarYellow, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (state.percent >= 0) "Downloading ${state.percent}%…" else "Downloading update…")
                    }
                }

                is DownloadState.Error, DownloadState.Idle -> {
                    Button(
                        onClick = {
                            if (hasDirectApk) {
                                startDownload(directApkUrl)
                            } else {
                                haptics.tap()
                                val target = updateInfo.downloadPageUrl
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure { onOpenSettings() }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarYellow,
                            contentColor = Color(0xFF141416)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("in_app_update_download_button")
                    ) {
                        Icon(
                            if (hasDirectApk) Icons.Rounded.Download else Icons.Rounded.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                downloadState is DownloadState.Error && hasDirectApk -> "Retry In-App Download"
                                hasDirectApk -> "Download & Install v${updateInfo.latestVersion}"
                                else -> "Open Release v${updateInfo.latestVersion}"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Web browser fallback button if user prefers external browser
            if (updateInfo.downloadPageUrl.isNotBlank() || updateInfo.apkDownloadUrl.isNotBlank()) {
                val browserUrl = updateInfo.apkDownloadUrl.ifBlank { updateInfo.downloadPageUrl }
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(browserUrl)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            onOpenSettings()
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("in_app_update_browser_button")
                ) {
                    Icon(
                        Icons.Rounded.OpenInBrowser,
                        contentDescription = null,
                        tint = WarmCream,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Download via Browser instead", color = WarmCream)
                }
            }

            // Secondary actions: Copy Notes & Later
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clipBody = "Bentoki Notes v${updateInfo.latestVersion}\n${updateInfo.releaseNotes}"
                        cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes Update", clipBody))
                        copied = true
                        haptics.success()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("in_app_update_copy_link")
                ) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = WarmCream,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (copied) "Copied" else "Copy Notes", color = WarmCream)
                }

                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        activeDownloadJob?.cancel()
                        onDismiss()
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("in_app_update_later")
                ) {
                    Text("Later", color = WarmCream)
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = {
                        haptics.tap()
                        activeDownloadJob?.cancel()
                        onSkipVersion(updateInfo.latestVersion)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("in_app_update_skip")
                ) {
                    Text("Skip v${updateInfo.latestVersion}", color = Color(0xFF9C9CA8))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
