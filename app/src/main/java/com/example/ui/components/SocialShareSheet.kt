package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.auth.GoogleSignInButton
import com.example.data.NoteDocument
import com.example.data.UsernameEntry
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialShareSheet(
    note: NoteDocument,
    currentUserId: String,
    currentUsername: String = "",
    isGuest: Boolean = false,
    onAuthSuccess: () -> Unit = {},
    searchResult: UsernameEntry?,
    searchResults: List<UsernameEntry> = emptyList(),
    searchStatus: String?,
    onLookupUser: (String) -> Unit,
    onInviteUser: (UsernameEntry, String) -> Unit,
    onRemoveCollaborator: (String) -> Unit,
    onGenerateShareLink: (role: String, onToken: (String) -> Unit) -> Unit,
    onLeaveGroup: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var usernameQuery by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("editor") } // "editor" or "viewer" (labeled Visitor)
    var generatedLink by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    val selectedUsers = remember { mutableStateListOf<UsernameEntry>() }
    val isOwner = note.ownerId == currentUserId

    // Auto-display @ suggestions as the user types (and on initial open!)
    LaunchedEffect(usernameQuery, isGuest, isOwner) {
        if (!isGuest && isOwner) {
            delay(220)
            onLookupUser(usernameQuery)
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
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Collaborators & Sharing", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text(
                        if (note.isSharedWithOthers()) "Shared • ${note.memberUids.size} / 25 people"
                        else "Private note — invite friends to collaborate",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (note.isSharedWithOthers()) SageGreen else Color(0xFF9C9CA8)
                    )
                    if (currentUsername.isNotBlank()) {
                        Text(
                            text = "Your handle: @$currentUsername",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarYellow
                        )
                    }
                }
            }

            if (isGuest) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF1D1D24),
                    border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sign in to share & co-edit", color = SolarYellow, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Multi-person invites, live co-editing, and Super Share require a Google account.",
                            color = Color(0xFFB5B5BE),
                            style = MaterialTheme.typography.bodySmall
                        )
                        val err = authError
                        if (err != null) {
                            Text(err, color = CoralTerracotta, style = MaterialTheme.typography.labelSmall)
                        }
                        GoogleSignInButton(
                            onAuthSuccess = {
                                authError = null
                                onAuthSuccess()
                            },
                            onAuthError = { authError = it }
                        )
                    }
                }
            } else if (isOwner) {
                // Distinct Editor vs Visitor selector with clear descriptions
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1C1C24),
                    border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Invite Role", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = WarmCream)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedRole == "editor",
                                onClick = { selectedRole = "editor" },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Editor") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SageGreen,
                                    selectedLabelColor = Color(0xFF141416),
                                    selectedLeadingIconColor = Color(0xFF141416),
                                    labelColor = WarmCream
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = selectedRole == "viewer",
                                onClick = { selectedRole = "viewer" },
                                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Visitor") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyBlue,
                                    selectedLabelColor = Color(0xFF141416),
                                    selectedLeadingIconColor = Color(0xFF141416),
                                    labelColor = WarmCream
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = if (selectedRole == "editor") {
                                "Editors can edit text, add drawings, images, voice memos, and checklists."
                            } else {
                                "Visitors have read-only access and can view the shared note without editing."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedRole == "editor") SageGreen else SkyBlue
                        )
                    }
                }

                // Auto-suggest @ search bar
                OutlinedTextField(
                    value = usernameQuery,
                    onValueChange = { usernameQuery = it },
                    label = { Text("Type @username to see suggestions") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SolarYellow) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("social_username_input"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = SolarYellow,
                        unfocusedBorderColor = Color(0xFF34343C)
                    )
                )

                if (!searchStatus.isNullOrBlank()) {
                    Text(
                        text = searchStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (searchResults.isNotEmpty() || searchResult != null) SageGreen else Color(0xFF9C9CA8)
                    )
                }

                val displayResults = if (searchResults.isNotEmpty()) searchResults else listOfNotNull(searchResult)
                displayResults.forEach { found ->
                    val alreadyMember = found.userId in note.memberUids
                    val isSelected = selectedUsers.any { it.userId == found.userId }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) Color(0xFF213028) else Color(0xFF1E1E26),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) SageGreen else Color(0x22FFFFFF)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !alreadyMember) {
                                haptics.tick()
                                if (isSelected) selectedUsers.removeAll { it.userId == found.userId }
                                else selectedUsers.add(found)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarCircle(photoRef = found.photoUrl, displayName = found.displayName, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(found.displayName, color = Color.White, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text("@${found.username}", color = SolarYellow, style = MaterialTheme.typography.labelSmall)
                            }
                            if (alreadyMember) {
                                Text("Added", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9C9CA8))
                            } else {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Selected" else "Select user",
                                    tint = if (isSelected) SageGreen else Color(0xFF7D7D8C),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedUsers.isNotEmpty()) {
                    Button(
                        onClick = {
                            haptics.success()
                            val toInvite = selectedUsers.toList()
                            toInvite.forEach { user -> onInviteUser(user, selectedRole) }
                            selectedUsers.clear()
                            usernameQuery = ""
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("social_invite_selected_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedRole == "editor") SageGreen else SkyBlue,
                            contentColor = Color(0xFF141416)
                        )
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Invite ${selectedUsers.size} as ${if (selectedRole == "editor") "Editor" else "Visitor"}${if (selectedUsers.size > 1) "s" else ""}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (note.collaboratorProfiles.isNotEmpty()) {
                Text("People with access", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB5B5BE))
                note.collaboratorProfiles.forEach { person ->
                    val isEditorRole = person.uid == note.ownerId || person.role == "editor" || person.uid in note.editorUids
                    val roleLabel = when {
                        person.uid == note.ownerId -> "Owner"
                        isEditorRole -> "Editor"
                        else -> "Visitor"
                    }
                    val roleColor = when {
                        person.uid == note.ownerId -> SolarYellow
                        isEditorRole -> SageGreen
                        else -> SkyBlue
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1D1D24))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircle(photoRef = person.photoUrl, displayName = person.displayName, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.displayName, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                            Text("@${person.username}", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                        }
                        Surface(
                            shape = CircleShape,
                            color = roleColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = roleLabel,
                                color = roleColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (isOwner && person.uid != note.ownerId) {
                            IconButton(onClick = {
                                haptics.tap()
                                onRemoveCollaborator(person.uid)
                            }) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove collaborator", tint = CoralTerracotta)
                            }
                        }
                    }
                }
            }

            // Leave Group button for non-owner collaborators inside shared notes!
            if (!isGuest && !isOwner && note.isSharedWithOthers()) {
                OutlinedButton(
                    onClick = {
                        haptics.tap()
                        onLeaveGroup()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("social_leave_group_button"),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CoralTerracotta.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralTerracotta)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leave Group", fontWeight = FontWeight.Bold)
                }
            }

            if (!isGuest && isOwner) {
                Button(
                    onClick = {
                        haptics.tap()
                        onGenerateShareLink(selectedRole) { token ->
                            val url = "bentoki://note/${note.id}?token=$token"
                            generatedLink = url
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes Invite Link", url))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("social_create_link_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282832), contentColor = WarmCream)
                ) {
                    Icon(Icons.Rounded.Link, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create & Copy Invite Link")
                }
                if (generatedLink != null) {
                    Text("Copied: $generatedLink", color = SolarYellow, style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
