package com.example.data

import com.google.firebase.Timestamp

object GuestWorkspaceSeed {
    const val GUEST_USER_ID = "guest_local"

    fun initialProfile(): UserProfile = UserProfile(
        id = GUEST_USER_ID,
        userId = GUEST_USER_ID,
        email = "",
        displayName = "Guest",
        username = "guest",
        bio = "",
        photoUrl = "",
        createdAt = Timestamp.now(),
        updatedAt = Timestamp.now()
    )

    fun initialCategories(): List<NoteCategory> = emptyList()

    fun initialNotes(): List<NoteDocument> = emptyList()
}
