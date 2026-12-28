package com.example

import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiRepository
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.AppPreferences
import com.example.data.ChecklistItem
import com.example.data.GuestWorkspaceSeed
import com.example.data.MoonshipPreferences
import com.example.data.MoonshipRepository
import com.example.data.NoteBlock
import com.example.data.UiState
import com.example.firebase.configureAppCheck
import com.example.firebase.isFirebaseInitialized
import com.example.ui.MoonshipViewModel
import com.example.ui.components.AdminPanelSheet
import com.example.ui.components.AiNoteBuilderSheet
import com.example.ui.components.CategoryManagerSheet
import com.example.ui.components.ExportSheet
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.LiquidGlassConfig
import com.example.ui.components.LocalGlassConfig
import com.example.ui.components.MatrixIntroScreen
import com.example.ui.components.NotesAiChatSheet
import com.example.ui.components.SocialShareSheet
import com.example.ui.components.SuperShareSheet
import com.example.ui.components.TranslatorSheet
import com.example.ui.components.VoiceRecorderSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SocialScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.MoonshipTheme
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.WarmCream
import com.example.ui.theme.parseHexColor
import com.example.util.HapticFeedbackManager
import com.example.util.LocalHaptics
import com.example.util.UiSoundPlayer
import com.example.util.UpdateNotifier
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        // Request the display's highest supported refresh rate (90/120/144Hz) for silky animations
        try {
            val dm = getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val currentMode = display?.mode
            if (display != null && currentMode != null) {
                val bestMode = display.supportedModes
                    .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                    .maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                    window.attributes = window.attributes.apply {
                        preferredDisplayModeId = bestMode.modeId
                    }
                }
            }
        } catch (_: Exception) {
            // Safely keep system default refresh rate on restricted OEM builds
        }

        enableEdgeToEdge()
        setContent {
            MoonshipAppRoot()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun MoonshipAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { MoonshipPreferences(context.applicationContext) }
    val prefsOrNull by preferences.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = null
    )
    val prefs = prefsOrNull ?: AppPreferences()
    val haptics = remember(context) { HapticFeedbackManager(context.applicationContext, prefs.hapticsEnabled) }
    haptics.enabled = prefs.hapticsEnabled
    UiSoundPlayer.enabled = prefs.hapticsEnabled

    var firebaseReady by remember(context) { mutableStateOf(isFirebaseInitialized(context)) }

    var currentUser by remember(firebaseReady) {
        mutableStateOf<FirebaseUser?>(
            if (firebaseReady) {
                try { Firebase.auth.currentUser } catch (_: Exception) { null }
            } else null
        )
    }
    var guestSessionActive by rememberSaveable { mutableStateOf(false) }
    var checkedAutoSignIn by remember { mutableStateOf(false) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose {}
        } else {
            val auth = try { Firebase.auth } catch (_: Exception) { null }
            val listener = FirebaseAuth.AuthStateListener { a -> currentUser = a.currentUser }
            auth?.addAuthStateListener(listener)
            onDispose { auth?.removeAuthStateListener(listener) }
        }
    }

    LaunchedEffect(firebaseReady) {
        if (firebaseReady && !checkedAutoSignIn && currentUser == null) {
            checkedAutoSignIn = true
            val cm = try { CredentialManager.create(context) } catch (_: Exception) { null }
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {
                    currentUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
                },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            guestSessionActive = false
            if (prefs.guestMode) {
                preferences.setGuestMode(false)
            }
        }
    }

    val glassConfig = remember(prefs.glassEnabled, prefs.glassTransparency, prefs.glassBlur, prefs.glassBorderGlow, prefs.glassColorMode) {
        LiquidGlassConfig(
            enabled = prefs.glassEnabled,
            transparency = prefs.glassTransparency,
            blurDp = prefs.glassBlur,
            borderGlow = prefs.glassBorderGlow,
            colorMode = prefs.glassColorMode
        )
    }

    CompositionLocalProvider(
        LocalHaptics provides haptics,
        LocalGlassConfig provides glassConfig
    ) {
        MoonshipTheme(darkTheme = prefs.darkTheme, fontKey = prefs.appFont) {
            if (prefsOrNull == null) {
                Box(modifier = Modifier.fillMaxSize().background(ObsidianCanvas))
            } else if (!prefs.introSeen) {
                // First-time-only Matrix + Apple "hello" intro (never shown in menu, never repeated!)
                MatrixIntroScreen(
                    onFinished = {
                        scope.launch {
                            preferences.setIntroSeen(true)
                        }
                    }
                )
            } else if (currentUser == null && !guestSessionActive) {
                AuthScreen(
                    onAuthSuccess = {
                        firebaseReady = isFirebaseInitialized(context)
                        guestSessionActive = false
                        scope.launch { preferences.setGuestMode(false) }
                        currentUser = if (firebaseReady) {
                            try { Firebase.auth.currentUser } catch (_: Exception) { null }
                        } else null
                    },
                    onContinueAsGuest = {
                        guestSessionActive = true
                        scope.launch { preferences.setGuestMode(true) }
                    }
                )
            } else {
                val isGuest = !firebaseReady || currentUser == null
                val uid = currentUser?.uid ?: GuestWorkspaceSeed.GUEST_USER_ID
                key(uid) {
                    AuthenticatedMoonshipApp(
                        currentUserId = uid,
                        isGuest = isGuest,
                        firebaseReady = firebaseReady,
                        preferences = preferences,
                        onAuthUpgraded = {
                            firebaseReady = isFirebaseInitialized(context)
                            guestSessionActive = false
                            scope.launch { preferences.setGuestMode(false) }
                            currentUser = if (firebaseReady) {
                                try { Firebase.auth.currentUser } catch (_: Exception) { null }
                            } else null
                        },
                        onExitGuest = {
                            guestSessionActive = false
                            scope.launch { preferences.setGuestMode(false) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMoonshipApp(
    currentUserId: String,
    isGuest: Boolean,
    firebaseReady: Boolean,
    preferences: MoonshipPreferences,
    onAuthUpgraded: () -> Unit,
    onExitGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current

    val viewModel: MoonshipViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = if (isGuest || !firebaseReady) null else {
                    try {
                        val dbResId = app.resources.getIdentifier("firestore_database_id", "string", app.packageName)
                        if (dbResId != 0) {
                            val dbId = app.getString(dbResId)
                            MoonshipRepository(FirebaseFirestore.getInstance(dbId))
                        } else {
                            MoonshipRepository(FirebaseFirestore.getInstance())
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                MoonshipViewModel(
                    repository = repo,
                    preferences = preferences,
                    aiRepository = AiRepository(),
                    currentUserId = currentUserId,
                    isGuest = isGuest || repo == null,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val categories by viewModel.categoriesState.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategorySlug.collectAsStateWithLifecycle()
    val activeCollectionId by viewModel.activeCollectionId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val deletedStack by viewModel.deletedStack.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val isAiBusy by viewModel.isAiBusy.collectAsStateWithLifecycle()
    val aiSummaryResult by viewModel.aiSummaryResult.collectAsStateWithLifecycle()
    val aiVoiceAnalysis by viewModel.aiVoiceAnalysis.collectAsStateWithLifecycle()
    val aiBuilderError by viewModel.aiBuilderError.collectAsStateWithLifecycle()
    val searchUserResult by viewModel.searchUserResult.collectAsStateWithLifecycle()
    val searchUserResults by viewModel.searchUserResults.collectAsStateWithLifecycle()
    val isSearchingUsers by viewModel.isSearchingUsers.collectAsStateWithLifecycle()
    val searchUserStatus by viewModel.searchUserStatus.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminsList by viewModel.adminsList.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfig.collectAsStateWithLifecycle()
    val publicUserCount by viewModel.publicUserCount.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val isLoadingAdminUsers by viewModel.isLoadingAdminUsers.collectAsStateWithLifecycle()
    val whatsNew by viewModel.whatsNewState.collectAsStateWithLifecycle()
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateError by viewModel.updateError.collectAsStateWithLifecycle()
    val translationResult by viewModel.translationResult.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val notesChatMessages by viewModel.notesChatMessages.collectAsStateWithLifecycle()
    val isNotesChatBusy by viewModel.isNotesChatBusy.collectAsStateWithLifecycle()
    val notesChatThreads by viewModel.notesChatThreads.collectAsStateWithLifecycle()
    val activeChatThreadId by viewModel.activeChatThreadId.collectAsStateWithLifecycle()
    val guestNumericId by viewModel.guestNumericId.collectAsStateWithLifecycle()

    var activeNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var shareTargetNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var showVoiceSheet by rememberSaveable { mutableStateOf(false) }
    var showCategorySheet by rememberSaveable { mutableStateOf(false) }
    var showSocialScreen by rememberSaveable { mutableStateOf(false) }
    var showProfileScreen by rememberSaveable { mutableStateOf(false) }
    var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
    var showTrashScreen by rememberSaveable { mutableStateOf(false) }
    var showShareSheet by rememberSaveable { mutableStateOf(false) }
    var showSuperShareSheet by rememberSaveable { mutableStateOf(false) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }
    var showAdminPanel by rememberSaveable { mutableStateOf(false) }
    var showTranslatorSheet by rememberSaveable { mutableStateOf(false) }
    var showNotesAiChat by rememberSaveable { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var dismissedUpdateVersion by remember { mutableStateOf<String?>(null) }
    var notifiedUpdateVersion by remember { mutableStateOf<String?>(null) }
    var showAiNoteBuilder by remember { mutableStateOf(false) }
    var translatorInitialText by remember { mutableStateOf("") }
    var translatorReplaceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var snapTriggerKey by remember { mutableIntStateOf(0) }
    var snapDustColor by remember { mutableStateOf(CoralTerracotta) }

    val availableUpdate = updateInfo?.takeIf { it.hasUpdate && it.latestVersion != prefs.skippedUpdateVersion }

    // Check for in-app updates immediately on launch and when pushed updates change
    LaunchedEffect(Unit, whatsNew?.version, whatsNew?.message) {
        viewModel.checkForUpdates(silent = true, pushedUpdate = whatsNew)
    }

    LaunchedEffect(availableUpdate?.latestVersion, updateInfo?.hasUpdate) {
        val info = availableUpdate
        val ver = info?.latestVersion
        if (info != null && ver != null) {
            if (ver != notifiedUpdateVersion) {
                notifiedUpdateVersion = ver
                UpdateNotifier.notifyUpdateAvailable(context, info)
            }
            if (ver != dismissedUpdateVersion) {
                showUpdateDialog = true
            }
        }
        val hostIntent = (context as? ComponentActivity)?.intent
        if (hostIntent?.getBooleanExtra(UpdateNotifier.EXTRA_OPEN_UPDATE_DIALOG, false) == true &&
            updateInfo?.hasUpdate == true
        ) {
            hostIntent.removeExtra(UpdateNotifier.EXTRA_OPEN_UPDATE_DIALOG)
            showUpdateDialog = true
        }
    }

    val allNotes = (notesState as? UiState.Success)?.data.orEmpty()
    val activeNote = allNotes.firstOrNull { it.id == activeNoteId }
    val trashedNotes = allNotes.filter { it.isTrashed() }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(3600L)
            viewModel.dismissBanner()
        }
    }

    var lastActiveNote by remember { mutableStateOf(activeNote) }
    if (activeNote != null) {
        lastActiveNote = activeNote
    }

    val screenKey = when {
        activeNote != null -> "editor_${activeNote.id}"
        showSocialScreen -> "social"
        showProfileScreen -> "profile"
        showSettingsScreen -> "settings"
        showTrashScreen -> "trash"
        else -> "dashboard"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = screenKey,
            transitionSpec = {
                if (targetState == "dashboard") {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                        .togetherWith(fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                } else {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(fadeOut(tween(160)))
                }
            },
            label = "main_screen_transition",
            modifier = Modifier.fillMaxSize()
        ) { targetKey ->
        val slotNote = activeNote ?: lastActiveNote
        if (targetKey.startsWith("editor_") && slotNote != null) {
            NoteEditorScreen(
                note = slotNote,
                saveStatus = saveStatus,
                isAiBusy = isAiBusy,
                aiSummaryResult = aiSummaryResult,
                onClearAiSummary = viewModel::clearAiSummary,
                onSave = { updatedNote, isAutoDraft ->
                    viewModel.saveNote(updatedNote, isAutoDraft)
                    if (!isAutoDraft) {
                        activeNoteId = null
                    }
                },
                onBack = { activeNoteId = null },
                onOpenShareSheet = {
                    shareTargetNoteId = slotNote.id
                    showShareSheet = true
                },
                onOpenExportSheet = { showExportSheet = true },
                onOpenVoiceSheet = { showVoiceSheet = true },
                onSummarizeWithAi = viewModel::summarizeNoteWithAi,
                onOpenTranslator = { text, onReplace ->
                    translatorInitialText = text
                    translatorReplaceCallback = onReplace
                    viewModel.clearTranslation()
                    showTranslatorSheet = true
                },
                onOpenAiBuilder = {
                    scope.launch { UiSoundPlayer.playClick() }
                    showAiNoteBuilder = true
                },
                onDeleteWithSnap = { target ->
                    haptics.snapDelete()
                    scope.launch { UiSoundPlayer.playTrashCrumple() }
                    snapDustColor = parseHexColor(target.colorTheme)
                    snapTriggerKey++
                    activeNoteId = null
                    viewModel.softDeleteWithUndo(target)
                },
                currentUserId = currentUserId,
                onLeaveGroup = {
                    viewModel.leaveSharedNote(slotNote) {
                        activeNoteId = null
                    }
                }
            )
        } else if (targetKey == "social") {
            SocialScreen(
                profile = profile,
                currentUserId = currentUserId,
                isGuest = isGuest,
                allNotes = allNotes.filter { !it.isTrashed() },
                searchResults = searchUserResults,
                searchStatus = searchUserStatus,
                isSearching = isSearchingUsers,
                onAuthSuccess = {
                    showSocialScreen = false
                    onAuthUpgraded()
                },
                onSaveNickname = viewModel::saveNickname,
                onSearchNicknames = viewModel::lookupCollaborator,
                onClearSearch = viewModel::clearCollaboratorSearch,
                onCreateSharedNote = { target, title, colorHex, role ->
                    viewModel.createSharedNoteWith(
                        target = target,
                        title = title,
                        colorTheme = colorHex,
                        role = role
                    ) { newNoteId ->
                        showSocialScreen = false
                        activeNoteId = newNoteId
                    }
                },
                onCreateSharedNoteGroup = { targets, title, colorHex, role ->
                    viewModel.createSharedNoteGroup(
                        targets = targets,
                        title = title,
                        colorTheme = colorHex,
                        role = role
                    ) { newNoteId ->
                        showSocialScreen = false
                        activeNoteId = newNoteId
                    }
                },
                onSharePersonalNote = { note, target, role ->
                    viewModel.inviteCollaborator(note, target, role)
                },
                onOpenNote = { noteId ->
                    showSocialScreen = false
                    activeNoteId = noteId
                },
                onBack = { showSocialScreen = false },
                guestNumericId = guestNumericId,
                onExportGuestShareCode = viewModel::exportGuestShareCode,
                onImportGuestShareCode = viewModel::importGuestShareCode,
                onOpenSuperShare = { showSuperShareSheet = true }
            )
        } else if (targetKey == "profile") {
            ProfileScreen(
                profile = profile,
                isGuest = isGuest,
                isAdmin = isAdmin,
                isPrimaryOwner = viewModel.isPrimaryOwner,
                notesCount = allNotes.count { !it.isTrashed() },
                sharedCount = allNotes.count { !it.isTrashed() && it.isSharedWithOthers() },
                lastSyncedLabel = prefs.lastSyncedLabel,
                onAuthSuccess = {
                    showProfileScreen = false
                    onAuthUpgraded()
                },
                onSaveProfile = viewModel::updateProfile,
                onSignOut = {
                    showProfileScreen = false
                    if (isGuest) {
                        onExitGuest()
                    } else {
                        val cm = try { CredentialManager.create(context) } catch (_: Exception) { null }
                        signOutUser(
                            credentialManager = cm,
                            scope = scope
                        )
                    }
                },
                onBack = { showProfileScreen = false }
            )
        } else if (targetKey == "settings") {
            SettingsScreen(
                preferences = prefs,
                isGuest = isGuest,
                updateInfo = updateInfo,
                isCheckingUpdate = isCheckingUpdate,
                updateError = updateError,
                whatsNew = whatsNew,
                isAdmin = isAdmin,
                isPrimaryOwner = viewModel.isPrimaryOwner,
                onToggleDarkTheme = viewModel::setDarkTheme,
                onToggleHaptics = viewModel::setHapticsEnabled,
                onSelectAppFont = viewModel::setAppFont,
                onToggleAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
                onOpenUpdateDialog = {
                    showSettingsScreen = false
                    if (updateInfo?.hasUpdate == true) {
                        showUpdateDialog = true
                    }
                },
                onOpenAdminPanel = {
                    showSettingsScreen = false
                    showAdminPanel = true
                },
                onClaimAdminCode = viewModel::claimAdminWithCode,
                onToggleGlassEnabled = viewModel::setGlassEnabled,
                onGlassTransparencyChange = viewModel::setGlassTransparency,
                onGlassBlurChange = viewModel::setGlassBlur,
                onGlassBorderGlowChange = viewModel::setGlassBorderGlow,
                onGlassColorModeChange = viewModel::setGlassColorMode,
                onResetGlassSettings = viewModel::resetGlassSettings,
                onBack = { showSettingsScreen = false },
                guestNumericId = guestNumericId,
                profile = profile,
                onOpenProfile = {
                    showSettingsScreen = false
                    showProfileScreen = true
                },
                onSaveCustomFontStrokes = viewModel::setCustomFontStrokesJson,
                onSetDeveloperModeEnabled = viewModel::setDeveloperModeEnabled,
                onResetWelcomeIntro = {
                    scope.launch {
                        preferences.setIntroSeen(false)
                    }
                },
                onSimulateUpdateForTesting = {
                    viewModel.simulateUpdateForTesting("2.0")
                },
                onClearSimulatedUpdate = viewModel::clearSimulatedUpdate
            )
        } else if (targetKey == "trash") {
            TrashScreen(
                trashedNotes = trashedNotes,
                onRestoreNote = viewModel::restoreFromTrash,
                onDeleteForever = viewModel::deleteForever,
                onEmptyTrash = { ids ->
                    val idSet = ids.toSet()
                    viewModel.emptyTrash(trashedNotes.filter { it.id in idSet })
                },
                onBack = { showTrashScreen = false }
            )
        } else {
            DashboardScreen(
                notesState = notesState,
                categories = categories,
                profile = profile,
                preferences = prefs,
                selectedCategorySlug = selectedCategory,
                activeCollectionId = activeCollectionId,
                searchQuery = searchQuery,
                deletedStack = deletedStack,
                isAiBusy = isAiBusy,
                snapTriggerKey = snapTriggerKey,
                snapDustColor = snapDustColor,
                onSnapDone = { snapTriggerKey = 0 },
                onSelectCategory = viewModel::selectCategory,
                onOpenCollection = viewModel::openCollection,
                onSearchChange = viewModel::updateSearch,
                onOpenNote = { id -> activeNoteId = id },
                onCreateQuickNote = { noteType, colorHex, items ->
                    viewModel.createNoteAndOpen(
                        title = if (noteType == "collection") "New Collection" else "",
                        noteType = noteType,
                        colorTheme = colorHex,
                        emojiBadge = if (noteType == "collection") "📁" else null,
                        blocks = if (noteType == "text") listOf(NoteBlock(type = "paragraph", pageIndex = 0)) else emptyList(),
                        checklistItems = items
                    ) { newId ->
                        if (noteType != "collection") activeNoteId = newId
                    }
                },
                onOpenVoiceRecorder = { showVoiceSheet = true },
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleChecklistItem = viewModel::toggleChecklistItem,
                onDeleteNoteWithSnap = { target ->
                    haptics.snapDelete()
                    scope.launch { UiSoundPlayer.playTrashCrumple() }
                    snapDustColor = parseHexColor(target.colorTheme)
                    snapTriggerKey++
                    viewModel.softDeleteWithUndo(target)
                },
                onUndoDelete = viewModel::undoDelete,
                onResortWithAi = { viewModel.resortAllNotesWithAi(allNotes, categories) },
                onToggleGridView = { viewModel.setGridView(!prefs.gridView) },
                onOpenCategories = { showCategorySheet = true },
                onOpenSocialMenu = { showSocialScreen = true },
                onOpenSettings = { showSettingsScreen = true },
                onOpenProfile = { showProfileScreen = true },
                onOpenTrash = { showTrashScreen = true },
                trashedCount = trashedNotes.size,
                onMoveNotesToFolder = { ids, folderId ->
                    viewModel.moveNotesToFolder(ids.toList(), folderId.ifBlank { null })
                },
                onCreateFolderWithNotes = { ids, folderName ->
                    viewModel.createFolderWithNotes(folderName, ids.toList())
                },
                onDeleteMultipleNotes = { ids ->
                    val targets = allNotes.filter { it.id in ids }
                    if (targets.isNotEmpty()) {
                        haptics.snapDelete()
                        scope.launch { UiSoundPlayer.playTrashCrumple() }
                        viewModel.softDeleteMultipleNotes(targets)
                    }
                },
                onShareMultipleNotes = { selected ->
                    if (selected.isNotEmpty()) {
                        val combined = selected.joinToString("\n\n────────\n\n") { note ->
                            buildString {
                                append(note.title.ifBlank { "Untitled Note" })
                                if (note.blocks.isNotEmpty()) {
                                    append("\n")
                                    append(note.blocks.joinToString("\n") { it.text.ifBlank { it.transcript } }.trim())
                                }
                                if (note.checklistItems.isNotEmpty()) {
                                    append("\n")
                                    append(note.checklistItems.joinToString("\n") { (if (it.done) "[x] " else "[ ] ") + it.text })
                                }
                            }
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Shared from Bentoki Notes (${selected.size})")
                            putExtra(Intent.EXTRA_TEXT, combined)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share ${selected.size} notes"))
                    }
                },
                onOpenAiChat = {
                    showNotesAiChat = true
                },
                onCreateSharedNote = {
                    viewModel.createNoteAndOpen(
                        title = "Shared Note",
                        noteType = "text",
                        colorTheme = "#9EC5E5"
                    ) { newId ->
                        shareTargetNoteId = newId
                        activeNoteId = newId
                        showShareSheet = true
                    }
                },
                onShareExistingNote = { note ->
                    shareTargetNoteId = note.id
                    showShareSheet = true
                },
                onSetSortOrder = viewModel::setNoteSortOrder,
                onSaveCoverHeight = { noteId, hDp ->
                    viewModel.saveCoverHeight(noteId, hDp.toFloat(), prefs.coverHeightsJson)
                },
                onSaveManualOrder = viewModel::saveManualNoteOrder,
                onMoveNotesToCategory = { ids, slug ->
                    viewModel.moveNotesToCategory(ids.toList(), if (slug == "all") null else slug)
                },
                onOpenSuperShare = { showSuperShareSheet = true }
            )
        }
        }

        // Full-screen Bentoki AI Chat experience (slides up smoothly like a dedicated AI chat app)
        AnimatedVisibility(
            visible = showNotesAiChat,
            enter = slideInVertically(
                initialOffsetY = { it / 6 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(tween(220)),
            exit = slideOutVertically(
                targetOffsetY = { it / 5 },
                animationSpec = tween(200)
            ) + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val activeUserNotes = allNotes.filter { !it.isTrashed() && it.noteType != "collection" }
            NotesAiChatSheet(
                noteCount = activeUserNotes.size,
                messages = notesChatMessages,
                isBusy = isNotesChatBusy,
                isDark = prefs.darkTheme,
                onSendMessage = { prompt -> viewModel.sendNotesChatMessage(prompt, activeUserNotes) },
                onClearChat = viewModel::clearNotesChat,
                onDismiss = { showNotesAiChat = false },
                threads = notesChatThreads,
                activeThreadId = activeChatThreadId,
                onSelectThread = viewModel::loadChatThread,
                onDeleteThread = viewModel::deleteChatThread,
                onStopAi = viewModel::stopNotesChat,
                onBuildNoteFromPrompt = { prompt ->
                    viewModel.buildNoteWithAi(prompt) { newId ->
                        showNotesAiChat = false
                        activeNoteId = newId
                    }
                }
            )
        }

        // Non-blocking frosted toast banner
        AnimatedVisibility(
            visible = bannerMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp, start = 20.dp, end = 20.dp)
        ) {
            val msg = bannerMessage
            if (msg != null) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xE618181D),
                    shadowElevation = 8.dp
                ) {
                    TextButton(onClick = viewModel::dismissBanner) {
                        Text(
                            text = msg,
                            color = WarmCream,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Subtle "Update ready" pill on Dashboard if user tapped Later
        AnimatedVisibility(
            visible = availableUpdate != null && bannerMessage == null && activeNote == null &&
                !showSocialScreen && !showProfileScreen && !showSettingsScreen && !showTrashScreen && !showUpdateDialog,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            if (availableUpdate != null) {
                Surface(
                    onClick = { showUpdateDialog = true },
                    shape = CircleShape,
                    color = Color(0xFF1D1D24),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = "Update v${availableUpdate.latestVersion} ready • Tap to update",
                        color = com.example.ui.theme.SolarYellow,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    // --- Modals & Sheets ---
    if (showVoiceSheet) {
        VoiceRecorderSheet(
            aiAnalysis = aiVoiceAnalysis,
            isAiBusy = isAiBusy,
            onAnalyzeWithAi = viewModel::analyzeVoiceWithAi,
            onBuildNoteWithAi = { transcript ->
                viewModel.clearVoiceAnalysis()
                showVoiceSheet = false
                viewModel.buildNoteWithAi(transcript) { newId ->
                    activeNoteId = newId
                }
            },
            onSaveVoiceNote = { transcript, duration, waveform, analysis, audioPath, languageCode ->
                val voiceBlock = NoteBlock(
                    type = "voice",
                    text = transcript,
                    transcript = transcript,
                    voiceDurationSec = duration,
                    waveform = waveform,
                    audioPath = audioPath,
                    voiceLanguage = languageCode
                )
                val targetNote = activeNote
                if (targetNote != null) {
                    viewModel.saveNote(
                        targetNote.copy(
                            blocks = targetNote.blocks + voiceBlock,
                            aiSummary = analysis?.summary ?: targetNote.aiSummary
                        ),
                        isAutoDraft = false
                    )
                } else {
                    val actions = analysis?.actionItems.orEmpty().map { ChecklistItem(text = it, done = false) }
                    viewModel.createNoteAndOpen(
                        title = analysis?.title ?: "Voice Note",
                        noteType = "voice",
                        colorTheme = "#9EC5E5",
                        blocks = listOf(voiceBlock),
                        checklistItems = actions,
                        aiSummary = analysis?.summary
                    ) { newId -> activeNoteId = newId }
                }
                viewModel.clearVoiceAnalysis()
                showVoiceSheet = false
            },
            onDismiss = {
                viewModel.clearVoiceAnalysis()
                showVoiceSheet = false
            }
        )
    }

    if (showCategorySheet) {
        CategoryManagerSheet(
            categories = categories,
            onCreateCategory = viewModel::createCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onDismiss = { showCategorySheet = false }
        )
    }


    if (showTranslatorSheet) {
        TranslatorSheet(
            initialText = translatorInitialText,
            translatedText = translationResult,
            isTranslating = isTranslating,
            onTranslate = viewModel::translateText,
            onInsertBelow = if (activeNote != null) { translated ->
                val target = activeNote
                viewModel.saveNote(
                    target.copy(blocks = target.blocks + NoteBlock(type = "paragraph", text = translated)),
                    isAutoDraft = true
                )
                viewModel.clearTranslation()
                showTranslatorSheet = false
            } else null,
            onReplaceText = translatorReplaceCallback?.let { cb ->
                { translated ->
                    cb(translated)
                    viewModel.clearTranslation()
                    showTranslatorSheet = false
                }
            },
            onDismiss = {
                viewModel.clearTranslation()
                showTranslatorSheet = false
            }
        )
    }

    if (showAdminPanel && (isAdmin || viewModel.isPrimaryOwner)) {
        AdminPanelSheet(
            isPrimaryOwner = viewModel.isPrimaryOwner,
            currentUserId = currentUserId,
            adminConfig = adminConfig,
            admins = adminsList,
            allUsers = adminUsers,
            isLoadingUsers = isLoadingAdminUsers,
            allNotes = allNotes,
            publicUserCount = publicUserCount,
            whatsNew = whatsNew,
            onRefresh = viewModel::refreshAdminPanel,
            onSetOrRotateCode = viewModel::setOrRotateAdminCode,
            onDisableCode = viewModel::disableAdminCode,
            onRevokeAdmin = viewModel::revokeAdminMember,
            onAdminUpdateUserAccount = viewModel::adminUpdateUserAccount,
            onAdminToggleUserRole = viewModel::adminSetUserAdminRole,
            onPublishWhatsNew = viewModel::publishWhatsNew,
            onDismiss = { showAdminPanel = false }
        )
    }

    val shareTargetNote = allNotes.firstOrNull { it.id == (shareTargetNoteId ?: activeNoteId) }
    if (showShareSheet && shareTargetNote != null) {
        SocialShareSheet(
            note = shareTargetNote,
            currentUserId = currentUserId,
            currentUsername = profile?.username ?: "",
            isGuest = isGuest,
            onAuthSuccess = {
                showShareSheet = false
                shareTargetNoteId = null
                onAuthUpgraded()
            },
            searchResult = searchUserResult,
            searchResults = searchUserResults,
            searchStatus = searchUserStatus,
            onLookupUser = viewModel::lookupCollaborator,
            onInviteUser = { entry, role -> viewModel.inviteCollaborator(shareTargetNote, entry, role) },
            onRemoveCollaborator = { targetUid -> viewModel.removeCollaborator(shareTargetNote, targetUid) },
            onGenerateShareLink = { role, onToken -> viewModel.generateShareLink(shareTargetNote, role, onToken) },
            onLeaveGroup = {
                viewModel.leaveSharedNote(shareTargetNote) {
                    showShareSheet = false
                    shareTargetNoteId = null
                    activeNoteId = null
                }
            },
            onDismiss = {
                viewModel.clearCollaboratorSearch()
                showShareSheet = false
                shareTargetNoteId = null
            }
        )
    }

    if (showSuperShareSheet) {
        val activeNonTrashed = allNotes.filter { !it.isTrashed() }
        val localSenderName = profile?.displayName?.ifBlank { null }
            ?: if (isGuest) "Guest $guestNumericId" else (android.os.Build.MODEL ?: "Bentoki User")
        SuperShareSheet(
            notes = activeNonTrashed.filter { it.noteType != "collection" },
            folders = activeNonTrashed.filter { it.noteType == "collection" },
            allNotesIncludingChildren = activeNonTrashed,
            senderDisplayName = localSenderName,
            isSignedIn = !isGuest,
            onSendSuperShare = { code, kind, title, noteIds, onResult ->
                viewModel.sendSuperShare(
                    code = code,
                    kind = kind,
                    title = title,
                    noteIds = noteIds,
                    allNotes = activeNonTrashed,
                    onResult = onResult
                )
            },
            onReceiveSuperShare = { code, onResult ->
                viewModel.receiveSuperShare(code = code, onResult = onResult)
            },
            onImportOfflineNote = { rawPayload, onResult ->
                viewModel.importGuestShareCode(rawPayload, onResult)
            },
            onImportNearbyItems = { kind, title, senderName, items, onResult ->
                viewModel.importNearbyItems(kind, title, senderName, items, onResult)
            },
            onDismiss = { showSuperShareSheet = false }
        )
    }



    val pendingUpdate = updateInfo
    if (showUpdateDialog && pendingUpdate?.hasUpdate == true) {
        InAppUpdateDialog(
            updateInfo = pendingUpdate,
            onOpenSettings = {
                dismissedUpdateVersion = pendingUpdate.latestVersion
                showUpdateDialog = false
                showSettingsScreen = true
            },
            onSkipVersion = { ver ->
                dismissedUpdateVersion = ver
                viewModel.skipUpdateVersion(ver)
            },
            onDismiss = {
                dismissedUpdateVersion = updateInfo?.latestVersion
                showUpdateDialog = false
            }
        )
    }

    if (showExportSheet && activeNote != null) {
        ExportSheet(
            note = activeNote,
            onDismiss = { showExportSheet = false }
        )
    }

    if (showAiNoteBuilder) {
        AiNoteBuilderSheet(
            isBusy = isAiBusy,
            errorMessage = aiBuilderError,
            onGenerateNote = { prompt ->
                viewModel.clearAiBuilderError()
                viewModel.buildNoteWithAi(prompt) { newId ->
                    showAiNoteBuilder = false
                    activeNoteId = newId
                }
            },
            onDismiss = {
                viewModel.clearAiBuilderError()
                showAiNoteBuilder = false
            }
        )
    }
}
