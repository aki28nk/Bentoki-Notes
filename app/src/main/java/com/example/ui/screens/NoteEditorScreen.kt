package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.ChecklistItem
import com.example.data.NoteBlock
import com.example.data.NoteDocument
import com.example.data.ShapeData
import com.example.data.StrokeData
import com.example.data.StrokePoint
import com.example.ui.components.AvatarCircle
import com.example.ui.components.BrushSizeSlider3D
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.ColorWheelDialog
import com.example.ui.components.FrostedGlassContainer
import com.example.ui.components.GradientStatusBarScrim
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.InteractiveRulerOverlay
import com.example.ui.components.ShapePickerStrip
import com.example.ui.components.ShapesOverlayLayer
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.CreamToolbarGlass
import com.example.ui.theme.HighlightMarker
import com.example.ui.theme.KeyboardBarSurface
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.contrastingInk
import com.example.ui.theme.contrastingMutedInk
import com.example.ui.theme.editorFontFamily
import com.example.ui.theme.isDarkSurface
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.tintedControlSurface
import com.example.ui.theme.toHexString
import com.example.util.ImageStorageHelper
import com.example.util.LocalHaptics
import com.example.util.PageFlipSoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    note: NoteDocument,
    saveStatus: String,
    isAiBusy: Boolean,
    aiSummaryResult: String?,
    onClearAiSummary: () -> Unit,
    onSave: (NoteDocument, Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenShareSheet: () -> Unit,
    onOpenExportSheet: () -> Unit,
    onOpenVoiceSheet: () -> Unit,
    onSummarizeWithAi: (NoteDocument) -> Unit,
    onDeleteWithSnap: (NoteDocument) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current

    // Local draft state so typing, drawing, and checklists feel 120fps instant
    var draft by remember(note.id) { mutableStateOf(note) }
    var isDrawMode by remember { mutableStateOf(false) }
    var showSizeSlider by remember { mutableStateOf(false) }
    var showRuler by remember { mutableStateOf(false) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showInsertSheet by remember { mutableStateOf(false) }
    var showPageColorWheel by remember { mutableStateOf(false) }
    var showBrushColorWheel by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var newTaskText by remember { mutableStateOf("") }
    var cropTargetRef by remember { mutableStateOf<String?>(null) }

    // Selection / Focus Blur mode (Screen 3!)
    var focusedHighlightBlockId by remember { mutableStateOf<String?>(null) }

    // Brush settings
    var brushTip by remember { mutableStateOf("pen") }
    var brushSizePx by remember { mutableFloatStateOf(4.5f) }
    var brushColor by remember(draft.colorTheme) {
        mutableStateOf(parseHexColor(draft.colorTheme).contrastingInk())
    }
    val liveStrokePoints = remember { mutableStateListOf<StrokePoint>() }

    // Active text formatting settings
    var activeFontStyle by remember { mutableStateOf("sans") }
    var activeFontSize by remember { mutableStateOf(16) }
    var activeBold by remember { mutableStateOf(false) }
    var activeItalic by remember { mutableStateOf(false) }
    var activeAlign by remember { mutableStateOf("left") }

    // Auto-draft save debounce (only triggers after edits!)
    var dirtyCount by remember { mutableStateOf(0) }
    LaunchedEffect(dirtyCount) {
        if (dirtyCount > 0) {
            delay(1800L)
            onSave(draft, true)
        }
    }

    fun mutate(transform: (NoteDocument) -> NoteDocument) {
        draft = transform(draft)
        dirtyCount++
    }

    val pageColor = parseHexColor(draft.colorTheme)
    val ink = pageColor.contrastingInk()
    val muted = pageColor.contrastingMutedInk()
    val controlBg = pageColor.tintedControlSurface(0.16f)
    val toolbarGlass = if (pageColor.isDarkSurface()) pageColor.copy(alpha = 0.85f) else CreamToolbarGlass

    // Back handler saves & pops cleanly instead of exiting app (#15!)
    BackHandler {
        if (focusedHighlightBlockId != null) {
            focusedHighlightBlockId = null
        } else if (isDrawMode) {
            isDrawMode = false
        } else {
            onSave(draft, false)
            onBack()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val savedPaths = uris.mapNotNull { ImageStorageHelper.importImageFromUri(context, it) }
                if (savedPaths.isNotEmpty()) {
                    mutate { n ->
                        val newBlock = NoteBlock(
                            type = if (savedPaths.size > 1) "image_slide" else "image",
                            imageRefs = savedPaths,
                            pageIndex = 0
                        )
                        n.copy(
                            coverImageRef = n.coverImageRef ?: savedPaths.first(),
                            blocks = n.blocks + newBlock
                        )
                    }
                    haptics.success()
                }
            }
        }
    }

    val pageCount = if (draft.slidePagesEnabled) draft.pageCount.coerceAtLeast(1) else 1
    val pagerState = rememberPagerState(pageCount = { pageCount })

    // Real IRL page-turn sound when sliding pages (#48!)
    LaunchedEffect(pagerState, draft.slidePagesEnabled) {
        if (draft.slidePagesEnabled) {
            var lastPage = pagerState.currentPage
            snapshotFlow { pagerState.currentPage }
                .distinctUntilChanged()
                .collect { pg ->
                    if (pg != lastPage) {
                        lastPage = pg
                        PageFlipSoundPlayer.playPageFlip()
                        haptics.tick()
                    }
                }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // --- Top Navigation Bar ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = {
                        onSave(draft, false)
                        onBack()
                    },
                    containerColor = controlBg,
                    iconColor = ink,
                    borderColor = ink.copy(alpha = 0.14f),
                    testTag = "editor_back_button"
                )

                // Shared status (only shows "Shared to" + avatars if actually shared! #50)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable {
                        haptics.tap()
                        onOpenShareSheet()
                    }
                ) {
                    if (draft.isSharedWithOthers()) {
                        Text("Shared to", style = MaterialTheme.typography.labelLarge, color = ink.copy(alpha = 0.8f))
                        Row {
                            draft.collaboratorProfiles.take(3).forEachIndexed { idx, col ->
                                AvatarCircle(
                                    photoRef = col.photoUrl,
                                    displayName = col.displayName,
                                    size = 30.dp,
                                    borderColor = pageColor,
                                    modifier = Modifier.offset(x = (-idx * 8).dp).zIndex((10 - idx).toFloat())
                                )
                            }
                        }
                    } else {
                        Text(
                            text = saveStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = muted
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    // Explicit Save button (#6!)
                    IconButton(
                        onClick = {
                            haptics.success()
                            onSave(draft, false)
                        },
                        modifier = Modifier.testTag("editor_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save note", tint = ink, modifier = Modifier.size(21.dp))
                    }
                    // Important Toggle (#5!)
                    IconButton(
                        onClick = {
                            haptics.toggle()
                            mutate { it.copy(important = !it.important) }
                        },
                        modifier = Modifier.testTag("editor_important_button")
                    ) {
                        Icon(
                            if (draft.important) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Mark important",
                            tint = if (draft.important) CoralTerracotta else ink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    // Share / Export Circle Button
                    CircleIconActionButton(
                        icon = Icons.Rounded.IosShare,
                        contentDescription = "Share note",
                        onClick = onOpenShareSheet,
                        containerColor = controlBg,
                        iconColor = ink,
                        borderColor = ink.copy(alpha = 0.14f),
                        visualSize = 40.dp,
                        iconSize = 18.dp,
                        testTag = "editor_share_button"
                    )
                    Box {
                        IconButton(onClick = {
                            haptics.tap()
                            showMoreMenu = true
                        }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More options", tint = ink)
                        }
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Page Color & Wheel") },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = { showMoreMenu = false; showPageColorWheel = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (draft.favorite) "Remove Favorite" else "Favorite Note") },
                                leadingIcon = { Icon(if (draft.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = null) },
                                onClick = { showMoreMenu = false; mutate { it.copy(favorite = !it.favorite) } }
                            )
                            DropdownMenuItem(
                                text = { Text("Slide Pages: ${if (draft.slidePagesEnabled) "ON" else "OFF"}") },
                                leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    mutate { it.copy(slidePagesEnabled = !it.slidePagesEnabled, pageCount = it.pageCount.coerceAtLeast(2)) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("AI Summarize Note") },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                onClick = { showMoreMenu = false; onSummarizeWithAi(draft) }
                            )
                            DropdownMenuItem(
                                text = { Text("Export PDF / Images") },
                                leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                                onClick = { showMoreMenu = false; onOpenExportSheet() }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Note") },
                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralTerracotta) },
                                onClick = { showMoreMenu = false; onDeleteWithSnap(draft) }
                            )
                        }
                    }
                }
            }

            // Slide pages pill bar when enabled
            if (draft.slidePagesEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Page ${pagerState.currentPage + 1} of $pageCount  •  Swipe to flip",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                    Text(
                        "+ Add Page",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ink,
                        modifier = Modifier.clickable {
                            haptics.tap()
                            mutate { it.copy(pageCount = (it.pageCount + 1).coerceAtMost(20)) }
                        }
                    )
                }
            }

            // --- Main Editable Canvas (supports Slide Pages!) ---
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = draft.slidePagesEnabled && !isDrawMode && !showRuler,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { pageIdx ->
                val pageBlocks = if (draft.slidePagesEnabled) draft.blocks.filter { it.pageIndex == pageIdx } else draft.blocks
                val pageStrokes = draft.strokes.filter { !draft.slidePagesEnabled || it.pageIndex == pageIdx }
                val pageShapes = draft.shapes.filter { !draft.slidePagesEnabled || it.pageIndex == pageIdx }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle blur applied when user activates Selection/Highlight Focus Mode (#36!)
                    val bgBlurModifier = if (focusedHighlightBlockId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(6.dp)
                    } else Modifier

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Display Title (Borderless, matches "Design Sprint Lecture" in reference)
                        if (pageIdx == 0) {
                            BasicTextField(
                                value = draft.title,
                                onValueChange = { t -> mutate { it.copy(title = t) } },
                                textStyle = MaterialTheme.typography.displayMedium.copy(
                                    color = ink,
                                    fontFamily = editorFontFamily(activeFontStyle)
                                ),
                                cursorBrush = SolidColor(ink),
                                decorationBox = { inner ->
                                    Box(modifier = if (focusedHighlightBlockId != null) bgBlurModifier else Modifier) {
                                        if (draft.title.isEmpty()) {
                                            Text(
                                                "Untitled Note",
                                                style = MaterialTheme.typography.displayMedium,
                                                color = muted.copy(alpha = 0.55f)
                                            )
                                        }
                                        inner()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("editor_title_input")
                            )
                        }

                        // Rich AI Summary Banner (when available)
                        if (pageIdx == 0 && !draft.aiSummary.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ink.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, ink.copy(alpha = 0.14f)),
                                modifier = Modifier.fillMaxWidth().then(bgBlurModifier)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                                    Text(draft.aiSummary!!, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.85f))
                                }
                            }
                        }

                        // Rich Checklists on page 0
                        if (pageIdx == 0 && draft.checklistItems.isNotEmpty()) {
                            Box(modifier = bgBlurModifier) {
                                RichChecklistSection(
                                    items = draft.checklistItems,
                                    ink = ink,
                                    muted = muted,
                                    onToggleItem = { id ->
                                        mutate { n -> n.copy(checklistItems = n.checklistItems.map { if (it.id == id) it.copy(done = !it.done) else it }) }
                                    },
                                    onCyclePriority = { id ->
                                        mutate { n ->
                                            n.copy(checklistItems = n.checklistItems.map {
                                                if (it.id == id) it.copy(
                                                    priority = when (it.priority) {
                                                        "normal" -> "high"
                                                        "high" -> "low"
                                                        else -> "normal"
                                                    }
                                                ) else it
                                            })
                                        }
                                    },
                                    onRemoveItem = { id -> mutate { n -> n.copy(checklistItems = n.checklistItems.filterNot { it.id == id }) } },
                                    onAddItem = { showAddTaskDialog = true },
                                    onClearCompleted = { mutate { n -> n.copy(checklistItems = n.checklistItems.filterNot { it.done }) } }
                                )
                            }
                        }

                        // Mixed Content Blocks
                        pageBlocks.forEach { block ->
                            val isFocused = focusedHighlightBlockId == block.id
                            val blockBlur = if (focusedHighlightBlockId != null && !isFocused) bgBlurModifier else Modifier

                            when (block.type) {
                                "divider" -> Box(
                                    Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.2f)).then(blockBlur)
                                )
                                "image", "image_slide" -> Box(modifier = blockBlur) {
                                    ImageSlideBlockCard(
                                        block = block,
                                        ink = ink,
                                        onCropRequest = { ref -> cropTargetRef = ref },
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } }
                                    )
                                }
                                "voice" -> Box(modifier = blockBlur) {
                                    InlineVoiceEqualizerBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } }
                                    )
                                }
                                "reminder" -> Box(modifier = blockBlur) {
                                    ReminderWidgetBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } }
                                    )
                                }
                                "timer" -> Box(modifier = blockBlur) {
                                    TimerWidgetBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } }
                                    )
                                }
                                else -> {
                                    // Selection Focus Toolbar (Screen 3!)
                                    AnimatedVisibility(visible = isFocused) {
                                        FrostedGlassContainer(
                                            shape = CircleShape,
                                            tintColor = toolbarGlass,
                                            borderColor = ink.copy(alpha = 0.16f),
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                IconButton(onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Bentoki Notes", block.text))
                                                    mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) }
                                                    focusedHighlightBlockId = null
                                                    haptics.tap()
                                                }) { Icon(Icons.Rounded.ContentCut, contentDescription = "Cut", tint = ink, modifier = Modifier.size(18.dp)) }
                                                IconButton(onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Bentoki Notes", block.text))
                                                    haptics.tap()
                                                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = ink, modifier = Modifier.size(18.dp)) }
                                                IconButton(onClick = {
                                                    mutate { n -> n.copy(blocks = n.blocks + block.copy(id = UUID.randomUUID().toString())) }
                                                    haptics.success()
                                                }) { Icon(Icons.Rounded.ContentPaste, contentDescription = "Duplicate", tint = ink, modifier = Modifier.size(18.dp)) }
                                                IconButton(onClick = {
                                                    mutate { n ->
                                                        n.copy(blocks = n.blocks.map {
                                                            if (it.id == block.id) it.copy(
                                                                highlightColorHex = if (it.highlightColorHex.isBlank()) "#FDE047" else ""
                                                            ) else it
                                                        })
                                                    }
                                                    haptics.toggle()
                                                }) { Icon(Icons.Rounded.FormatColorText, contentDescription = "Toggle highlight", tint = ink, modifier = Modifier.size(18.dp)) }
                                            }
                                        }
                                    }

                                    val boxHighlight = if (isFocused || block.highlightColorHex.isNotBlank()) {
                                        Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(HighlightMarker.copy(alpha = if (isFocused) 0.78f else 0.45f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    } else Modifier

                                    BasicTextField(
                                        value = block.text,
                                        onValueChange = { updatedText ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(text = updatedText) else it
                                                })
                                            }
                                        },
                                        textStyle = TextStyle(
                                            color = ink,
                                            fontFamily = editorFontFamily(block.fontStyle),
                                            fontSize = block.fontSize.sp,
                                            fontWeight = if (block.bold || block.type == "heading") FontWeight.Bold else FontWeight.Normal,
                                            fontStyle = if (block.italic || block.type == "quote") FontStyle.Italic else FontStyle.Normal,
                                            textAlign = when (block.align) {
                                                "center" -> TextAlign.Center
                                                "justify" -> TextAlign.Justify
                                                else -> TextAlign.Start
                                            },
                                            lineHeight = (block.fontSize * 1.5f).sp
                                        ),
                                        cursorBrush = SolidColor(ink),
                                        decorationBox = { inner ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(blockBlur)
                                                    .then(boxHighlight)
                                            ) {
                                                if (block.text.isEmpty()) {
                                                    Text(
                                                        "Tap here to continue",
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = muted.copy(alpha = 0.6f)
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Compact focus/highlight pill trigger
                                    if (!isDrawMode) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = if (isFocused) "Done focusing" else "Highlight / Focus",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = muted.copy(alpha = 0.7f),
                                                modifier = Modifier.clickable {
                                                    haptics.tick()
                                                    focusedHighlightBlockId = if (isFocused) null else block.id
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Always offer "Tap here to continue" blank paragraph starter
                        if (pageBlocks.isEmpty()) {
                            Text(
                                text = "Tap here to continue",
                                style = MaterialTheme.typography.bodyLarge,
                                color = muted.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        mutate { n -> n.copy(blocks = n.blocks + NoteBlock(type = "paragraph", pageIndex = pageIdx)) }
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }

                        // Inline Floating Tool Pill (+, Camera, Pen, List) matching Screen 2!
                        FrostedGlassContainer(
                            shape = CircleShape,
                            tintColor = toolbarGlass,
                            borderColor = ink.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black)
                                        .testTag("editor_insert_plus")
                                        .clickable {
                                            haptics.toggle()
                                            showInsertSheet = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Insert block", tint = Color.White)
                                }
                                CircleIconActionButton(
                                    icon = Icons.Rounded.CameraAlt,
                                    contentDescription = "Add photos",
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    containerColor = ink.copy(alpha = 0.1f),
                                    iconColor = ink,
                                    borderColor = Color.Transparent,
                                    visualSize = 44.dp
                                )
                                CircleIconActionButton(
                                    icon = Icons.Rounded.Brush,
                                    contentDescription = "Toggle on-page drawing",
                                    onClick = {
                                        haptics.toggle()
                                        isDrawMode = !isDrawMode
                                    },
                                    containerColor = if (isDrawMode) ink else ink.copy(alpha = 0.1f),
                                    iconColor = if (isDrawMode) pageColor else ink,
                                    borderColor = Color.Transparent,
                                    visualSize = 44.dp,
                                    testTag = "editor_draw_toggle"
                                )
                                CircleIconActionButton(
                                    icon = Icons.Rounded.FormatListBulleted,
                                    contentDescription = "Add checklist item",
                                    onClick = { showAddTaskDialog = true },
                                    containerColor = ink.copy(alpha = 0.1f),
                                    iconColor = ink,
                                    borderColor = Color.Transparent,
                                    visualSize = 44.dp
                                )
                            }
                        }

                        // Generous free space below pill so sketches & doodles ("Empathize") sit comfortably on page
                        Spacer(modifier = Modifier.height(260.dp))
                    }

                    // --- Direct On-Page Geometric Shapes Layer ---
                    ShapesOverlayLayer(shapes = pageShapes)

                    // --- Direct On-Page Freehand Pressure-Sensitive Drawing Canvas (#35, #44) ---
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isDrawMode) Modifier.pointerInput(brushTip, brushSizePx, brushColor, pageIdx) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            liveStrokePoints.clear()
                                            liveStrokePoints.add(
                                                StrokePoint(
                                                    (start.x / size.width).toDouble(),
                                                    (start.y / size.height).toDouble(),
                                                    0.6
                                                )
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            val last = liveStrokePoints.lastOrNull()
                                            val nx = (change.position.x / size.width).toDouble().coerceIn(0.0, 1.0)
                                            val ny = (change.position.y / size.height).toDouble().coerceIn(0.0, 1.0)
                                            // Simulate natural velocity-based pressure sensitivity
                                            val dist = if (last != null) hypot(nx - last.x, ny - last.y) else 0.01
                                            val pressure = (1.15 - dist * 14.0).coerceIn(0.32, 1.25)
                                            liveStrokePoints.add(StrokePoint(nx, ny, pressure))
                                        },
                                        onDragEnd = {
                                            if (liveStrokePoints.size >= 2) {
                                                val newStroke = StrokeData(
                                                    colorHex = if (brushTip == "eraser") draft.colorTheme else brushColor.toHexString(),
                                                    widthPx = brushSizePx.toDouble(),
                                                    tip = brushTip,
                                                    opacity = when (brushTip) {
                                                        "highlighter" -> 0.36
                                                        "pencil" -> 0.72
                                                        else -> 0.96
                                                    },
                                                    pageIndex = pageIdx,
                                                    points = liveStrokePoints.toList()
                                                )
                                                mutate { n -> n.copy(strokes = n.strokes + newStroke) }
                                            }
                                            liveStrokePoints.clear()
                                        }
                                    )
                                } else Modifier
                            )
                    ) {
                        val allStrokes = pageStrokes + if (liveStrokePoints.size >= 2) {
                            listOf(
                                StrokeData(
                                    colorHex = if (brushTip == "eraser") draft.colorTheme else brushColor.toHexString(),
                                    widthPx = brushSizePx.toDouble(),
                                    tip = brushTip,
                                    opacity = if (brushTip == "highlighter") 0.36 else 0.96,
                                    pageIndex = pageIdx,
                                    points = liveStrokePoints.toList()
                                )
                            )
                        } else emptyList()

                        allStrokes.forEach { stroke ->
                            if (stroke.points.size < 2) return@forEach
                            val col = parseHexColor(stroke.colorHex, ink).copy(alpha = stroke.opacity.toFloat().coerceIn(0.1f, 1f))
                            val baseW = stroke.widthPx.toFloat().coerceAtLeast(1.5f)
                            val tipMult = when (stroke.tip) {
                                "marker" -> 1.8f
                                "highlighter" -> 3.0f
                                "eraser" -> 3.2f
                                else -> 1.0f
                            }
                            if (stroke.tip == "fountain" || stroke.tip == "pen") {
                                // Segment-by-segment pressure width variation!
                                for (i in 1 until stroke.points.size) {
                                    val p0 = stroke.points[i - 1]
                                    val p1 = stroke.points[i]
                                    val pressureW = baseW * tipMult * ((p0.p + p1.p) * 0.5).toFloat().coerceIn(0.4f, 1.35f)
                                    drawLine(
                                        color = col,
                                        start = Offset((p0.x * size.width).toFloat(), (p0.y * size.height).toFloat()),
                                        end = Offset((p1.x * size.width).toFloat(), (p1.y * size.height).toFloat()),
                                        strokeWidth = pressureW,
                                        cap = StrokeCap.Round
                                    )
                                }
                            } else {
                                val path = Path()
                                stroke.points.forEachIndexed { idx, pt ->
                                    val x = (pt.x * size.width).toFloat()
                                    val y = (pt.y * size.height).toFloat()
                                    if (idx == 0) path.moveTo(x, y) else {
                                        val prev = stroke.points[idx - 1]
                                        path.quadraticTo(
                                            (prev.x * size.width).toFloat(),
                                            (prev.y * size.height).toFloat(),
                                            (x + (prev.x * size.width).toFloat()) / 2f,
                                            (y + (prev.y * size.height).toFloat()) / 2f
                                        )
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = col,
                                    style = Stroke(width = baseW * tipMult, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }

                    // Interactive Ruler Overlay (#49!)
                    if (showRuler) {
                        InteractiveRulerOverlay(accentColor = CoralTerracotta, pageColor = pageColor)
                    }
                }
            }

            // --- Drawing Brush Bar + Floating 3D px Size Slider (when in draw mode) ---
            AnimatedVisibility(visible = isDrawMode) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(visible = showSizeSlider) {
                        BrushSizeSlider3D(
                            sizePx = brushSizePx,
                            pageColor = pageColor,
                            accentColor = brushColor,
                            onSizeChange = { brushSizePx = it }
                        )
                    }
                    AnimatedVisibility(visible = showShapePicker) {
                        ShapePickerStrip(
                            accentColor = brushColor,
                            pageColor = pageColor,
                            onInsertShape = { shapeType ->
                                haptics.success()
                                mutate { n ->
                                    n.copy(
                                        shapes = n.shapes + ShapeData(
                                            type = shapeType,
                                            colorHex = brushColor.toHexString(),
                                            strokePx = brushSizePx.toDouble().coerceIn(2.0, 10.0),
                                            pageIndex = pagerState.currentPage
                                        )
                                    )
                                }
                            }
                        )
                    }
                    FrostedGlassContainer(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(999.dp),
                        tintColor = toolbarGlass,
                        borderColor = ink.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("pen", "fountain", "marker", "pencil", "highlighter", "eraser").forEach { tip ->
                                val selected = brushTip == tip
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selected) ink else Color.Transparent)
                                        .clickable {
                                            haptics.tick()
                                            brushTip = tip
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        tip.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) pageColor else ink
                                    )
                                }
                            }
                            // Size 3D knob toggle
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (showSizeSlider) ink else ink.copy(alpha = 0.12f))
                                    .clickable {
                                        haptics.tick()
                                        showSizeSlider = !showSizeSlider
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${brushSizePx.toInt()}", style = MaterialTheme.typography.labelSmall, color = if (showSizeSlider) pageColor else ink)
                            }
                            // Color wheel dot
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(brushColor)
                                    .border(2.dp, ink, CircleShape)
                                    .clickable { showBrushColorWheel = true }
                            )
                            IconButton(onClick = { showRuler = !showRuler }) {
                                Icon(Icons.Rounded.Straighten, contentDescription = "Toggle ruler", tint = if (showRuler) CoralTerracotta else ink)
                            }
                            IconButton(onClick = { showShapePicker = !showShapePicker }) {
                                Icon(Icons.Rounded.Category, contentDescription = "Toggle shapes", tint = if (showShapePicker) CoralTerracotta else ink)
                            }
                            IconButton(onClick = {
                                if (draft.strokes.isNotEmpty()) {
                                    mutate { it.copy(strokes = it.strokes.dropLast(1)) }
                                    haptics.tap()
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = ink)
                            }
                        }
                    }
                }
            }

            // --- Dark Rounded Formatting Bar (Screen 3 exact aesthetic!) ---
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = KeyboardBarSurface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Aa Font Family cycle
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF262626))
                            .clickable {
                                haptics.tick()
                                activeFontStyle = when (activeFontStyle) {
                                    "sans" -> "serif"
                                    "serif" -> "mono"
                                    else -> "sans"
                                }
                                mutate { n -> n.copy(blocks = n.blocks.map { it.copy(fontStyle = activeFontStyle) }) }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = when (activeFontStyle) { "serif" -> "Aa*"; "mono" -> "Aa_"; else -> "Aa" },
                            color = Color.White,
                            fontFamily = editorFontFamily(activeFontStyle),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    // Bold / Italic
                    IconButton(onClick = {
                        haptics.tick()
                        activeBold = !activeBold
                        mutate { n -> n.copy(blocks = n.blocks.map { if (it.type == "paragraph") it.copy(bold = activeBold) else it }) }
                    }) {
                        Icon(Icons.Rounded.FormatBold, contentDescription = "Bold", tint = if (activeBold) SolarYellow else Color.White)
                    }
                    IconButton(onClick = {
                        haptics.tick()
                        activeItalic = !activeItalic
                        mutate { n -> n.copy(blocks = n.blocks.map { if (it.type == "paragraph") it.copy(italic = activeItalic) else it }) }
                    }) {
                        Icon(Icons.Rounded.FormatItalic, contentDescription = "Italic", tint = if (activeItalic) SolarYellow else Color.White)
                    }
                    // Page Color Swatch Circle (opens HSV color wheel!)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(pageColor)
                            .border(2.dp, SolarYellow, CircleShape)
                            .clickable {
                                haptics.tap()
                                showPageColorWheel = true
                            }
                    )
                    // Alignment Toggle
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF262626))
                            .clickable {
                                haptics.tick()
                                activeAlign = when (activeAlign) {
                                    "left" -> "center"
                                    "center" -> "justify"
                                    else -> "left"
                                }
                                mutate { n -> n.copy(blocks = n.blocks.map { it.copy(align = activeAlign) }) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            when (activeAlign) {
                                "center" -> Icons.Rounded.FormatAlignCenter
                                "justify" -> Icons.Rounded.FormatAlignJustify
                                else -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                            },
                            contentDescription = "Alignment",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    // Font Size Stepper (14 / 16 / 18 / 22)
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF262626))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(14, 16, 18, 22).forEach { sz ->
                            Text(
                                text = "$sz",
                                color = if (activeFontSize == sz) SolarYellow else Color(0xFF7B7B85),
                                fontSize = if (activeFontSize == sz) 16.sp else 13.sp,
                                fontWeight = if (activeFontSize == sz) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clickable {
                                    haptics.tick()
                                    activeFontSize = sz
                                    mutate { n -> n.copy(blocks = n.blocks.map { if (it.type == "paragraph") it.copy(fontSize = sz) else it }) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Top Gradient Status Bar Scrim blending seamlessly into note page color!
        GradientStatusBarScrim(
            baseColor = pageColor,
            isDark = pageColor.isDarkSurface(),
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    // --- Dialogs & Sheets ---

    if (showPageColorWheel) {
        ColorWheelDialog(
            initialColor = pageColor,
            title = "Note Page Color",
            showPagePalettes = true,
            onColorSelected = { col ->
                showPageColorWheel = false
                mutate { it.copy(colorTheme = col.toHexString()) }
            },
            onDismiss = { showPageColorWheel = false }
        )
    }

    if (showBrushColorWheel) {
        ColorWheelDialog(
            initialColor = brushColor,
            title = "Brush & Accent Color",
            showPagePalettes = false,
            onColorSelected = { col ->
                showBrushColorWheel = false
                brushColor = col
            },
            onDismiss = { showBrushColorWheel = false }
        )
    }

    if (cropTargetRef != null) {
        ImageCropDialog(
            sourceRef = cropTargetRef!!,
            onCropped = { newPath ->
                val old = cropTargetRef!!
                cropTargetRef = null
                mutate { n ->
                    n.copy(
                        coverImageRef = if (n.coverImageRef == old) newPath else n.coverImageRef,
                        blocks = n.blocks.map { b ->
                            if (old in b.imageRefs) b.copy(imageRefs = b.imageRefs.map { if (it == old) newPath else it }) else b
                        }
                    )
                }
            },
            onDismiss = { cropTargetRef = null }
        )
    }

    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add Task") },
            text = {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    label = { Text("What needs doing?") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newTaskText.isNotBlank()) {
                        mutate { n -> n.copy(checklistItems = n.checklistItems + ChecklistItem(text = newTaskText.trim())) }
                        newTaskText = ""
                    }
                    showAddTaskDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") } }
        )
    }

    if (showInsertSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInsertSheet = false },
            containerColor = Color(0xFF141418),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Insert Block", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                val insertItems = listOf(
                    Triple("Heading", Icons.Rounded.Title) {
                        mutate { it.copy(blocks = it.blocks + NoteBlock(type = "heading", text = "New Heading", bold = true, fontSize = 20, pageIndex = pagerState.currentPage)) }
                    },
                    Triple("Paragraph", Icons.AutoMirrored.Rounded.AlignHorizontalLeft) {
                        mutate { it.copy(blocks = it.blocks + NoteBlock(type = "paragraph", text = "", fontStyle = activeFontStyle, fontSize = activeFontSize, pageIndex = pagerState.currentPage)) }
                    },
                    Triple("Checklist Item", Icons.Rounded.Checklist) { showAddTaskDialog = true },
                    Triple("Divider Line", Icons.Rounded.HorizontalRule) {
                        mutate { it.copy(blocks = it.blocks + NoteBlock(type = "divider", pageIndex = pagerState.currentPage)) }
                    },
                    Triple("Voice Memo + Equalizer", Icons.Rounded.Mic) { onOpenVoiceSheet() },
                    Triple("Reminder Widget", Icons.Rounded.Alarm) {
                        mutate { it.copy(blocks = it.blocks + NoteBlock(type = "reminder", reminderLabel = "Follow up tomorrow", reminderEpochMs = System.currentTimeMillis() + 86_400_000L, pageIndex = pagerState.currentPage)) }
                    },
                    Triple("Focus Timer Widget (5m)", Icons.Rounded.Timer) {
                        mutate { it.copy(blocks = it.blocks + NoteBlock(type = "timer", timerDurationSec = 300L, pageIndex = pagerState.currentPage)) }
                    },
                    Triple("AI Summarize Note", Icons.Rounded.AutoAwesome) { onSummarizeWithAi(draft) }
                )
                insertItems.forEach { (label, icon, action) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1E1E26))
                            .clickable {
                                showInsertSheet = false
                                haptics.tap()
                                action()
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = SolarYellow)
                        Text(label, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (aiSummaryResult != null) {
        AlertDialog(
            onDismissRequest = onClearAiSummary,
            title = { Text("Gemini Summary") },
            text = { Text(aiSummaryResult) },
            confirmButton = {
                TextButton(onClick = onClearAiSummary) { Text("Done") }
            }
        )
    }
}
