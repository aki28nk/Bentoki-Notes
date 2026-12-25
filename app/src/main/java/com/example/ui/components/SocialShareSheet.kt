package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.auth.GoogleSignInButton
import com.example.data.NoteDocument
import com.example.data.UsernameEntry
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics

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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var usernameQuery by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("editor") }
    var generatedLink by remember { mutableStateOf<String?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }
    val isOwner = note.ownerId == currentUserId

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Collaborators & Sharing", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        if (note.isSharedWithOthers()) "Shared • ${note.memberUids.size} / 25 people"
                        else "Private note — add friends to share",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (note.isSharedWithOthers()) SageGreen else Color(0xFF9C9CA8)
                    )
                    if (currentUsername.isNotBlank()) {
                        Text(
                            text = "Your nickname: @$currentUsername",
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
                            "Collaborator lookup, live co-editing, and share links require a Google account.",
                            color = Color(0xFFB5B5BE),
                            style = MaterialTheme.typography.bodyMedium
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = usernameQuery,
                        onValueChange = { usernameQuery = it },
                        label = { Text("Find @username") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("social_username_input"),
                        shape = RoundedCornerShape(18.dp),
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
                            onLookupUser(usernameQuery)
                        },
                        enabled = usernameQuery.isNotBlank(),
                        shape = CircleShape,
                        modifier = Modifier.height(52.dp).testTag("social_lookup_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141414))
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Find user")
                    }
                }

                if (!searchStatus.isNullOrBlank()) {
                    Text(
                        text = searchStatus,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (searchResult != null) SageGreen else CoralTerracotta
                    )
                }

                val displayResults = if (searchResults.isNotEmpty()) searchResults else listOfNotNull(searchResult)
                displayResults.forEach { found ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF1E1E26),
                        border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarCircle(photoRef = found.photoUrl, displayName = found.displayName, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(found.displayName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                    Text("@${found.username}", color = Color(0xFFA0A0AC), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedRole == "editor",
                                    onClick = { selectedRole = "editor" },
                                    label = { Text("Editor") }
                                )
                                FilterChip(
                                    selected = selectedRole == "viewer",
                                    onClick = { selectedRole = "viewer" },
                                    label = { Text("Viewer") }
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        haptics.success()
                                        onInviteUser(found, selectedRole)
                                        usernameQuery = ""
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141414))
                                ) {
                                    Text("Invite")
                                }
                            }
                        }
                    }
                }
            }

            if (note.collaboratorProfiles.isNotEmpty()) {
                Text("People with access", style = MaterialTheme.typography.labelLarge, color = Color(0xFFB5B5BE))
                note.collaboratorProfiles.forEach { person ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1D1D24))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarCircle(photoRef = person.photoUrl, displayName = person.displayName, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(person.displayName, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                            Text("@${person.username} • ${person.role}", color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                        }
                        if (isOwner && person.uid != note.ownerId) {
                            IconButton(onClick = {
                                haptics.tap()
                                onRemoveCollaborator(person.uid)
                            }) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = "Remove collaborator", tint = CoralTerracotta)
                            }
                        } else if (person.uid == note.ownerId) {
                            Text("Owner", color = SolarYellow, style = MaterialTheme.typography.labelSmall)
                        }
                    }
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
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("social_create_link_button"),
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
