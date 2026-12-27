package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.example.data.AppPreferences
import com.example.data.ChecklistItem
import com.example.data.NoteCategory
import com.example.data.NoteDocument
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.DeletedToastItem
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.GradientStatusBarScrim
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.InnovativeFloatingDock
import com.example.ui.components.MiniTrashUndoBar
import com.example.ui.components.ThanosSnapOverlay
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.LightBorder
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightElevated
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianMutedText
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics

@Composable
fun DashboardScreen(
    notesState: UiState<List<NoteDocument>>,
    categories: List<NoteCategory>,
    profile: UserProfile?,
    preferences: AppPreferences,
    selectedCategorySlug: String,
    activeCollectionId: String?,
    searchQuery: String,
    deletedStack: List<DeletedToastItem>,
    isAiBusy: Boolean,
    snapTriggerKey: Int,
    snapDustColor: Color,
    onSnapDone: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenCollection: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onCreateQuickNote: (noteType: String, colorHex: String, items: List<ChecklistItem>) -> Unit,
    onOpenVoiceRecorder: () -> Unit,
    onToggleFavorite: (NoteDocument) -> Unit,
    onToggleChecklistItem: (NoteDocument, String) -> Unit,
    onDeleteNoteWithSnap: (NoteDocument) -> Unit,
    onUndoDelete: (String) -> Unit,
    onResortWithAi: () -> Unit,
    onToggleGridView: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenSocialMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    trashedCount: Int = 0,
    onMoveNotesToFolder: (Set<String>, String) -> Unit = { _, _ -> },
    onCreateFolderWithNotes: (Set<String>, String) -> Unit = { _, _ -> },
    onDeleteMultipleNotes: (Set<String>) -> Unit = {},
    onShareMultipleNotes: (List<NoteDocument>) -> Unit = {},
    onOpenAiChat: () -> Unit = {},
    onCreateSharedNote: () -> Unit = {},
    onShareExistingNote: (NoteDocument) -> Unit = {},
    onSetSortOrder: (String) -> Unit = {},
    onSaveCoverHeight: (String, Int) -> Unit = { _, _ -> },
    onSaveManualOrder: (List<String>) -> Unit = {},
    onMoveNotesToCategory: (Set<String>, String) -> Unit = { _, _ -> },
    onOpenSuperShare: (NoteDocument?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    val isDark = preferences.darkTheme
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
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
    }
    val canvasBg = if (isDark) ObsidianCanvas else LightCanvas
    val surfaceBg = if (isDark) ObsidianElevated else LightElevated
    val borderCol = if (isDark) ObsidianBorder else LightBorder
    val onCanvas = if (isDark) Color.White else Color(0xFF141414)
    val mutedText = if (isDark) ObsidianMutedText else Color(0xFF6E6856)

    val scope = rememberCoroutineScope()
    var showRightMenuDrawer by remember { mutableStateOf(false) }
    var showLeftNotesDrawer by remember { mutableStateOf(false) }
    var showCreatePicker by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCombineFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val isSelectionMode = selectedIds.isNotEmpty()
    val menuSpin = remember { Animatable(0f) }
    val menuInteraction = remember { MutableInteractionSource() }
    val menuPressed by menuInteraction.collectIsPressedAsState()
    val menuScale by animateFloatAsState(
        targetValue = if (menuPressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "menu_btn_scale"
    )

    var showSortMenu by remember { mutableStateOf(false) }
    var showMoveCategoryDialog by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    val coverHeightsMap = remember(preferences.coverHeightsJson) {
        runCatching {
            val obj = org.json.JSONObject(preferences.coverHeightsJson.ifBlank { "{}" })
            buildMap<String, Int> {
                obj.keys().forEach { k -> put(k, obj.optInt(k, 0)) }
            }
        }.getOrDefault(emptyMap())
    }
    val manualOrderIds = remember(preferences.manualNoteOrderJson) {
        runCatching {
            val arr = org.json.JSONArray(preferences.manualNoteOrderJson.ifBlank { "[]" })
            buildList<String> {
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
        }.getOrDefault(emptyList())
    }

    // Proper BackHandler hierarchy
    BackHandler(enabled = isSelectionMode || reorderMode || showMoveCategoryDialog || showCombineFolderDialog || showRightMenuDrawer || showLeftNotesDrawer || showCreatePicker || activeCollectionId != null) {
        when {
            showMoveCategoryDialog -> showMoveCategoryDialog = false
            showCombineFolderDialog -> showCombineFolderDialog = false
            reorderMode -> reorderMode = false
            isSelectionMode -> selectedIds = emptySet()
            showCreatePicker -> showCreatePicker = false
            showRightMenuDrawer -> showRightMenuDrawer = false
            showLeftNotesDrawer -> showLeftNotesDrawer = false
            activeCollectionId != null -> onOpenCollection(null)
        }
    }

    val allNotes = remember(notesState) {
        (notesState as? UiState.Success)?.data.orEmpty().filter { !it.isTrashed() }
    }
    val activeCollection = remember(allNotes, activeCollectionId) {
        allNotes.firstOrNull { it.id == activeCollectionId }
    }
    val regularNotes = remember(allNotes) { allNotes.filter { it.noteType != "collection" } }
    val collections = remember(allNotes) { allNotes.filter { it.noteType == "collection" } }

    val filteredNotes = remember(allNotes, selectedCategorySlug, activeCollectionId, searchQuery, preferences.noteSortOrder, manualOrderIds) {
        val base = when {
            activeCollectionId != null -> allNotes.filter { it.parentCollectionId == activeCollectionId }
            selectedCategorySlug == "all" -> allNotes.filter { it.parentCollectionId.isNullOrBlank() }
            selectedCategorySlug == "important" -> regularNotes.filter { it.important }
            selectedCategorySlug == "todo" -> regularNotes.filter { it.noteType == "checklist" || it.checklistItems.isNotEmpty() }
            selectedCategorySlug == "shared" -> regularNotes.filter { it.isSharedWithOthers() }
            else -> regularNotes.filter { it.categoryId == selectedCategorySlug }
        }
        val searched = if (searchQuery.isBlank()) base
        else base.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.blocks.any { b -> b.text.contains(searchQuery, ignoreCase = true) || b.transcript.contains(searchQuery, ignoreCase = true) } ||
                it.checklistItems.any { c -> c.text.contains(searchQuery, ignoreCase = true) }
        }
        // Use createdAt for stable ordering so liking a note NEVER moves it!
        when (preferences.noteSortOrder) {
            "oldest" -> searched.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            "manual" -> {
                val indexMap = manualOrderIds.withIndex().associate { it.value to it.index }
                searched.sortedWith(
                    compareBy<NoteDocument> { indexMap[it.id] ?: Int.MAX_VALUE }
                        .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                )
            }
            else -> searched.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            // Swipe left-to-right opens AI-style notes list sidebar; right-to-left opens menu!
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onHorizontalDrag = { _, delta -> dragAccum += delta },
                    onDragEnd = {
                        if (dragAccum > 165f && !showRightMenuDrawer && !isSelectionMode) {
                            haptics.toggle()
                            showLeftNotesDrawer = true
                        } else if (dragAccum < -165f && !showLeftNotesDrawer && !isSelectionMode) {
                            haptics.toggle()
                            showRightMenuDrawer = true
                        }
                        dragAccum = 0f
                    }
                )
            }
    ) {
        // Signature dotted grid journal background (wider spacing & softer neutral grey)
        val dotColor = Color(0xFF8E8E98).copy(alpha = if (isDark) 0.28f else 0.24f)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 34.dp.toPx()
            val radius = 1.35.dp.toPx()
            var y = spacing * 0.5f
            while (y < size.height) {
                var x = spacing * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = radius,
                        center = Offset(x, y)
                    )
                    x += spacing
                }
                y += spacing
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Clean Header ("My\nNotes" + [Frosted Social] [Rounded-square :: Menu])
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (activeCollection != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        CircleIconActionButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to all notes",
                            onClick = { onOpenCollection(null) },
                            containerColor = surfaceBg.copy(alpha = 0.88f),
                            iconColor = onCanvas,
                            borderColor = borderCol,
                            iconAnimStyle = IconAnimStyle.BOUNCE
                        )
                        Column {
                            Text(activeCollection.emojiBadge ?: "📁", fontSize = 18.sp)
                            Text(
                                activeCollection.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = onCanvas,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Bentoki\nNotes",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 34.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.8).sp
                        ),
                        color = onCanvas
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // AI Notes Chatbot button
                    CircleIconActionButton(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Ask AI about your notes",
                        onClick = {
                            haptics.tap()
                            onOpenAiChat()
                        },
                        containerColor = if (isDark) Color(0x8C232329) else Color(0xCCFFFFFF),
                        iconColor = SolarYellow,
                        borderColor = SolarYellow.copy(alpha = 0.45f),
                        visualSize = 44.dp,
                        iconSize = 20.dp,
                        useGlass = true,
                        iconAnimStyle = IconAnimStyle.PULSE,
                        testTag = "dashboard_ai_chat_button"
                    )

                    // Compact simple frosted glass Social button
                    CircleIconActionButton(
                        icon = Icons.Rounded.Group,
                        contentDescription = "Social & shared notes",
                        onClick = {
                            haptics.tap()
                            onOpenSocialMenu()
                        },
                        containerColor = if (isDark) Color(0x8C232329) else Color(0xCCFFFFFF),
                        iconColor = SkyBlue,
                        borderColor = if (isDark) Color(0x38FFFFFF) else Color(0x28000000),
                        visualSize = 44.dp,
                        iconSize = 20.dp,
                        useGlass = true,
                        iconAnimStyle = IconAnimStyle.PULSE,
                        testTag = "dashboard_social_button"
                    )

                    // Smooth circular animated 4-dot menu button (::)
                    val menuShape = CircleShape
                    Surface(
                        shape = menuShape,
                        color = if (isDark) Color(0xFF1A1A1F) else Color(0xFFF0EDE6),
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF2B2B33) else borderCol),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .graphicsLayer {
                                scaleX = menuScale
                                scaleY = menuScale
                            }
                            .size(44.dp)
                            .testTag("dashboard_menu_button")
                            .clip(menuShape)
                            .clickable(
                                interactionSource = menuInteraction,
                                indication = androidx.compose.material3.ripple(bounded = true),
                                onClick = {
                                    haptics.tap()
                                    scope.launch {
                                        menuSpin.snapTo(0f)
                                        menuSpin.animateTo(
                                            90f,
                                            spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    showRightMenuDrawer = true
                                }
                            )
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (isAiBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SolarYellow, strokeWidth = 2.dp)
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.5.dp),
                                    modifier = Modifier.graphicsLayer { rotationZ = menuSpin.value }
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.5.dp)) {
                                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(onCanvas))
                                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(onCanvas))
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.5.dp)) {
                                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(onCanvas))
                                        Box(Modifier.size(4.5.dp).clip(CircleShape).background(onCanvas))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full-width capsule Search notes bar matching reference
            if (activeCollection == null) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF16161A) else Color(0xFFF3F0E8),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF282830) else borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(48.dp)
                        .testTag("dashboard_search_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search notes",
                            tint = mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = onCanvas,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(onCanvas),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search notes",
                                            color = mutedText,
                                            fontSize = 15.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("dashboard_search_input")
                        )
                        if (searchQuery.isNotBlank()) {
                            AnimatedIconButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                onClick = {
                                    haptics.tap()
                                    onSearchChange("")
                                },
                                tint = mutedText,
                                iconSize = 18.dp,
                                animStyle = IconAnimStyle.ROTATE
                            )
                        }
                        Box {
                            AnimatedIconButton(
                                icon = Icons.Rounded.FilterList,
                                contentDescription = "Sort and filter notes",
                                onClick = {
                                    haptics.tap()
                                    showSortMenu = true
                                },
                                tint = if (preferences.noteSortOrder != "newest" || reorderMode) SolarYellow else mutedText,
                                iconSize = 20.dp,
                                animStyle = IconAnimStyle.BOUNCE,
                                modifier = Modifier.testTag("dashboard_sort_filter_button")
                            )
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (preferences.noteSortOrder == "newest") "Newest → Oldest ✓" else "Newest → Oldest") },
                                    onClick = {
                                        showSortMenu = false
                                        reorderMode = false
                                        onSetSortOrder("newest")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (preferences.noteSortOrder == "oldest") "Oldest → Newest ✓" else "Oldest → Newest") },
                                    onClick = {
                                        showSortMenu = false
                                        reorderMode = false
                                        onSetSortOrder("oldest")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (preferences.noteSortOrder == "manual" || reorderMode) "Manual Order (Reorder) ✓" else "Manual Order (Reorder)") },
                                    onClick = {
                                        showSortMenu = false
                                        if (manualOrderIds.isEmpty()) {
                                            onSaveManualOrder(filteredNotes.map { it.id })
                                        }
                                        onSetSortOrder("manual")
                                        reorderMode = !reorderMode
                                    }
                                )
                            }
                        }
                    }
                }
                if (reorderMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = SolarYellow.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Long-press & drag a note to reorder", style = MaterialTheme.typography.labelSmall, color = onCanvas)
                            Text(
                                "Done",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) SolarYellow else Color(0xFF8A6000),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { reorderMode = false }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Horizontal Category Pill Bar
            if (activeCollection == null) {
                val tabs = buildList {
                    add(Triple("all", "All", regularNotes.size))
                    add(Triple("important", "Important", regularNotes.count { it.important }))
                    add(Triple("todo", "To-do", regularNotes.count { it.noteType == "checklist" || it.checklistItems.isNotEmpty() }))
                    add(Triple("shared", "Shared", regularNotes.count { it.isSharedWithOthers() }))
                    categories.forEach { cat ->
                        add(Triple(cat.slug, "${cat.emoji} ${cat.name}", regularNotes.count { it.categoryId == cat.slug }))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { (slug, label, count) ->
                        val active = selectedCategorySlug == slug
                        val pillInteraction = remember(slug) { MutableInteractionSource() }
                        val pillPressed by pillInteraction.collectIsPressedAsState()
                        val pillScale by animateFloatAsState(
                            targetValue = if (pillPressed) 0.93f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                            label = "cat_pill_scale_$slug"
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (active) {
                                if (isDark) Color(0xFF23232A) else Color(0xFFFFFFFF)
                            } else {
                                surfaceBg
                            },
                            border = BorderStroke(
                                width = if (active) 1.4.dp else 1.dp,
                                color = if (active) onCanvas.copy(alpha = 0.78f) else borderCol
                            ),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = pillScale
                                    scaleY = pillScale
                                }
                                .testTag("category_pill_$slug")
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = pillInteraction,
                                    indication = androidx.compose.material3.ripple(bounded = true)
                                ) {
                                    haptics.tick()
                                    onSelectCategory(slug)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                                    ),
                                    color = if (active) onCanvas else mutedText
                                )
                                if (active || slug == "all") {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) Color(0xFF2F2F36) else Color(0xFFE5DFD2)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = onCanvas
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Add Category '+' pill placed at the END of the category list
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF23232A) else Color(0xFFFFFFFF),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.tap()
                                onOpenCategories()
                            }
                            .testTag("category_pill_add")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add category",
                                tint = if (isDark) SolarYellow else Color(0xFF8A6000),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = activeCollectionId,
                transitionSpec = {
                    (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        scaleIn(initialScale = 0.93f, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(
                            fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                                scaleOut(targetScale = 1.04f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
                        )
                },
                label = "folder_open_anim",
                modifier = Modifier.weight(1f)
            ) { _ ->
            when (notesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = WarmCream)
                }
                is UiState.Error -> Box(
                    Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(notesState.message, color = CoralTerracotta, style = MaterialTheme.typography.bodyLarge)
                }
                is UiState.Success -> {
                    if (filteredNotes.isEmpty()) {
                        val dashColor = if (isDark) Color(0xFF2E2E36) else Color(0xFFCFC8B8)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .height(210.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(12f, 10f),
                                            0f
                                        )
                                    )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (activeCollectionId != null) "This folder is empty"
                                    else if (selectedCategorySlug == "shared") "No shared notes yet"
                                    else "Nothing here yet",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = onCanvas,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (activeCollectionId != null) {
                                        "Tap + to add a note or a sub-folder inside."
                                    } else if (selectedCategorySlug == "shared") {
                                        "Search friends by their @nickname to start a shared note together."
                                    } else {
                                        "Tap + to write a note, or pick another filter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mutedText,
                                    textAlign = TextAlign.Center
                                )
                                if (selectedCategorySlug == "shared" && activeCollectionId == null) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            haptics.tap()
                                            onOpenSocialMenu()
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("shared_empty_social_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141414))
                                    ) {
                                        Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Find by @nickname")
                                    }
                                }
                            }
                        }
                    } else if (preferences.gridView) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columns = when {
                                maxWidth >= 960.dp -> 4
                                maxWidth >= 600.dp -> 3
                                else -> 2
                            }
                            val bentoRows = remember(filteredNotes, columns) { buildBentoRows(filteredNotes, columns) }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 120.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(bentoRows, key = { it.key }) { row ->
                                    Box(modifier = Modifier.animateItem()) {
                                    when (row) {
                                        is BentoRow.FullCollection -> {
                                            val count = allNotes.count { it.parentCollectionId == row.note.id }
                                            CollectionBannerCard(
                                                note = row.note,
                                                itemCount = count,
                                                onOpen = { onOpenCollection(row.note.id) },
                                                onToggleFavorite = { onToggleFavorite(row.note) },
                                                onDeleteSnap = { onDeleteNoteWithSnap(row.note) },
                                                isSelectionMode = isSelectionMode,
                                                isSelected = row.note.id in selectedIds,
                                                onToggleSelect = {
                                                    selectedIds = if (row.note.id in selectedIds) selectedIds - row.note.id else selectedIds + row.note.id
                                                },
                                                onEnterSelection = { selectedIds = selectedIds + row.note.id }
                                            )
                                        }
                                        is BentoRow.Group -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                row.items.forEach { cardNote ->
                                                    val idxInList = filteredNotes.indexOfFirst { it.id == cardNote.id }
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .then(
                                                                if (reorderMode) {
                                                                    Modifier.pointerInput(cardNote.id, filteredNotes) {
                                                                        detectDragGesturesAfterLongPress(
                                                                            onDragStart = { haptics.tick() },
                                                                            onDrag = { change, dragAmount ->
                                                                                change.consume()
                                                                                val currentIds = filteredNotes.map { it.id }.toMutableList()
                                                                                val curIdx = currentIds.indexOf(cardNote.id)
                                                                                if (curIdx >= 0) {
                                                                                    val targetIdx = when {
                                                                                        dragAmount.y > 48f && curIdx < currentIds.lastIndex -> curIdx + 1
                                                                                        dragAmount.y < -48f && curIdx > 0 -> curIdx - 1
                                                                                        dragAmount.x > 64f && curIdx < currentIds.lastIndex -> curIdx + 1
                                                                                        dragAmount.x < -64f && curIdx > 0 -> curIdx - 1
                                                                                        else -> curIdx
                                                                                    }
                                                                                    if (targetIdx != curIdx) {
                                                                                        val moved = currentIds.removeAt(curIdx)
                                                                                        currentIds.add(targetIdx, moved)
                                                                                        haptics.tick()
                                                                                        onSaveManualOrder(currentIds)
                                                                                    }
                                                                                }
                                                                            }
                                                                        )
                                                                    }
                                                                } else Modifier
                                                            )
                                                    ) {
                                                        BentoNoteCard(
                                                            note = cardNote,
                                                            onOpen = { if (!reorderMode) onOpenNote(cardNote.id) },
                                                            onToggleFavorite = { onToggleFavorite(cardNote) },
                                                            onToggleChecklistItem = { onToggleChecklistItem(cardNote, it) },
                                                            onDeleteSnap = { onDeleteNoteWithSnap(cardNote) },
                                                            isSelectionMode = isSelectionMode,
                                                            isSelected = cardNote.id in selectedIds,
                                                            onToggleSelect = {
                                                                selectedIds = if (cardNote.id in selectedIds) selectedIds - cardNote.id else selectedIds + cardNote.id
                                                            },
                                                            onEnterSelection = { if (!reorderMode) selectedIds = selectedIds + cardNote.id },
                                                            customCoverHeightDp = coverHeightsMap[cardNote.id]?.takeIf { it >= 132 },
                                                            onCoverHeightChange = { hDp -> onSaveCoverHeight(cardNote.id, hDp) },
                                                            isDragging = reorderMode && idxInList >= 0
                                                        )
                                                    }
                                                }
                                                repeat((columns - row.items.size).coerceAtLeast(0)) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredNotes, key = { it.id }) { note ->
                                Box(modifier = Modifier.animateItem()) {
                                if (note.noteType == "collection") {
                                    CollectionBannerCard(
                                        note = note,
                                        itemCount = allNotes.count { it.parentCollectionId == note.id },
                                        onOpen = { onOpenCollection(note.id) },
                                        onToggleFavorite = { onToggleFavorite(note) },
                                        onDeleteSnap = { onDeleteNoteWithSnap(note) },
                                        isSelectionMode = isSelectionMode,
                                        isSelected = note.id in selectedIds,
                                        onToggleSelect = {
                                            selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                        },
                                        onEnterSelection = { selectedIds = selectedIds + note.id }
                                    )
                                } else {
                                    BentoNoteCard(
                                        note = note,
                                        onOpen = { onOpenNote(note.id) },
                                        onToggleFavorite = { onToggleFavorite(note) },
                                        onToggleChecklistItem = { onToggleChecklistItem(note, it) },
                                        onDeleteSnap = { onDeleteNoteWithSnap(note) },
                                        isSelectionMode = isSelectionMode,
                                        isSelected = note.id in selectedIds,
                                        onToggleSelect = {
                                            selectedIds = if (note.id in selectedIds) selectedIds - note.id else selectedIds + note.id
                                        },
                                        onEnterSelection = { selectedIds = selectedIds + note.id },
                                        customCoverHeightDp = coverHeightsMap[note.id]?.takeIf { it >= 132 },
                                        onCoverHeightChange = { hDp -> onSaveCoverHeight(note.id, hDp) }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Top Gradient Status Bar Scrim (Feedback #1!)
        GradientStatusBarScrim(
            baseColor = canvasBg,
            isDark = isDark,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Mini Trash Undo Bar after Thanos snap
        MiniTrashUndoBar(
            deletedItems = deletedStack,
            onUndo = onUndoDelete,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Create quick-picker popup above dock with bouncy spring reveal
        AnimatedVisibility(
            visible = showCreatePicker,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
            ) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) + fadeIn(),
            exit = slideOutVertically { it / 3 } + scaleOut(targetScale = 0.90f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = if (isDark) Color(0xFF19191F) else Color(0xFFFFFFFF),
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CreateQuickChip("Notes", Icons.Rounded.Add, WarmCream, onCanvas) {
                        showCreatePicker = false
                        onCreateQuickNote("text", "#F5EED8", emptyList())
                    }
                    CreateQuickChip("Shared", Icons.Rounded.Group, SkyBlue, onCanvas) {
                        showCreatePicker = false
                        onCreateSharedNote()
                    }
                    CreateQuickChip("To-do", Icons.Rounded.Checklist, CoralTerracotta, onCanvas) {
                        showCreatePicker = false
                        onCreateQuickNote(
                            "checklist",
                            "#E67550",
                            listOf(ChecklistItem(text = "First task", done = false))
                        )
                    }
                    CreateQuickChip("Image", Icons.Rounded.Image, SolarYellow, onCanvas) {
                        showCreatePicker = false
                        onCreateQuickNote("image", "#F8D856", emptyList())
                    }
                    CreateQuickChip("Folder", Icons.Rounded.CreateNewFolder, SageGreen, onCanvas) {
                        showCreatePicker = false
                        onCreateQuickNote("collection", "#F5EED8", emptyList())
                    }
                    CreateQuickChip("Super Share", Icons.Rounded.NearMe, Color(0xFFC4B5FD), onCanvas) {
                        showCreatePicker = false
                        onOpenSuperShare(null)
                    }
                }
            }
        }

        // Multi-Select Action Bar (replaces bottom dock when notes are long-pressed)
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) Color(0xFF1A1A22) else Color(0xFFFFFFFF),
                border = BorderStroke(1.2.dp, SolarYellow.copy(alpha = 0.7f)),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Cancel selection",
                        tint = onCanvas,
                        onClick = { haptics.tap(); selectedIds = emptySet() },
                        modifier = Modifier.testTag("multiselect_cancel")
                    )
                    Text(
                        text = "${selectedIds.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SolarYellow,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    AnimatedIconButton(
                        icon = Icons.Rounded.SelectAll,
                        contentDescription = "Select all",
                        tint = onCanvas,
                        onClick = {
                            haptics.tick()
                            val allIds = filteredNotes.map { it.id }.toSet()
                            selectedIds = if (selectedIds.containsAll(allIds)) emptySet() else allIds
                        },
                        modifier = Modifier.testTag("multiselect_select_all")
                    )
                    AnimatedIconButton(
                        icon = Icons.Rounded.DriveFileMove,
                        contentDescription = "Combine into folder",
                        tint = SageGreen,
                        onClick = {
                            haptics.tap()
                            newFolderName = ""
                            showCombineFolderDialog = true
                        },
                        modifier = Modifier.testTag("multiselect_folder")
                    )
                    AnimatedIconButton(
                        icon = Icons.Rounded.Label,
                        contentDescription = "Move to category",
                        tint = SolarYellow,
                        onClick = {
                            haptics.tap()
                            showMoveCategoryDialog = true
                        },
                        modifier = Modifier.testTag("multiselect_category")
                    )
                    AnimatedIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = if (selectedIds.size == 1) "Make note shared" else "Share selected",
                        tint = SkyBlue,
                        onClick = {
                            haptics.tap()
                            val chosen = allNotes.filter { it.id in selectedIds }
                            if (chosen.size == 1 && chosen.first().noteType != "collection") {
                                onShareExistingNote(chosen.first())
                            } else {
                                onShareMultipleNotes(chosen)
                            }
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("multiselect_share")
                    )
                    AnimatedIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete selected",
                        tint = CoralTerracotta,
                        animStyle = IconAnimStyle.SHAKE,
                        onClick = {
                            haptics.snapDelete()
                            onDeleteMultipleNotes(selectedIds)
                            selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("multiselect_delete")
                    )
                }
            }
        }

        // Innovative Floating Liquid Glass Dock (hidden while multi-selecting)
        AnimatedVisibility(
            visible = !isSelectionMode,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            InnovativeFloatingDock(
                isDark = isDark,
                showCreatePicker = showCreatePicker,
                onCreateClick = {
                    haptics.toggle()
                    showCreatePicker = !showCreatePicker
                },
                onVoiceClick = {
                    haptics.toggle()
                    onOpenVoiceRecorder()
                }
            )
        }

        // Left-to-Right Swipe Drawer: AI-App-Style Notes List Sidebar (#52)
        AnimatedVisibility(
            visible = showLeftNotesDrawer,
            enter = slideInHorizontally(
                initialOffsetX = { -it },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable { showLeftNotesDrawer = false }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.82f)
                        .clickable(enabled = false) {},
                    color = if (isDark) Color(0xFF111115) else LightCanvas,
                    shape = RoundedCornerShape(topEnd = 36.dp, bottomEnd = 36.dp),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("All Notes", style = MaterialTheme.typography.headlineMedium, color = onCanvas)
                            CircleIconActionButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close sidebar",
                                onClick = { showLeftNotesDrawer = false },
                                containerColor = surfaceBg,
                                iconColor = onCanvas,
                                borderColor = borderCol,
                                visualSize = 40.dp,
                                iconAnimStyle = IconAnimStyle.ROTATE
                            )
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Search notes…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = onCanvas,
                                unfocusedTextColor = onCanvas,
                                focusedBorderColor = SolarYellow,
                                unfocusedBorderColor = borderCol
                            )
                        )
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredNotes, key = { "side_${it.id}" }) { n ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(surfaceBg)
                                        .clickable {
                                            showLeftNotesDrawer = false
                                            if (n.noteType == "collection") onOpenCollection(n.id) else onOpenNote(n.id)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(com.example.ui.theme.parseHexColor(n.colorTheme))
                                    )
                                    Text(
                                        n.title.ifBlank { "Untitled" },
                                        color = onCanvas,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right-to-Left Swipe Drawer: Quick Menu & AI Actions (#51)
        AnimatedVisibility(
            visible = showRightMenuDrawer,
            enter = slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x99000000))
                    .clickable { showRightMenuDrawer = false }
            ) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .fillMaxWidth(0.78f)
                        .clickable(enabled = false) {},
                    color = if (isDark) Color(0xFF111115) else LightCanvas,
                    shape = RoundedCornerShape(topStart = 36.dp, bottomStart = 36.dp),
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarCircle(
                                    photoRef = profile?.photoUrl,
                                    displayName = profile?.displayName ?: "Bentoki",
                                    size = 42.dp
                                )
                                Column {
                                    Text(profile?.displayName ?: "Bentoki", color = onCanvas, style = MaterialTheme.typography.titleMedium)
                                    Text("@${profile?.username ?: "creator"}", color = mutedText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            CircleIconActionButton(
                                icon = Icons.Rounded.Close,
                                contentDescription = "Close menu",
                                onClick = { showRightMenuDrawer = false },
                                containerColor = surfaceBg,
                                iconColor = onCanvas,
                                borderColor = borderCol,
                                visualSize = 40.dp,
                                iconAnimStyle = IconAnimStyle.ROTATE
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        DrawerActionRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = if (isAiBusy) "Sorting with Gemini…" else "Re-sort All with AI",
                            subtitle = "Smart categories & summaries",
                            tint = SolarYellow,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_resort_ai"
                        ) {
                            showRightMenuDrawer = false
                            onResortWithAi()
                        }
                        DrawerActionRow(
                            icon = if (preferences.gridView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            title = if (preferences.gridView) "Switch to List View" else "Switch to Bento Grid",
                            subtitle = "Change dashboard layout",
                            tint = SkyBlue,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_toggle_view"
                        ) {
                            showRightMenuDrawer = false
                            onToggleGridView()
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.Category,
                            title = "Manage Categories",
                            subtitle = "All emojis & folder colors",
                            tint = SageGreen,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_categories"
                        ) {
                            showRightMenuDrawer = false
                            onOpenCategories()
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.Group,
                            title = "Social & Nicknames",
                            subtitle = "Find friends & make shared notes",
                            tint = SolarYellow,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_social"
                        ) {
                            showRightMenuDrawer = false
                            onOpenSocialMenu()
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.NearMe,
                            title = "Super Share",
                            subtitle = "Transfer notes & folders by code",
                            tint = Color(0xFFC4B5FD),
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_super_share"
                        ) {
                            showRightMenuDrawer = false
                            onOpenSuperShare(null)
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.Person,
                            title = "Profile",
                            subtitle = "Avatar, name, @username & cloud",
                            tint = SolarYellow,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_profile"
                        ) {
                            showRightMenuDrawer = false
                            onOpenProfile()
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.Settings,
                            title = "Settings",
                            subtitle = "Theme, 12 fonts, updates & glass",
                            tint = SkyBlue,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_settings"
                        ) {
                            showRightMenuDrawer = false
                            onOpenSettings()
                        }
                        DrawerActionRow(
                            icon = Icons.Rounded.DeleteOutline,
                            title = if (trashedCount > 0) "Trash ($trashedCount)" else "Trash",
                            subtitle = "Restore or permanently delete files",
                            tint = CoralTerracotta,
                            surface = surfaceBg,
                            onCanvas = onCanvas,
                            muted = mutedText,
                            testTag = "menu_trash"
                        ) {
                            showRightMenuDrawer = false
                            onOpenTrash()
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            "Tip: Long-press any note to select multiple items, combine into a folder, share, or delete.",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                }
            }
        }

        // Combine Selected Notes into New or Existing Folder Dialog
        if (showCombineFolderDialog) {
            AlertDialog(
                onDismissRequest = { showCombineFolderDialog = false },
                shape = RoundedCornerShape(28.dp),
                title = { Text("Move ${selectedIds.size} item${if (selectedIds.size == 1) "" else "s"} to folder") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Create new folder name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("combine_folder_name_input")
                        )
                        val candidateFolders = collections.filter { it.id !in selectedIds }
                        if (candidateFolders.isNotEmpty()) {
                            Text("Or move into existing folder:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                candidateFolders.take(5).forEach { folder ->
                                    Surface(
                                        onClick = {
                                            haptics.success()
                                            onMoveNotesToFolder(selectedIds, folder.id)
                                            selectedIds = emptySet()
                                            showCombineFolderDialog = false
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(folder.emojiBadge ?: "📁", fontSize = 18.sp)
                                            Text(
                                                folder.title.ifBlank { "Folder" },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val name = newFolderName.trim().ifBlank { "New Folder" }
                            haptics.success()
                            onCreateFolderWithNotes(selectedIds, name)
                            selectedIds = emptySet()
                            showCombineFolderDialog = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141414))
                    ) {
                        Text("Create & Combine")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCombineFolderDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Move Selected Notes to Category Dialog
        if (showMoveCategoryDialog) {
            AlertDialog(
                onDismissRequest = { showMoveCategoryDialog = false },
                shape = RoundedCornerShape(28.dp),
                title = { Text("Move ${selectedIds.size} item${if (selectedIds.size == 1) "" else "s"} to category") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                haptics.success()
                                onMoveNotesToCategory(selectedIds, "all")
                                selectedIds = emptySet()
                                showMoveCategoryDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("🗂️", fontSize = 18.sp)
                                Text("General / Uncategorized")
                            }
                        }
                        categories.forEach { cat ->
                            Surface(
                                onClick = {
                                    haptics.success()
                                    onMoveNotesToCategory(selectedIds, cat.slug)
                                    selectedIds = emptySet()
                                    showMoveCategoryDialog = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(cat.emoji, fontSize = 18.sp)
                                    Text(cat.name)
                                }
                            }
                        }
                        if (categories.isEmpty()) {
                            Text("Create a custom category using + at the end of the pill bar.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMoveCategoryDialog = false }) { Text("Close") }
                }
            )
        }

        // Thanos Dust Particle Disintegration Overlay
        ThanosSnapOverlay(
            triggerKey = snapTriggerKey,
            dustColor = snapDustColor,
            onAnimationDone = onSnapDone
        )
    }
}

@Composable
private fun CreateQuickChip(
    label: String,
    icon: ImageVector,
    color: Color,
    labelColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color(0xFF141414), modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
}

@Composable
private fun DrawerActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    surface: Color,
    onCanvas: Color,
    muted: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "drawer_row_scale"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(26.dp))
            .background(surface)
            .testTag(testTag)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(tint.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = onCanvas)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = muted)
        }
    }
}

private sealed class BentoRow(val key: String) {
    data class Group(val items: List<NoteDocument>) : BentoRow("grp_${items.joinToString("_") { it.id }}")
    data class FullCollection(val note: NoteDocument) : BentoRow("col_${note.id}")
}

private fun buildBentoRows(notes: List<NoteDocument>, columns: Int = 2): List<BentoRow> {
    val safeCols = columns.coerceAtLeast(1)
    val rows = mutableListOf<BentoRow>()
    val normals = notes.filter { it.noteType != "collection" }
    val collections = notes.filter { it.noteType == "collection" }

    var nIdx = 0
    var cIdx = 0
    while (nIdx < normals.size || cIdx < collections.size) {
        if (nIdx < normals.size) {
            val slice = normals.subList(nIdx, (nIdx + safeCols).coerceAtMost(normals.size))
            rows.add(BentoRow.Group(slice))
            nIdx += slice.size
        }
        if (cIdx < collections.size) {
            rows.add(BentoRow.FullCollection(collections[cIdx++]))
        }
    }
    return rows
}
