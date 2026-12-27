package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignJustify
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextDecoration
import com.example.ai.AiRepository
import com.example.ui.components.FloatingStickerOverlayLayer
import com.example.ui.components.NekoAiEditSheet
import com.example.ui.components.NekoCatButton
import com.example.ui.components.NekoLogoMark
import com.example.ui.components.StickersMenuSheet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.ChecklistItem
import com.example.data.NoteBlock
import com.example.data.NoteDocument
import com.example.data.ShapeData
import com.example.data.StrokeData
import com.example.data.StrokePoint
import com.example.data.TextFontSpan
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AvatarCircle
import com.example.ui.components.BrushSizeSlider3D
import com.example.ui.components.CircleIconActionButton
import com.example.ui.components.ColorWheelDialog
import com.example.ui.components.GradientStatusBarScrim
import com.example.ui.components.IconAnimStyle
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.InteractiveRulerOverlay
import com.example.ui.components.IosPillButton
import com.example.ui.components.LiveCameraDialog
import com.example.ui.components.ShapePickerStrip
import com.example.ui.components.ShapesOverlayLayer
import com.example.ui.theme.ALL_BENTOKI_FONTS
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
import com.example.ui.components.BrushControlPanel
import com.example.ui.components.PencilKitFloatingDock
import com.example.util.UiSoundPlayer
import androidx.compose.ui.draw.clipToBounds
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class EditorBottomMode { TOOLS, DRAW, FORMAT, INSERT }

private fun buildFontAnnotatedString(
    text: String,
    baseFontStyle: String,
    spans: List<TextFontSpan>
): AnnotatedString = buildAnnotatedString {
    append(text)
    if (text.isEmpty() || spans.isEmpty()) return@buildAnnotatedString
    spans.forEach { sp ->
        val s = sp.start.coerceIn(0, text.length)
        val e = sp.end.coerceIn(0, text.length)
        if (e > s && !sp.fontStyle.equals(baseFontStyle, ignoreCase = true)) {
            addStyle(
                style = SpanStyle(fontFamily = editorFontFamily(sp.fontStyle)),
                start = s,
                end = e
            )
        }
    }
}

private fun applyFontSpanToRange(
    existing: List<TextFontSpan>,
    start: Int,
    end: Int,
    fontKey: String,
    baseFontStyle: String
): List<TextFontSpan> {
    if (end <= start) return existing
    val clipped = mutableListOf<TextFontSpan>()
    for (sp in existing) {
        if (sp.end <= start || sp.start >= end) {
            clipped.add(sp)
        } else {
            if (sp.start < start) clipped.add(sp.copy(end = start))
            if (sp.end > end) clipped.add(sp.copy(start = end))
        }
    }
    if (!fontKey.equals(baseFontStyle, ignoreCase = true)) {
        clipped.add(TextFontSpan(start = start, end = end, fontStyle = fontKey))
    }
    return clipped.sortedBy { it.start }
}

private fun shiftSpansForTextEdit(
    oldText: String,
    newText: String,
    oldSpans: List<TextFontSpan>,
    typingFont: String,
    baseFontStyle: String
): List<TextFontSpan> {
    if (oldText == newText) return oldSpans
    var prefix = 0
    val minLen = minOf(oldText.length, newText.length)
    while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

    var oldSuffix = oldText.length
    var newSuffix = newText.length
    while (oldSuffix > prefix && newSuffix > prefix && oldText[oldSuffix - 1] == newText[newSuffix - 1]) {
        oldSuffix--
        newSuffix--
    }
    val delta = (newSuffix - prefix) - (oldSuffix - prefix)
    val adjusted = mutableListOf<TextFontSpan>()
    for (sp in oldSpans) {
        when {
            sp.end <= prefix -> adjusted.add(sp)
            sp.start >= oldSuffix -> adjusted.add(sp.copy(start = (sp.start + delta).coerceAtLeast(0), end = (sp.end + delta).coerceAtLeast(0)))
            else -> {
                if (sp.start < prefix) adjusted.add(sp.copy(end = prefix))
                if (sp.end > oldSuffix) adjusted.add(sp.copy(start = (oldSuffix + delta).coerceAtLeast(0), end = (sp.end + delta).coerceAtLeast(0)))
            }
        }
    }
    val insertedLen = newSuffix - prefix
    return if (insertedLen > 0 && !typingFont.equals(baseFontStyle, ignoreCase = true)) {
        applyFontSpanToRange(adjusted, prefix, newSuffix, typingFont, baseFontStyle)
    } else if (insertedLen > 0) {
        // Make sure newly inserted chars typed with base font don't inherit a non-base span
        applyFontSpanToRange(adjusted, prefix, newSuffix, baseFontStyle, baseFontStyle)
    } else {
        adjusted.filter { it.end > it.start }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    onOpenTranslator: (initialText: String, onReplace: ((String) -> Unit)?) -> Unit = { _, _ -> },
    onOpenAiBuilder: () -> Unit = {},
    onDeleteWithSnap: (NoteDocument) -> Unit,
    currentUserId: String = "",
    onLeaveGroup: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Local draft state so typing, drawing, and checklists feel 120fps instant
    var draft by remember(note.id) { mutableStateOf(note) }
    var bottomMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(EditorBottomMode.TOOLS) }
    val isDrawMode = bottomMode == EditorBottomMode.DRAW
    var showSizeSlider by remember { mutableStateOf(false) }
    var showRuler by remember { mutableStateOf(false) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showPageColorWheel by remember { mutableStateOf(false) }
    var showBrushColorWheel by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var newTaskText by remember { mutableStateOf("") }
    var cropTargetRef by remember { mutableStateOf<String?>(null) }
    var showLiveCamera by remember { mutableStateOf(false) }
    var showSaveSuccessAnim by remember { mutableStateOf(false) }

    // Selection / Focus Blur mode (only active when user selects text or long-presses a block!)
    var focusedHighlightBlockId by remember { mutableStateOf<String?>(null) }
    var activeSelectionRange by remember { mutableStateOf<TextRange?>(null) }
    val blockFieldValues = remember(note.id) { mutableMapOf<String, TextFieldValue>() }
    val blockFocusRequesters = remember(note.id) { mutableMapOf<String, FocusRequester>() }
    val titleFocusRequester = remember(note.id) { FocusRequester() }
    var pendingFocusBlockId by remember(note.id) { mutableStateOf<String?>(null) }
    var didAutoFocusNewNote by remember(note.id) { mutableStateOf(false) }
    var showLikeBurstInEditor by remember { mutableStateOf(false) }

    // Classic editor is default; Easlo is pure black, edge-to-edge full-screen hitting the bottom
    var useEasloTestMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    // Brush settings
    var brushTip by remember { mutableStateOf("pen") }
    var brushSizePx by remember { mutableFloatStateOf(4.5f) }
    var brushOpacity by remember { mutableFloatStateOf(0.96f) }
    var eraserIntensity by remember { mutableFloatStateOf(0.85f) }
    var extraScrollSpaceDp by remember(note.id) { mutableFloatStateOf(420f) }
    var brushColor by remember(draft.colorTheme, useEasloTestMode) {
        val isDarkCanvas = useEasloTestMode || parseHexColor(draft.colorTheme).isDarkSurface()
        mutableStateOf(if (isDarkCanvas) Color.White else Color(0xFF0B0B0F))
    }
    val liveStrokePoints = remember { mutableStateListOf<StrokePoint>() }
    val redoStrokes = remember(note.id) { mutableStateListOf<StrokeData>() }

    // Active upcoming text formatting settings (does NOT retroactively overwrite existing text!)
    var activeFontStyle by remember { mutableStateOf("sans") }
    var activeFontSize by remember { mutableStateOf(16) }
    var activeBold by remember { mutableStateOf(false) }
    var activeItalic by remember { mutableStateOf(false) }
    var activeUnderline by remember { mutableStateOf(false) }
    var activeStrikethrough by remember { mutableStateOf(false) }
    var activeAlign by remember { mutableStateOf("left") }
    var showFontSizePopup by remember { mutableStateOf(false) }
    var sizeSliderDraft by remember { mutableFloatStateOf(16f) }
    var showPaperStyleDialog by remember { mutableStateOf(false) }
    var showStickersSheet by remember { mutableStateOf(false) }
    var newlyAddedStickerId by remember { mutableStateOf<String?>(null) }
    var showNekoSheet by remember { mutableStateOf(false) }
    var nekoTargetBlockId by remember { mutableStateOf<String?>(null) }
    var nekoInitialText by remember { mutableStateOf("") }
    val aiRepository = remember { AiRepository() }
    var activeTypingBlockId by remember { mutableStateOf<String?>(null) }
    val textUndoStack = remember(note.id) { mutableStateListOf<NoteDocument>() }
    val toolsUndoSpin = remember { Animatable(0f) }

    // Ensure freshly created empty text notes are immediately ready to type in
    LaunchedEffect(note.id) {
        if (!didAutoFocusNewNote && draft.noteType == "text" && draft.title.isBlank() && draft.blocks.all { it.text.isBlank() }) {
            didAutoFocusNewNote = true
            val firstTextBlock = draft.blocks.firstOrNull {
                it.type !in setOf("divider", "image", "image_slide", "sticky", "voice", "reminder", "timer", "checklist_card", "sticker") && !it.isSticker
            }
            if (firstTextBlock == null) {
                val starter = NoteBlock(type = "paragraph", pageIndex = 0)
                draft = draft.copy(blocks = draft.blocks + starter)
                pendingFocusBlockId = starter.id
            } else {
                pendingFocusBlockId = firstTextBlock.id
            }
        }
    }

    LaunchedEffect(pendingFocusBlockId, draft.blocks) {
        val targetId = pendingFocusBlockId ?: return@LaunchedEffect
        val requester = blockFocusRequesters[targetId]
        if (requester != null) {
            delay(80L)
            runCatching {
                requester.requestFocus()
                activeTypingBlockId = targetId
                keyboardController?.show()
            }
            pendingFocusBlockId = null
        }
    }

    // Auto-draft save debounce: personal notes save fast (1.2s); shared notes batch gently (2.2s idle, max 6s)
    // so collaborators receive updates quickly without messaging-app write spam.
    var dirtyCount by remember { mutableStateOf(0) }
    var lastLocalEditMs by remember(note.id) { mutableLongStateOf(0L) }
    var lastPushMs by remember(note.id) { mutableLongStateOf(0L) }
    LaunchedEffect(dirtyCount) {
        if (dirtyCount > 0) {
            val isShared = draft.isSharedWithOthers()
            val waitMs = if (isShared) 2200L else 1200L
            val now = System.currentTimeMillis()
            val overdue = isShared && lastPushMs > 0L && (now - lastPushMs) >= 6000L
            if (!overdue) {
                delay(waitMs)
            }
            lastPushMs = System.currentTimeMillis()
            onSave(draft, true)
        }
    }

    // Live cross-device sync: pull remote Firestore updates seamlessly
    LaunchedEffect(note) {
        val now = System.currentTimeMillis()
        val remoteMs = note.updatedAt?.toDate()?.time ?: 0L
        val draftMs = draft.updatedAt?.toDate()?.time ?: 0L
        val remoteDiffers = note.title != draft.title ||
            note.blocks != draft.blocks ||
            note.checklistItems != draft.checklistItems ||
            note.strokes != draft.strokes ||
            note.shapes != draft.shapes ||
            note.paperStyle != draft.paperStyle ||
            note.colorTheme != draft.colorTheme
        val settleWindowMs = if (draft.isSharedWithOthers()) 3500L else 2500L
        val idleEnough = dirtyCount == 0 || (now - lastLocalEditMs > settleWindowMs)
        if ((remoteMs > draftMs && idleEnough) || (remoteDiffers && remoteMs >= draftMs && idleEnough)) {
            draft = note
        } else {
            // Always keep collaboration ACL & profiles up-to-date
            if (
                note.memberUids != draft.memberUids ||
                note.editorUids != draft.editorUids ||
                note.viewerUids != draft.viewerUids ||
                note.collaboratorProfiles != draft.collaboratorProfiles ||
                note.shareToken != draft.shareToken
            ) {
                draft = draft.copy(
                    memberUids = note.memberUids,
                    editorUids = note.editorUids,
                    viewerUids = note.viewerUids,
                    collaboratorProfiles = note.collaboratorProfiles,
                    shareToken = note.shareToken
                )
            }
        }
    }

    fun mutate(transform: (NoteDocument) -> NoteDocument) {
        lastLocalEditMs = System.currentTimeMillis()
        if (textUndoStack.size >= 25) textUndoStack.removeAt(0)
        textUndoStack.add(draft)
        draft = transform(draft)
        dirtyCount++
    }

    fun moveBlockBy(blockId: String, delta: Int) {
        mutate { n ->
            val list = n.blocks.toMutableList()
            val idx = list.indexOfFirst { it.id == blockId }
            val target = idx + delta
            if (idx in list.indices && target in list.indices) {
                val item = list.removeAt(idx)
                list.add(target, item)
                n.copy(blocks = list)
            } else n
        }
    }

    // Classic page color stays untouched when toggling Easlo preview mode!
    val pageColor = if (useEasloTestMode) Color.Black else parseHexColor(draft.colorTheme)
    val ink = pageColor.contrastingInk()
    val muted = pageColor.contrastingMutedInk()
    val controlBg = if (useEasloTestMode) Color(0xFF17171C) else pageColor.tintedControlSurface(0.16f)
    val toolbarGlass = if (pageColor.isDarkSurface()) pageColor.copy(alpha = 0.90f) else CreamToolbarGlass
    val formattedDateLabel = remember(draft.id, draft.createdAt) {
        val date = draft.createdAt?.toDate() ?: Date()
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(date)
    }

    // Sync Android status bar icon contrast with the active editor paper luminance
    val view = LocalView.current
    val isDarkPage = pageColor.isDarkSurface()
    SideEffect {
        var ctx: Context? = context
        var win: android.view.Window? = null
        while (ctx is android.content.ContextWrapper) {
            if (ctx is android.app.Activity) {
                win = ctx.window
                break
            }
            ctx = ctx.baseContext
        }
        val window = win ?: (ctx as? android.app.Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !isDarkPage
        controller.isAppearanceLightNavigationBars = !isDarkPage
    }

    // Auto-dismiss Save confirmation overlay
    LaunchedEffect(showSaveSuccessAnim) {
        if (showSaveSuccessAnim) {
            delay(850L)
            showSaveSuccessAnim = false
        }
    }

    LaunchedEffect(showLikeBurstInEditor) {
        if (showLikeBurstInEditor) {
            delay(650L)
            showLikeBurstInEditor = false
        }
    }

    // Back handler exits active mini-bar or saves & pops cleanly
    BackHandler {
        if (focusedHighlightBlockId != null) {
            focusedHighlightBlockId = null
            activeSelectionRange = null
        } else if (bottomMode != EditorBottomMode.TOOLS) {
            bottomMode = EditorBottomMode.TOOLS
            showSizeSlider = false
            showShapePicker = false
            showRuler = false
            showFontSizePopup = false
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
            // --- Minimalist iOS-style Top Navigation Bar ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    useGlass = false,
                    iconAnimStyle = IconAnimStyle.BOUNCE,
                    testTag = "editor_back_button"
                )

                // Centered date header in Easlo test mode (matches Image #2), else shared/sync status
                if (useEasloTestMode) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (draft.isSharedWithOthers()) "Shared • $formattedDateLabel" else formattedDateLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.tap()
                                onOpenShareSheet()
                            }
                            .padding(horizontal = 6.dp)
                    ) {
                        if (draft.isSharedWithOthers()) {
                            Text(
                                "Shared",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = ink.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                            val badgeProfiles = draft.collaboratorProfiles
                            val primaryCol = badgeProfiles.firstOrNull()
                            val badgeInitial = primaryCol?.displayName?.takeIf { it.isNotBlank() }?.first()?.uppercase()
                                ?: primaryCol?.username?.takeIf { it.isNotBlank() }?.first()?.uppercase()
                                ?: if (draft.memberUids.size > 2) "${draft.memberUids.size}" else "M"
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .border(1.dp, ink.copy(alpha = 0.35f), CircleShape)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF008B9F)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (primaryCol != null && primaryCol.photoUrl.isNotBlank()) {
                                    AvatarCircle(
                                        photoRef = primaryCol.photoUrl,
                                        displayName = badgeInitial,
                                        size = 24.dp,
                                        borderColor = Color.White,
                                        borderWidth = 1.dp
                                    )
                                } else {
                                    Text(
                                        text = badgeInitial,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = saveStatus,
                                style = MaterialTheme.typography.labelMedium,
                                color = muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IosPillButton(
                        text = if (showSaveSuccessAnim) "Saved ✓" else "Save",
                        onClick = {
                            haptics.success()
                            UiSoundPlayer.playSaveChime(context)
                            showSaveSuccessAnim = true
                            onSave(draft, false)
                        },
                        containerColor = if (showSaveSuccessAnim) Color(0xFF22C55E) else ink,
                        contentColor = if (showSaveSuccessAnim) Color.White else pageColor,
                        testTag = "editor_save_button"
                    )
                }

                if (useEasloTestMode) {
                    IosPillButton(
                        text = if (showSaveSuccessAnim) "Saved ✓" else "Save",
                        onClick = {
                            haptics.success()
                            UiSoundPlayer.playSaveChime(context)
                            showSaveSuccessAnim = true
                            onSave(draft, false)
                        },
                        containerColor = if (showSaveSuccessAnim) Color(0xFF22C55E) else Color.White,
                        contentColor = if (showSaveSuccessAnim) Color.White else Color.Black,
                        testTag = "editor_save_button"
                    )
                }

                // Favorite / Like button with burst animation and sound effect
                Box(contentAlignment = Alignment.Center) {
                    val likePopScale = remember { Animatable(1f) }
                    var prevEditorFav by remember { mutableStateOf(draft.favorite) }
                    LaunchedEffect(draft.favorite) {
                        if (draft.favorite != prevEditorFav) {
                            prevEditorFav = draft.favorite
                            likePopScale.snapTo(if (draft.favorite) 1.42f else 0.85f)
                            likePopScale.animateTo(
                                1f,
                                spring(
                                    dampingRatio = 0.42f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                    if (showLikeBurstInEditor) {
                        val burstProgress = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            burstProgress.animateTo(1f, tween(520))
                        }
                        Canvas(modifier = Modifier.size(56.dp)) {
                            val p = burstProgress.value
                            val radius = (size.minDimension * 0.48f) * p
                            val dotAlpha = (1f - p).coerceIn(0f, 1f)
                            val dotColors = listOf(Color(0xFFFF4D6D), SolarYellow, Color(0xFFFF85A1), Color(0xFFFB7185))
                            for (i in 0 until 8) {
                                val ang = Math.toRadians((i * 45.0))
                                val cx = center.x + (cos(ang) * radius).toFloat()
                                val cy = center.y + (sin(ang) * radius).toFloat()
                                drawCircle(
                                    color = dotColors[i % dotColors.size].copy(alpha = dotAlpha),
                                    radius = (4.dp.toPx() * (1f - p * 0.4f)).coerceAtLeast(1f),
                                    center = Offset(cx, cy)
                                )
                            }
                        }
                    }
                    AnimatedIconButton(
                        icon = if (draft.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (draft.favorite) "Unlike note" else "Like note",
                        onClick = {
                            val nowFav = !draft.favorite
                            mutate { it.copy(favorite = nowFav) }
                            if (nowFav) {
                                haptics.success()
                                UiSoundPlayer.playLikePop()
                                showLikeBurstInEditor = true
                            } else {
                                haptics.tick()
                            }
                        },
                        tint = if (draft.favorite) Color(0xFFFF4D6D) else ink,
                        iconSize = 21.dp,
                        animStyle = IconAnimStyle.BOUNCE,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = likePopScale.value
                                scaleY = likePopScale.value
                            }
                            .testTag("editor_favorite_button")
                    )
                }

                // Visible Delete button on every note (animated shake!)
                AnimatedIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete note",
                    onClick = {
                        haptics.snapDelete()
                        onDeleteWithSnap(draft)
                    },
                    tint = CoralTerracotta,
                    iconSize = 21.dp,
                    animStyle = IconAnimStyle.SHAKE,
                    modifier = Modifier.testTag("editor_delete_button")
                )

                // Share icon (the ONLY frosted glass element inside the editor)
                CircleIconActionButton(
                    icon = Icons.Rounded.IosShare,
                    contentDescription = "Share note",
                    onClick = onOpenShareSheet,
                    containerColor = controlBg,
                    iconColor = ink,
                    borderColor = ink.copy(alpha = 0.35f),
                    visualSize = 40.dp,
                    iconSize = 18.dp,
                    useGlass = true,
                    iconAnimStyle = IconAnimStyle.PULSE,
                    testTag = "editor_share_button"
                )

                Box {
                    AnimatedIconButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        onClick = {
                            haptics.tap()
                            showMoreMenu = true
                        },
                        tint = ink,
                        animStyle = IconAnimStyle.ROTATE
                    )
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (useEasloTestMode) "Editor Look: Easlo (Black Bar)" else "Editor Look: Classic") },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SolarYellow) },
                            onClick = {
                                showMoreMenu = false
                                val turningOn = !useEasloTestMode
                                useEasloTestMode = turningOn
                                haptics.tick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save & Close") },
                            leadingIcon = { Icon(Icons.Rounded.Check, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                haptics.success()
                                onSave(draft, false)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (draft.important) "Remove Important" else "Mark Important") },
                            leadingIcon = {
                                Icon(
                                    if (draft.important) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = null,
                                    tint = if (draft.important) CoralTerracotta else ink
                                )
                            },
                            onClick = { showMoreMenu = false; mutate { it.copy(important = !it.important) } }
                        )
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
                            text = {
                                val styleLabel = when (draft.paperStyle) {
                                    "a4_ruled" -> "A4 Ruled"
                                    "a4_unruled" -> "A4 Unruled"
                                    else -> "Standard"
                                }
                                Text("Paper Style: $styleLabel")
                            },
                            leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            onClick = { showMoreMenu = false; showPaperStyleDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("AI Summarize Note") },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                            onClick = { showMoreMenu = false; onSummarizeWithAi(draft) }
                        )
                        DropdownMenuItem(
                            text = { Text("AI Translate Note") },
                            leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                val combined = buildString {
                                    if (draft.title.isNotBlank()) appendLine(draft.title)
                                    draft.blocks.filter { it.text.isNotBlank() }.forEach { appendLine(it.text) }
                                }.trim()
                                onOpenTranslator(combined, null)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export PDF / Images") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null) },
                            onClick = { showMoreMenu = false; onOpenExportSheet() }
                        )
                        if (draft.isSharedWithOthers() && currentUserId.isNotBlank() && draft.ownerId != currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Leave Group", color = CoralTerracotta) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralTerracotta) },
                                onClick = { showMoreMenu = false; onLeaveGroup() }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete Note") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralTerracotta) },
                            onClick = { showMoreMenu = false; onDeleteWithSnap(draft) }
                        )
                    }
                }
            }

            // Prominent Exit Drawing Mode bar when drawing is active
            AnimatedVisibility(visible = isDrawMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            bottomMode = EditorBottomMode.TOOLS
                            showSizeSlider = false
                            showShapePicker = false
                            showRuler = false
                        },
                        shape = CircleShape,
                        color = CoralTerracotta,
                        modifier = Modifier.testTag("editor_exit_drawing_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit drawing mode", tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Exit Drawing", color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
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

            // --- Main Editable Canvas with 3D Book-Flip Transition for Slide Pages ---
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = draft.slidePagesEnabled && !isDrawMode && !showRuler,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { pageIdx ->
                val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                val flipModifier = if (draft.slidePagesEnabled) {
                    Modifier.graphicsLayer {
                        cameraDistance = 16f * density
                        rotationY = (pageOffset * -28f).coerceIn(-36f, 36f)
                        val scale = (1f - abs(pageOffset) * 0.08f).coerceIn(0.88f, 1f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - abs(pageOffset) * 0.25f).coerceIn(0.65f, 1f)
                    }
                } else Modifier
                val allPageItems = remember(draft.blocks, draft.slidePagesEnabled, pageIdx) {
                    if (draft.slidePagesEnabled) draft.blocks.filter { it.pageIndex == pageIdx } else draft.blocks
                }
                // Stickers float freely over the page like WhatsApp/IRL stickers (never stuck inside sticky-note flow!)
                val pageStickers = remember(allPageItems) {
                    allPageItems.filter { it.isSticker || it.type == "sticker" }
                }
                val pageBlocks = remember(allPageItems) {
                    allPageItems.filterNot { it.isSticker || it.type == "sticker" }
                }
                val pageStrokes = remember(draft.strokes, draft.slidePagesEnabled, pageIdx) {
                    draft.strokes.filter { !draft.slidePagesEnabled || it.pageIndex == pageIdx }
                }
                val pageShapes = remember(draft.shapes, draft.slidePagesEnabled, pageIdx) {
                    draft.shapes.filter { !draft.slidePagesEnabled || it.pageIndex == pageIdx }
                }

                val isA4 = draft.paperStyle == "a4_unruled" || draft.paperStyle == "a4_ruled"
                val isRuled = draft.paperStyle == "a4_ruled"
                val paperStyle = draft.paperStyle
                val sheetModifier = if (isA4) {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(pageColor)
                        .border(1.dp, ink.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                } else {
                    Modifier.fillMaxSize()
                }

                BoxWithConstraints(modifier = sheetModifier.then(flipModifier)) {
                    val viewportHeight = maxHeight
                    val maxContentWidth = maxWidth
                    // Subtle blur applied when user actively long-presses a block for focus mode
                    val bgBlurModifier = if (focusedHighlightBlockId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(8.dp)
                    } else if (focusedHighlightBlockId != null) {
                        Modifier.graphicsLayer { alpha = 0.36f }
                    } else Modifier

                    val pageScrollState = rememberScrollState()

                    val scrollContainerModifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(pageScrollState, enabled = !isDrawMode)

                    Box(
                        modifier = scrollContainerModifier,
                        contentAlignment = Alignment.TopCenter
                    ) {
                        // Inner Box wraps paper pattern + content + shapes + drawing canvas so EVERYTHING scrolls 1:1 together!
                        Box(
                            modifier = Modifier
                                .widthIn(max = if (isDrawMode) maxContentWidth else 820.dp)
                                .fillMaxWidth()
                                .heightIn(min = viewportHeight)
                                .drawBehind {
                                    val darkBg = pageColor.isDarkSurface()
                                    val lineColor = if (darkBg) Color.White.copy(alpha = 0.13f) else Color(0xFF7B9AB8).copy(alpha = 0.34f)
                                    val dotColor = if (darkBg) Color.White.copy(alpha = 0.22f) else Color(0xFF6B7280).copy(alpha = 0.32f)
                                    val marginColor = if (darkBg) CoralTerracotta.copy(alpha = 0.30f) else Color(0xFFD9736B).copy(alpha = 0.38f)
                                    when (paperStyle) {
                                        "a4_ruled" -> {
                                            // Synced to paragraph lineHeight (16sp * 1.5 = 24sp ≈ 26-28dp)
                                            val spacing = 26.dp.toPx()
                                            var y = 62.dp.toPx()
                                            while (y < size.height) {
                                                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                                y += spacing
                                            }
                                            val marginX = 36.dp.toPx()
                                            drawLine(marginColor, Offset(marginX, 0f), Offset(marginX, size.height), strokeWidth = 1.2.dp.toPx())
                                        }
                                        "dotted_32" -> {
                                            val step = 32.dp.toPx()
                                            val r = 1.4.dp.toPx()
                                            var y = step / 2f
                                            while (y < size.height) {
                                                var x = step / 2f
                                                while (x < size.width) {
                                                    drawCircle(dotColor, r, Offset(x, y))
                                                    x += step
                                                }
                                                y += step
                                            }
                                        }
                                        "dotted_64" -> {
                                            val step = 64.dp.toPx()
                                            val r = 2.0.dp.toPx()
                                            var y = step / 2f
                                            while (y < size.height) {
                                                var x = step / 2f
                                                while (x < size.width) {
                                                    drawCircle(dotColor, r, Offset(x, y))
                                                    x += step
                                                }
                                                y += step
                                            }
                                        }
                                        "graph_small" -> {
                                            val step = 18.dp.toPx()
                                            val minorCol = lineColor.copy(alpha = lineColor.alpha * 0.65f)
                                            var x = 0f
                                            while (x < size.width) {
                                                drawLine(minorCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7.dp.toPx())
                                                x += step
                                            }
                                            var y = 0f
                                            while (y < size.height) {
                                                drawLine(minorCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
                                                y += step
                                            }
                                        }
                                        "graph_big" -> {
                                            val step = 36.dp.toPx()
                                            var x = 0f
                                            while (x < size.width) {
                                                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.9.dp.toPx())
                                                x += step
                                            }
                                            var y = 0f
                                            while (y < size.height) {
                                                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.9.dp.toPx())
                                                y += step
                                            }
                                        }
                                    }
                                }
                                .then(
                                    if (focusedHighlightBlockId != null) {
                                        Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            focusedHighlightBlockId = null
                                            activeSelectionRange = null
                                        }
                                    } else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = if (isRuled) 44.dp else 22.dp,
                                        end = 22.dp,
                                        top = 10.dp,
                                        bottom = 8.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                        // Display Title (Borderless, supports selective blur + Neko AI!)
                        if (pageIdx == 0) {
                            val titleIsFocused = focusedHighlightBlockId == "__title__"
                            BasicTextField(
                                value = draft.title,
                                onValueChange = { t ->
                                    mutate { it.copy(title = t) }
                                },
                                textStyle = MaterialTheme.typography.displayMedium.copy(
                                    color = ink
                                ),
                                cursorBrush = SolidColor(ink),
                                decorationBox = { inner ->
                                    Box(
                                        modifier = if (focusedHighlightBlockId != null && !titleIsFocused) bgBlurModifier else Modifier
                                    ) {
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(titleFocusRequester)
                                    .onFocusChanged { fs ->
                                        if (fs.isFocused) {
                                            activeTypingBlockId = "__title__"
                                        }
                                    }
                                    .testTag("editor_title_input")
                            )

                            // "Shared to" overlapping avatar strip matching attached reference image
                            if (draft.isSharedWithOthers()) {
                                Box(modifier = bgBlurModifier) {
                                    SharedToAvatarStrip(
                                        note = draft,
                                        ink = ink,
                                        ringColor = pageColor,
                                        onShareClick = onOpenShareSheet
                                    )
                                }
                            }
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
                                    Text(draft.aiSummary.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = 0.85f))
                                }
                            }
                        }

                        // Legacy checklist (if no movable checklist_card block exists yet)
                        val hasChecklistCardBlock = draft.blocks.any { it.type == "checklist_card" }
                        if (pageIdx == 0 && draft.checklistItems.isNotEmpty() && !hasChecklistCardBlock) {
                            Box(modifier = bgBlurModifier) {
                                RichChecklistSection(
                                    items = draft.checklistItems,
                                    ink = ink,
                                    muted = muted,
                                    onToggleItem = { id ->
                                        mutate { n -> n.copy(checklistItems = n.checklistItems.map { if (it.id == id) it.copy(done = !it.done) else it }) }
                                    },
                                    onRenameItem = { id, newText ->
                                        val clean = newText.trim()
                                        if (clean.isNotEmpty()) {
                                            mutate { n -> n.copy(checklistItems = n.checklistItems.map { if (it.id == id) it.copy(text = clean) else it }) }
                                        }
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
                                    onClearCompleted = { mutate { n -> n.copy(checklistItems = n.checklistItems.filterNot { it.done }) } },
                                    onMoveDown = {
                                        mutate { n ->
                                            n.copy(blocks = n.blocks + NoteBlock(type = "checklist_card", pageIndex = 0))
                                        }
                                    }
                                )
                            }
                        }

                        // Mixed Content Blocks (all freely reorderable, keyed by id for minimal recomposition!)
                        pageBlocks.forEach { block ->
                            androidx.compose.runtime.key(block.id) {
                            val isFocused = focusedHighlightBlockId == block.id
                            val blockBlur = if (focusedHighlightBlockId != null && !isFocused) bgBlurModifier else Modifier

                            when (block.type) {
                                "checklist_card" -> {
                                    if (draft.checklistItems.isNotEmpty()) {
                                        Box(modifier = blockBlur) {
                                            RichChecklistSection(
                                                items = draft.checklistItems,
                                                ink = ink,
                                                muted = muted,
                                                onToggleItem = { id ->
                                                    mutate { n -> n.copy(checklistItems = n.checklistItems.map { if (it.id == id) it.copy(done = !it.done) else it }) }
                                                },
                                                onRenameItem = { id, newText ->
                                                    val clean = newText.trim()
                                                    if (clean.isNotEmpty()) {
                                                        mutate { n -> n.copy(checklistItems = n.checklistItems.map { if (it.id == id) it.copy(text = clean) else it }) }
                                                    }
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
                                                onClearCompleted = { mutate { n -> n.copy(checklistItems = n.checklistItems.filterNot { it.done }) } },
                                                onMoveUp = { moveBlockBy(block.id, -1) },
                                                onMoveDown = { moveBlockBy(block.id, 1) }
                                            )
                                        }
                                    }
                                }
                                "divider" -> Box(
                                    Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.2f)).then(blockBlur)
                                )
                                "image", "image_slide", "sticker" -> Box(modifier = blockBlur) {
                                    ImageSlideBlockCard(
                                        block = block,
                                        ink = ink,
                                        onCropRequest = { ref -> cropTargetRef = ref },
                                        onEffectChange = { eff ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(imageEffect = eff) else it
                                                })
                                            }
                                        },
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } },
                                        onResizeHeight = { hDp ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(coverHeightDp = hDp.toDouble()) else it
                                                })
                                            }
                                        },
                                        onMoveUp = { moveBlockBy(block.id, -1) },
                                        onMoveDown = { moveBlockBy(block.id, 1) },
                                        onUpdateBlock = { updated ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) updated else it
                                                })
                                            }
                                        }
                                    )
                                }
                                "sticky" -> Box(modifier = blockBlur) {
                                    StickyNoteWidgetBlock(
                                        block = block,
                                        onTextChange = { updated ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(text = updated) else it
                                                })
                                            }
                                        },
                                        onColorChange = { hex ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(stickyColorHex = hex) else it
                                                })
                                            }
                                        },
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } },
                                        onMoveOffset = { px, py ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map {
                                                    if (it.id == block.id) it.copy(posX = px.toDouble(), posY = py.toDouble()) else it
                                                })
                                            }
                                        },
                                        onMoveUp = { moveBlockBy(block.id, -1) },
                                        onMoveDown = { moveBlockBy(block.id, 1) }
                                    )
                                }
                                "voice" -> Box(modifier = blockBlur) {
                                    InlineVoiceEqualizerBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onTranslateRequest = { textToTranslate ->
                                            onOpenTranslator(textToTranslate, null)
                                        },
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } }
                                    )
                                }
                                "reminder" -> Box(modifier = blockBlur) {
                                    ReminderWidgetBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } },
                                        onUpdate = { updated ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map { if (it.id == block.id) updated else it })
                                            }
                                        },
                                        onMoveUp = { moveBlockBy(block.id, -1) },
                                        onMoveDown = { moveBlockBy(block.id, 1) }
                                    )
                                }
                                "timer" -> Box(modifier = blockBlur) {
                                    TimerWidgetBlock(
                                        block = block,
                                        ink = ink,
                                        muted = muted,
                                        onDelete = { mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) } },
                                        onUpdate = { updated ->
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map { if (it.id == block.id) updated else it })
                                            }
                                        },
                                        onMoveUp = { moveBlockBy(block.id, -1) },
                                        onMoveDown = { moveBlockBy(block.id, 1) }
                                    )
                                }
                                else -> {
                                    // Frosted Selection Focus Pill Toolbar with per-range font selector & ✓ tick button
                                    val selectedRange = if (isFocused) activeSelectionRange else null
                                    val hasSubSelection = selectedRange != null && selectedRange.length > 0
                                    AnimatedVisibility(visible = isFocused) {
                                        Surface(
                                            shape = RoundedCornerShape(24.dp),
                                            color = if (pageColor.isDarkSurface()) Color(0xE622222A) else Color(0xE6EDE6D1),
                                            border = BorderStroke(1.dp, if (pageColor.isDarkSurface()) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.72f)),
                                            shadowElevation = 8.dp,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AnimatedIconButton(
                                                        icon = Icons.Rounded.ContentCut,
                                                        contentDescription = "Cut",
                                                        tint = ink,
                                                        iconSize = 18.dp,
                                                        animStyle = IconAnimStyle.ROTATE,
                                                        onClick = {
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            if (hasSubSelection && selectedRange != null) {
                                                                val s = selectedRange.min.coerceIn(0, block.text.length)
                                                                val e = selectedRange.max.coerceIn(0, block.text.length)
                                                                cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes", block.text.substring(s, e)))
                                                                val updatedText = block.text.removeRange(s, e)
                                                                val updatedSpans = shiftSpansForTextEdit(block.text, updatedText, block.fontSpans, activeFontStyle, block.fontStyle)
                                                                blockFieldValues[block.id] = TextFieldValue(updatedText, TextRange(s))
                                                                mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == block.id) it.copy(text = updatedText, fontSpans = updatedSpans) else it }) }
                                                            } else {
                                                                cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes", block.text))
                                                                mutate { n -> n.copy(blocks = n.blocks.filterNot { it.id == block.id }) }
                                                            }
                                                            focusedHighlightBlockId = null
                                                            activeSelectionRange = null
                                                            haptics.tap()
                                                        }
                                                    )
                                                    AnimatedIconButton(
                                                        icon = Icons.Rounded.ContentCopy,
                                                        contentDescription = "Copy",
                                                        tint = ink,
                                                        iconSize = 18.dp,
                                                        animStyle = IconAnimStyle.BOUNCE,
                                                        onClick = {
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            val clipText = if (hasSubSelection && selectedRange != null) {
                                                                val s = selectedRange.min.coerceIn(0, block.text.length)
                                                                val e = selectedRange.max.coerceIn(0, block.text.length)
                                                                block.text.substring(s, e)
                                                            } else block.text
                                                            cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Notes", clipText))
                                                            haptics.tap()
                                                        }
                                                    )
                                                    AnimatedIconButton(
                                                        icon = Icons.Rounded.ContentPaste,
                                                        contentDescription = "Duplicate",
                                                        tint = ink,
                                                        iconSize = 18.dp,
                                                        animStyle = IconAnimStyle.BOUNCE,
                                                        onClick = {
                                                            mutate { n -> n.copy(blocks = n.blocks + block.copy(id = UUID.randomUUID().toString())) }
                                                            haptics.success()
                                                        }
                                                    )
                                                    AnimatedIconButton(
                                                        icon = Icons.Rounded.Translate,
                                                        contentDescription = "Translate selection",
                                                        tint = ink,
                                                        iconSize = 18.dp,
                                                        animStyle = IconAnimStyle.PULSE,
                                                        onClick = {
                                                            haptics.tap()
                                                            val targetId = block.id
                                                            val queryText = if (hasSubSelection && selectedRange != null) {
                                                                block.text.substring(selectedRange.min.coerceIn(0, block.text.length), selectedRange.max.coerceIn(0, block.text.length))
                                                            } else block.text
                                                            onOpenTranslator(queryText) { translated ->
                                                                mutate { n ->
                                                                    n.copy(blocks = n.blocks.map {
                                                                        if (it.id == targetId) it.copy(text = translated, fontSpans = emptyList()) else it
                                                                    })
                                                                }
                                                            }
                                                        }
                                                    )
                                                    AnimatedIconButton(
                                                        icon = Icons.Rounded.FormatColorText,
                                                        contentDescription = "Toggle highlight",
                                                        tint = ink,
                                                        iconSize = 18.dp,
                                                        animStyle = IconAnimStyle.PULSE,
                                                        onClick = {
                                                            mutate { n ->
                                                                n.copy(blocks = n.blocks.map {
                                                                    if (it.id == block.id) it.copy(
                                                                        highlightColorHex = if (it.highlightColorHex.isBlank()) "#F7D959" else ""
                                                                    ) else it
                                                                })
                                                            }
                                                            haptics.toggle()
                                                        }
                                                    )
                                                    // Neko mini cat shortcut right inside selection pill!
                                                    Surface(
                                                        onClick = {
                                                            haptics.tap()
                                                            val selText = if (hasSubSelection && selectedRange != null) {
                                                                block.text.substring(
                                                                    selectedRange.min.coerceIn(0, block.text.length),
                                                                    selectedRange.max.coerceIn(0, block.text.length)
                                                                )
                                                            } else block.text
                                                            nekoTargetBlockId = block.id
                                                            nekoInitialText = selText
                                                            showNekoSheet = true
                                                        },
                                                        shape = CircleShape,
                                                        color = Color(0xFF1F1F28),
                                                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.65f)),
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(34.dp).testTag("selection_neko_button")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            NekoLogoMark(size = 20.dp)
                                                        }
                                                    }
                                                    // Prominent ✓ Tick button to confirm & dismiss selection blur
                                                    Surface(
                                                        onClick = {
                                                            haptics.success()
                                                            focusedHighlightBlockId = null
                                                            activeSelectionRange = null
                                                        },
                                                        shape = CircleShape,
                                                        color = SolarYellow,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(34.dp)
                                                            .testTag("selection_blur_tick_button")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = "Confirm selection",
                                                                tint = Color(0xFF141414),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                // Inline 12-font picker specifically for the selected sentence/words (or focused block)
                                                Row(
                                                    modifier = Modifier
                                                        .widthIn(max = 320.dp)
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ALL_BENTOKI_FONTS.forEach { fontOpt ->
                                                        val key = fontOpt.key
                                                        Box(
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clip(CircleShape)
                                                                .background(if (pageColor.isDarkSurface()) Color(0xFF34343E) else Color.White.copy(alpha = 0.85f))
                                                                .clickable {
                                                                    haptics.tick()
                                                                    if (hasSubSelection && selectedRange != null) {
                                                                        val s = selectedRange.min.coerceIn(0, block.text.length)
                                                                        val e = selectedRange.max.coerceIn(0, block.text.length)
                                                                        val newSpans = applyFontSpanToRange(block.fontSpans, s, e, key, block.fontStyle)
                                                                        mutate { n ->
                                                                            n.copy(blocks = n.blocks.map {
                                                                                if (it.id == block.id) it.copy(fontSpans = newSpans) else it
                                                                            })
                                                                        }
                                                                    } else {
                                                                        activeFontStyle = key
                                                                        mutate { n ->
                                                                            n.copy(blocks = n.blocks.map {
                                                                                if (it.id == block.id) it.copy(fontStyle = key, fontSpans = emptyList()) else it
                                                                            })
                                                                        }
                                                                    }
                                                                }
                                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                                .testTag("selection_font_$key")
                                                        ) {
                                                            Text(
                                                                text = fontOpt.label,
                                                                color = ink,
                                                                fontFamily = fontOpt.family,
                                                                style = MaterialTheme.typography.labelMedium
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Never force yellow box on focus/paste — only highlight if user explicitly toggled highlightColorHex
                                    val showHighlightBg = block.highlightColorHex.isNotBlank()
                                    val boxHighlight = if (showHighlightBg) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(parseHexColor(block.highlightColorHex, Color(0xFFF7D959)).copy(alpha = 0.42f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    } else if (isFocused) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, SolarYellow.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    } else Modifier

                                    val currentFieldValue = blockFieldValues[block.id]?.let { existing ->
                                        if (existing.text == block.text) existing
                                        else existing.copy(
                                            text = block.text,
                                            selection = TextRange(
                                                existing.selection.start.coerceIn(0, block.text.length),
                                                existing.selection.end.coerceIn(0, block.text.length)
                                            )
                                        )
                                    } ?: TextFieldValue(block.text, TextRange(block.text.length))
                                    val fontVisualTransformation = remember(block.fontStyle, block.fontSpans) {
                                        VisualTransformation { raw ->
                                            TransformedText(
                                                buildFontAnnotatedString(raw.text, block.fontStyle, block.fontSpans),
                                                OffsetMapping.Identity
                                            )
                                        }
                                    }
                                    val combinedDecorations = remember(block.underline, block.strikethrough) {
                                        val list = buildList {
                                            if (block.underline) add(TextDecoration.Underline)
                                            if (block.strikethrough) add(TextDecoration.LineThrough)
                                        }
                                        if (list.isEmpty()) TextDecoration.None else TextDecoration.combine(list)
                                    }

                                    val blockFocusRequester = remember(block.id) {
                                        blockFocusRequesters.getOrPut(block.id) { FocusRequester() }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(blockBlur)
                                    ) {
                                        BasicTextField(
                                            value = currentFieldValue,
                                            onValueChange = { newVal ->
                                                val prevText = block.text
                                                activeTypingBlockId = block.id
                                                blockFieldValues[block.id] = newVal
                                                // Never hijack native system selection/copy/paste handles!
                                                if (newVal.text != prevText) {
                                                    val updatedSpans = shiftSpansForTextEdit(
                                                        oldText = prevText,
                                                        newText = newVal.text,
                                                        oldSpans = block.fontSpans,
                                                        typingFont = activeFontStyle,
                                                        baseFontStyle = block.fontStyle
                                                    )
                                                    // Apply active formatting ONLY to newly typed blocks or when explicitly toggled
                                                    mutate { n ->
                                                        n.copy(blocks = n.blocks.map {
                                                            if (it.id == block.id) {
                                                                it.copy(
                                                                    text = newVal.text,
                                                                    fontSpans = updatedSpans,
                                                                    highlightColorHex = if (prevText.isEmpty()) "" else it.highlightColorHex
                                                                )
                                                            } else it
                                                        })
                                                    }
                                                }
                                            },
                                            visualTransformation = fontVisualTransformation,
                                            textStyle = TextStyle(
                                                color = ink,
                                                fontFamily = editorFontFamily(block.fontStyle),
                                                fontSize = block.fontSize.sp,
                                                fontWeight = if (block.bold || block.type == "heading") FontWeight.Bold else FontWeight.Normal,
                                                fontStyle = if (block.italic || block.type == "quote") FontStyle.Italic else FontStyle.Normal,
                                                textDecoration = combinedDecorations,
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
                                                        .then(boxHighlight)
                                                ) {
                                                    if (block.text.isEmpty() && block.id == pageBlocks.lastOrNull { it.type !in setOf("divider", "image", "image_slide", "sticky", "voice", "reminder", "timer", "checklist_card") }?.id) {
                                                        Text(
                                                            "Tap here to continue",
                                                            style = MaterialTheme.typography.bodyLarge,
                                                            color = muted.copy(alpha = 0.6f)
                                                        )
                                                    }
                                                    inner()
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(blockFocusRequester)
                                                .onFocusChanged { fs ->
                                                    if (fs.isFocused) {
                                                        activeTypingBlockId = block.id
                                                    }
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
                                        val starter = NoteBlock(type = "paragraph", pageIndex = pageIdx)
                                        mutate { n -> n.copy(blocks = n.blocks + starter) }
                                        pendingFocusBlockId = starter.id
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }

                        // Infinity-scrollable free space below content — tapping focuses or starts typing
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(extraScrollSpaceDp.dp)
                                .then(
                                    if (!isDrawMode) {
                                        Modifier.clickable(
                                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            val lastEditable = pageBlocks.lastOrNull {
                                                it.type !in setOf("divider", "image", "image_slide", "sticky", "voice", "reminder", "timer", "checklist_card", "sticker") && !it.isSticker
                                            }
                                            if (lastEditable != null) {
                                                val req = blockFocusRequesters[lastEditable.id]
                                                if (req != null) {
                                                    runCatching { req.requestFocus() }
                                                    activeTypingBlockId = lastEditable.id
                                                    keyboardController?.show()
                                                } else {
                                                    pendingFocusBlockId = lastEditable.id
                                                }
                                            } else {
                                                val starter = NoteBlock(type = "paragraph", pageIndex = pageIdx)
                                                mutate { n -> n.copy(blocks = n.blocks + starter) }
                                                pendingFocusBlockId = starter.id
                                            }
                                        }
                                    } else Modifier
                                )
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = ink.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, ink.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.tick()
                                        scope.launch { UiSoundPlayer.playClick() }
                                        extraScrollSpaceDp += 600f
                                    }
                                    .testTag("editor_extend_infinity_page")
                            ) {
                                Text(
                                    text = "∞  Extend Page Space",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = muted,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        }
                            }

                            // --- Direct On-Page Geometric Shapes Layer (inside scroll Box -> sticks with page!) ---
                            ShapesOverlayLayer(
                                shapes = pageShapes,
                                modifier = Modifier.matchParentSize(),
                                useWidthRefHeight = true
                            )

                            // --- Direct On-Page Freehand Pressure-Sensitive Drawing Canvas (zero-lag live path + offscreen only when eraser used!) ---
                            val hasEraserStroke = remember(pageStrokes) { pageStrokes.any { it.tip == "eraser" } }
                            val needsOffscreen = hasEraserStroke || (isDrawMode && brushTip == "eraser")
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clipToBounds()
                                    .then(
                                        if (needsOffscreen) Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                        else Modifier
                                    )
                                    .then(
                                        if (isDrawMode && brushTip != "lasso") Modifier.pointerInput(brushTip, brushSizePx, brushOpacity, eraserIntensity, brushColor, pageIdx) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    val refW = size.width.coerceAtLeast(1).toFloat()
                                                    val refH = (refW * 1.6f).coerceAtLeast(1f)
                                                    liveStrokePoints.clear()
                                                    liveStrokePoints.add(
                                                        StrokePoint(
                                                            (start.x / refW).toDouble().coerceIn(0.0, 1.0),
                                                            (start.y / refH).toDouble().coerceAtLeast(0.0),
                                                            0.6
                                                        )
                                                    )
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    val refW = size.width.coerceAtLeast(1).toFloat()
                                                    val refH = (refW * 1.6f).coerceAtLeast(1f)
                                                    val last = liveStrokePoints.lastOrNull()
                                                    val nx = (change.position.x / refW).toDouble().coerceIn(0.0, 1.0)
                                                    val ny = (change.position.y / refH).toDouble().coerceAtLeast(0.0)
                                                    val dist = if (last != null) hypot(nx - last.x, ny - last.y) else 0.01
                                                    if (dist >= 0.002) {
                                                        val pressure = (1.15 - dist * 14.0).coerceIn(0.32, 1.25)
                                                        liveStrokePoints.add(StrokePoint(nx, ny, pressure))
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (liveStrokePoints.size >= 2) {
                                                        val newStroke = StrokeData(
                                                            colorHex = if (brushTip == "eraser") "#000000" else brushColor.toHexString(),
                                                            widthPx = brushSizePx.toDouble(),
                                                            tip = brushTip,
                                                            opacity = (if (brushTip == "eraser") eraserIntensity else brushOpacity).toDouble().coerceIn(0.1, 1.0),
                                                            pageIndex = pageIdx,
                                                            points = liveStrokePoints.toList()
                                                        )
                                                        redoStrokes.clear()
                                                        mutate { n -> n.copy(strokes = n.strokes + newStroke) }
                                                    }
                                                    liveStrokePoints.clear()
                                                },
                                                onDragCancel = { liveStrokePoints.clear() }
                                            )
                                        } else Modifier
                                    )
                            ) {
                                val refH = (size.width * 1.6f).coerceAtLeast(1f)
                                // Helper to render any stroke list with Magic Pen glow & zero unnecessary allocations
                                fun drawStrokePoints(
                                    tip: String,
                                    col: Color,
                                    alpha: Float,
                                    baseW: Float,
                                    points: List<StrokePoint>
                                ) {
                                    if (points.size < 2) return
                                    val isEraser = tip == "eraser"
                                    val blend = if (isEraser) BlendMode.DstOut else BlendMode.SrcOver
                                    val tipMult = when (tip) {
                                        "fineliner" -> 0.55f
                                        "color_pencil" -> 1.15f
                                        "crayon" -> 1.95f
                                        "marker" -> 1.85f
                                        "calligraphy" -> 2.1f
                                        "highlighter" -> 3.0f
                                        "magic_pen" -> 1.35f
                                        "eraser" -> 3.4f
                                        else -> 1.0f
                                    }
                                    when {
                                        tip == "magic_pen" -> {
                                            val glowPath = Path()
                                            points.forEachIndexed { idx, pt ->
                                                val x = (pt.x * size.width).toFloat()
                                                val y = (pt.y * refH).toFloat()
                                                if (idx == 0) glowPath.moveTo(x, y) else {
                                                    val prev = points[idx - 1]
                                                    glowPath.quadraticTo(
                                                        (prev.x * size.width).toFloat(),
                                                        (prev.y * refH).toFloat(),
                                                        (x + (prev.x * size.width).toFloat()) / 2f,
                                                        (y + (prev.y * refH).toFloat()) / 2f
                                                    )
                                                }
                                            }
                                            // Outer luminous violet/pink aura + crisp inner starlight core
                                            drawPath(glowPath, color = Color(0xFFA855F7).copy(alpha = alpha * 0.28f), style = Stroke(width = baseW * 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                            drawPath(glowPath, color = Color(0xFFFDE047).copy(alpha = alpha * 0.52f), style = Stroke(width = baseW * 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                            drawPath(glowPath, color = col.copy(alpha = alpha), style = Stroke(width = baseW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                            points.forEachIndexed { idx, pt ->
                                                if (idx % 5 == 0) {
                                                    val cx = (pt.x * size.width).toFloat()
                                                    val cy = (pt.y * refH).toFloat()
                                                    drawCircle(Color.White.copy(alpha = alpha * 0.85f), radius = (baseW * 0.35f).coerceIn(2f, 6f), center = Offset(cx, cy))
                                                }
                                            }
                                        }
                                        tip == "spray" -> {
                                            points.forEachIndexed { idx, pt ->
                                                val cx = (pt.x * size.width).toFloat()
                                                val cy = (pt.y * refH).toFloat()
                                                val spread = baseW * 2.4f
                                                for (s in 0 until 6) {
                                                    val seed = (idx * 31 + s * 17)
                                                    val ang = (seed % 360) * Math.PI / 180.0
                                                    val rad = ((seed % 11) / 10f) * spread
                                                    drawCircle(
                                                        color = col.copy(alpha = (alpha * 0.48f).coerceIn(0.05f, 0.9f)),
                                                        radius = (baseW * 0.22f).coerceIn(1.2f, 4.5f),
                                                        center = Offset(cx + (cos(ang) * rad).toFloat(), cy + (sin(ang) * rad).toFloat())
                                                    )
                                                }
                                            }
                                        }
                                        tip.startsWith("stamp_") -> {
                                            var lastDrawnX = -999f
                                            var lastDrawnY = -999f
                                            val stampSize = (baseW * 2.6f).coerceIn(12f, 46f)
                                            val minGap = stampSize * 1.15f
                                            val confettiPalette = listOf(Color(0xFFF87171), Color(0xFFFACC15), Color(0xFF60A5FA), Color(0xFF34D399), Color(0xFFA78BFA))
                                            points.forEachIndexed { idx, pt ->
                                                val x = (pt.x * size.width).toFloat()
                                                val y = (pt.y * refH).toFloat()
                                                if (hypot(x - lastDrawnX, y - lastDrawnY) >= minGap) {
                                                    lastDrawnX = x; lastDrawnY = y
                                                    val r = stampSize * 0.5f
                                                    when (tip) {
                                                        "stamp_stars" -> {
                                                            val star = Path()
                                                            for (i in 0 until 10) {
                                                                val ang = Math.toRadians((i * 36 - 90).toDouble())
                                                                val rr = if (i % 2 == 0) r else r * 0.44f
                                                                val px = x + (cos(ang) * rr).toFloat()
                                                                val py = y + (sin(ang) * rr).toFloat()
                                                                if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                                                            }
                                                            star.close()
                                                            drawPath(star, color = col)
                                                        }
                                                        "stamp_hearts" -> {
                                                            val heart = Path().apply {
                                                                moveTo(x, y + r * 0.78f)
                                                                cubicTo(x - r * 1.05f, y + r * 0.12f, x - r * 0.9f, y - r * 0.85f, x, y - r * 0.25f)
                                                                cubicTo(x + r * 0.9f, y - r * 0.85f, x + r * 1.05f, y + r * 0.12f, x, y + r * 0.78f)
                                                            }
                                                            drawPath(heart, color = col)
                                                        }
                                                        "stamp_leaves" -> {
                                                            val leaf = Path().apply {
                                                                moveTo(x - r * 0.75f, y + r * 0.75f)
                                                                quadraticTo(x - r * 0.65f, y - r * 0.7f, x + r * 0.8f, y - r * 0.75f)
                                                                quadraticTo(x + r * 0.7f, y + r * 0.7f, x - r * 0.75f, y + r * 0.75f)
                                                            }
                                                            drawPath(leaf, color = col)
                                                        }
                                                        "stamp_snow" -> {
                                                            for (arm in 0 until 3) {
                                                                val ang = Math.toRadians((arm * 60 + idx * 12).toDouble())
                                                                val dx = (cos(ang) * r).toFloat()
                                                                val dy = (sin(ang) * r).toFloat()
                                                                drawLine(col, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = 2.4f, cap = StrokeCap.Round)
                                                            }
                                                            drawCircle(Color.White.copy(alpha = alpha), r * 0.22f, Offset(x, y))
                                                        }
                                                        else -> drawCircle(confettiPalette[idx % confettiPalette.size].copy(alpha = alpha), radius = r * 0.72f, center = Offset(x, y))
                                                    }
                                                }
                                            }
                                        }
                                        tip == "fountain" || tip == "pen" -> {
                                            for (i in 1 until points.size) {
                                                val p0 = points[i - 1]
                                                val p1 = points[i]
                                                val pressureW = baseW * tipMult * ((p0.p + p1.p) * 0.5).toFloat().coerceIn(0.4f, 1.35f)
                                                drawLine(
                                                    color = col,
                                                    start = Offset((p0.x * size.width).toFloat(), (p0.y * refH).toFloat()),
                                                    end = Offset((p1.x * size.width).toFloat(), (p1.y * refH).toFloat()),
                                                    strokeWidth = pressureW,
                                                    cap = StrokeCap.Round,
                                                    blendMode = blend
                                                )
                                            }
                                        }
                                        else -> {
                                            val path = Path()
                                            points.forEachIndexed { idx, pt ->
                                                val x = (pt.x * size.width).toFloat()
                                                val y = (pt.y * refH).toFloat()
                                                if (idx == 0) path.moveTo(x, y) else {
                                                    val prev = points[idx - 1]
                                                    path.quadraticTo(
                                                        (prev.x * size.width).toFloat(),
                                                        (prev.y * refH).toFloat(),
                                                        (x + (prev.x * size.width).toFloat()) / 2f,
                                                        (y + (prev.y * refH).toFloat()) / 2f
                                                    )
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = col,
                                                style = Stroke(width = baseW * tipMult, cap = if (tip == "calligraphy") StrokeCap.Square else StrokeCap.Round, join = StrokeJoin.Round),
                                                blendMode = blend
                                            )
                                        }
                                    }
                                }
                                pageStrokes.forEach { stroke ->
                                    if (stroke.points.size < 2) return@forEach
                                    val isEraser = stroke.tip == "eraser"
                                    val alpha = stroke.opacity.toFloat().coerceIn(0.1f, 1f)
                                    val col = if (isEraser) Color.Black.copy(alpha = alpha) else parseHexColor(stroke.colorHex, ink).copy(alpha = alpha)
                                    drawStrokePoints(stroke.tip, col, alpha, stroke.widthPx.toFloat().coerceAtLeast(1.5f), stroke.points)
                                }
                                // Draw active stroke directly with ZERO list copying on drag frames!
                                if (liveStrokePoints.size >= 2) {
                                    val isEraser = brushTip == "eraser"
                                    val alpha = (if (isEraser) eraserIntensity else brushOpacity).coerceIn(0.1f, 1f)
                                    val col = if (isEraser) Color.Black.copy(alpha = alpha) else brushColor.copy(alpha = alpha)
                                    drawStrokePoints(brushTip, col, alpha, brushSizePx.coerceAtLeast(1.5f), liveStrokePoints)
                                }
                            }

                            // --- Free-Floating Die-Cut Peel-and-Stick Stickers Layer (WhatsApp / IRL style!) ---
                            // Placed inside the scrollable page Box so stickers float anywhere and scroll with paper.
                            FloatingStickerOverlayLayer(
                                stickers = pageStickers,
                                newlyAddedStickerId = newlyAddedStickerId,
                                onClearNewlyAdded = { newlyAddedStickerId = null },
                                onUpdateSticker = { updated ->
                                    mutate { n ->
                                        n.copy(blocks = n.blocks.map { if (it.id == updated.id) updated else it })
                                    }
                                },
                                onBringToFront = { id ->
                                    mutate { n ->
                                        val target = n.blocks.firstOrNull { it.id == id } ?: return@mutate n
                                        n.copy(blocks = n.blocks.filterNot { it.id == id } + target)
                                    }
                                },
                                onDeleteSticker = { id ->
                                    mutate { n ->
                                        n.copy(blocks = n.blocks.filterNot { it.id == id })
                                    }
                                },
                                onEditPhotoSticker = { ref -> cropTargetRef = ref },
                                interactive = !isDrawMode,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }

                    // Interactive Ruler Overlay (#49!) stays floating above the viewport
                    if (showRuler) {
                        InteractiveRulerOverlay(accentColor = CoralTerracotta, pageColor = pageColor)
                    }
                }
            }

            // --- Clean Material 3 Bottom Dock (Camera, Brush, Checklist, Insert, Text Format) ---
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Easlo Journal template prompt cards (only shown in temporary Easlo test mode when note has little text)
                val showTemplates = useEasloTestMode && !isDrawMode && bottomMode == EditorBottomMode.TOOLS &&
                    draft.title.isBlank() && draft.blocks.all { it.text.isBlank() } && draft.checklistItems.isEmpty()
                if (showTemplates) {
                    val promptTemplates = listOf(
                        "Daily Gratitude" to "Today I am grateful for ",
                        "Morning Intention" to "Today I want to focus on ",
                        "Quick Thought" to "Right now I'm thinking about ",
                        "Evening Reflection" to "Best moment today was ",
                        "Meeting Notes" to "Key takeaways & next steps:\n• "
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        promptTemplates.forEach { (tplTitle, tplBody) ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF17171C),
                                border = BorderStroke(1.dp, Color(0xFF2C2C34)),
                                modifier = Modifier
                                    .width(178.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        haptics.tap()
                                        scope.launch { UiSoundPlayer.playClick() }
                                        mutate { n ->
                                            val updatedBlocks = if (n.blocks.isEmpty()) {
                                                listOf(NoteBlock(type = "paragraph", text = tplBody, pageIndex = pagerState.currentPage))
                                            } else {
                                                n.blocks.mapIndexed { i, b -> if (i == 0 && b.text.isBlank()) b.copy(text = tplBody) else b }
                                            }
                                            n.copy(title = tplTitle, blocks = updatedBlocks)
                                        }
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tplTitle,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tplBody.trim(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF98989F),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isDrawMode && showSizeSlider) {
                    BrushControlPanel(
                        brushTip = brushTip,
                        brushSizePx = brushSizePx,
                        brushOpacity = if (brushTip == "eraser") eraserIntensity else brushOpacity,
                        brushColor = brushColor,
                        pageColor = pageColor,
                        onSizeChange = { brushSizePx = it },
                        onOpacityChange = { v ->
                            if (brushTip == "eraser") eraserIntensity = v else brushOpacity = v
                        },
                        onClearPageStrokes = {
                            haptics.snapDelete()
                            mutate { n ->
                                n.copy(strokes = n.strokes.filterNot { !n.slidePagesEnabled || it.pageIndex == pagerState.currentPage })
                            }
                        },
                        isDark = useEasloTestMode
                    )
                }
                AnimatedVisibility(visible = isDrawMode && showShapePicker) {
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

                AnimatedVisibility(visible = showFontSizePopup) {
                    // Horizontal size scrollbar popup that automatically hides when finished adjusting
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF1D1D24),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("editor_font_size_popup")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Text Size",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFB5B5C0)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${sizeSliderDraft.toInt()} pt",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = SolarYellow
                                    )
                                    IosPillButton(
                                        text = "Done",
                                        onClick = { showFontSizePopup = false },
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF141416),
                                        testTag = "editor_font_size_done"
                                    )
                                }
                            }
                            Slider(
                                value = sizeSliderDraft,
                                onValueChange = { v ->
                                    sizeSliderDraft = v
                                    val sz = v.toInt().coerceIn(12, 40)
                                    if (sz != activeFontSize) {
                                        activeFontSize = sz
                                        val targetId = focusedHighlightBlockId
                                        if (targetId != null) {
                                            mutate { n ->
                                                n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(fontSize = sz) else it })
                                            }
                                        }
                                    }
                                },
                                onValueChangeFinished = {
                                    haptics.tick()
                                    showFontSizePopup = false
                                },
                                valueRange = 12f..40f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = SolarYellow,
                                    inactiveTrackColor = Color(0xFF3A3A44)
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("editor_font_size_slider")
                            )
                        }
                    }
                }

                // Bottom menu bar: strictly pure solid Black in Easlo mode (never shows page color!), hitting flush to bottom
                val bottomBarBg = when {
                    useEasloTestMode -> Color.Black
                    bottomMode == EditorBottomMode.DRAW -> Color.Transparent
                    else -> KeyboardBarSurface
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (useEasloTestMode) {
                                Modifier.drawBehind {
                                    drawLine(
                                        color = Color(0xFF26262C),
                                        start = Offset(0f, 0f),
                                        end = Offset(size.width, 0f),
                                        strokeWidth = 0.8.dp.toPx()
                                    )
                                }
                            } else Modifier
                        ),
                    color = bottomBarBg,
                    shape = if (useEasloTestMode) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    tonalElevation = if (bottomMode == EditorBottomMode.DRAW || useEasloTestMode) 0.dp else 2.dp
                ) {
                    Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                    AnimatedContent(
                        targetState = bottomMode,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = tween(180)))
                                .togetherWith(fadeOut(tween(130)))
                        },
                        label = "editor_bottom_mode_anim"
                    ) { currentBottomMode ->
                    when (currentBottomMode) {
                        EditorBottomMode.TOOLS -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Inline Insert toggle
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.Add,
                                        contentDescription = "Insert options",
                                        onClick = { bottomMode = EditorBottomMode.INSERT },
                                        containerColor = Color(0xFFFFFFFF),
                                        iconColor = Color(0xFF141416),
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 21.dp,
                                        iconAnimStyle = IconAnimStyle.ROTATE,
                                        testTag = "editor_insert_plus"
                                    )
                                    // Animated Text Undo button
                                    Surface(
                                        onClick = {
                                            if (textUndoStack.isNotEmpty()) {
                                                scope.launch {
                                                    toolsUndoSpin.snapTo(0f)
                                                    toolsUndoSpin.animateTo(-360f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow))
                                                    toolsUndoSpin.snapTo(0f)
                                                }
                                                draft = textUndoStack.removeAt(textUndoStack.lastIndex)
                                                dirtyCount++
                                                haptics.tap()
                                            }
                                        },
                                        enabled = textUndoStack.isNotEmpty(),
                                        shape = CircleShape,
                                        color = Color(0xFF26262C),
                                        modifier = Modifier.size(40.dp).testTag("editor_tools_undo")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Undo,
                                                contentDescription = "Undo edit",
                                                tint = if (textUndoStack.isNotEmpty()) Color.White else Color(0xFF666672),
                                                modifier = Modifier
                                                    .size(19.dp)
                                                    .graphicsLayer { rotationZ = toolsUndoSpin.value }
                                            )
                                        }
                                    }
                                    // Direct Size Adjust shortcut right in bottom bar
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.FormatSize,
                                        contentDescription = "Adjust text size",
                                        onClick = {
                                            haptics.tap()
                                            sizeSliderDraft = activeFontSize.toFloat()
                                            showFontSizePopup = !showFontSizePopup
                                        },
                                        containerColor = if (showFontSizePopup) SolarYellow else Color(0xFF26262C),
                                        iconColor = if (showFontSizePopup) Color(0xFF141416) else Color.White,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_tools_size_shortcut"
                                    )
                                    // Direct Color Picker shortcut right in bottom bar
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.Palette,
                                        contentDescription = "Page color picker",
                                        onClick = {
                                            haptics.tap()
                                            showPageColorWheel = true
                                        },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = SolarYellow,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.PULSE,
                                        testTag = "editor_tools_color_picker"
                                    )
                                    // Direct Text Input block button
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.Title,
                                        contentDescription = "Add text input",
                                        onClick = {
                                            haptics.tap()
                                            val newBlock = NoteBlock(
                                                type = "paragraph",
                                                text = "",
                                                fontStyle = activeFontStyle,
                                                fontSize = activeFontSize,
                                                bold = activeBold,
                                                italic = activeItalic,
                                                underline = activeUnderline,
                                                strikethrough = activeStrikethrough,
                                                align = activeAlign,
                                                pageIndex = pagerState.currentPage
                                            )
                                            activeTypingBlockId = newBlock.id
                                            mutate { n -> n.copy(blocks = n.blocks + newBlock) }
                                        },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = Color.White,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_add_text_button"
                                    )
                                    // Gallery Photo Picker
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Add photos from gallery",
                                        onClick = {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = Color.White,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 18.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_gallery_button"
                                    )
                                    // Live CameraX Photo Capture
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.CameraAlt,
                                        contentDescription = "Take live photo",
                                        onClick = {
                                            haptics.tap()
                                            showLiveCamera = true
                                        },
                                        containerColor = SolarYellow,
                                        iconColor = Color(0xFF141414),
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_live_camera_button"
                                    )
                                    // Brush / Scribble Mode
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.Brush,
                                        contentDescription = "Open drawing tools",
                                        onClick = { bottomMode = EditorBottomMode.DRAW },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = Color.White,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.ROTATE,
                                        testTag = "editor_draw_toggle"
                                    )
                                    // To-do / Checklist
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.FormatListBulleted,
                                        contentDescription = "Add checklist item",
                                        onClick = { showAddTaskDialog = true },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = Color.White,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_checklist_button"
                                    )
                                    // Separate Stickers Menu button (Emoji stickers + AI die-cut sticker creator)
                                    CircleIconActionButton(
                                        icon = Icons.Rounded.EmojiEmotions,
                                        contentDescription = "Open Stickers menu",
                                        onClick = {
                                            haptics.tap()
                                            showStickersSheet = true
                                        },
                                        containerColor = Color(0xFF26262C),
                                        iconColor = SolarYellow,
                                        borderColor = Color.Transparent,
                                        visualSize = 40.dp,
                                        iconSize = 19.dp,
                                        iconAnimStyle = IconAnimStyle.BOUNCE,
                                        testTag = "editor_stickers_button"
                                    )
                                    // Neko mini cat AI editor button
                                    NekoCatButton(
                                        onClick = {
                                            haptics.tap()
                                            val fallbackBlock = draft.blocks.firstOrNull { it.id == (focusedHighlightBlockId ?: activeTypingBlockId) }
                                                ?: draft.blocks.lastOrNull { it.text.isNotBlank() }
                                            nekoTargetBlockId = fallbackBlock?.id
                                            nekoInitialText = fallbackBlock?.text ?: draft.title
                                            showNekoSheet = true
                                        }
                                    )
                                }

                                Spacer(Modifier.width(6.dp))

                                // Aa Formatting toggle pill
                                IosPillButton(
                                    text = "Aa",
                                    onClick = { bottomMode = EditorBottomMode.FORMAT },
                                    containerColor = Color(0xFF26262C),
                                    contentColor = Color.White,
                                    testTag = "editor_format_toggle"
                                )
                            }
                        }

                        EditorBottomMode.DRAW -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                PencilKitFloatingDock(
                                    selectedTip = brushTip,
                                    brushColor = brushColor,
                                    canUndo = draft.strokes.isNotEmpty(),
                                    canRedo = redoStrokes.isNotEmpty(),
                                    showRuler = showRuler,
                                    showBrushPanel = showSizeSlider,
                                    showShapePicker = showShapePicker,
                                    brushSizePx = brushSizePx,
                                    brushOpacity = if (brushTip == "eraser") eraserIntensity else brushOpacity,
                                    onSizeChange = { brushSizePx = it },
                                    onOpacityChange = { v ->
                                        if (brushTip == "eraser") eraserIntensity = v else brushOpacity = v
                                    },
                                    onClearPageStrokes = {
                                        haptics.snapDelete()
                                        mutate { n ->
                                            n.copy(strokes = n.strokes.filterNot { !n.slidePagesEnabled || it.pageIndex == pagerState.currentPage })
                                        }
                                    },
                                    onSelectTip = { tip ->
                                        haptics.tick()
                                        scope.launch { UiSoundPlayer.playBrushSelect() }
                                        brushTip = tip
                                        brushOpacity = when (tip) {
                                            "highlighter" -> 0.36f
                                            "pencil" -> 0.72f
                                            "color_pencil" -> 0.80f
                                            "crayon" -> 0.78f
                                            "spray" -> 0.62f
                                            "stamp_snow" -> 0.90f
                                            else -> 0.96f
                                        }
                                        if (tip == "stamp_snow") {
                                            brushColor = Color(0xFF38BDF8)
                                        }
                                    },
                                    onToggleRuler = {
                                        haptics.tick()
                                        showRuler = !showRuler
                                    },
                                    onSelectColor = { c ->
                                        haptics.tick()
                                        brushColor = c
                                    },
                                    onOpenColorWheel = { showBrushColorWheel = true },
                                    onUndo = {
                                        if (draft.strokes.isNotEmpty()) {
                                            val removed = draft.strokes.last()
                                            redoStrokes.add(removed)
                                            mutate { it.copy(strokes = it.strokes.dropLast(1)) }
                                            haptics.tap()
                                        }
                                    },
                                    onRedo = {
                                        if (redoStrokes.isNotEmpty()) {
                                            val restored = redoStrokes.removeAt(redoStrokes.lastIndex)
                                            mutate { it.copy(strokes = it.strokes + restored) }
                                            haptics.tap()
                                        }
                                    },
                                    onToggleBrushPanel = {
                                        haptics.tick()
                                        showSizeSlider = !showSizeSlider
                                    },
                                    onToggleShapePicker = {
                                        haptics.tick()
                                        showShapePicker = !showShapePicker
                                    },
                                    onDone = {
                                        showSizeSlider = false
                                        showShapePicker = false
                                        showRuler = false
                                        bottomMode = EditorBottomMode.TOOLS
                                    },
                                    isDark = useEasloTestMode
                                )
                            }
                        }

                        EditorBottomMode.INSERT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val insertItems = listOf(
                                        Triple("Heading", Icons.Rounded.Title) {
                                            mutate { it.copy(blocks = it.blocks + NoteBlock(type = "heading", text = "New Heading", bold = true, fontSize = 20, pageIndex = pagerState.currentPage)) }
                                        },
                                        Triple("Text", Icons.AutoMirrored.Rounded.AlignHorizontalLeft) {
                                            mutate { it.copy(blocks = it.blocks + NoteBlock(type = "paragraph", text = "", fontStyle = activeFontStyle, fontSize = activeFontSize, pageIndex = pagerState.currentPage)) }
                                        },
                                        Triple("Checklist", Icons.Rounded.Checklist) { showAddTaskDialog = true },
                                        Triple("Divider", Icons.Rounded.HorizontalRule) {
                                            mutate { it.copy(blocks = it.blocks + NoteBlock(type = "divider", pageIndex = pagerState.currentPage)) }
                                        },
                                        Triple("Voice", Icons.Rounded.Mic) { onOpenVoiceSheet() },
                                        Triple("Reminder", Icons.Rounded.Alarm) {
                                            mutate { it.copy(blocks = it.blocks + NoteBlock(type = "reminder", reminderLabel = "Follow up tomorrow", reminderEpochMs = System.currentTimeMillis() + 86_400_000L, pageIndex = pagerState.currentPage)) }
                                        },
                                        Triple("Timer", Icons.Rounded.Timer) {
                                            mutate { it.copy(blocks = it.blocks + NoteBlock(type = "timer", timerDurationSec = 300L, pageIndex = pagerState.currentPage)) }
                                        },
                                        Triple("Sticky", Icons.Rounded.StickyNote2) {
                                            scope.launch { UiSoundPlayer.playStickyPop() }
                                            mutate {
                                                it.copy(
                                                    blocks = it.blocks + NoteBlock(
                                                        type = "sticky",
                                                        text = "",
                                                        stickyColorHex = "#FFF3A1",
                                                        stickyRotation = if (it.blocks.size % 2 == 0) -1.5 else 1.5,
                                                        pageIndex = pagerState.currentPage
                                                    )
                                                )
                                            }
                                        },
                                        Triple("AI Build", Icons.Rounded.AutoAwesome) { onOpenAiBuilder() },
                                        Triple("AI Summary", Icons.Rounded.AutoAwesome) { onSummarizeWithAi(draft) },
                                        Triple("Translate", Icons.Rounded.Translate) {
                                            val combined = buildString {
                                                if (draft.title.isNotBlank()) appendLine(draft.title)
                                                draft.blocks.filter { it.text.isNotBlank() }.forEach { appendLine(it.text) }
                                            }.trim()
                                            onOpenTranslator(combined, null)
                                        }
                                    )
                                    insertItems.forEach { (label, icon, action) ->
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF26262C),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    haptics.tap()
                                                    action()
                                                    bottomMode = EditorBottomMode.TOOLS
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(16.dp))
                                                Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                    }
                                }
                                AnimatedIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Close insert bar",
                                    tint = Color.White,
                                    animStyle = IconAnimStyle.ROTATE,
                                    onClick = {
                                        haptics.tap()
                                        bottomMode = EditorBottomMode.TOOLS
                                    },
                                    modifier = Modifier.testTag("editor_insert_close")
                                )
                            }
                        }

                        EditorBottomMode.FORMAT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // All 12 bundled custom font options
                                    ALL_BENTOKI_FONTS.forEach { fontOpt ->
                                        val key = fontOpt.key
                                        val selected = activeFontStyle.equals(key, ignoreCase = true) ||
                                            (activeFontStyle == "sans" && key == "jakarta")
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) SolarYellow else Color(0xFF26262C))
                                                .clickable {
                                                    haptics.tick()
                                                    // Font chips in bottom Aa bar apply strictly to UPCOMING text!
                                                    // Use the select-blur toolbar to change the font of existing sentences.
                                                    activeFontStyle = key
                                                }
                                                .padding(horizontal = 13.dp, vertical = 8.dp)
                                                .testTag("editor_font_$key")
                                        ) {
                                            Text(
                                                text = fontOpt.label,
                                                color = if (selected) Color(0xFF141416) else Color.White,
                                                fontFamily = fontOpt.family,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            )
                                        }
                                    }

                                    // Size pill button -> pops up horizontal scrollbar/slider and hides when done
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (showFontSizePopup) SolarYellow else Color(0xFF26262C))
                                            .clickable {
                                                haptics.tap()
                                                sizeSliderDraft = activeFontSize.toFloat()
                                                showFontSizePopup = !showFontSizePopup
                                            }
                                            .padding(horizontal = 13.dp, vertical = 8.dp)
                                            .testTag("editor_font_size_toggle")
                                    ) {
                                        Text(
                                            text = "${activeFontSize}pt",
                                            color = if (showFontSizePopup) Color(0xFF141416) else SolarYellow,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }

                                    AnimatedIconButton(
                                        icon = Icons.Rounded.FormatBold,
                                        contentDescription = "Bold",
                                        tint = if (activeBold) SolarYellow else Color.White,
                                        animStyle = IconAnimStyle.BOUNCE,
                                        onClick = {
                                            haptics.tick()
                                            activeBold = !activeBold
                                            val targetId = focusedHighlightBlockId ?: activeTypingBlockId
                                            if (targetId != null) {
                                                mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(bold = !it.bold) else it }) }
                                            }
                                        }
                                    )
                                    AnimatedIconButton(
                                        icon = Icons.Rounded.FormatItalic,
                                        contentDescription = "Italic",
                                        tint = if (activeItalic) SolarYellow else Color.White,
                                        animStyle = IconAnimStyle.BOUNCE,
                                        onClick = {
                                            haptics.tick()
                                            activeItalic = !activeItalic
                                            val targetId = focusedHighlightBlockId ?: activeTypingBlockId
                                            if (targetId != null) {
                                                mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(italic = !it.italic) else it }) }
                                            }
                                        }
                                    )
                                    AnimatedIconButton(
                                        icon = Icons.Rounded.FormatUnderlined,
                                        contentDescription = "Underline",
                                        tint = if (activeUnderline) SolarYellow else Color.White,
                                        animStyle = IconAnimStyle.BOUNCE,
                                        onClick = {
                                            haptics.tick()
                                            activeUnderline = !activeUnderline
                                            val targetId = focusedHighlightBlockId ?: activeTypingBlockId
                                            if (targetId != null) {
                                                mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(underline = !it.underline) else it }) }
                                            }
                                        }
                                    )
                                    AnimatedIconButton(
                                        icon = Icons.Rounded.FormatStrikethrough,
                                        contentDescription = "Strikethrough",
                                        tint = if (activeStrikethrough) SolarYellow else Color.White,
                                        animStyle = IconAnimStyle.BOUNCE,
                                        onClick = {
                                            haptics.tick()
                                            activeStrikethrough = !activeStrikethrough
                                            val targetId = focusedHighlightBlockId ?: activeTypingBlockId
                                            if (targetId != null) {
                                                mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(strikethrough = !it.strikethrough) else it }) }
                                            }
                                        }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(pageColor)
                                            .border(2.dp, SolarYellow, CircleShape)
                                            .clickable {
                                                haptics.tap()
                                                showPageColorWheel = true
                                            }
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF26262C))
                                            .clickable {
                                                haptics.tick()
                                                activeAlign = when (activeAlign) {
                                                    "left" -> "center"
                                                    "center" -> "justify"
                                                    else -> "left"
                                                }
                                                val targetId = focusedHighlightBlockId
                                                if (targetId != null) {
                                                    mutate { n -> n.copy(blocks = n.blocks.map { if (it.id == targetId) it.copy(align = activeAlign) else it }) }
                                                }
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
                                }
                                IosPillButton(
                                    text = "Done",
                                    onClick = {
                                        showFontSizePopup = false
                                        bottomMode = EditorBottomMode.TOOLS
                                    },
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF141416),
                                    testTag = "editor_format_done"
                                )
                            }
                        }
                    }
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

    val activeCropRef = cropTargetRef
    if (activeCropRef != null) {
        ImageCropDialog(
            sourceRef = activeCropRef,
            onCropped = { newPath ->
                val old = activeCropRef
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
            onCroppedWithMeta = { newPath, scale, rotDeg, tiltX, tiltY, opacity, edgePx, peeled, isSticker ->
                val old = activeCropRef
                cropTargetRef = null
                var promotedStickerId: String? = null
                mutate { n ->
                    val existingStickersCount = n.blocks.count { it.isSticker || it.type == "sticker" }
                    n.copy(
                        coverImageRef = if (n.coverImageRef == old) newPath else n.coverImageRef,
                        blocks = n.blocks.map { b ->
                            if (old in b.imageRefs) {
                                if (isSticker) promotedStickerId = b.id
                                val shouldInitPos = isSticker && b.posX == 0.0 && b.posY == 0.0
                                b.copy(
                                    type = if (isSticker) "sticker" else b.type,
                                    imageRefs = b.imageRefs.map { if (it == old) newPath else it },
                                    imageScale = scale.toDouble(),
                                    imageRotationDeg = rotDeg.toDouble(),
                                    imageTiltX = tiltX.toDouble(),
                                    imageTiltY = tiltY.toDouble(),
                                    stickerOpacity = opacity.toDouble(),
                                    stickerEdgePx = if (isSticker && edgePx < 1f) 5.0 else edgePx.toDouble(),
                                    stickerPeeled = peeled,
                                    isSticker = isSticker,
                                    posX = if (shouldInitPos) (90 + (existingStickersCount % 3) * 44).toDouble() else b.posX,
                                    posY = if (shouldInitPos) (160 + (existingStickersCount % 4) * 52).toDouble() else b.posY
                                )
                            } else b
                        }
                    )
                }
                if (promotedStickerId != null) {
                    newlyAddedStickerId = promotedStickerId
                }
            },
            onDismiss = { cropTargetRef = null }
        )
    }

    if (showStickersSheet) {
        StickersMenuSheet(
            onSelectEmojiSticker = { emoji, edgePx, opacity, peeled ->
                haptics.tap()
                val existingCount = draft.blocks.count { it.isSticker || it.type == "sticker" }
                val newSticker = NoteBlock(
                    type = "sticker",
                    text = "",
                    isSticker = true,
                    stickerEmoji = emoji,
                    stickerEdgePx = edgePx.toDouble(),
                    stickerOpacity = opacity.toDouble(),
                    stickerPeeled = peeled,
                    stickyColorHex = "#00FFFFFF",
                    imageScale = 1.0,
                    imageRotationDeg = (-10..10).random().toDouble(),
                    stickyRotation = (-10..10).random().toDouble(),
                    posX = (85 + (existingCount % 3) * 54).toDouble(),
                    posY = (145 + (existingCount % 4) * 58).toDouble(),
                    pageIndex = pagerState.currentPage
                )
                newlyAddedStickerId = newSticker.id
                mutate { n ->
                    n.copy(blocks = n.blocks + newSticker)
                }
            },
            onCreateCutoutSticker = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDismiss = { showStickersSheet = false }
        )
    }

    if (showNekoSheet) {
        NekoAiEditSheet(
            initialSelectedText = nekoInitialText,
            aiRepository = aiRepository,
            onApplyReplacement = { replacement ->
                val targetId = nekoTargetBlockId
                if (targetId == "__title__") {
                    mutate { it.copy(title = replacement.take(200)) }
                } else if (targetId != null) {
                    mutate { n ->
                        n.copy(blocks = n.blocks.map {
                            if (it.id == targetId) it.copy(text = replacement, fontSpans = emptyList()) else it
                        })
                    }
                } else {
                    mutate { n -> n.copy(blocks = n.blocks + NoteBlock(type = "paragraph", text = replacement, pageIndex = pagerState.currentPage)) }
                }
            },
            onInsertBelow = { text ->
                mutate { n ->
                    n.copy(blocks = n.blocks + NoteBlock(type = "paragraph", text = text, pageIndex = pagerState.currentPage))
                }
            },
            onDismiss = { showNekoSheet = false }
        )
    }

    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            shape = RoundedCornerShape(30.dp),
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

    if (showPaperStyleDialog) {
        AlertDialog(
            onDismissRequest = { showPaperStyleDialog = false },
            shape = RoundedCornerShape(30.dp),
            title = { Text("Paper Style") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("default", "Standard Canvas", "Full edge-to-edge plain background"),
                        Triple("a4_unruled", "A4 Unruled Sheet", "Framed A4 blank paper for clean notes & sketching"),
                        Triple("a4_ruled", "A4 Ruled Sheet", "Scroll-synced ruled lines matching text height"),
                        Triple("dotted_32", "Dotted 32dp", "Balanced wide dot grid for journaling"),
                        Triple("dotted_64", "Dotted 64dp", "Spacious large dot matrix canvas"),
                        Triple("graph_small", "Small Graph", "Fine engineering grid paper"),
                        Triple("graph_big", "Big Graph", "Large square grid for layouts & math")
                    ).forEach { (key, title, desc) ->
                        val selected = draft.paperStyle == key
                        Surface(
                            onClick = {
                                haptics.tick()
                                mutate { it.copy(paperStyle = key) }
                                showPaperStyleDialog = false
                            },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) SolarYellow.copy(alpha = 0.22f) else Color.Transparent,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) SolarYellow else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("paper_style_$key")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPaperStyleDialog = false }) { Text("Close") }
            }
        )
    }

    if (aiSummaryResult != null) {
        AlertDialog(
            onDismissRequest = onClearAiSummary,
            shape = RoundedCornerShape(30.dp),
            title = { Text("Gemini Summary") },
            text = { Text(aiSummaryResult) },
            confirmButton = {
                TextButton(onClick = onClearAiSummary) { Text("Done") }
            }
        )
    }

    if (showLiveCamera) {
        LiveCameraDialog(
            onPhotoCaptured = { savedPath ->
                showLiveCamera = false
                mutate { n ->
                    n.copy(
                        coverImageRef = n.coverImageRef ?: savedPath,
                        blocks = n.blocks + NoteBlock(
                            type = "image",
                            imageRefs = listOf(savedPath),
                            pageIndex = pagerState.currentPage
                        )
                    )
                }
                haptics.success()
            },
            onDismiss = { showLiveCamera = false }
        )
    }

    // Animated Save Confirmation Overlay
    if (showSaveSuccessAnim) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showSaveSuccessAnim = false }
        ) {
            SaveConfirmationBadge()
        }
    }
}

@Composable
private fun SaveConfirmationBadge() {
    val scale = remember { Animatable(0.5f) }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = 0.52f,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
            )
        )
    }
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color(0xF0141418),
        border = BorderStroke(1.5.dp, Color(0xFF22C55E)),
        shadowElevation = 18.dp,
        modifier = Modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 36.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Saved",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Note Saved!",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}
