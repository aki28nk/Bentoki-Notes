package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Note
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoteDocument
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import com.example.util.NearbyShareManager
import com.example.util.NearbyTransferItem
import com.example.util.NearbyTransferState
import com.example.util.ParsedQrPayload
import com.example.util.QrCodeHelper
import com.example.util.SharedNoteCodec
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
    allNotesIncludingChildren: List<NoteDocument> = notes + folders,
    senderDisplayName: String = Build.MODEL ?: "Bentoki User",
    isSignedIn: Boolean,
    initialModeSend: Boolean = true,
    onSendSuperShare: (code: String, kind: String, title: String, noteIds: List<String>, onResult: (Result<String>) -> Unit) -> Unit,
    onReceiveSuperShare: (code: String, onResult: (Result<String>) -> Unit) -> Unit,
    onImportOfflineNote: (rawBentokiPayload: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "Unavailable") },
    onImportNearbyItems: (kind: String, title: String, senderName: String, items: List<Pair<String, String>>, onResult: (Result<Int>) -> Unit) -> Unit = { _, _, _, _, cb -> cb(Result.failure(IllegalStateException("Unavailable"))) },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    // Start real local Wi-Fi NSD discovery & incoming TCP server while sheet is open
    val nearbyManager = remember(context) {
        NearbyShareManager(context) { senderDisplayName.ifBlank { Build.MODEL ?: "Bentoki User" } }
    }
    DisposableEffect(nearbyManager) {
        nearbyManager.start()
        onDispose { nearbyManager.stop() }
    }

    val nearbyPeers by nearbyManager.peers.collectAsStateWithLifecycle()
    val isNearbyScanning by nearbyManager.isScanning.collectAsStateWithLifecycle()
    val nearbyStatusNote by nearbyManager.statusNote.collectAsStateWithLifecycle()
    val incomingOffer by nearbyManager.incomingOffer.collectAsStateWithLifecycle()
    val nearbyTransferState by nearbyManager.transferState.collectAsStateWithLifecycle()

    // 0 = Send, 1 = Receive, 2 = Scan QR
    var tab by remember { mutableIntStateOf(if (initialModeSend) 0 else 1) }
    var shareCode by remember { mutableStateOf(generateSuperShareCode(8)) }
    var receiveCode by remember { mutableStateOf("") }
    var showQrPreview by remember { mutableStateOf(true) }

    val allItems = remember(notes, folders) {
        folders.map { it to true } + notes.filter { it.noteType != "collection" && !it.isTrashed() }.map { it to false }
    }
    var selectedItemId by remember { mutableStateOf(allItems.firstOrNull()?.first?.id.orEmpty()) }
    var selectedIsFolder by remember { mutableStateOf(allItems.firstOrNull()?.second ?: false) }

    // Unified AirDrop transfer stage state for Cloud Code & QR imports
    var stageMode by remember { mutableStateOf<AirDropStageMode?>(null) }
    var stageTitle by remember { mutableStateOf("") }
    var stageSubtitle by remember { mutableStateOf("") }
    var stageCode by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(1800)
            copiedFeedback = false
        }
    }

    // Mirror Nearby transfer states into our AirDrop celebration stage
    LaunchedEffect(nearbyTransferState) {
        when (val s = nearbyTransferState) {
            NearbyTransferState.Idle -> Unit
            is NearbyTransferState.Connecting -> {
                stageMode = AirDropStageMode.SENDING
                stageTitle = "Connecting to ${s.peerName}…"
                stageSubtitle = "Opening direct encrypted Wi-Fi stream"
                stageCode = ""
            }
            is NearbyTransferState.Sending -> {
                stageMode = AirDropStageMode.SENDING
                stageTitle = "Sending to ${s.peerName}…"
                stageSubtitle = "“${s.itemTitle}”"
                stageCode = ""
            }
            is NearbyTransferState.WaitingForAccept -> {
                stageMode = AirDropStageMode.WAITING_ACCEPT
                stageTitle = "Waiting for ${s.peerName}…"
                stageSubtitle = "Ask them to tap Accept on their phone"
                stageCode = ""
            }
            is NearbyTransferState.Sent -> {
                stageMode = AirDropStageMode.SENT
                stageTitle = "Sent!"
                stageSubtitle = "“${s.itemTitle}” delivered to ${s.peerName}"
                stageCode = ""
            }
            is NearbyTransferState.Declined -> {
                stageMode = AirDropStageMode.ERROR
                stageTitle = "Declined"
                stageSubtitle = "${s.peerName} declined the AirDrop."
                stageCode = ""
            }
            is NearbyTransferState.Receiving -> {
                stageMode = AirDropStageMode.RECEIVING
                stageTitle = "Receiving…"
                stageSubtitle = "“${s.itemTitle}” from ${s.senderName}"
                stageCode = ""
            }
            is NearbyTransferState.Received -> {
                stageMode = AirDropStageMode.RECEIVED
                stageTitle = "Received!"
                stageSubtitle = "Saved “${s.itemTitle}” (${s.itemCount} ${if (s.itemCount == 1) "item" else "items"}) from ${s.senderName}"
                stageCode = ""
            }
            is NearbyTransferState.Error -> {
                stageMode = AirDropStageMode.ERROR
                stageTitle = "Transfer Failed"
                stageSubtitle = s.message
                stageCode = ""
            }
        }
    }

    fun triggerQrOrCodeReceive(raw: String) {
        inlineError = ""
        when (val parsed = QrCodeHelper.parseQrPayload(raw)) {
            is ParsedQrPayload.OfflineNote -> {
                stageMode = AirDropStageMode.RECEIVING
                stageTitle = "Receiving Note…"
                stageSubtitle = "Decoding offline Bentoki QR payload"
                stageCode = ""
                onImportOfflineNote(parsed.rawBentokiPayload) { ok, msgOrId ->
                    if (ok) {
                        stageMode = AirDropStageMode.RECEIVED
                        stageTitle = "Received!"
                        stageSubtitle = "Saved directly to your Bentoki Notes workspace."
                    } else {
                        stageMode = AirDropStageMode.ERROR
                        stageTitle = "Import Failed"
                        stageSubtitle = msgOrId
                    }
                }
            }
            is ParsedQrPayload.SuperShareCode -> {
                receiveCode = parsed.code
                if (!isSignedIn) {
                    tab = 1
                    inlineError = "Sign in with Google to claim cloud code '${parsed.code}', or use Nearby Wi-Fi / Offline QR."
                    return
                }
                stageMode = AirDropStageMode.RECEIVING
                stageTitle = "Receiving…"
                stageSubtitle = "Connecting to Super Share beam"
                stageCode = parsed.code
                onReceiveSuperShare(parsed.code) { res ->
                    res.onSuccess { msg ->
                        stageMode = AirDropStageMode.RECEIVED
                        stageTitle = "Received!"
                        stageSubtitle = msg
                    }.onFailure { err ->
                        stageMode = AirDropStageMode.ERROR
                        stageTitle = "Couldn't Claim Code"
                        stageSubtitle = err.message ?: "Code not found or expired."
                    }
                }
            }
            is ParsedQrPayload.Unknown -> {
                tab = 1
                inlineError = "Not a recognized Bentoki Notes QR code."
            }
        }
    }

    val chosenPair = allItems.firstOrNull { it.first.id == selectedItemId && it.second == selectedIsFolder }
        ?: allItems.firstOrNull()

    // Prepare real QR payload for Send tab
    val qrPayloadAndLabel = remember(chosenPair, shareCode, isSignedIn, senderDisplayName) {
        if (isSignedIn) {
            QrCodeHelper.buildSuperShareQrPayload(shareCode.trim()) to "Live QR • Scan to receive code"
        } else {
            val targetNote = chosenPair?.first
            if (targetNote != null && !chosenPair.second) {
                val encoded = SharedNoteCodec.encode(targetNote, senderDisplayName.ifBlank { "Guest" })
                if (encoded.length <= QrCodeHelper.MAX_OFFLINE_QR_LENGTH) {
                    encoded to "Offline QR • Scan directly without sign-in"
                } else {
                    "" to "Note too large for offline QR — tap a Nearby device or sign in"
                }
            } else {
                "" to "Select a note for offline QR, or tap a Nearby device"
            }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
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
                    Surface(shape = CircleShape, color = SkyBlue.copy(alpha = 0.2f), modifier = Modifier.size(42.dp)) {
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
                            "Nearby Wi-Fi • QR Code • AirDrop Codes",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9E9EAC)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("super_share_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Super Share", tint = Color(0xFFB4B4C2))
                }
            }

            // 3-way segmented mode selector: Send | Receive | Scan QR
            Surface(
                shape = CircleShape,
                color = Color(0xFF1C1C26),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(
                        Triple(0, "Send", Icons.Rounded.WifiTethering),
                        Triple(1, "Receive", Icons.Rounded.Download),
                        Triple(2, "Scan QR", Icons.Rounded.QrCodeScanner)
                    ).forEach { (idx, label, icon) ->
                        val active = tab == idx
                        Surface(
                            shape = CircleShape,
                            color = if (active) WarmCream else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    tab = idx
                                    inlineError = ""
                                    if (stageMode == AirDropStageMode.ERROR || stageMode == AirDropStageMode.SENT || stageMode == AirDropStageMode.RECEIVED) {
                                        stageMode = null
                                        nearbyManager.resetTransferState()
                                    }
                                }
                                .testTag("super_share_tab_$idx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) Color(0xFF141416) else Color(0xFFC5C5D2),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    label,
                                    color = if (active) Color(0xFF141416) else Color(0xFFC5C5D2),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Priority 1: Real incoming AirDrop prompt from a nearby device!
            val offer = incomingOffer
            if (offer != null && stageMode == null) {
                IncomingAirDropOfferCard(
                    offer = offer,
                    onAccept = {
                        haptics.tap()
                        nearbyManager.respondToOffer(true)
                        onImportNearbyItems(
                            offer.kind,
                            offer.title,
                            offer.senderName,
                            offer.items.map { it.type to it.encodedCode }
                        ) { res ->
                            res.onSuccess { count ->
                                nearbyManager.markReceivedComplete(offer.senderName, offer.title, count)
                            }.onFailure { err ->
                                stageMode = AirDropStageMode.ERROR
                                stageTitle = "Save Failed"
                                stageSubtitle = err.message ?: "Could not save incoming note."
                            }
                        }
                    },
                    onDecline = {
                        haptics.tap()
                        nearbyManager.respondToOffer(false)
                    }
                )
            } else if (stageMode != null) {
                // Priority 2: Full AirDrop transfer & completion burst animation stage!
                val currentMode = stageMode!!
                AirDropTransferStage(
                    mode = currentMode,
                    title = stageTitle,
                    subtitle = stageSubtitle,
                    code = stageCode
                )

                // Show scannable QR right after beaming a cloud code so the friend can scan immediately!
                if (currentMode == AirDropStageMode.SENT && stageCode.isNotBlank()) {
                    QrCodeDisplayCard(
                        payload = QrCodeHelper.buildSuperShareQrPayload(stageCode),
                        badgeLabel = "Let your friend scan this QR to receive instantly",
                        displayCode = stageCode,
                        copiedFeedback = copiedFeedback,
                        onCopyCode = {
                            clipboard.setText(AnnotatedString(stageCode))
                            copiedFeedback = true
                        }
                    )
                }

                if (currentMode == AirDropStageMode.SENT || currentMode == AirDropStageMode.RECEIVED || currentMode == AirDropStageMode.ERROR) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                stageMode = null
                                nearbyManager.resetTransferState()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0x33FFFFFF))
                        ) {
                            Text(if (currentMode == AirDropStageMode.ERROR) "Try Again" else "Share More", color = WarmCream)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentMode == AirDropStageMode.ERROR) SkyBlue else SageGreen,
                                contentColor = Color(0xFF141416)
                            )
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "super_share_tab_content"
                ) { activeTab ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (activeTab) {
                            0 -> {
                                // --- SEND MODE ---
                                AirDropRadarView(
                                    selfLabel = nearbyManager.selfDisplayName,
                                    peers = nearbyPeers,
                                    isScanning = isNearbyScanning,
                                    statusNote = if (nearbyPeers.isNotEmpty()) {
                                        "Tap a nearby device to AirDrop instantly over Wi-Fi"
                                    } else {
                                        nearbyStatusNote
                                    },
                                    canTapPeers = chosenPair != null,
                                    onPeerClick = { peer ->
                                        val chosen = chosenPair ?: return@AirDropRadarView
                                        haptics.tap()
                                        val kind = if (chosen.second) "folder" else "note"
                                        val targets = if (chosen.second) {
                                            allNotesIncludingChildren.filter { it.id == chosen.first.id || it.parentCollectionId == chosen.first.id }
                                        } else {
                                            listOf(chosen.first)
                                        }
                                        val items = targets.take(25).map { n ->
                                            NearbyTransferItem(
                                                title = n.title.ifBlank { "Untitled" },
                                                type = n.noteType,
                                                encodedCode = SharedNoteCodec.encode(n, senderDisplayName.ifBlank { "Bentoki User" })
                                            )
                                        }
                                        nearbyManager.sendToPeer(
                                            peer = peer,
                                            kind = kind,
                                            title = chosen.first.title.ifBlank { if (chosen.second) "Untitled Folder" else "Untitled Note" },
                                            items = items
                                        )
                                    }
                                )

                                // Item picker
                                Text(
                                    "Choose a note or folder to share",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFB4B4C2)
                                )

                                if (allItems.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF1A1A23),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Create a note first to share it with Super Share.",
                                            color = Color(0xFF9E9EAC),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(minOf(allItems.size * 64, 156).dp),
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
                                                        haptics.tick()
                                                        selectedItemId = item.id
                                                        selectedIsFolder = isFolder
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                }

                                // Code input & QR toggle row
                                if (isSignedIn) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = shareCode,
                                            onValueChange = { shareCode = it.take(10) },
                                            label = { Text("Super Share Code (3–10 chars)") },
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
                                            onClick = {
                                                haptics.tap()
                                                shareCode = generateSuperShareCode(8)
                                            },
                                            modifier = Modifier.size(48.dp).testTag("super_share_random_button")
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Randomize code", tint = SolarYellow)
                                        }
                                    }
                                }

                                // Show/Hide QR toggle + live QR Code generator card
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(18.dp))
                                        Text(
                                            if (isSignedIn) "Share QR Code" else "Offline QR Code",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = WarmCream
                                        )
                                    }
                                    TextButton(
                                        onClick = { showQrPreview = !showQrPreview },
                                        modifier = Modifier.testTag("toggle_qr_preview_button")
                                    ) {
                                        Text(if (showQrPreview) "Hide QR" else "Show QR", color = SkyBlue)
                                    }
                                }

                                val (qrPayload, qrLabel) = qrPayloadAndLabel
                                if (showQrPreview) {
                                    if (qrPayload.isNotBlank()) {
                                        QrCodeDisplayCard(
                                            payload = qrPayload,
                                            badgeLabel = qrLabel,
                                            displayCode = if (isSignedIn) shareCode.trim() else "",
                                            copiedFeedback = copiedFeedback,
                                            onCopyCode = {
                                                clipboard.setText(AnnotatedString(if (isSignedIn) shareCode.trim() else qrPayload))
                                                copiedFeedback = true
                                            }
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color(0xFF231E18),
                                            border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                qrLabel,
                                                color = WarmCream,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }

                                if (inlineError.isNotBlank()) {
                                    Text(inlineError, color = CoralTerracotta, style = MaterialTheme.typography.bodySmall)
                                }

                                if (isSignedIn) {
                                    Button(
                                        onClick = {
                                            val chosen = chosenPair
                                            if (chosen == null) {
                                                inlineError = "Select a note or folder to send."
                                                return@Button
                                            }
                                            if (shareCode.trim().length < 3) {
                                                inlineError = "Code must be 3–10 characters."
                                                return@Button
                                            }
                                            inlineError = ""
                                            stageMode = AirDropStageMode.SENDING
                                            stageTitle = "Beaming…"
                                            stageSubtitle = "Sharing '${chosen.first.title.ifBlank { "Item" }}'"
                                            stageCode = shareCode.trim()
                                            val kind = if (chosen.second) "folder" else "note"
                                            onSendSuperShare(shareCode.trim(), kind, chosen.first.title, listOf(chosen.first.id)) { res ->
                                                res.onSuccess { code ->
                                                    stageMode = AirDropStageMode.SENT
                                                    stageTitle = "Ready to Receive!"
                                                    stageSubtitle = "Friend can enter '$code' or scan the QR below."
                                                    stageCode = code
                                                }.onFailure { err ->
                                                    stageMode = AirDropStageMode.ERROR
                                                    stageTitle = "Beam Failed"
                                                    stageSubtitle = err.message ?: "Super Share failed."
                                                    stageCode = ""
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
                                }
                            }

                            1 -> {
                                // --- RECEIVE MODE ---
                                AirDropRadarView(
                                    selfLabel = nearbyManager.selfDisplayName,
                                    peers = nearbyPeers,
                                    isScanning = isNearbyScanning,
                                    statusNote = "Visible to nearby Bentoki devices on this Wi-Fi — keep open to receive",
                                    canTapPeers = false,
                                    onPeerClick = {}
                                )

                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        tab = 2
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.5.dp, SolarYellow.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("super_share_open_scanner_button")
                                ) {
                                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Scan Sender's QR Code", color = SolarYellow, fontWeight = FontWeight.Bold)
                                }

                                OutlinedTextField(
                                    value = receiveCode,
                                    onValueChange = { receiveCode = it },
                                    label = { Text("Enter code or paste BENTOKI:... payload") },
                                    placeholder = { Text("e.g. A7#kP2!z") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp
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

                                if (inlineError.isNotBlank()) {
                                    Text(inlineError, color = CoralTerracotta, style = MaterialTheme.typography.bodySmall)
                                }

                                Button(
                                    onClick = {
                                        val input = receiveCode.trim()
                                        if (input.length < 3) {
                                            inlineError = "Enter a 3–10 character code or paste a BENTOKI:... code."
                                            return@Button
                                        }
                                        triggerQrOrCodeReceive(input)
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

                            2 -> {
                                // --- SCAN QR MODE ---
                                QrScannerView(
                                    onQrDetected = { raw ->
                                        triggerQrOrCodeReceive(raw)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
