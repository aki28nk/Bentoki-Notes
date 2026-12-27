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
import java.security.MessageDigest
import java.util.UUID

const val PRIMARY_OWNER_EMAIL = "spectralfoodsaversidp@gmail.com"
private const val ADMIN_CODE_DOMAIN = "bentoki_admin_v1:"
private const val SUPER_SHARE_DOMAIN = "bentoki_supershare_v1:"

fun hashAdminSecretCode(rawCode: String): String {
    val normalized = rawCode.trim()
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("$ADMIN_CODE_DOMAIN$normalized".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

fun hashSuperShareCode(rawCode: String): String {
    val normalized = rawCode.trim()
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("$SUPER_SHARE_DOMAIN$normalized".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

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
        } else {
            // Backfill public nickname lookup for existing users if missing
            val existingHandle = sanitizeId(snap.getString("username") ?: "")
            if (existingHandle.length >= 2) {
                val usernameDoc = db.collection("usernames").document(existingHandle)
                if (!usernameDoc.get().await().exists()) {
                    usernameDoc.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to (snap.getString("displayName")?.ifBlank { "Bentoki Creator" } ?: "Bentoki Creator"),
                            "username" to existingHandle,
                            "photoUrl" to (snap.getString("photoUrl") ?: ""),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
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
        val cleanHandle = sanitizeId(username.removePrefix("@")).take(36)
        require(cleanHandle.length >= 2) { "Nickname must be at least 2 characters (letters, numbers, _ or -)." }
        val cleanBio = bio.trim().take(240)
        val cleanPhoto = photoUrl.take(1024)

        val newEntryRef = db.collection("usernames").document(cleanHandle)
        val existingEntry = newEntryRef.get().await()
        if (existingEntry.exists() && existingEntry.getString("userId") != uid) {
            return Result.failure(IllegalStateException("Nickname '@$cleanHandle' is already taken."))
        }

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

        if (existingEntry.exists() && existingEntry.getString("userId") == uid) {
            newEntryRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "photoUrl" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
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
            val oldKey = sanitizeId(previousUsername.removePrefix("@"))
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

    suspend fun searchUsersByNickname(rawQuery: String): Result<List<UsernameEntry>> = try {
        val uid = requireUserId()
        val rawClean = rawQuery.removePrefix("@").trim()
        if (rawClean.isBlank()) {
            // Auto-suggest recent/available handles when user types "@" or focuses search
            val snap = db.collection("usernames")
                .limit(12)
                .get()
                .await()
            val list = snap.toObjects(UsernameEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.userId.isNotBlank() && it.userId != uid }
            return Result.success(list)
        }
        val prefix = sanitizeId(rawClean)
        if (prefix.isBlank()) return Result.success(emptyList())

        val results = linkedMapOf<String, UsernameEntry>()

        // 1. Try exact doc match first so exact nicknames appear at top
        if (prefix.length >= 2) {
            val exactSnap = db.collection("usernames").document(prefix).get().await()
            if (exactSnap.exists()) {
                exactSnap.toObject(UsernameEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.takeIf { it.userId.isNotBlank() && it.userId != uid }
                    ?.let { results[it.userId] = it }
            }
        }

        // 2. Bounded prefix query on public PII-free /usernames collection
        val querySnap = db.collection("usernames")
            .orderBy("username")
            .startAt(prefix)
            .endAt("$prefix\uf8ff")
            .limit(12)
            .get()
            .await()

        querySnap.toObjects(UsernameEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.userId.isNotBlank() && it.userId != uid }
            .forEach { entry -> results.putIfAbsent(entry.userId, entry) }

        Result.success(results.values.toList())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "usernames")
        Result.failure(e)
    }

    suspend fun createSharedNote(
        title: String,
        colorTheme: String,
        collaborator: UsernameEntry,
        role: String,
        ownerProfile: UserProfile?
    ): Result<String> = try {
        val uid = requireUserId()
        require(collaborator.userId.isNotBlank() && collaborator.userId != uid) {
            "Choose another user to share this note with."
        }
        val cleanRole = if (role == "viewer") "viewer" else "editor"
        val docRef = db.collection("notes").document()
        val memberUids = listOf(uid, collaborator.userId).distinct().take(25)
        val editorUids = if (cleanRole == "editor") memberUids else listOf(uid)
        val viewerUids = if (cleanRole == "viewer") listOf(collaborator.userId) else emptyList()

        val ownerSummary = CollaboratorSummary(
            uid = uid,
            displayName = ownerProfile?.displayName?.ifBlank { auth.currentUser?.displayName ?: "Owner" }
                ?: (auth.currentUser?.displayName ?: "Owner"),
            username = ownerProfile?.username ?: "",
            photoUrl = ownerProfile?.photoUrl?.ifBlank { auth.currentUser?.photoUrl?.toString() ?: "" }
                ?: (auth.currentUser?.photoUrl?.toString() ?: ""),
            role = "editor"
        )
        val collaboratorSummary = CollaboratorSummary(
            uid = collaborator.userId,
            displayName = collaborator.displayName.ifBlank { "@${collaborator.username}" },
            username = collaborator.username,
            photoUrl = collaborator.photoUrl,
            role = cleanRole
        )

        val payload = mapOf(
            "ownerId" to uid,
            "memberUids" to memberUids,
            "editorUids" to editorUids,
            "viewerUids" to viewerUids,
            "collaboratorProfiles" to listOf(ownerSummary.toFirestoreMap(), collaboratorSummary.toFirestoreMap()),
            "title" to title.trim().take(200).ifBlank { "Shared with @${collaborator.username}" },
            "noteType" to "text",
            "paperStyle" to "default",
            "colorTheme" to colorTheme.take(16).ifBlank { "#F5EED8" },
            "favorite" to false,
            "important" to false,
            "pinned" to false,
            "slidePagesEnabled" to false,
            "pageCount" to 1,
            "blocks" to emptyList<Map<String, Any>>(),
            "checklistItems" to emptyList<Map<String, Any>>(),
            "strokes" to emptyList<Map<String, Any>>(),
            "shapes" to emptyList<Map<String, Any>>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "notes")
        Result.failure(e)
    }

    suspend fun createSharedNoteGroup(
        title: String,
        colorTheme: String,
        collaborators: List<UsernameEntry>,
        role: String,
        ownerProfile: UserProfile?
    ): Result<String> = try {
        val uid = requireUserId()
        val cleanTargets = collaborators
            .filter { it.userId.isNotBlank() && it.userId != uid }
            .distinctBy { it.userId }
            .take(24)
        require(cleanTargets.isNotEmpty()) {
            "Choose at least one friend to share this note with."
        }
        val cleanRole = if (role == "viewer") "viewer" else "editor"
        val docRef = db.collection("notes").document()
        val memberUids = (listOf(uid) + cleanTargets.map { it.userId }).distinct().take(25)
        val editorUids = if (cleanRole == "editor") memberUids else listOf(uid)
        val viewerUids = if (cleanRole == "viewer") cleanTargets.map { it.userId } else emptyList()

        val ownerSummary = CollaboratorSummary(
            uid = uid,
            displayName = ownerProfile?.displayName?.ifBlank { auth.currentUser?.displayName ?: "Owner" }
                ?: (auth.currentUser?.displayName ?: "Owner"),
            username = ownerProfile?.username ?: "",
            photoUrl = ownerProfile?.photoUrl?.ifBlank { auth.currentUser?.photoUrl?.toString() ?: "" }
                ?: (auth.currentUser?.photoUrl?.toString() ?: ""),
            role = "editor"
        )
        val targetSummaries = cleanTargets.map { c ->
            CollaboratorSummary(
                uid = c.userId,
                displayName = c.displayName.ifBlank { "@${c.username}" },
                username = c.username,
                photoUrl = c.photoUrl,
                role = cleanRole
            )
        }
        val defaultTitle = if (cleanTargets.size == 1) {
            "Shared with @${cleanTargets.first().username}"
        } else {
            "Group Note (${cleanTargets.size + 1})"
        }

        val payload = mapOf(
            "ownerId" to uid,
            "memberUids" to memberUids,
            "editorUids" to editorUids,
            "viewerUids" to viewerUids,
            "collaboratorProfiles" to (listOf(ownerSummary) + targetSummaries).take(25).map { it.toFirestoreMap() },
            "title" to title.trim().take(200).ifBlank { defaultTitle },
            "noteType" to "text",
            "paperStyle" to "default",
            "colorTheme" to colorTheme.take(16).ifBlank { "#F5EED8" },
            "favorite" to false,
            "important" to false,
            "pinned" to false,
            "slidePagesEnabled" to false,
            "pageCount" to 1,
            "blocks" to emptyList<Map<String, Any>>(),
            "checklistItems" to emptyList<Map<String, Any>>(),
            "strokes" to emptyList<Map<String, Any>>(),
            "shapes" to emptyList<Map<String, Any>>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "notes")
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
            "paperStyle" to "default",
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
        val allowedPaperStyles = setOf(
            "default", "a4_unruled", "a4_ruled", "dotted_32", "dotted_64", "graph_big", "graph_small"
        )
        val payload = mutableMapOf<String, Any>(
            "title" to note.title.take(200),
            "paperStyle" to if (note.paperStyle in allowedPaperStyles) note.paperStyle else "default",
            "colorTheme" to note.colorTheme.take(16),
            "slidePagesEnabled" to note.slidePagesEnabled,
            "pageCount" to note.pageCount.coerceIn(1, 50),
            "blocks" to note.blocks.take(200).map { it.toFirestoreMap() },
            "checklistItems" to note.checklistItems.take(150).map { it.toFirestoreMap() },
            "strokes" to note.strokes.take(400).map { it.toFirestoreMap() },
            "shapes" to note.shapes.take(120).map { it.toFirestoreMap() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (note.customCoverHeightDp > 0.0) {
            payload["customCoverHeightDp"] = note.customCoverHeightDp.coerceIn(120.0, 520.0)
        }
        note.emojiBadge?.let { payload["emojiBadge"] = it.take(16) }
        note.coverImageRef?.let { payload["coverImageRef"] = it.take(1024) }
        note.aiSummary?.let { payload["aiSummary"] = it.take(2000) }
        note.aiConfidence?.let { payload["aiConfidence"] = it.coerceIn(0.0, 1.0) }

        if (isOwner) {
            payload["favorite"] = note.favorite
            payload["important"] = note.important
            payload["pinned"] = note.pinned
            payload["categoryId"] = note.categoryId?.take(128) ?: FieldValue.delete()
            payload["parentCollectionId"] = note.parentCollectionId?.take(128) ?: FieldValue.delete()
        }

        db.collection("notes").document(note.id).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/${note.id}")
        Result.failure(e)
    }

    suspend fun moveNotesToCollection(noteIds: List<String>, targetCollectionId: String?): Result<Unit> = try {
        val uid = requireUserId()
        val batch = db.batch()
        noteIds.distinct().filter { it.isNotBlank() && it != targetCollectionId }.take(50).forEach { id ->
            val ref = db.collection("notes").document(id)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            updates["parentCollectionId"] = targetCollectionId?.take(128) ?: FieldValue.delete()
            batch.update(ref, updates)
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/batch_move")
        Result.failure(e)
    }

    suspend fun softDeleteMultipleNotes(noteIds: List<String>): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        noteIds.distinct().filter { it.isNotBlank() }.take(50).forEach { id ->
            batch.update(
                db.collection("notes").document(id),
                mapOf("deletedAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/batch_delete")
        Result.failure(e)
    }

    suspend fun emptyTrash(noteIds: List<String>): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        noteIds.distinct().filter { it.isNotBlank() }.take(100).forEach { id ->
            batch.delete(db.collection("notes").document(id))
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "notes/empty_trash")
        Result.failure(e)
    }

    // Do NOT mutate updatedAt on favorite toggle so liked notes stay in their original position
    suspend fun toggleFavorite(note: NoteDocument): Result<Unit> = updateOwnerFlags(
        note.id,
        mapOf("favorite" to !note.favorite)
    )

    suspend fun moveNotesToCategory(noteIds: List<String>, targetCategoryId: String?): Result<Unit> = try {
        requireUserId()
        val batch = db.batch()
        noteIds.distinct().filter { it.isNotBlank() }.take(50).forEach { id ->
            val ref = db.collection("notes").document(id)
            val updates = mutableMapOf<String, Any>(
                "categoryId" to (targetCategoryId?.take(128) ?: FieldValue.delete())
            )
            batch.update(ref, updates)
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notes/batch_category")
        Result.failure(e)
    }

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

    suspend fun addCollaborator(
        note: NoteDocument,
        user: UsernameEntry,
        role: String,
        ownerProfile: UserProfile? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        check(note.ownerId == uid) { "Only the owner can invite collaborators" }
        require(role == "editor" || role == "viewer") { "Invalid role" }
        require(note.memberUids.size < 25 || user.userId in note.memberUids) {
            "Maximum 25 members per shared note."
        }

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
        val baseProfiles = if (note.collaboratorProfiles.any { it.uid == uid }) {
            note.collaboratorProfiles
        } else {
            val ownerSummary = CollaboratorSummary(
                uid = uid,
                displayName = ownerProfile?.displayName?.ifBlank { auth.currentUser?.displayName ?: "Owner" }
                    ?: (auth.currentUser?.displayName ?: "Owner"),
                username = ownerProfile?.username ?: "",
                photoUrl = ownerProfile?.photoUrl?.ifBlank { auth.currentUser?.photoUrl?.toString() ?: "" }
                    ?: (auth.currentUser?.photoUrl?.toString() ?: ""),
                role = "editor"
            )
            listOf(ownerSummary) + note.collaboratorProfiles
        }
        val updatedProfiles = (baseProfiles.filter { it.uid != user.userId } +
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

    suspend fun leaveSharedNote(note: NoteDocument): Result<Unit> = try {
        val uid = requireUserId()
        check(note.ownerId != uid) { "Owners cannot leave their own note. Delete or remove members instead." }
        db.collection("notes").document(note.id).update(
            mapOf(
                "memberUids" to note.memberUids.filter { it != uid },
                "editorUids" to note.editorUids.filter { it != uid },
                "viewerUids" to note.viewerUids.filter { it != uid },
                "collaboratorProfiles" to note.collaboratorProfiles.filter { it.uid != uid }.map { it.toFirestoreMap() }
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

    // --- Super Share (up to 10-char code with letters, numbers & symbols, hashed as doc ID) ---

    suspend fun publishSuperShare(
        rawCode: String,
        kind: String, // "note" or "folder"
        title: String,
        payloadJson: String,
        senderName: String
    ): Result<String> = try {
        val uid = requireUserId()
        val cleanCode = rawCode.trim()
        require(cleanCode.length in 3..10) { "Share code must be 3 to 10 characters." }
        require(payloadJson.length <= 250_000) { "Item is too large for a single Super Share transfer." }
        val docId = hashSuperShareCode(cleanCode)
        db.collection("super_shares").document(docId).set(
            mapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().take(60).ifBlank { "Bentoki User" },
                "kind" to if (kind == "folder") "folder" else "note",
                "title" to title.trim().take(120).ifBlank { "Shared Item" },
                "payloadJson" to payloadJson,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(cleanCode)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "super_shares")
        Result.failure(e)
    }

    suspend fun claimSuperShare(rawCode: String): Result<Triple<String, String, String>> = try {
        requireUserId()
        val cleanCode = rawCode.trim()
        require(cleanCode.length in 3..10) { "Enter a valid 3 to 10 character Super Share code." }
        val docId = hashSuperShareCode(cleanCode)
        val snap = db.collection("super_shares").document(docId).get().await()
        if (!snap.exists()) {
            return Result.failure(IllegalStateException("No active Super Share found for that code."))
        }
        val kind = snap.getString("kind") ?: "note"
        val sender = snap.getString("senderName") ?: "Bentoki User"
        val payload = snap.getString("payloadJson") ?: ""
        require(payload.isNotBlank()) { "Super Share payload is empty." }
        Result.success(Triple(kind, sender, payload))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "super_shares")
        Result.failure(e)
    }

    // --- Admin Rights (Owner email + hashed Secret Code verification enforced in Firestore rules) ---

    fun isCurrentUserPrimaryOwner(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(PRIMARY_OWNER_EMAIL, ignoreCase = true)
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> =
        if (isCurrentUserPrimaryOwner()) {
            kotlinx.coroutines.flow.flowOf(true)
        } else {
            db.collection("admins").document(userId)
                .snapshots()
                .map { snap -> snap.exists() }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(false)
                }
        }

    fun observeAdmins(): Flow<List<AdminMember>> =
        db.collection("admins")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AdminMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun observeWhatsNew(): Flow<WhatsNewAnnouncement?> =
        db.collection("app_config").document("whats_new")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(WhatsNewAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }

    suspend fun fetchWhatsNewOnce(): Result<WhatsNewAnnouncement?> = try {
        requireUserId()
        val snap = db.collection("app_config").document("whats_new").get().await()
        val ann = if (snap.exists()) {
            snap.toObject(WhatsNewAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(ann)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getAdminConfigHint(): Result<AdminConfig?> = try {
        requireUserId()
        val snap = db.collection("admin_config").document("settings").get().await()
        val cfg = if (snap.exists()) {
            snap.toObject(AdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
        Result.success(cfg)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "admin_config/settings")
        Result.failure(e)
    }

    suspend fun setOrRotateAdminCode(newRawCode: String): Result<Unit> = try {
        val uid = requireUserId()
        val clean = newRawCode.trim()
        require(clean.length >= 6) { "Secret code must be at least 6 characters." }
        val hash = hashAdminSecretCode(clean)
        val hint = if (clean.length >= 4) "••••${clean.takeLast(2)}" else "••••"
        db.collection("admin_config").document("settings").set(
            mapOf(
                "codeHash" to hash,
                "codeHint" to hint,
                "active" to true,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_config/settings")
        Result.failure(e)
    }

    suspend fun disableAdminCode(): Result<Unit> = try {
        val uid = requireUserId()
        val disabledHash = hashAdminSecretCode("disabled_${UUID.randomUUID()}")
        db.collection("admin_config").document("settings").set(
            mapOf(
                "codeHash" to disabledHash,
                "codeHint" to "Disabled",
                "active" to false,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_config/settings")
        Result.failure(e)
    }

    suspend fun claimAdminWithCode(rawCode: String, profile: UserProfile?): Result<Unit> = try {
        val uid = requireUserId()
        val clean = rawCode.trim()
        require(clean.length >= 6) { "Enter a valid admin secret code (6+ characters)." }
        val claimHash = hashAdminSecretCode(clean)
        val displayName = (profile?.displayName?.ifBlank { auth.currentUser?.displayName ?: "Admin" }
            ?: (auth.currentUser?.displayName ?: "Admin")).take(80)
        val username = (profile?.username ?: "").take(40)
        db.collection("admins").document(uid).set(
            mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "username" to username,
                "role" to "admin",
                "grantedBy" to "secret_code",
                "claimHash" to claimHash,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "admins/${auth.currentUser?.uid}")
        Result.failure(IllegalStateException("Invalid or inactive admin secret code."))
    }

    suspend fun revokeAdmin(targetUid: String): Result<Unit> = try {
        requireUserId()
        db.collection("admins").document(targetUid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "admins/$targetUid")
        Result.failure(e)
    }

    suspend fun publishWhatsNew(version: String, title: String, message: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("app_config").document("whats_new").set(
            mapOf(
                "version" to version.trim().take(40).ifBlank { "Update" },
                "title" to title.trim().take(100).ifBlank { "What's New" },
                "message" to message.trim().take(1200),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_config/whats_new")
        Result.failure(e)
    }

    suspend fun fetchPublicUserCount(): Result<Int> = try {
        requireUserId()
        val snap = db.collection("usernames").limit(20).get().await()
        Result.success(snap.size())
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        Result.success(0)
    }

    suspend fun fetchAllUsersForAdmin(): Result<List<UserProfile>> = try {
        requireUserId()
        val snap = db.collection("users").limit(100).get().await()
        val users = snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.displayName.lowercase() }
        Result.success(users)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users")
        Result.failure(e)
    }

    suspend fun adminUpdateUserAccount(
        targetUserId: String,
        displayName: String,
        username: String,
        email: String,
        bio: String,
        accountStatus: String,
        previousUsername: String
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = displayName.trim().take(80).ifBlank { "Bentoki User" }
        val cleanHandle = sanitizeId(username.removePrefix("@")).take(36)
        require(cleanHandle.length >= 2) { "Username must be at least 2 characters (letters, numbers, _ or -)." }
        val cleanEmail = email.trim().take(254)
        require(cleanEmail.length >= 3) { "Email must be at least 3 characters." }
        val cleanBio = bio.trim().take(240)
        val cleanStatus = if (accountStatus in setOf("active", "verified", "suspended")) accountStatus else "active"

        val newEntryRef = db.collection("usernames").document(cleanHandle)
        val existingEntry = newEntryRef.get().await()
        if (existingEntry.exists() && existingEntry.getString("userId") != targetUserId) {
            return Result.failure(IllegalStateException("Username '@$cleanHandle' is already taken."))
        }

        val userRef = db.collection("users").document(targetUserId)
        val targetSnap = userRef.get().await()
        val existingPhoto = targetSnap.getString("photoUrl") ?: ""
        userRef.update(
            mapOf(
                "displayName" to cleanName,
                "username" to cleanHandle,
                "email" to cleanEmail,
                "bio" to cleanBio,
                "accountStatus" to cleanStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (existingEntry.exists() && existingEntry.getString("userId") == targetUserId) {
            newEntryRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "photoUrl" to existingPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            newEntryRef.set(
                mapOf(
                    "userId" to targetUserId,
                    "displayName" to cleanName,
                    "username" to cleanHandle,
                    "photoUrl" to existingPhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val oldKey = sanitizeId(previousUsername.removePrefix("@"))
            if (oldKey.isNotBlank() && oldKey != cleanHandle) {
                val oldRef = db.collection("usernames").document(oldKey)
                val oldSnap = oldRef.get().await()
                if (oldSnap.exists() && oldSnap.getString("userId") == targetUserId) {
                    oldRef.delete().await()
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
        Result.failure(e)
    }

    suspend fun adminSetUserAdminRole(targetUser: UserProfile, makeAdmin: Boolean): Result<Unit> = try {
        val actorEmail = auth.currentUser?.email ?: auth.currentUser?.uid ?: "admin"
        val adminRef = db.collection("admins").document(targetUser.userId)
        if (makeAdmin) {
            adminRef.set(
                mapOf(
                    "userId" to targetUser.userId,
                    "displayName" to targetUser.displayName.ifBlank { "Admin" }.take(80),
                    "username" to targetUser.username.take(40),
                    "role" to "admin",
                    "grantedBy" to "admin:${actorEmail.take(48)}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            adminRef.delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admins/${targetUser.userId}")
        Result.failure(e)
    }
}

