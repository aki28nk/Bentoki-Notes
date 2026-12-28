package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AiRepository
import com.example.ai.NotesChatMessage
import com.example.ai.NotesChatThread
import com.example.ai.VoiceAiAnalysis
import com.example.data.AdminConfig
import com.example.data.AdminMember
import com.example.data.AppPreferences
import com.example.data.ChecklistItem
import com.example.data.GuestWorkspaceSeed
import com.example.data.MoonshipPreferences
import com.example.data.MoonshipRepository
import com.example.data.NoteBlock
import com.example.data.NoteCategory
import com.example.data.NoteDocument
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UsernameEntry
import com.example.data.WhatsNewAnnouncement
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.SharedNoteCodec
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DeletedToastItem(
    val noteId: String,
    val title: String
)

class MoonshipViewModel(
    private val repository: MoonshipRepository?,
    private val preferences: MoonshipPreferences,
    private val aiRepository: AiRepository,
    val currentUserId: String,
    val isGuest: Boolean = false,
    private val appContext: android.content.Context? = null
) : ViewModel() {

    private val guestProfileFlow = MutableStateFlow<UserProfile?>(if (isGuest) GuestWorkspaceSeed.initialProfile() else null)
    private val guestCategoriesFlow = MutableStateFlow(if (isGuest) GuestWorkspaceSeed.initialCategories() else emptyList())
    private val guestNotesFlow = MutableStateFlow(if (isGuest) GuestWorkspaceSeed.initialNotes() else emptyList())

    val appPreferences: StateFlow<AppPreferences> = preferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences(guestMode = isGuest))

    val profileState: StateFlow<UserProfile?> = if (isGuest || repository == null) {
        guestProfileFlow.asStateFlow()
    } else {
        repository.observeProfile(currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w("BentokiVM", "Profile stream error", fsErr ?: error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    val categoriesState: StateFlow<List<NoteCategory>> = if (isGuest || repository == null) {
        guestCategoriesFlow.asStateFlow()
    } else {
        repository.observeCategories(currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w("BentokiVM", "Categories stream error", fsErr ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val notesState: StateFlow<UiState<List<NoteDocument>>> = if (isGuest || repository == null) {
        guestNotesFlow
            .map<List<NoteDocument>, UiState<List<NoteDocument>>> { notes ->
                UiState.Success(
                    notes.sortedWith(
                        compareByDescending<NoteDocument> { it.pinned }
                            .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                    )
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestNotesFlow.value))
    } else {
        repository.observeNotes(currentUserId)
            .map<List<NoteDocument>, UiState<List<NoteDocument>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w("BentokiVM", "Notes stream error", root)
                emit(UiState.Error(root.message ?: "Unable to sync notes right now."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    private val _selectedCategorySlug = MutableStateFlow("all")
    val selectedCategorySlug: StateFlow<String> = _selectedCategorySlug.asStateFlow()

    private val _activeCollectionId = MutableStateFlow<String?>(null)
    val activeCollectionId: StateFlow<String?> = _activeCollectionId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isAiBusy = MutableStateFlow(false)
    val isAiBusy: StateFlow<Boolean> = _isAiBusy.asStateFlow()

    private val _aiSummaryResult = MutableStateFlow<String?>(null)
    val aiSummaryResult: StateFlow<String?> = _aiSummaryResult.asStateFlow()

    private val _aiBuilderError = MutableStateFlow<String?>(null)
    val aiBuilderError: StateFlow<String?> = _aiBuilderError.asStateFlow()

    private val _collectionStack = MutableStateFlow<List<String>>(emptyList())

    private val _aiVoiceAnalysis = MutableStateFlow<VoiceAiAnalysis?>(null)
    val aiVoiceAnalysis: StateFlow<VoiceAiAnalysis?> = _aiVoiceAnalysis.asStateFlow()

    private val _deletedStack = MutableStateFlow<List<DeletedToastItem>>(emptyList())
    val deletedStack: StateFlow<List<DeletedToastItem>> = _deletedStack.asStateFlow()

    private val _searchUserResult = MutableStateFlow<UsernameEntry?>(null)
    val searchUserResult: StateFlow<UsernameEntry?> = _searchUserResult.asStateFlow()

    private val _searchUserResults = MutableStateFlow<List<UsernameEntry>>(emptyList())
    val searchUserResults: StateFlow<List<UsernameEntry>> = _searchUserResults.asStateFlow()

    private val _isSearchingUsers = MutableStateFlow(false)
    val isSearchingUsers: StateFlow<Boolean> = _isSearchingUsers.asStateFlow()

    private val _searchUserStatus = MutableStateFlow<String?>(null)
    val searchUserStatus: StateFlow<String?> = _searchUserStatus.asStateFlow()

    private val _saveStatus = MutableStateFlow(if (isGuest) "Guest (Local)" else "Synced")
    val saveStatus: StateFlow<String> = _saveStatus.asStateFlow()

    val isPrimaryOwner: Boolean = !isGuest && (repository?.isCurrentUserPrimaryOwner() == true)

    val isAdmin: StateFlow<Boolean> = if (isGuest || repository == null) {
        MutableStateFlow(false).asStateFlow()
    } else {
        repository.observeIsAdmin(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), isPrimaryOwner)
    }

    val adminsList: StateFlow<List<AdminMember>> = if (isGuest || repository == null) {
        MutableStateFlow(emptyList<AdminMember>()).asStateFlow()
    } else {
        repository.observeAdmins()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val whatsNewState: StateFlow<WhatsNewAnnouncement?> = if (isGuest || repository == null) {
        MutableStateFlow<WhatsNewAnnouncement?>(null).asStateFlow()
    } else {
        repository.observeWhatsNew()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    private val _adminConfig = MutableStateFlow<AdminConfig?>(null)
    val adminConfig: StateFlow<AdminConfig?> = _adminConfig.asStateFlow()

    private val _publicUserCount = MutableStateFlow(0)
    val publicUserCount: StateFlow<Int> = _publicUserCount.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _isLoadingAdminUsers = MutableStateFlow(false)
    val isLoadingAdminUsers: StateFlow<Boolean> = _isLoadingAdminUsers.asStateFlow()

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError.asStateFlow()

    private val _translationResult = MutableStateFlow<String?>(null)
    val translationResult: StateFlow<String?> = _translationResult.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _notesChatMessages = MutableStateFlow<List<NotesChatMessage>>(emptyList())
    val notesChatMessages: StateFlow<List<NotesChatMessage>> = _notesChatMessages.asStateFlow()

    private val _notesChatThreads = MutableStateFlow<List<NotesChatThread>>(emptyList())
    val notesChatThreads: StateFlow<List<NotesChatThread>> = _notesChatThreads.asStateFlow()

    private val _activeChatThreadId = MutableStateFlow<String?>(null)
    val activeChatThreadId: StateFlow<String?> = _activeChatThreadId.asStateFlow()

    private val _isNotesChatBusy = MutableStateFlow(false)
    val isNotesChatBusy: StateFlow<Boolean> = _isNotesChatBusy.asStateFlow()

    private val _guestNumericId = MutableStateFlow("G-100001")
    val guestNumericId: StateFlow<String> = _guestNumericId.asStateFlow()

    private var activeNotesChatJob: Job? = null
    private var activeAiTaskJob: Job? = null
    private var didAutoCheckUpdate = false
    private var didLoadChatHistory = false

    init {
        if (!isGuest && repository != null) {
            viewModelScope.launch {
                repository.ensureUserProfileInitialized(currentUserId)
                    .onFailure { _bannerMessage.value = "Cloud sync warning: ${it.localizedMessage}" }
            }
        }
        viewModelScope.launch {
            val assigned = preferences.ensureGuestId()
            _guestNumericId.value = assigned
            if (isGuest) {
                guestProfileFlow.update { cur ->
                    (cur ?: GuestWorkspaceSeed.initialProfile()).copy(
                        displayName = "Guest $assigned",
                        username = assigned.lowercase().replace("-", "_")
                    )
                }
            }
        }
        viewModelScope.launch {
            preferences.preferencesFlow.collect { pref ->
                if (!didLoadChatHistory) {
                    didLoadChatHistory = true
                    if (pref.aiChatHistoryJson.isNotBlank()) {
                        _notesChatThreads.value = decodeChatThreads(pref.aiChatHistoryJson)
                    }
                }
                if (!didAutoCheckUpdate && pref.autoCheckUpdates) {
                    didAutoCheckUpdate = true
                    checkForUpdates(silent = true)
                }
            }
        }
    }

    private fun sanitizeSlug(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").trim('_').take(40).ifBlank { "category" }

    fun selectCategory(slug: String) {
        _selectedCategorySlug.value = slug
        _collectionStack.value = emptyList()
        _activeCollectionId.value = null
    }

    fun openCollection(collectionId: String?) {
        if (collectionId == null) {
            val stack = _collectionStack.value
            if (stack.size > 1) {
                val parent = stack.dropLast(1)
                _collectionStack.value = parent
                _activeCollectionId.value = parent.lastOrNull()
            } else {
                _collectionStack.value = emptyList()
                _activeCollectionId.value = null
            }
        } else {
            val stack = _collectionStack.value
            if (stack.lastOrNull() != collectionId) {
                _collectionStack.value = stack + collectionId
            }
            _activeCollectionId.value = collectionId
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun clearAiSummary() {
        _aiSummaryResult.value = null
    }

    fun clearAiBuilderError() {
        _aiBuilderError.value = null
    }

    fun clearVoiceAnalysis() {
        _aiVoiceAnalysis.value = null
    }

    fun setDarkTheme(dark: Boolean) = viewModelScope.launch { preferences.setDarkTheme(dark) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    fun setGridView(grid: Boolean) = viewModelScope.launch { preferences.setGridView(grid) }
    fun setGlassEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setGlassEnabled(enabled) }
    fun setGlassTransparency(value: Float) = viewModelScope.launch { preferences.setGlassTransparency(value) }
    fun setGlassBlur(value: Float) = viewModelScope.launch { preferences.setGlassBlur(value) }
    fun setGlassBorderGlow(value: Float) = viewModelScope.launch { preferences.setGlassBorderGlow(value) }
    fun setGlassColorMode(mode: String) = viewModelScope.launch { preferences.setGlassColorMode(mode) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { preferences.setAutoCheckUpdates(enabled) }
    fun setAppFont(fontKey: String) = viewModelScope.launch { preferences.setAppFont(fontKey) }
    fun setNoteSortOrder(order: String) = viewModelScope.launch { preferences.setNoteSortOrder(order) }
    fun setDeveloperModeEnabled(enabled: Boolean) = viewModelScope.launch { preferences.setDeveloperModeEnabled(enabled) }
    fun setCustomFontStrokesJson(json: String) = viewModelScope.launch {
        preferences.setCustomFontStrokesJson(json)
        _bannerMessage.value = "Custom font saved!"
    }
    fun saveManualNoteOrder(orderedIds: List<String>) = viewModelScope.launch {
        val arr = org.json.JSONArray()
        orderedIds.distinct().take(200).forEach { arr.put(it) }
        preferences.setManualNoteOrderJson(arr.toString())
        preferences.setNoteSortOrder("manual")
    }
    fun saveCoverHeight(noteId: String, heightDp: Float, currentMapJson: String) = viewModelScope.launch {
        val obj = runCatching { org.json.JSONObject(currentMapJson.ifBlank { "{}" }) }.getOrDefault(org.json.JSONObject())
        obj.put(noteId, heightDp.coerceIn(120f, 440f).toDouble())
        preferences.setCoverHeightsJson(obj.toString())
    }
    fun skipUpdateVersion(version: String) = viewModelScope.launch {
        preferences.setSkippedUpdateVersion(version)
        _bannerMessage.value = "Skipped update v$version"
    }
    fun resetGlassSettings() = viewModelScope.launch { preferences.resetGlassSettings() }
    fun markIntroSeen() = viewModelScope.launch { preferences.setIntroSeen(true) }

    fun exportGuestShareCode(note: NoteDocument): String =
        SharedNoteCodec.encode(note, _guestNumericId.value)

    fun importGuestShareCode(rawCode: String, onImported: (Boolean, String) -> Unit) {
        SharedNoteCodec.decode(rawCode, currentUserId)
            .onSuccess { imported ->
                createNoteAndOpen(
                    title = imported.title,
                    noteType = imported.noteType,
                    colorTheme = imported.colorTheme,
                    emojiBadge = imported.emojiBadge,
                    blocks = imported.blocks,
                    checklistItems = imported.checklistItems,
                    aiSummary = imported.aiSummary
                ) { newId ->
                    _bannerMessage.value = "Imported shared note \"${imported.title}\""
                    onImported(true, newId)
                }
            }
            .onFailure { err ->
                onImported(false, err.localizedMessage ?: "Invalid share code")
            }
    }

    fun checkForUpdates(silent: Boolean = false, pushedUpdate: WhatsNewAnnouncement? = whatsNewState.value) = viewModelScope.launch {
        if (_isCheckingUpdate.value) return@launch
        _isCheckingUpdate.value = true
        _updateError.value = null

        val announcement = if (!isGuest && repository != null && !silent) {
            repository.fetchWhatsNewOnce().getOrElse { pushedUpdate }
        } else {
            pushedUpdate
        }

        val githubResult = AppUpdateChecker.checkLatestRelease()
        val githubInfo = githubResult.getOrNull()
        val info = AppUpdateChecker.merge(githubInfo, announcement)
        _updateInfo.value = info
        if (info.hasUpdate) {
            _bannerMessage.value = "Update v${info.latestVersion} ready — tap to install"
        } else if (!silent) {
            val errMsg = githubResult.exceptionOrNull()?.localizedMessage
            if (githubInfo == null && announcement == null && !errMsg.isNullOrBlank()) {
                _updateError.value = errMsg
            }
            _bannerMessage.value = "You're on the latest version (v${info.currentVersion})"
        }
        _isCheckingUpdate.value = false
    }

    fun simulateUpdateForTesting(version: String = "2.0") {
        _updateInfo.value = AppUpdateInfo(
            currentVersion = BuildConfig.VERSION_NAME,
            latestVersion = version,
            releaseNotes = "Test Update v$version:\n• Immediate update check on app launch\n• Direct 1-tap browser APK download\n• Secure build-time Firebase config via Secrets\n• Bioacoustic cat audio formant tests ready",
            downloadPageUrl = "https://github.com/aki28nk/Bentoki-Notes/releases",
            hasUpdate = true,
            releaseTitle = "Bentoki Notes v$version (Testing Release)",
            apkAssetName = "BentokiNotes-v$version-release.apk",
            apkDownloadUrl = "https://github.com/aki28nk/Bentoki-Notes/releases",
            source = "testing_mode"
        )
        _bannerMessage.value = "Simulated update v$version active for testing"
    }

    fun clearSimulatedUpdate() {
        _updateInfo.value = null
        _bannerMessage.value = "Simulated update cleared"
    }

    fun createNoteAndOpen(
        title: String = "",
        noteType: String = "text",
        colorTheme: String = "#F5EED8",
        categoryId: String? = null,
        emojiBadge: String? = null,
        coverImageRef: String? = null,
        blocks: List<NoteBlock> = emptyList(),
        checklistItems: List<ChecklistItem> = emptyList(),
        aiSummary: String? = null,
        important: Boolean = false,
        onCreated: (String) -> Unit
    ) {
        val resolvedCategory = categoryId ?: _selectedCategorySlug.value.takeIf { it != "all" && it != "important" && it != "todo" && it != "shared" }
        val resolvedImportant = important || _selectedCategorySlug.value == "important"

        if (isGuest || repository == null) {
            val id = "guest_${UUID.randomUUID().toString().take(12)}"
            val now = Timestamp.now()
            val newNote = NoteDocument(
                id = id,
                ownerId = currentUserId,
                memberUids = listOf(currentUserId),
                editorUids = listOf(currentUserId),
                parentCollectionId = _activeCollectionId.value,
                categoryId = resolvedCategory,
                title = title.trim().take(200),
                noteType = noteType,
                colorTheme = colorTheme.take(16),
                emojiBadge = emojiBadge,
                coverImageRef = coverImageRef,
                aiSummary = aiSummary,
                important = resolvedImportant,
                blocks = blocks,
                checklistItems = checklistItems,
                createdAt = now,
                updatedAt = now
            )
            guestNotesFlow.update { listOf(newNote) + it }
            _saveStatus.value = "Saved locally"
            onCreated(id)
            return
        }

        viewModelScope.launch {
            _saveStatus.value = "Creating…"
            repository.createNote(
                title = title,
                noteType = noteType,
                colorTheme = colorTheme,
                categoryId = resolvedCategory,
                parentCollectionId = _activeCollectionId.value,
                emojiBadge = emojiBadge,
                coverImageRef = coverImageRef,
                blocks = blocks,
                checklistItems = checklistItems,
                aiSummary = aiSummary,
                important = resolvedImportant
            ).onSuccess { id ->
                _saveStatus.value = "Saved"
                onCreated(id)
            }.onFailure {
                _saveStatus.value = "Error"
                _bannerMessage.value = it.localizedMessage ?: "Failed to create note"
            }
        }
    }

    fun saveNote(note: NoteDocument, isAutoDraft: Boolean = false) {
        viewModelScope.launch {
            _saveStatus.value = if (isAutoDraft) "Auto-draft…" else "Saving…"
            preferences.saveDraftSummary(note.id, note.title.ifBlank { "Untitled Note" })
            if (isGuest || repository == null) {
                val updated = note.copy(updatedAt = Timestamp.now())
                guestNotesFlow.update { list -> list.map { if (it.id == note.id) updated else it } }
                _saveStatus.value = if (isAutoDraft) "Draft (local)" else "Saved locally"
                return@launch
            }
            // In shared notes, compact local image/audio paths into Firestore-safe data URLs so collaborators see & hear them!
            val syncableNote = if (note.isSharedWithOthers()) {
                val ctx = appContext
                val syncedBlocks = note.blocks.map { block ->
                    val newImageRefs = if (ctx != null && block.imageRefs.any { !it.startsWith("data:") && !it.startsWith("drawable:") && !it.startsWith("http") }) {
                        block.imageRefs.map { ref ->
                            if (ref.startsWith("data:") || ref.startsWith("drawable:") || ref.startsWith("http")) ref
                            else com.example.util.ImageStorageHelper.encodeSharedImageDataUrl(ctx, ref) ?: ref
                        }
                    } else block.imageRefs
                    val newAudio = if (block.audioPath.isNotBlank() && !block.audioPath.startsWith("data:") && !block.audioPath.startsWith("http")) {
                        com.example.util.VoiceNotePlayer.encodeSharedAudioDataUrl(block.audioPath) ?: block.audioPath
                    } else block.audioPath
                    block.copy(imageRefs = newImageRefs, audioPath = newAudio)
                }
                note.copy(blocks = syncedBlocks)
            } else note

            repository.saveNoteContent(syncableNote)
                .onSuccess {
                    _saveStatus.value = if (isAutoDraft) "Draft saved" else "Saved"
                }
                .onFailure {
                    _saveStatus.value = "Retry save"
                    _bannerMessage.value = it.localizedMessage ?: "Failed to save note"
                }
        }
    }

    // Do NOT mutate updatedAt when liking so the note stays in its exact original position!
    fun toggleFavorite(note: NoteDocument) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(favorite = !it.favorite) else it }
            }
            return@launch
        }
        repository.toggleFavorite(note).onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun moveNotesToCategory(noteIds: List<String>, categoryId: String?) = viewModelScope.launch {
        if (noteIds.isEmpty()) return@launch
        if (isGuest || repository == null) {
            val targetIds = noteIds.toSet()
            guestNotesFlow.update { list ->
                list.map { if (it.id in targetIds) it.copy(categoryId = categoryId) else it }
            }
            _bannerMessage.value = "Moved ${noteIds.size} note(s)"
            return@launch
        }
        repository.moveNotesToCategory(noteIds, categoryId)
            .onSuccess { _bannerMessage.value = "Moved ${noteIds.size} note(s)" }
            .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to move notes" }
    }

    fun toggleImportant(note: NoteDocument) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(important = !it.important, updatedAt = Timestamp.now()) else it }
            }
            return@launch
        }
        repository.toggleImportant(note).onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun togglePinned(note: NoteDocument) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(pinned = !it.pinned, updatedAt = Timestamp.now()) else it }
            }
            return@launch
        }
        repository.togglePinned(note).onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun toggleChecklistItem(note: NoteDocument, itemId: String) = viewModelScope.launch {
        val updated = note.checklistItems.map { item ->
            if (item.id == itemId) item.copy(done = !item.done) else item
        }
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(checklistItems = updated, updatedAt = Timestamp.now()) else it }
            }
            return@launch
        }
        repository.updateChecklist(note.id, updated)
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun renameChecklistItem(note: NoteDocument, itemId: String, newText: String) = viewModelScope.launch {
        val clean = newText.trim()
        if (clean.isEmpty()) return@launch
        val updated = note.checklistItems.map { item ->
            if (item.id == itemId) item.copy(text = clean) else item
        }
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(checklistItems = updated, updatedAt = Timestamp.now()) else it }
            }
            return@launch
        }
        repository.updateChecklist(note.id, updated)
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun softDeleteWithUndo(note: NoteDocument) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == note.id) it.copy(deletedAt = Timestamp.now(), updatedAt = Timestamp.now()) else it }
            }
            val toast = DeletedToastItem(note.id, note.title.ifBlank { "Note" })
            _deletedStack.value = (_deletedStack.value + toast).takeLast(4)
            launch {
                delay(7000L)
                _deletedStack.value = _deletedStack.value.filterNot { it.noteId == note.id }
            }
            return@launch
        }
        repository.softDeleteNote(note.id)
            .onSuccess {
                val toast = DeletedToastItem(note.id, note.title.ifBlank { "Note" })
                _deletedStack.value = (_deletedStack.value + toast).takeLast(4)
                launch {
                    delay(7000L)
                    _deletedStack.value = _deletedStack.value.filterNot { it.noteId == note.id }
                }
            }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun undoDelete(noteId: String) = viewModelScope.launch {
        _deletedStack.value = _deletedStack.value.filterNot { it.noteId == noteId }
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == noteId) it.copy(deletedAt = null, updatedAt = Timestamp.now()) else it }
            }
            _bannerMessage.value = "Note restored"
            return@launch
        }
        repository.restoreNote(noteId)
            .onSuccess { _bannerMessage.value = "Note restored" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun restoreFromTrash(noteId: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list ->
                list.map { if (it.id == noteId) it.copy(deletedAt = null, updatedAt = Timestamp.now()) else it }
            }
            return@launch
        }
        repository.restoreNote(noteId).onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun deleteForever(noteId: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestNotesFlow.update { list -> list.filterNot { it.id == noteId } }
            return@launch
        }
        repository.permanentlyDeleteNote(noteId).onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun emptyTrash(trashedNotes: List<NoteDocument>) = viewModelScope.launch {
        val ids = trashedNotes.map { it.id }
        if (ids.isEmpty()) return@launch
        if (isGuest || repository == null) {
            val idSet = ids.toSet()
            guestNotesFlow.update { list -> list.filterNot { it.id in idSet } }
            _bannerMessage.value = "Trash emptied"
            return@launch
        }
        repository.emptyTrash(ids)
            .onSuccess { _bannerMessage.value = "Trash emptied" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun moveNotesToFolder(noteIds: List<String>, targetCollectionId: String?) = viewModelScope.launch {
        val cleanIds = noteIds.distinct().filter { it != targetCollectionId }
        if (cleanIds.isEmpty()) return@launch
        if (isGuest || repository == null) {
            val idSet = cleanIds.toSet()
            guestNotesFlow.update { list ->
                list.map { if (it.id in idSet) it.copy(parentCollectionId = targetCollectionId, updatedAt = Timestamp.now()) else it }
            }
            _bannerMessage.value = "Moved ${cleanIds.size} item(s)"
            return@launch
        }
        repository.moveNotesToCollection(cleanIds, targetCollectionId)
            .onSuccess { _bannerMessage.value = "Moved ${cleanIds.size} item(s)" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun createFolderWithNotes(folderTitle: String, noteIds: List<String>) {
        createNoteAndOpen(
            title = folderTitle.trim().ifBlank { "New Folder" },
            noteType = "collection",
            colorTheme = "#F5EED8",
            emojiBadge = "📁"
        ) { newFolderId ->
            moveNotesToFolder(noteIds, newFolderId)
        }
    }

    fun softDeleteMultipleNotes(notes: List<NoteDocument>) = viewModelScope.launch {
        val ids = notes.map { it.id }
        if (ids.isEmpty()) return@launch
        if (isGuest || repository == null) {
            val idSet = ids.toSet()
            val now = Timestamp.now()
            guestNotesFlow.update { list ->
                list.map { if (it.id in idSet) it.copy(deletedAt = now, updatedAt = now) else it }
            }
            _bannerMessage.value = "Moved ${ids.size} note(s) to Trash"
            return@launch
        }
        repository.softDeleteMultipleNotes(ids)
            .onSuccess { _bannerMessage.value = "Moved ${ids.size} note(s) to Trash" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun createCategory(name: String, emoji: String, colorHex: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            val cleanName = name.trim().take(40)
            if (cleanName.isNotEmpty()) {
                val slug = sanitizeSlug(cleanName)
                val now = Timestamp.now()
                val newCat = NoteCategory(
                    id = slug,
                    userId = currentUserId,
                    name = cleanName,
                    slug = slug,
                    emoji = emoji.ifBlank { "📝" },
                    colorHex = colorHex,
                    aiGenerated = false,
                    createdAt = now,
                    updatedAt = now
                )
                guestCategoriesFlow.update { list ->
                    (list.filterNot { it.slug == slug } + newCat)
                }
                _bannerMessage.value = "Category '$cleanName' saved locally"
            }
            return@launch
        }
        repository.createCategory(name, emoji, colorHex, aiGenerated = false)
            .onSuccess { _bannerMessage.value = "Category '$name' saved" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun deleteCategory(slug: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            guestCategoriesFlow.update { list -> list.filterNot { it.slug == slug } }
            return@launch
        }
        repository.deleteCategory(slug)
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun updateProfile(displayName: String, username: String, bio: String, photoUrl: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            val cleanName = displayName.trim().take(80).ifBlank { "Guest Creator" }
            val cleanHandle = sanitizeSlug(username).take(36).ifBlank { "guest" }
            guestProfileFlow.update { current ->
                (current ?: GuestWorkspaceSeed.initialProfile()).copy(
                    displayName = cleanName,
                    username = cleanHandle,
                    bio = bio.trim().take(240),
                    photoUrl = photoUrl,
                    updatedAt = Timestamp.now()
                )
            }
            _bannerMessage.value = "Guest profile updated locally"
            return@launch
        }
        val oldUsername = profileState.value?.username ?: ""
        repository.updateUserProfile(displayName, username, bio, photoUrl, oldUsername)
            .onSuccess { _bannerMessage.value = "Profile updated" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun saveNickname(rawNickname: String, onDone: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val clean = sanitizeSlug(rawNickname.removePrefix("@")).take(36)
        if (clean.length < 2) {
            onDone(false, "Nickname must be at least 2 characters.")
            return@launch
        }
        if (isGuest || repository == null) {
            guestProfileFlow.update { current ->
                (current ?: GuestWorkspaceSeed.initialProfile()).copy(
                    username = clean,
                    updatedAt = Timestamp.now()
                )
            }
            onDone(true, "Saved locally as @$clean (sign in to share)")
            return@launch
        }
        val profile = profileState.value
        val displayName = profile?.displayName?.ifBlank { "Bentoki Creator" } ?: "Bentoki Creator"
        val bio = profile?.bio ?: ""
        val photo = profile?.photoUrl ?: ""
        val oldHandle = profile?.username ?: ""
        repository.updateUserProfile(displayName, clean, bio, photo, oldHandle)
            .onSuccess {
                _bannerMessage.value = "Nickname saved as @$clean"
                onDone(true, "Saved as @$clean — friends can now search you!")
            }
            .onFailure { err ->
                onDone(false, err.localizedMessage ?: "Failed to save nickname")
            }
    }

    fun lookupCollaborator(username: String) = viewModelScope.launch {
        val clean = username.removePrefix("@").trim()
        if (isGuest || repository == null) {
            _searchUserStatus.value = "Sign in with Google to search and invite collaborators."
            return@launch
        }
        _isSearchingUsers.value = true
        _searchUserStatus.value = if (clean.isBlank()) "Loading @ suggestions…" else "Searching '@$clean'…"
        _searchUserResult.value = null
        repository.searchUsersByNickname(clean)
            .onSuccess { entries ->
                _searchUserResults.value = entries
                _searchUserResult.value = entries.firstOrNull()
                _searchUserStatus.value = when {
                    entries.isEmpty() && clean.isBlank() -> "No other users yet — share your @handle!"
                    entries.isEmpty() -> "No users found matching '@$clean'"
                    clean.isBlank() -> "Suggested users (${entries.size})"
                    else -> "Found ${entries.size} ${if (entries.size == 1) "user" else "users"}"
                }
            }
            .onFailure {
                _searchUserResults.value = emptyList()
                _searchUserStatus.value = it.localizedMessage ?: "Lookup failed"
            }
        _isSearchingUsers.value = false
    }

    fun clearCollaboratorSearch() {
        _searchUserResult.value = null
        _searchUserResults.value = emptyList()
        _searchUserStatus.value = null
        _isSearchingUsers.value = false
    }

    fun createSharedNoteWith(
        target: UsernameEntry,
        title: String,
        colorTheme: String,
        role: String,
        onCreated: (String) -> Unit
    ) = viewModelScope.launch {
        if (isGuest || repository == null) {
            _bannerMessage.value = "Sign in with Google to create shared notes."
            return@launch
        }
        _saveStatus.value = "Sharing…"
        repository.createSharedNote(
            title = title,
            colorTheme = colorTheme,
            collaborator = target,
            role = role,
            ownerProfile = profileState.value
        ).onSuccess { newId ->
            _saveStatus.value = "Shared"
            _bannerMessage.value = "Created shared note with @${target.username}"
            clearCollaboratorSearch()
            onCreated(newId)
        }.onFailure { err ->
            _saveStatus.value = "Error"
            _bannerMessage.value = err.localizedMessage ?: "Failed to create shared note"
        }
    }

    fun createSharedNoteGroup(
        targets: List<UsernameEntry>,
        title: String,
        colorTheme: String,
        role: String,
        onCreated: (String) -> Unit
    ) = viewModelScope.launch {
        if (isGuest || repository == null) {
            _bannerMessage.value = "Sign in with Google to create shared notes."
            return@launch
        }
        if (targets.isEmpty()) {
            _bannerMessage.value = "Pick at least one friend to share with."
            return@launch
        }
        _saveStatus.value = "Sharing…"
        repository.createSharedNoteGroup(
            title = title,
            colorTheme = colorTheme,
            collaborators = targets,
            role = role,
            ownerProfile = profileState.value
        ).onSuccess { newId ->
            _saveStatus.value = "Shared"
            _bannerMessage.value = if (targets.size == 1) {
                "Created shared note with @${targets.first().username}"
            } else {
                "Created group note with ${targets.size} friends"
            }
            clearCollaboratorSearch()
            onCreated(newId)
        }.onFailure { err ->
            _saveStatus.value = "Error"
            _bannerMessage.value = err.localizedMessage ?: "Failed to create shared note"
        }
    }

    fun inviteCollaborator(note: NoteDocument, entry: UsernameEntry, role: String) = viewModelScope.launch {
        if (isGuest || repository == null) {
            _bannerMessage.value = "Sign in with Google to share notes."
            return@launch
        }
        val label = if (role == "viewer") "Visitor" else "Editor"
        repository.addCollaborator(note, entry, role, ownerProfile = profileState.value)
            .onSuccess {
                _bannerMessage.value = "Shared with @${entry.username} as $label"
            }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun removeCollaborator(note: NoteDocument, targetUid: String) = viewModelScope.launch {
        if (isGuest || repository == null) return@launch
        repository.removeCollaborator(note, targetUid)
            .onSuccess { _bannerMessage.value = "Collaborator removed" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun leaveSharedNote(note: NoteDocument, onLeft: () -> Unit = {}) = viewModelScope.launch {
        if (isGuest || repository == null) return@launch
        repository.leaveSharedNote(note)
            .onSuccess {
                _bannerMessage.value = "Left '${note.title.ifBlank { "shared note" }}'"
                onLeft()
            }
            .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to leave group" }
    }

    fun sendSuperShare(
        code: String,
        kind: String,
        title: String,
        noteIds: List<String>,
        allNotes: List<NoteDocument>,
        onResult: (Result<String>) -> Unit
    ) = viewModelScope.launch {
        val repo = repository
        if (isGuest || repo == null) {
            onResult(Result.failure(IllegalStateException("Sign in with Google to use Super Share.")))
            return@launch
        }
        val rootObj = org.json.JSONObject()
        val itemsArr = org.json.JSONArray()
        val targets = if (kind == "folder") {
            val folderId = noteIds.firstOrNull()
            allNotes.filter { it.id == folderId || it.parentCollectionId == folderId }
        } else {
            allNotes.filter { it.id in noteIds }
        }
        if (targets.isEmpty()) {
            onResult(Result.failure(IllegalStateException("Nothing found to share.")))
            return@launch
        }
        val senderLabel = profileState.value?.displayName?.ifBlank { "Bentoki User" } ?: "Bentoki User"
        targets.take(25).forEach { n ->
            itemsArr.put(org.json.JSONObject().apply {
                put("title", n.title)
                put("type", n.noteType)
                put("color", n.colorTheme)
                put("paper", n.paperStyle)
                put("emoji", n.emojiBadge ?: "")
                put("code", SharedNoteCodec.encode(n, senderLabel))
            })
        }
        rootObj.put("kind", kind)
        rootObj.put("title", title)
        rootObj.put("items", itemsArr)
        val res = repo.publishSuperShare(code, kind, title, rootObj.toString(), senderLabel)
        onResult(res)
    }

    fun receiveSuperShare(
        code: String,
        onResult: (Result<String>) -> Unit
    ) = viewModelScope.launch {
        val repo = repository
        if (isGuest || repo == null) {
            onResult(Result.failure(IllegalStateException("Sign in with Google to receive Super Share items.")))
            return@launch
        }
        repo.claimSuperShare(code)
            .onSuccess { (kind, sender, payloadJson) ->
                runCatching {
                    val obj = org.json.JSONObject(payloadJson)
                    val itemsArr = obj.optJSONArray("items") ?: org.json.JSONArray()
                    val importedTitle = obj.optString("title", "Super Share Item")
                    var count = 0
                    var folderId: String? = null
                    if (kind == "folder") {
                        val fRes = repo.createNote(
                            title = importedTitle,
                            noteType = "collection",
                            colorTheme = "#F5EED8",
                            categoryId = null,
                            parentCollectionId = null,
                            emojiBadge = "📁"
                        )
                        folderId = fRes.getOrNull()
                    }
                    for (i in 0 until itemsArr.length()) {
                        val item = itemsArr.optJSONObject(i) ?: continue
                        val encoded = item.optString("code", "")
                        val type = item.optString("type", "text")
                        if (type == "collection") continue
                        val decoded = SharedNoteCodec.decode(encoded, currentUserId).getOrNull() ?: continue
                        repo.createNote(
                            title = decoded.title,
                            noteType = decoded.noteType,
                            colorTheme = decoded.colorTheme,
                            categoryId = null,
                            parentCollectionId = folderId,
                            emojiBadge = decoded.emojiBadge,
                            blocks = decoded.blocks,
                            checklistItems = decoded.checklistItems,
                            aiSummary = "Super Shared by $sender"
                        )
                        count++
                    }
                    val label = if (kind == "folder") "Imported folder '$importedTitle' ($count notes) from $sender!"
                    else "Imported '$importedTitle' from $sender!"
                    _bannerMessage.value = label
                    onResult(Result.success(label))
                }.onFailure { err ->
                    onResult(Result.failure(err))
                }
            }
            .onFailure { err -> onResult(Result.failure(err)) }
    }

    fun importNearbyItems(
        kind: String,
        title: String,
        senderName: String,
        encodedCodes: List<Pair<String, String>>, // (type, encodedCode)
        onResult: (Result<Int>) -> Unit
    ) = viewModelScope.launch {
        runCatching {
            val repo = repository
            var count = 0
            if (isGuest || repo == null) {
                val now = Timestamp.now()
                val folderId = if (kind == "folder") "guest_folder_${UUID.randomUUID().toString().take(10)}" else null
                val newDocs = mutableListOf<NoteDocument>()
                if (folderId != null) {
                    newDocs.add(
                        NoteDocument(
                            id = folderId,
                            ownerId = currentUserId,
                            memberUids = listOf(currentUserId),
                            editorUids = listOf(currentUserId),
                            title = title.ifBlank { "Shared Folder" },
                            noteType = "collection",
                            colorTheme = "#F5EED8",
                            emojiBadge = "📁",
                            aiSummary = "AirDropped by $senderName",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
                encodedCodes.forEach { (type, encoded) ->
                    if (type == "collection") return@forEach
                    val decoded = SharedNoteCodec.decode(encoded, currentUserId).getOrNull() ?: return@forEach
                    newDocs.add(
                        decoded.copy(
                            id = "guest_airdrop_${UUID.randomUUID().toString().take(10)}",
                            parentCollectionId = folderId,
                            aiSummary = "AirDropped by $senderName",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    count++
                }
                if (newDocs.isEmpty()) throw IllegalStateException("No valid notes in this transfer.")
                guestNotesFlow.update { newDocs + it }
            } else {
                var folderId: String? = null
                if (kind == "folder") {
                    folderId = repo.createNote(
                        title = title.ifBlank { "Shared Folder" },
                        noteType = "collection",
                        colorTheme = "#F5EED8",
                        categoryId = null,
                        parentCollectionId = null,
                        emojiBadge = "📁"
                    ).getOrNull()
                }
                encodedCodes.forEach { (type, encoded) ->
                    if (type == "collection") return@forEach
                    val decoded = SharedNoteCodec.decode(encoded, currentUserId).getOrNull() ?: return@forEach
                    repo.createNote(
                        title = decoded.title,
                        noteType = decoded.noteType,
                        colorTheme = decoded.colorTheme,
                        categoryId = null,
                        parentCollectionId = folderId,
                        emojiBadge = decoded.emojiBadge,
                        blocks = decoded.blocks,
                        checklistItems = decoded.checklistItems,
                        aiSummary = "AirDropped by $senderName"
                    )
                    count++
                }
                if (count == 0 && folderId == null) {
                    throw IllegalStateException("No valid notes in this transfer.")
                }
            }
            val msg = if (kind == "folder") "AirDropped folder '$title' ($count notes) from $senderName!"
            else "Received '$title' from $senderName!"
            _bannerMessage.value = msg
            count
        }.onSuccess { c ->
            onResult(Result.success(c))
        }.onFailure { err ->
            onResult(Result.failure(err))
        }
    }

    fun generateShareLink(note: NoteDocument, role: String, onToken: (String) -> Unit) = viewModelScope.launch {
        if (isGuest || repository == null) {
            _bannerMessage.value = "Sign in with Google to create invite links."
            return@launch
        }
        repository.createShareLink(note, role)
            .onSuccess { token -> onToken(token) }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    // --- Real Firebase AI Logic Actions (works in both Cloud & Guest mode via App Check) ---

    fun resortAllNotesWithAi(notes: List<NoteDocument>, categories: List<NoteCategory>) {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            _bannerMessage.value = "Gemini AI is sorting your notes…"
            aiRepository.resortAllNotes(notes, categories)
                .onSuccess { assignments ->
                    val paletteCycle = listOf("#F5EED8", "#F8D856", "#B8E068", "#9EC5E5", "#DED4F5", "#E67550")
                    var idx = 0
                    for (item in assignments) {
                        val color = paletteCycle[idx % paletteCycle.size]
                        idx++
                        if (isGuest || repository == null) {
                            val slug = sanitizeSlug(item.categoryName)
                            val now = Timestamp.now()
                            guestCategoriesFlow.update { list ->
                                list.filterNot { it.slug == slug } + NoteCategory(
                                    id = slug,
                                    userId = currentUserId,
                                    name = item.categoryName.take(40),
                                    slug = slug,
                                    emoji = item.emoji.ifBlank { "📝" },
                                    colorHex = color,
                                    aiGenerated = true,
                                    createdAt = now,
                                    updatedAt = now
                                )
                            }
                            guestNotesFlow.update { list ->
                                list.map { note ->
                                    if (note.id == item.noteId) note.copy(
                                        categoryId = slug,
                                        aiSummary = item.summary,
                                        aiConfidence = item.confidence,
                                        updatedAt = now
                                    ) else note
                                }
                            }
                        } else {
                            val slug = repository.createCategory(
                                name = item.categoryName,
                                emoji = item.emoji,
                                colorHex = color,
                                aiGenerated = true
                            ).getOrNull()
                            if (slug != null) {
                                repository.updateNoteCategory(item.noteId, slug, item.summary, item.confidence)
                            }
                        }
                    }
                    _bannerMessage.value = "Sorted ${assignments.size} notes with AI"
                }
                .onFailure { err ->
                    _bannerMessage.value = "AI Sort failed: ${err.localizedMessage}"
                }
            _isAiBusy.value = false
        }
    }

    fun summarizeNoteWithAi(note: NoteDocument) {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            _aiSummaryResult.value = null
            _bannerMessage.value = "Summarizing with Gemini…"
            val content = buildString {
                note.checklistItems.forEach { append("- [${if (it.done) "x" else " "}] ${it.text}\n") }
                note.blocks.forEach {
                    if (it.text.isNotBlank()) append("${it.text}\n")
                    if (it.transcript.isNotBlank()) append("Voice: ${it.transcript}\n")
                }
            }.ifBlank { note.title }
            aiRepository.summarizeNote(note.title, content)
                .onSuccess { summary ->
                    _aiSummaryResult.value = summary
                    saveNote(note.copy(aiSummary = summary), isAutoDraft = false)
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "AI summary failed."
                    _aiSummaryResult.value = "⚠️ $msg"
                    _bannerMessage.value = msg
                }
            _isAiBusy.value = false
        }
    }

    fun analyzeVoiceWithAi(transcript: String, outputInEnglish: Boolean = false) {
        if (_isAiBusy.value || transcript.isBlank()) return
        viewModelScope.launch {
            _isAiBusy.value = true
            aiRepository.analyzeVoiceTranscript(transcript, outputInEnglish = outputInEnglish)
                .onSuccess { _aiVoiceAnalysis.value = it }
                .onFailure { _bannerMessage.value = "Voice AI failed: ${it.localizedMessage}" }
            _isAiBusy.value = false
        }
    }

    fun translateText(text: String, targetLanguageName: String) {
        if (_isTranslating.value || text.isBlank()) return
        viewModelScope.launch {
            _isTranslating.value = true
            _translationResult.value = null
            aiRepository.translateText(text, targetLanguageName)
                .onSuccess { translated -> _translationResult.value = translated }
                .onFailure { err -> _bannerMessage.value = "Translate failed: ${err.localizedMessage}" }
            _isTranslating.value = false
        }
    }

    fun clearTranslation() {
        _translationResult.value = null
    }

    private fun persistChatThreads(threads: List<NotesChatThread>) {
        val trimmed = threads.sortedByDescending { it.updatedAtMs }.take(25)
        _notesChatThreads.value = trimmed
        viewModelScope.launch {
            preferences.setAiChatHistoryJson(encodeChatThreads(trimmed))
        }
    }

    private fun saveCurrentMessagesToThread(messages: List<NotesChatMessage>) {
        if (messages.isEmpty()) return
        val threadId = _activeChatThreadId.value ?: UUID.randomUUID().toString().also {
            _activeChatThreadId.value = it
        }
        val title = messages.firstOrNull { it.isUser }?.text?.take(42)?.ifBlank { "New Chat" } ?: "New Chat"
        val updated = NotesChatThread(
            id = threadId,
            title = title,
            updatedAtMs = System.currentTimeMillis(),
            messages = messages.filterNot { it.text.isBlank() }
        )
        val next = listOf(updated) + _notesChatThreads.value.filterNot { it.id == threadId }
        persistChatThreads(next)
    }

    private fun encodeChatThreads(threads: List<NotesChatThread>): String {
        val arr = JSONArray()
        threads.forEach { t ->
            val msgArr = JSONArray()
            t.messages.takeLast(40).forEach { m ->
                msgArr.put(JSONObject().apply {
                    put("id", m.id)
                    put("u", m.isUser)
                    put("t", m.text.take(2500))
                    put("e", m.isError)
                })
            }
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("ts", t.updatedAtMs)
                put("msgs", msgArr)
            })
        }
        return arr.toString()
    }

    private fun decodeChatThreads(raw: String): List<NotesChatThread> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val msgs = mutableListOf<NotesChatMessage>()
                obj.optJSONArray("msgs")?.let { mArr ->
                    for (j in 0 until mArr.length()) {
                        val mo = mArr.optJSONObject(j) ?: continue
                        msgs.add(
                            NotesChatMessage(
                                id = mo.optString("id", UUID.randomUUID().toString()),
                                isUser = mo.optBoolean("u", false),
                                text = mo.optString("t", ""),
                                isError = mo.optBoolean("e", false)
                            )
                        )
                    }
                }
                add(
                    NotesChatThread(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "Chat"),
                        updatedAtMs = obj.optLong("ts", System.currentTimeMillis()),
                        messages = msgs
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun stopNotesChat() {
        activeNotesChatJob?.cancel()
        activeNotesChatJob = null
        _isNotesChatBusy.value = false
        _notesChatMessages.update { list ->
            val updated = list.map { m ->
                if (!m.isUser && m.text.isEmpty()) m.copy(text = "Stopped.", isError = false) else m
            }
            saveCurrentMessagesToThread(updated)
            updated
        }
        _bannerMessage.value = "AI stopped"
    }

    fun stopAllAi() {
        activeAiTaskJob?.cancel()
        activeAiTaskJob = null
        _isAiBusy.value = false
        stopNotesChat()
    }

    fun loadChatThread(threadId: String) {
        val thread = _notesChatThreads.value.firstOrNull { it.id == threadId } ?: return
        activeNotesChatJob?.cancel()
        _isNotesChatBusy.value = false
        _activeChatThreadId.value = thread.id
        _notesChatMessages.value = thread.messages
    }

    fun deleteChatThread(threadId: String) {
        val next = _notesChatThreads.value.filterNot { it.id == threadId }
        persistChatThreads(next)
        if (_activeChatThreadId.value == threadId) {
            _activeChatThreadId.value = null
            _notesChatMessages.value = emptyList()
        }
    }

    fun sendNotesChatMessage(rawQuestion: String, notes: List<NoteDocument>) {
        val question = rawQuestion.trim()
        if (question.isEmpty() || _isNotesChatBusy.value) return
        val historySnapshot = _notesChatMessages.value
        val userMsg = NotesChatMessage(isUser = true, text = question)
        val assistantId = UUID.randomUUID().toString()
        val placeholder = NotesChatMessage(id = assistantId, isUser = false, text = "")
        val newList = historySnapshot + userMsg + placeholder
        _notesChatMessages.value = newList
        _isNotesChatBusy.value = true

        activeNotesChatJob = viewModelScope.launch {
            try {
                aiRepository.chatWithNotes(
                    history = historySnapshot,
                    question = question,
                    notes = notes,
                    onPartial = { streamed ->
                        _notesChatMessages.update { list ->
                            list.map { if (it.id == assistantId) it.copy(text = streamed) else it }
                        }
                    }
                ).onSuccess { finalReply ->
                    _notesChatMessages.update { list ->
                        val updated = list.map { if (it.id == assistantId) it.copy(text = finalReply, isError = false) else it }
                        saveCurrentMessagesToThread(updated)
                        updated
                    }
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Couldn't answer right now. Please try again."
                    _notesChatMessages.update { list ->
                        val updated = list.map { if (it.id == assistantId) it.copy(text = msg, isError = true) else it }
                        saveCurrentMessagesToThread(updated)
                        updated
                    }
                }
            } catch (_: CancellationException) {
                // Forced stop handled by stopNotesChat()
            } finally {
                _isNotesChatBusy.value = false
                activeNotesChatJob = null
            }
        }
    }

    fun clearNotesChat() {
        activeNotesChatJob?.cancel()
        activeNotesChatJob = null
        _isNotesChatBusy.value = false
        _activeChatThreadId.value = null
        _notesChatMessages.value = emptyList()
    }

    fun buildNoteWithAi(promptText: String, onCreated: (String) -> Unit) {
        if (_isAiBusy.value || promptText.isBlank()) return
        activeAiTaskJob = viewModelScope.launch {
            _isAiBusy.value = true
            _aiBuilderError.value = null
            try {
                aiRepository.buildNoteFromPrompt(promptText)
                    .onSuccess { built ->
                        val builtBlocks = mutableListOf<NoteBlock>()
                        built.paragraphs.forEach { para ->
                            builtBlocks.add(NoteBlock(type = "paragraph", text = para))
                        }
                        val allStickies = buildList {
                            if (built.stickyNote.isNotBlank()) add(built.stickyNote)
                            addAll(built.stickyNotes)
                        }.distinct().take(4)
                        val stickyColors = listOf("#FFF3A1", "#C8E4FF", "#C8F0D2", "#FFCEC4")
                        allStickies.forEachIndexed { idx, stickyText ->
                            builtBlocks.add(
                                NoteBlock(
                                    type = "sticky",
                                    text = stickyText,
                                    stickyColorHex = stickyColors[idx % stickyColors.size],
                                    stickyRotation = if (idx % 2 == 0) -1.5 else 1.5
                                )
                            )
                        }
                        val nowMs = System.currentTimeMillis()
                        built.reminders.forEach { rem ->
                            builtBlocks.add(
                                NoteBlock(
                                    type = "reminder",
                                    reminderLabel = rem.label,
                                    reminderEpochMs = nowMs + (rem.offsetMinutes * 60_000L)
                                )
                            )
                        }
                        val builtChecklist = built.checklistItems.map { ChecklistItem(text = it, done = false) }
                        if (builtChecklist.isNotEmpty()) {
                            builtBlocks.add(NoteBlock(type = "checklist_card"))
                        }
                        com.example.util.UiSoundPlayer.playAiChime()
                        createNoteAndOpen(
                            title = built.title,
                            noteType = if (builtChecklist.isNotEmpty() && built.paragraphs.isEmpty()) "checklist" else "text",
                            colorTheme = built.colorTheme,
                            emojiBadge = built.emoji,
                            blocks = builtBlocks,
                            checklistItems = builtChecklist,
                            aiSummary = built.summary.ifBlank { null },
                            onCreated = onCreated
                        )
                        _bannerMessage.value = "AI built \"${built.title}\""
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "AI note builder failed."
                        _aiBuilderError.value = msg
                        _bannerMessage.value = msg
                    }
            } catch (_: CancellationException) {
                _bannerMessage.value = "AI note build stopped"
            } finally {
                _isAiBusy.value = false
                activeAiTaskJob = null
            }
        }
    }

    // --- Admin Actions ---

    fun refreshAdminPanel() = viewModelScope.launch {
        if (isGuest || repository == null) return@launch
        _isLoadingAdminUsers.value = true
        repository.getAdminConfigHint().onSuccess { _adminConfig.value = it }
        repository.fetchPublicUserCount().onSuccess { count ->
            _publicUserCount.value = maxOf(_publicUserCount.value, count)
        }
        repository.fetchAllUsersForAdmin()
            .onSuccess { users ->
                _adminUsers.value = users
                _publicUserCount.value = maxOf(_publicUserCount.value, users.size)
            }
        _isLoadingAdminUsers.value = false
    }

    fun adminUpdateUserAccount(
        targetUser: UserProfile,
        displayName: String,
        username: String,
        email: String,
        bio: String,
        accountStatus: String,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch {
        if (isGuest || repository == null) {
            onResult(false, "Sign in with Google first.")
            return@launch
        }
        repository.adminUpdateUserAccount(
            targetUserId = targetUser.userId,
            displayName = displayName,
            username = username,
            email = email,
            bio = bio,
            accountStatus = accountStatus,
            previousUsername = targetUser.username
        ).onSuccess {
            refreshAdminPanel()
            _bannerMessage.value = "Updated @${username.trim().removePrefix("@")}"
            onResult(true, "User account updated.")
        }.onFailure { err ->
            onResult(false, err.localizedMessage ?: "Failed to update user account.")
        }
    }

    fun adminSetUserAdminRole(
        targetUser: UserProfile,
        makeAdmin: Boolean,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch {
        if (isGuest || repository == null) {
            onResult(false, "Sign in with Google first.")
            return@launch
        }
        repository.adminSetUserAdminRole(targetUser, makeAdmin)
            .onSuccess {
                refreshAdminPanel()
                val msg = if (makeAdmin) {
                    "${targetUser.displayName.ifBlank { "User" }} granted Admin permissions"
                } else {
                    "Admin permissions removed from ${targetUser.displayName.ifBlank { "user" }}"
                }
                _bannerMessage.value = msg
                onResult(true, msg)
            }
            .onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to update admin permission.")
            }
    }

    fun claimAdminWithCode(rawCode: String, onResult: (Boolean, String) -> Unit) = viewModelScope.launch {
        if (isGuest || repository == null) {
            onResult(false, "Sign in with Google to use admin codes.")
            return@launch
        }
        repository.claimAdminWithCode(rawCode, profileState.value)
            .onSuccess {
                _bannerMessage.value = "Admin rights unlocked"
                refreshAdminPanel()
                onResult(true, "Admin rights unlocked!")
            }
            .onFailure { err ->
                onResult(false, err.localizedMessage ?: "Invalid admin secret code.")
            }
    }

    fun setOrRotateAdminCode(newRawCode: String, onResult: (Boolean, String) -> Unit) = viewModelScope.launch {
        if (isGuest || repository == null) {
            onResult(false, "Sign in with Google first.")
            return@launch
        }
        repository.setOrRotateAdminCode(newRawCode)
            .onSuccess {
                refreshAdminPanel()
                _bannerMessage.value = "Admin secret code updated"
                onResult(true, "Secret code saved. Share it only with trusted admins.")
            }
            .onFailure { err ->
                onResult(false, err.localizedMessage ?: "Could not save secret code.")
            }
    }

    fun disableAdminCode(onResult: (Boolean, String) -> Unit) = viewModelScope.launch {
        if (isGuest || repository == null) return@launch
        repository.disableAdminCode()
            .onSuccess {
                refreshAdminPanel()
                onResult(true, "Secret code disabled.")
            }
            .onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to disable code.")
            }
    }

    fun revokeAdminMember(targetUid: String) = viewModelScope.launch {
        if (isGuest || repository == null) return@launch
        repository.revokeAdmin(targetUid)
            .onSuccess { _bannerMessage.value = "Admin access revoked" }
            .onFailure { _bannerMessage.value = it.localizedMessage }
    }

    fun publishWhatsNew(version: String, title: String, message: String, onResult: (Boolean, String) -> Unit) = viewModelScope.launch {
        if (isGuest || repository == null) {
            onResult(false, "Sign in with Google first.")
            return@launch
        }
        repository.publishWhatsNew(version, title, message)
            .onSuccess {
                val pushed = WhatsNewAnnouncement(
                    version = version.trim(),
                    title = title.trim(),
                    message = message.trim(),
                    updatedBy = currentUserId
                )
                _updateInfo.value = AppUpdateChecker.fromWhatsNewAnnouncement(pushed)
                _bannerMessage.value = "Update pushed to all phones in Settings!"
                onResult(true, "Update pushed to Settings & What's New!")
            }
            .onFailure { err ->
                onResult(false, err.localizedMessage ?: "Failed to push update.")
            }
    }
}
