package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.util.AppUpdateInfo
import com.example.util.LocalHaptics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppUpdateDialog(
    updateInfo: AppUpdateInfo,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var copied by remember { mutableStateOf(false) }

    val openReleasePage = {
        haptics.tap()
        runCatching {
            val uri = Uri.parse(updateInfo.downloadPageUrl)
            if (uri.scheme == "https") {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                        .heightIn(max = 200.dp)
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
                            text = "What's New",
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

            // Clear policy-compliant security explanation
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
                    text = "For Android security and Play policy rules, downloading and installing finishes on the official HTTPS GitHub release page.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9C9CA8)
                )
            }

            // Primary action: Open official HTTPS release page
            Button(
                onClick = {
                    openReleasePage()
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarYellow,
                    contentColor = Color(0xFF141416)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("in_app_update_open_button")
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download & Update v${updateInfo.latestVersion}", fontWeight = FontWeight.Bold)
            }

            // Secondary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes Update", updateInfo.downloadPageUrl))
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
                    Text(if (copied) "Copied" else "Copy Link", color = WarmCream)
                }

                OutlinedButton(
                    onClick = {
                        haptics.tap()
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
