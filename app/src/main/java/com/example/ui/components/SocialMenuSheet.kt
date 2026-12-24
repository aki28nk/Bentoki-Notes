package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.CollaboratorSummary
import com.example.data.NoteDocument
import com.example.data.UserProfile
import com.example.data.UsernameEntry
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.ui.theme.parseHexColor
import com.example.util.LocalHaptics

private val sharedNotePalette = listOf(
    "#F5EED8",
    "#E67550",
    "#F8D856",
    "#B8E068",
    "#9EC5E5"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialMenuSheet(
    profile: UserProfile?,
    currentUserId: String,
    isGuest: Boolean,
    sharedNotes: List<NoteDocument>,
    searchResults: List<UsernameEntry>,
    searchStatus: String?,
    isSearching: Boolean,
    onAuthSuccess: () -> Unit,
    onSaveNickname: (nickname: String, onDone: (Boolean, String?) -> Unit) -> Unit,
    onSearchNicknames: (query: String) -> Unit,
    onClearSearch: () -> Unit,
    onCreateSharedNote: (target: UsernameEntry, title: String, colorHex: String, role: String) -> Unit,
    onOpenNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nicknameDraft by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
    var nicknameFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var isSavingNickname by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf<UsernameEntry?>(null) }
    var sharedNoteTitle by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("editor") }
    var selectedColor by remember { mutableStateOf("#F5EED8") }
    var guestAuthError by remember { mutableStateOf<String?>(null) }

    // Known friends from existing shared notes
    val knownCollaborators = remember(sharedNotes, currentUserId) {
        val map = linkedMapOf<String, CollaboratorSummary>()
        sharedNotes.forEach { note ->
            note.collaboratorProfiles.forEach { p ->
                if (p.uid.isNotBlank() && p.uid != currentUserId) {
                    map.putIfAbsent(p.uid, p)
                }
            }
        }
        map.values.toList()
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearSearch()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF121216),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Social",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "Search people by @nickname & start a shared note",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9E9EA8)
                    )
                }
                IconButton(onClick = {
                    onClearSearch()
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close social menu", tint = Color(0xFFB5B5BE))
                }
            }

            if (isGuest) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SolarYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Sign in to use Social",
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarYellow
                        )
                        Text(
                            text = "Save your unique @nickname so friends can find you, search others, and co-edit shared notes in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmCream.copy(alpha = 0.88f)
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
                Spacer(modifier = Modifier.height(16.dp))
                return@Column
            }

            // 1. Your Saved Nickname Card
            Surface(
                shape = RoundedCornerShape(24.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircle(
                            photoRef = profile?.photoUrl,
                            displayName = profile?.displayName ?: "You",
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Your Nickname", style = MaterialTheme.typography.labelSmall, color = SolarYellow)
                            Text(
                                text = "@${profile?.username?.ifBlank { "set_nickname" } ?: "set_nickname"}",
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
                            modifier = Modifier.weight(1f).testTag("social_my_nickname_input"),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = SolarYellow,
                                unfocusedBorderColor = Color(0xFF34343C)
                            )
                        )
                        Button(
                            onClick = {
                                haptics.tap()
                                isSavingNickname = true
                                nicknameFeedback = null
                                onSaveNickname(nicknameDraft) { ok, msg ->
                                    isSavingNickname = false
                                    nicknameFeedback = ok to (msg ?: if (ok) "Nickname saved!" else "Could not save nickname")
                                    if (ok) haptics.success()
                                }
                            },
                            enabled = !isSavingNickname && nicknameDraft.trim().length >= 2,
                            shape = CircleShape,
                            modifier = Modifier.height(52.dp).testTag("social_save_nickname_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141414))
                        ) {
                            if (isSavingNickname) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF141414))
                            } else {
                                Icon(Icons.Rounded.Check, contentDescription = "Save nickname", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    nicknameFeedback?.let { (ok, message) ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ok) SageGreen else CoralTerracotta
                        )
                    }
                }
            }

            // 2. Search Users by Nickname
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Find by Nickname", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { q ->
                            searchQuery = q
                            if (q.isBlank()) {
                                onClearSearch()
                            } else {
                                onSearchNicknames(q)
                            }
                        },
                        placeholder = { Text("Search @nickname…") },
                        leadingIcon = {
                            Icon(Icons.Rounded.PersonSearch, contentDescription = null, tint = SkyBlue)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    onClearSearch()
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color(0xFF9C9CA8), modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("social_menu_search_input"),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = SkyBlue,
                            unfocusedBorderColor = Color(0xFF34343C)
                        )
                    )
                    Button(
                        onClick = {
                            haptics.tap()
                            onSearchNicknames(searchQuery)
                        },
                        enabled = searchQuery.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.height(52.dp).testTag("social_menu_search_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyBlue, contentColor = Color(0xFF141414))
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF141414))
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search")
                        }
                    }
                }

                if (!searchStatus.isNullOrBlank()) {
                    Text(
                        text = searchStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (searchResults.isNotEmpty()) SageGreen else Color(0xFF9C9CA8)
                    )
                }

                // Live matching users list
                searchResults.forEach { entry ->
                    val isSelected = selectedTarget?.userId == entry.userId
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) Color(0xFF232820) else Color(0xFF1B1B22),
                        border = BorderStroke(1.dp, if (isSelected) SageGreen else Color(0x22FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircle(
                                photoRef = entry.photoUrl,
                                displayName = entry.displayName.ifBlank { entry.username },
                                size = 42.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.displayName.ifBlank { "@${entry.username}" },
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${entry.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SolarYellow
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.tap()
                                    selectedTarget = if (isSelected) null else entry
                                    if (sharedNoteTitle.isBlank()) {
                                        sharedNoteTitle = "Note with @${entry.username}"
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.testTag("social_pick_user_${entry.username}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) SageGreen else WarmCream,
                                    contentColor = Color(0xFF141414)
                                )
                            ) {
                                Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSelected) "Selected" else "Share")
                            }
                        }
                    }
                }
            }

            // 3. Compose Shared Note with Selected User
            AnimatedVisibility(visible = selectedTarget != null) {
                selectedTarget?.let { target ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF1C201B),
                        border = BorderStroke(1.2.dp, SageGreen.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "New shared note with @${target.username}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SageGreen
                                )
                                IconButton(
                                    onClick = { selectedTarget = null },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = Color(0xFFB5B5BE), modifier = Modifier.size(16.dp))
                                }
                            }

                            OutlinedTextField(
                                value = sharedNoteTitle,
                                onValueChange = { sharedNoteTitle = it },
                                label = { Text("Note title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("social_shared_note_title"),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = SageGreen,
                                    unfocusedBorderColor = Color(0xFF343A34)
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = selectedRole == "editor",
                                    onClick = { selectedRole = "editor" },
                                    label = { Text("Can Edit") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SageGreen.copy(alpha = 0.25f),
                                        selectedLabelColor = SageGreen
                                    )
                                )
                                FilterChip(
                                    selected = selectedRole == "viewer",
                                    onClick = { selectedRole = "viewer" },
                                    label = { Text("View Only") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SkyBlue.copy(alpha = 0.25f),
                                        selectedLabelColor = SkyBlue
                                    )
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                sharedNotePalette.forEach { hex ->
                                    val c = parseHexColor(hex)
                                    val picked = selectedColor == hex
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (picked) 2.5.dp else 1.dp,
                                                color = if (picked) Color.White else Color(0x44FFFFFF),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                haptics.tick()
                                                selectedColor = hex
                                            }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.success()
                                    onCreateSharedNote(
                                        target,
                                        sharedNoteTitle.ifBlank { "Note with @${target.username}" },
                                        selectedColor,
                                        selectedRole
                                    )
                                    selectedTarget = null
                                    sharedNoteTitle = ""
                                    searchQuery = ""
                                    onClearSearch()
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("social_create_shared_note_button"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141414))
                            ) {
                                Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create & Open Shared Note", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 4. Friends you've already shared notes with
            if (knownCollaborators.isNotEmpty()) {
                Text("Recent Collaborators", style = MaterialTheme.typography.titleSmall, color = Color.White)
                knownCollaborators.forEach { friend ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF1B1B22))
                            .clickable {
                                haptics.tap()
                                val entry = UsernameEntry(
                                    id = friend.username,
                                    userId = friend.uid,
                                    displayName = friend.displayName,
                                    username = friend.username,
                                    photoUrl = friend.photoUrl
                                )
                                selectedTarget = entry
                                sharedNoteTitle = "Note with @${friend.username}"
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircle(photoRef = friend.photoUrl, displayName = friend.displayName, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(friend.displayName, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            Text("@${friend.username.ifBlank { "user" }}", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                        }
                        Text("New note", color = SageGreen, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 5. Your Shared Notes
            if (sharedNotes.isNotEmpty()) {
                Text("Shared Notes (${sharedNotes.size})", style = MaterialTheme.typography.titleSmall, color = Color.White)
                sharedNotes.take(6).forEach { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF1B1B22))
                            .clickable {
                                haptics.tap()
                                onClearSearch()
                                onDismiss()
                                onOpenNote(note.id)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(note.colorTheme))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title.ifBlank { "Untitled Shared Note" },
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val names = note.collaboratorProfiles
                                .filter { it.uid != currentUserId }
                                .joinToString(", ") { "@${it.username.ifBlank { it.displayName }}" }
                            if (names.isNotBlank()) {
                                Text(names, color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text("Open", color = WarmCream, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
