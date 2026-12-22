package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MoonshipRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String = auth.currentUser?.uid
        ?: throw IllegalStateException("Please sign in with Google to sync with Bentoki Notes Cloud.")

    private fun sanitizeId(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40).ifBlank { "user" }

    // --- Real-time Streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeCategories(userId: String): Flow<List<NoteCategory>> =
        db.collection("users").document(userId).collection("categories")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NoteCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/categories")
                }
                throw error
            }

    fun observeNotes(userId: String): Flow<List<NoteDocument>> =
        db.collection("notes")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NoteDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<NoteDocument> { it.pinned }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "notes")
                }
                throw error
            }

    // --- Profile & Username Lookup ---

    suspend fun ensureUserProfileInitialized(userId: String): Result<Unit> = try {
        val uid = requireUserId()
        check(uid == userId) { "Account changed" }
        val userDoc = db.collection("users").document(uid)
        val snap = userDoc.get().await()
        val firebaseUser = auth.currentUser
        if (!snap.exists()) {
            val email = firebaseUser?.email?.ifBlank { "$uid@bentoki.app" } ?: "$uid@bentoki.app"
            val displayName = firebaseUser?.displayName?.ifBlank { "Bentoki Creator" } ?: "Bentoki Creator"
            val baseHandle = sanitizeId(email.substringBefore("@").ifBlank { displayName }).take(24)
            val uniqueHandle = "${baseHandle}_${uid.take(4).lowercase()}"

            val profilePayload = mapOf(
                "userId" to uid,
                "email" to email,
                "displayName" to displayName,
                "username" to uniqueHandle,
                "bio" to "Building ideas in Bentoki Notes.",
                "photoUrl" to (firebaseUser?.photoUrl?.toString() ?: ""),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userDoc.set(profilePayload).await()

            val usernameDoc = db.collection("usernames").document(uniqueHandle)
            if (!usernameDoc.get().await().exists()) {
                usernameDoc.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "username" to uniqueHandle,
                        "photoUrl" to (firebaseUser?.photoUrl?.toString() ?: ""),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId")
        Result.failure(e)
    }

    suspend fun updateUserProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String,
        previousUsername: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanName = displayName.trim().take(80).ifBlank { "Bentoki User" }
        val cleanHandle = sanitizeId(username).take(36)
        require(cleanHandle.length >= 2) { "Username must be at least 2 characters" }
        val cleanBio = bio.trim().take(240)
        val cleanPhoto = photoUrl.take(1024)

        val userRef = db.collection("users").document(uid)
        userRef.update(
            mapOf(
                "displayName" to cleanName,
                "username" to cleanHandle,
                "bio" to cleanBio,
                "photoUrl" to cleanPhoto,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val newEntryRef = db.collection("usernames").document(cleanHandle)
        val existingEntry = newEntryRef.get().await()
        if (existingEntry.exists() && existingEntry.getString("userId") == uid) {
            newEntryRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "photoUrl" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else if (!existingEntry.exists()) {
            newEntryRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "photoUrl" to cleanPhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val oldKey = sanitizeId(previousUsername)
            if (oldKey.isNotBlank() && oldKey != cleanHandle) {
                val oldRef = db.collection("usernames").document(oldKey)
                val oldSnap = oldRef.get().await()
                if (oldSnap.exists() && oldSnap.getString("userId") == uid) {
                    oldRef.delete().await()
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun findUserByUsername(rawUsername: String): Result<UsernameEntry?> = try {
        requireUserId()
        val key = sanitizeId(rawUsername.removePrefix("@"))
        if (key.length < 2) return Result.success(null)
        val snap = db.collection("usernames").document(key).get().await()
        val entry = if (snap.exists()) {
            snap.toObject(UsernameEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(entry)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "usernames/$rawUsername")
        Result.failure(e)
    }

    // --- Categories ---

    suspend fun createCategory(name: String, emoji: String, colorHex: String, aiGenerated: Boolean = false): Result<String> = try {
        val uid = requireUserId()
        val cleanName = name.trim().take(40)
        require(cleanName.isNotEmpty()) { "Category name cannot be empty" }
        val slug = sanitizeId(cleanName).take(40)
        val docRef = db.collection("users").document(uid).collection("categories").document(slug)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "emoji" to emoji.take(16).ifBlank { "📝" },
                    "colorHex" to colorHex.take(16),
                    "aiGenerated" to aiGenerated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "slug" to slug,
                    "emoji" to emoji.take(16).ifBlank { "📝" },
                    "colorHex" to colorHex.take(16),
                    "aiGenerated" to aiGenerated,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(slug)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/categories")
        Result.failure(e)
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("categories").document(categoryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/categories/$categoryId")
        Result.failure(e)
    }

    // --- Notes CRUD ---

    suspend fun createNote(
        title: String,
        noteType: String = "text",
        colorTheme: String = "#F5EED8",
        categoryId: String? = null,
        parentCollectionId: String? = null,
        emojiBadge: String? = null,
        coverImageRef: String? = null,
        blocks: List<NoteBlock> = emptyList(),
        checklistItems: List<ChecklistItem> = emptyList(),
        aiSummary: String? = null,
        important: Boolean = false
    ): Result<String> = try {
        val uid = requireUserId()
        val docRef = db.collection("notes").document()
        val payload = mutableMapOf<String, Any>(
            "ownerId" to uid,
            "memberUids" to listOf(uid),
            "editorUids" to listOf(uid),
            "viewerUids" to emptyList<String>(),
            "collaboratorProfiles" to emptyList<Map<String, Any>>(),
            "title" to title.trim().take(200),
            "noteType" to noteType,
            "colorTheme" to colorTheme.take(16),
            "favorite" to false,
            "important" to important,
            "pinned" to false,
            "slidePagesEnabled" to false,
            "pageCount" to 1,
            "blocks" to blocks.map { it.toFirestoreMap() },
            "checklistItems" to checklistItems.map { it.toFirestoreMap() },
            "strokes" to emptyList<Map<String, Any>>(),
            "shapes" to emptyList<Map<String, Any>>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        parentCollectionId?.takeIf { it.isNotBlank() }?.let { payload["parentCollectionId"] = it }
        categoryId?.takeIf { it.isNotBlank() }?.let { payload["categoryId"] = it }
        emojiBadge?.takeIf { it.isNotBlank() }?.let { payload["emojiBadge"] = it }
        coverImageRef?.takeIf { it.isNotBlank() }?.let { payload["coverImageRef"] = it }
        aiSummary?.takeIf { it.isNotBlank() }?.let { payload["aiSummary"] = it.take(2000) }

        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "notes")
        Result.failure(e)
    }

    suspend fun saveNoteContent(note: NoteDocument): Result<Unit> = try {
        val uid = requireUserId()
        require(note.id.isNotBlank()) { "Note ID required" }
        val isOwner = note.ownerId == uid
        val payload = mutableMapOf<String, Any>(
            "title" to note.title.take(200),
            "colorTheme" to note.colorTheme.take(16),
            "slidePagesEnabled" to note.slidePagesEnabled,
            "pageCount" to note.pageCount.coerceIn(1, 50),
            "blocks" to note.blocks.take(200).map { it.toFirestoreMap() },
            "checklistItems" to note.checklistItems.take(150).map { it.toFirestoreMap() },
            "strokes" to note.strokes.take(400).map { it.toFirestoreMap() },
            "shapes" to note.shapes.take(120).map { it.toFirestoreMap() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        note.emojiBadge?.let { payload["emojiBadge"] = it.take(16) }
        note.coverImageRef?.let { payload["coverImageRef"] = it.take(1024) }
        note.aiSummary?.let { payload["aiSummary"] = it.take(2000) }
        note.aiConfidence?.let { payload["aiConfidence"] = it.coerceIn(0.0, 1.0) }

        if (isOwner) {
            payload["favorite"] = note.favorite
            payload["important"] = note.important
            payload["pinned"] = note.pinned
            note.categoryId?.let { payload["categoryId"] = it.take(128) }
            note.parentCollectionId?.let { payload["parentCollectionId"] = it.take(128) }
        }

        db.collection("notes").document(note.id).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/${note.id}")
        Result.failure(e)
    }

    suspend fun toggleFavorite(note: NoteDocument): Result<Unit> = updateOwnerFlags(
        note.id,
        mapOf("favorite" to !note.favorite, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun toggleImportant(note: NoteDocument): Result<Unit> = updateOwnerFlags(
        note.id,
        mapOf("important" to !note.important, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun togglePinned(note: NoteDocument): Result<Unit> = updateOwnerFlags(
        note.id,
        mapOf("pinned" to !note.pinned, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun updateChecklist(noteId: String, items: List<ChecklistItem>): Result<Unit> = try {
        requireUserId()
        db.collection("notes").document(noteId).update(
            mapOf(
                "checklistItems" to items.take(150).map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/$noteId")
        Result.failure(e)
    }

    suspend fun updateNoteCategory(noteId: String, categoryId: String, summary: String?, confidence: Double?): Result<Unit> = try {
        requireUserId()
        val payload = mutableMapOf<String, Any>(
            "categoryId" to categoryId.take(128),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!summary.isNullOrBlank()) payload["aiSummary"] = summary.take(2000)
        if (confidence != null) payload["aiConfidence"] = confidence.coerceIn(0.0, 1.0)
        db.collection("notes").document(noteId).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/$noteId")
        Result.failure(e)
    }

    suspend fun softDeleteNote(noteId: String): Result<Unit> = updateOwnerFlags(
        noteId,
        mapOf("deletedAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun restoreNote(noteId: String): Result<Unit> = updateOwnerFlags(
        noteId,
        mapOf("deletedAt" to FieldValue.delete(), "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun permanentlyDeleteNote(noteId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notes").document(noteId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "notes/$noteId")
        Result.failure(e)
    }

    private suspend fun updateOwnerFlags(noteId: String, map: Map<String, Any>): Result<Unit> = try {
        requireUserId()
        db.collection("notes").document(noteId).update(map).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/$noteId")
        Result.failure(e)
    }

    // --- Social Collaboration & Share Links ---

    suspend fun addCollaborator(note: NoteDocument, user: UsernameEntry, role: String): Result<Unit> = try {
        val uid = requireUserId()
        check(note.ownerId == uid) { "Only the owner can invite collaborators" }
        require(role == "editor" || role == "viewer") { "Invalid role" }

        val updatedMembers = (note.memberUids + user.userId).distinct().take(25)
        val updatedEditors = if (role == "editor") {
            (note.editorUids + user.userId).distinct().take(25)
        } else {
            note.editorUids.filter { it != user.userId || it == note.ownerId }
        }
        val updatedViewers = if (role == "viewer") {
            (note.viewerUids + user.userId).distinct().take(25)
        } else {
            note.viewerUids.filter { it != user.userId }
        }
        val updatedProfiles = (note.collaboratorProfiles.filter { it.uid != user.userId } +
            CollaboratorSummary(
                uid = user.userId,
                displayName = user.displayName,
                username = user.username,
                photoUrl = user.photoUrl,
                role = role
            )).take(25)

        db.collection("notes").document(note.id).update(
            mapOf(
                "memberUids" to updatedMembers,
                "editorUids" to updatedEditors,
                "viewerUids" to updatedViewers,
                "collaboratorProfiles" to updatedProfiles.map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/${note.id}")
        Result.failure(e)
    }

    suspend fun removeCollaborator(note: NoteDocument, targetUid: String): Result<Unit> = try {
        val uid = requireUserId()
        check(note.ownerId == uid && targetUid != uid) { "Cannot remove owner" }
        db.collection("notes").document(note.id).update(
            mapOf(
                "memberUids" to note.memberUids.filter { it != targetUid },
                "editorUids" to note.editorUids.filter { it != targetUid },
                "viewerUids" to note.viewerUids.filter { it != targetUid },
                "collaboratorProfiles" to note.collaboratorProfiles.filter { it.uid != targetUid }.map { it.toFirestoreMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/${note.id}")
        Result.failure(e)
    }

    suspend fun createShareLink(note: NoteDocument, role: String): Result<String> = try {
        val uid = requireUserId()
        check(note.ownerId == uid) { "Only owner can generate share links" }
        val token = "ms_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("share_links").document(token).set(
            mapOf(
                "noteId" to note.id,
                "ownerId" to uid,
                "role" to if (role == "editor") "editor" else "viewer",
                "noteTitle" to note.title.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(token)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "share_links")
        Result.failure(e)
    }
}

