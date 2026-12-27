package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.auth.GoogleSignInButton
import com.example.data.CollaboratorSummary
import com.example.data.NoteDocument
import com.example.data.UserProfile
import com.example.data.UsernameEntry
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.IosPillButton
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.contrastingMutedInk
import com.example.ui.theme.parseHexColor
import com.example.util.LocalHaptics

private val socialNoteColors = listOf("#F5EED8", "#E67550", "#F8D856", "#B8E068", "#9EC5E5")

@Composable
fun SocialScreen(
    profile: UserProfile?,
    currentUserId: String,
    isGuest: Boolean,
    allNotes: List<NoteDocument>,
    searchResults: List<UsernameEntry>,
    searchStatus: String?,
    isSearching: Boolean,
    onAuthSuccess: () -> Unit,
    onSaveNickname: (String, (Boolean, String?) -> Unit) -> Unit,
    onSearchNicknames: (String) -> Unit,
    onClearSearch: () -> Unit,
    onCreateSharedNote: (target: UsernameEntry, title: String, colorHex: String, role: String) -> Unit,
    onCreateSharedNoteGroup: (targets: List<UsernameEntry>, title: String, colorHex: String, role: String) -> Unit = { targets, title, color, role ->
        targets.firstOrNull()?.let { onCreateSharedNote(it, title, color, role) }
    },
    onSharePersonalNote: (note: NoteDocument, target: UsernameEntry, role: String) -> Unit,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit,
    guestNumericId: String = "G-100001",
    onExportGuestShareCode: (NoteDocument) -> String = { "" },
    onImportGuestShareCode: (String, (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onOpenSuperShare: () -> Unit = {}
) {
    val haptics = LocalHaptics.current
    val context = LocalContext.current
    val view = LocalView.current
    SideEffect {
        var ctx: Context? = context
        var win: android.view.Window? = null
        while (ctx is ContextWrapper) {
            if (ctx is Activity) {
                win = ctx.window
                break
            }
            ctx = ctx.baseContext
        }
        val window = win ?: (ctx as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // SocialScreen is always dark ObsidianCanvas -> force crisp white status & nav bar icons
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
    }

    BackHandler {
        onClearSearch()
        onBack()
    }

    var nicknameDraft by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
    var nicknameFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isSavingNickname by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTargets by remember { mutableStateOf<List<UsernameEntry>>(emptyList()) }
    var selectedRole by remember { mutableStateOf("editor") }
    var newSharedTitle by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("#F5EED8") }
    var selectedPersonalNoteId by remember { mutableStateOf<String?>(null) }
    var guestAuthError by remember { mutableStateOf<String?>(null) }

    // Auto-populate @ suggestions immediately on open and as the user types
    LaunchedEffect(searchQuery, isGuest) {
        if (!isGuest) {
            delay(if (searchQuery.isBlank()) 120L else 260L)
            onSearchNicknames(searchQuery.trim().removePrefix("@"))
        }
    }

    val activeNotes = remember(allNotes) { allNotes.filter { !it.isTrashed() && it.noteType != "collection" } }
    val sharedNotes = remember(activeNotes) { activeNotes.filter { it.isSharedWithOthers() } }
    val personalNotes = remember(activeNotes, currentUserId) {
        activeNotes.filter { !it.isSharedWithOthers() && it.ownerId == currentUserId }
    }

    val knownCollaborators = remember(sharedNotes, currentUserId) {
        val map = linkedMapOf<String, CollaboratorSummary>()
        sharedNotes.forEach { n ->
            n.collaboratorProfiles.forEach { p ->
                if (p.uid.isNotBlank() && p.uid != currentUserId) {
                    map.putIfAbsent(p.uid, p)
                }
            }
        }
        map.values.toList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        // Dotted obsidian grid matching Home screen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 24.dp.toPx()
            val radius = 1.25.dp.toPx()
            var y = spacing * 0.5f
            while (y < size.height) {
                var x = spacing * 0.5f
                while (x < size.width) {
                    drawCircle(color = Color.White.copy(alpha = 0.06f), radius = radius, center = Offset(x, y))
                    x += spacing
                }
                y += spacing
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Pinned Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Notes",
                    onClick = {
                        onClearSearch()
                        onBack()
                    },
                    containerColor = Color(0xFF1F1F26),
                    iconColor = Color.White,
                    borderColor = Color(0x28FFFFFF),
                    visualSize = 42.dp,
                    iconSize = 20.dp,
                    iconAnimStyle = IconAnimStyle.BOUNCE,
                    testTag = "social_page_back_button"
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Social",
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "Share personal notes & collaborate live",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9E9EA8)
                    )
                }
                Surface(shape = CircleShape, color = SolarYellow.copy(alpha = 0.16f)) {
                    Text(
                        text = "${sharedNotes.size} Shared",
                        color = SolarYellow,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // AirDrop-style Super Share Card (Available to both Guests & Signed-In Users)
                Surface(
                    onClick = {
                        haptics.tap()
                        onOpenSuperShare()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1E1B2B),
                    border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("social_super_share_card")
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
                                .background(Color(0xFFA78BFA).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NearMe, contentDescription = "Super Share", tint = Color(0xFFC4B5FD))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Super Share", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            Text("Send or receive notes & folders using a 10-character code", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB5B5C6))
                        }
                        Surface(shape = CircleShape, color = Color(0xFFA78BFA).copy(alpha = 0.22f)) {
                            Text("Open", color = Color(0xFFE9D5FF), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }

                if (isGuest) {
                    var importCodeInput by remember { mutableStateOf("") }
                    var guestShareFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

                    // Numeric Guest ID Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1A1A21),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Your Guest ID", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                                Text(
                                    text = guestNumericId,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = "Share notes directly with any guest or signed-in friend",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9E9EA8)
                                )
                            }
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Guest ID", guestNumericId))
                                    guestShareFeedback = true to "Guest ID $guestNumericId copied"
                                },
                                shape = CircleShape,
                                color = SolarYellow.copy(alpha = 0.2f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Guest ID", tint = SolarYellow, modifier = Modifier.size(15.dp))
                                    Text("Copy ID", color = SolarYellow, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Guest-to-Guest Share Code Exporter
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1A1A21),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Share a Note (Guest to Guest)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "Pick any note below to generate a Bentoki Share Code and send it via WhatsApp, SMS, or clipboard.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9E9EA8)
                            )
                            val guestShareable = activeNotes.take(12)
                            if (guestShareable.isEmpty()) {
                                Text("Create a note first to share it.", style = MaterialTheme.typography.labelMedium, color = Color(0xFF9E9EA8))
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    guestShareable.forEach { n ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = Color(0xFF25252E),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = n.title.ifBlank { "Untitled Note" },
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    onClick = {
                                                        val code = onExportGuestShareCode(n)
                                                        if (code.isNotBlank()) {
                                                            haptics.success()
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Note", code))
                                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                                type = "text/plain"
                                                                putExtra(Intent.EXTRA_SUBJECT, "Bentoki Note from $guestNumericId")
                                                                putExtra(Intent.EXTRA_TEXT, "Open this shared note in Bentoki Notes (from $guestNumericId):\n$code")
                                                            }
                                                            context.startActivity(Intent.createChooser(send, "Share note"))
                                                            guestShareFeedback = true to "Copied & opened share sheet for \"${n.title.ifBlank { "Note" }}\""
                                                        }
                                                    },
                                                    shape = CircleShape,
                                                    color = SolarYellow,
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.IosShare, contentDescription = "Share note code", tint = Color(0xFF141416), modifier = Modifier.size(14.dp))
                                                        Text("Share", color = Color(0xFF141416), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Guest-to-Guest Import Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1A1A21),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Receive a Shared Note", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            OutlinedTextField(
                                value = importCodeInput,
                                onValueChange = { importCodeInput = it },
                                placeholder = { Text("Paste BENTOKI:... share code", color = Color(0xFF7B7B86)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = SolarYellow,
                                    unfocusedBorderColor = Color(0xFF3A3A44)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    haptics.tap()
                                    onImportGuestShareCode(importCodeInput) { ok, msg ->
                                        guestShareFeedback = ok to msg
                                        if (ok) {
                                            haptics.success()
                                            importCodeInput = ""
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416)),
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import Shared Note", fontWeight = FontWeight.Bold)
                            }
                            guestShareFeedback?.let { (ok, msg) ->
                                Text(
                                    text = msg,
                                    color = if (ok) SageGreen else CoralTerracotta,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    // Optional upgrade to Google Cloud Live Sync
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SolarYellow.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Want real-time cloud co-editing?", style = MaterialTheme.typography.titleSmall, color = SolarYellow)
                            Text(
                                "Sign in with Google to claim a permanent @nickname and sync live edits automatically across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmCream.copy(alpha = 0.85f)
                            )
                            val err = guestAuthError
                            if (err != null) {
                                Text(err, color = CoralTerracotta, style = MaterialTheme.typography.labelSmall)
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
                    Spacer(modifier = Modifier.height(24.dp))
                    return@Column
                }

                // 1. Your @nickname card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1A21),
                    border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircle(
                                photoRef = profile?.photoUrl,
                                displayName = profile?.displayName ?: "You",
                                size = 44.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Your Public Handle", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                                Text(
                                    "@${profile?.username?.ifBlank { "set_nickname" } ?: "set_nickname"}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nicknameDraft,
                                onValueChange = { raw ->
                                    nicknameDraft = raw.lowercase().replace(" ", "_").take(36)
                                    nicknameFeedback = null
                                },
                                label = { Text("Nickname") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = SolarYellow,
                                    unfocusedBorderColor = Color(0xFF34343D)
                                )
                            )
                            IosPillButton(
                                text = if (isSavingNickname) "…" else "Save",
                                enabled = !isSavingNickname && nicknameDraft.trim().length >= 2,
                                onClick = {
                                    isSavingNickname = true
                                    onSaveNickname(nicknameDraft) { ok, msg ->
                                        isSavingNickname = false
                                        if (msg != null) nicknameFeedback = ok to msg
                                    }
                                },
                                containerColor = WarmCream,
                                contentColor = Color(0xFF141416)
                            )
                        }
                        val feedback = nicknameFeedback
                        if (feedback != null) {
                            Text(
                                text = feedback.second,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (feedback.first) SageGreen else CoralTerracotta
                            )
                        }
                    }
                }

                // 2. Find People by @nickname
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A1A21),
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
                            Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = SkyBlue)
                            Text("Find Friends", style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search @nickname…") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("social_page_search_input"),
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = SkyBlue,
                                    unfocusedBorderColor = Color(0xFF34343D)
                                )
                            )
                            Button(
                                onClick = {
                                    haptics.tap()
                                    onSearchNicknames(searchQuery)
                                },
                                enabled = searchQuery.isNotBlank() && !isSearching,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue, contentColor = Color(0xFF141416))
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF141416))
                                } else {
                                    Text("Find", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (!searchStatus.isNullOrBlank()) {
                            Text(searchStatus, style = MaterialTheme.typography.labelSmall, color = Color(0xFF9C9CA8))
                        }

                        // Known friends shortcuts
                        if (knownCollaborators.isNotEmpty() && searchResults.isEmpty()) {
                            Text("Recent Connections", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                knownCollaborators.forEach { col ->
                                    val entry = UsernameEntry(
                                        id = col.username,
                                        userId = col.uid,
                                        displayName = col.displayName,
                                        username = col.username,
                                        photoUrl = col.photoUrl
                                    )
                                    val isSel = selectedTargets.any { it.userId == col.uid }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSel) SolarYellow.copy(alpha = 0.22f) else Color(0xFF25252D),
                                        border = BorderStroke(1.dp, if (isSel) SolarYellow else Color(0x28FFFFFF)),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.tick()
                                                selectedTargets = if (isSel) {
                                                    selectedTargets.filterNot { it.userId == col.uid }
                                                } else if (selectedTargets.size < 24) {
                                                    selectedTargets + entry
                                                } else selectedTargets
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AvatarCircle(photoRef = col.photoUrl, displayName = col.displayName, size = 24.dp, borderWidth = 1.dp)
                                            Text("@${col.username.ifBlank { col.displayName }}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }

                        searchResults.forEach { user ->
                            val isSel = selectedTargets.any { it.userId == user.userId }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSel) SolarYellow.copy(alpha = 0.16f) else Color(0xFF23232B),
                                border = BorderStroke(1.dp, if (isSel) SolarYellow else Color(0x22FFFFFF)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptics.tick()
                                        selectedTargets = if (isSel) {
                                            selectedTargets.filterNot { it.userId == user.userId }
                                        } else if (selectedTargets.size < 24) {
                                            selectedTargets + user
                                        } else selectedTargets
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarCircle(photoRef = user.photoUrl, displayName = user.displayName, size = 38.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                        Text("@${user.username}", color = SkyBlue, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = SolarYellow)
                                    } else {
                                        Text("Add", color = WarmCream, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        // Action panel once 1..24 friends are selected: Share Personal Note OR Create New Group Shared Note
                        AnimatedVisibility(visible = selectedTargets.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Group (${selectedTargets.size + 1} / 25 people incl. you)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = SolarYellow
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    selectedTargets.forEach { t ->
                                        Surface(
                                            shape = CircleShape,
                                            color = SolarYellow.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.5f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clickable { selectedTargets = selectedTargets.filterNot { it.userId == t.userId } }
                                                    .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text("@${t.username}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove @${t.username}", tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("editor" to "Editor (Can edit)", "viewer" to "Visitor (View only)").forEach { (rKey, rLabel) ->
                                        FilterChip(
                                            selected = selectedRole == rKey,
                                            onClick = { selectedRole = rKey },
                                            label = { Text(rLabel) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (rKey == "editor") SolarYellow else SkyBlue,
                                                selectedLabelColor = Color(0xFF141416)
                                            )
                                        )
                                    }
                                }

                                // Share an existing PERSONAL note to all selected friends!
                                if (personalNotes.isNotEmpty()) {
                                    val targetLabel = if (selectedTargets.size == 1) {
                                        "@${selectedTargets.first().username}"
                                    } else {
                                        "${selectedTargets.size} people"
                                    }
                                    Text(
                                        "Share a Personal Note with $targetLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SageGreen
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        personalNotes.take(15).forEach { pNote ->
                                            val chosen = selectedPersonalNoteId == pNote.id
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (chosen) SageGreen else parseHexColor(pNote.colorTheme).copy(alpha = 0.9f),
                                                border = BorderStroke(
                                                    if (chosen) 2.dp else 1.dp,
                                                    if (chosen) Color.White else Color.Transparent
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        haptics.tick()
                                                        selectedPersonalNoteId = if (chosen) null else pNote.id
                                                    }
                                            ) {
                                                Text(
                                                    text = pNote.title.ifBlank { "Untitled" },
                                                    color = if (chosen) Color(0xFF141416) else parseHexColor(pNote.colorTheme).contrastingInk(),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                    val noteToShare = personalNotes.firstOrNull { it.id == selectedPersonalNoteId }
                                    if (noteToShare != null) {
                                        Button(
                                            onClick = {
                                                haptics.success()
                                                selectedTargets.forEach { t ->
                                                    onSharePersonalNote(noteToShare, t, selectedRole)
                                                }
                                                selectedPersonalNoteId = null
                                            },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416))
                                        ) {
                                            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share '${noteToShare.title.ifBlank { "Note" }}' with $targetLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }

                                // Or create a brand-new shared note (supports 2–25 people!)
                                OutlinedTextField(
                                    value = newSharedTitle,
                                    onValueChange = { newSharedTitle = it },
                                    label = { Text("Or new shared note title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    socialNoteColors.forEach { hex ->
                                        val sel = selectedColor == hex
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(hex))
                                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape)
                                                .clickable { selectedColor = hex }
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        haptics.success()
                                        val fallbackTitle = if (selectedTargets.size == 1) {
                                            "Shared with @${selectedTargets.first().username}"
                                        } else {
                                            "Group Note (${selectedTargets.size + 1})"
                                        }
                                        onCreateSharedNoteGroup(
                                            selectedTargets,
                                            newSharedTitle.ifBlank { fallbackTitle },
                                            selectedColor,
                                            selectedRole
                                        )
                                        newSharedTitle = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141416))
                                ) {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (selectedTargets.size == 1) "Create Shared Note" else "Create Group Shared Note (${selectedTargets.size + 1})",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Shared Notes Feed with overlapping "Shared to" avatars (matches reference image!)
                Text(
                    text = "Shared Notes (${sharedNotes.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = WarmCream
                )
                if (sharedNotes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF191920),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No shared notes yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "Search a friend above to share a personal note or start a new one together.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9C9CA8)
                            )
                        }
                    }
                } else {
                    sharedNotes.forEach { note ->
                        val bg = parseHexColor(note.colorTheme)
                        val ink = bg.contrastingInk()
                        val muted = bg.contrastingMutedInk()
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = bg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable {
                                    haptics.tap()
                                    onOpenNote(note.id)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title.ifBlank { "Untitled Shared Note" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${note.memberUids.size} members • Live sync",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = muted
                                        )
                                    }
                                    val isNoteOwner = note.ownerId == currentUserId
                                    val myRole = when {
                                        isNoteOwner -> "Owner"
                                        currentUserId in note.editorUids -> "Editor"
                                        else -> "Visitor"
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (myRole == "Visitor") Color.Black.copy(alpha = 0.14f) else ink.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = myRole,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = ink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                SharedToAvatarStrip(
                                    note = note,
                                    ink = ink,
                                    ringColor = bg,
                                    onShareClick = { onOpenNote(note.id) }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }
}

/**
 * Matches the user's attached "Shared to" reference image:
 * "Shared to" label + overlapping circular collaborator photo avatars + overlapping circular share button.
 */
@Composable
fun SharedToAvatarStrip(
    note: NoteDocument,
    ink: Color,
    ringColor: Color,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profiles = note.collaboratorProfiles
    val displayProfiles = if (profiles.isNotEmpty()) profiles.take(4) else emptyList()
    val extraCount = (maxOf(note.memberUids.size, profiles.size) - displayProfiles.size).coerceAtLeast(0)
    val fallbackCount = if (displayProfiles.isEmpty()) note.memberUids.size.coerceAtLeast(1) else 0

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Shared to",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = ink.copy(alpha = 0.85f)
        )
        Box(modifier = Modifier.height(38.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                var nextIdx = 0
                if (displayProfiles.isNotEmpty()) {
                    displayProfiles.forEachIndexed { idx, col ->
                        AvatarCircle(
                            photoRef = col.photoUrl,
                            displayName = col.displayName.ifBlank { col.username.ifBlank { "M" } },
                            size = 36.dp,
                            borderColor = ringColor,
                            borderWidth = 2.dp,
                            modifier = Modifier
                                .offset(x = (-idx * 10).dp)
                                .zIndex((12 - idx).toFloat())
                        )
                    }
                    nextIdx = displayProfiles.size
                    if (extraCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF282832),
                            border = BorderStroke(2.dp, ringColor),
                            modifier = Modifier
                                .size(36.dp)
                                .offset(x = (-nextIdx * 10).dp)
                                .zIndex(4f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                        nextIdx++
                    }
                } else {
                    repeat(fallbackCount.coerceAtMost(2)) { idx ->
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF008B9F),
                            border = BorderStroke(2.dp, ringColor),
                            modifier = Modifier
                                .size(36.dp)
                                .offset(x = (-idx * 10).dp)
                                .zIndex((10 - idx).toFloat())
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (idx == 0) "M" else "+${(note.memberUids.size - 1).coerceAtLeast(1)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    nextIdx = fallbackCount.coerceAtMost(2)
                }
                Surface(
                    shape = CircleShape,
                    color = ink.copy(alpha = 0.2f),
                    border = BorderStroke(2.dp, ringColor),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .offset(x = (-nextIdx * 10).dp)
                        .zIndex(1f)
                        .clip(CircleShape)
                        .clickable { onShareClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = "Manage sharing",
                            tint = ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
