package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.ai.NotesChatMessage
import com.example.ai.NotesChatThread
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ChatStarterItem(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val icon: ImageVector,
    val accent: Color
)

private val STARTER_CARDS = listOf(
    ChatStarterItem(
        title = "Summarize",
        subtitle = "Key takeaways from recent notes",
        prompt = "Summarize my recent notes",
        icon = Icons.Rounded.Summarize,
        accent = SolarYellow
    ),
    ChatStarterItem(
        title = "To-do Radar",
        subtitle = "Find open tasks & checklists",
        prompt = "What's on my to-do lists?",
        icon = Icons.Rounded.Checklist,
        accent = CoralTerracotta
    ),
    ChatStarterItem(
        title = "Highlights",
        subtitle = "Pull starred & important ideas",
        prompt = "List my important notes",
        icon = Icons.Rounded.Star,
        accent = SageGreen
    ),
    ChatStarterItem(
        title = "Shared Notes",
        subtitle = "Latest updates from friends",
        prompt = "Any shared notes updates?",
        icon = Icons.Rounded.Group,
        accent = SkyBlue
    )
)

@Composable
fun NotesAiChatSheet(
    noteCount: Int,
    messages: List<NotesChatMessage>,
    isBusy: Boolean,
    isDark: Boolean,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit,
    threads: List<NotesChatThread> = emptyList(),
    activeThreadId: String? = null,
    onSelectThread: (String) -> Unit = {},
    onDeleteThread: (String) -> Unit = {},
    onStopAi: () -> Unit = {},
    onBuildNoteFromPrompt: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHaptics.current
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    val bg = if (isDark) Color(0xFF070709) else Color(0xFFFAF8F3)
    val surfaceCard = if (isDark) Color(0xFF141419) else Color(0xFFFFFFFF)
    val composerBg = if (isDark) Color(0xFF18181E) else Color(0xFFFFFFFF)
    val onBg = if (isDark) Color.White else Color(0xFF141416)
    val muted = if (isDark) Color(0xFF9898A6) else Color(0xFF6B6559)
    val borderCol = if (isDark) Color(0xFF26262F) else Color(0x1E000000)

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

    BackHandler {
        haptics.tap()
        if (showHistory) showHistory = false else onDismiss()
    }

    LaunchedEffect(copiedMessageId) {
        if (copiedMessageId != null) {
            delay(1_400L)
            copiedMessageId = null
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun submit(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty() || isBusy) return
        haptics.tap()
        onSendMessage(clean)
        input = ""
    }

    val orbAnim = rememberInfiniteTransition(label = "ai_orb")
    val orbPulse by orbAnim.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val dotPhase by orbAnim.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(960, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typing_dots"
    )

    val canSend = input.isNotBlank() && !isBusy
    val sendScale by animateFloatAsState(
        targetValue = if (canSend) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "send_btn_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        // Subtle atmospheric AI glow at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SolarYellow.copy(alpha = if (isDark) 0.08f else 0.14f),
                            SkyBlue.copy(alpha = if (isDark) 0.04f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Full-screen AI App Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to notes",
                    onClick = onDismiss,
                    containerColor = surfaceCard,
                    iconColor = onBg,
                    borderColor = borderCol,
                    visualSize = 42.dp,
                    iconSize = 20.dp,
                    useGlass = false,
                    iconAnimStyle = IconAnimStyle.BOUNCE,
                    testTag = "notes_chat_close"
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(SolarYellow, CoralTerracotta))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF141416),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = "Bentoki AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = onBg
                        )
                    }
                    Text(
                        text = if (noteCount == 1) "1 note connected" else "$noteCount notes connected",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconActionButton(
                        icon = Icons.Rounded.History,
                        contentDescription = "Chat history",
                        onClick = {
                            haptics.tap()
                            showHistory = !showHistory
                        },
                        containerColor = if (showHistory) SolarYellow else surfaceCard,
                        iconColor = if (showHistory) Color(0xFF141416) else onBg,
                        borderColor = borderCol,
                        visualSize = 40.dp,
                        iconSize = 20.dp,
                        useGlass = false,
                        iconAnimStyle = IconAnimStyle.BOUNCE,
                        testTag = "notes_chat_history"
                    )
                    CircleIconActionButton(
                        icon = Icons.Rounded.EditNote,
                        contentDescription = "New chat",
                        onClick = {
                            haptics.tap()
                            showHistory = false
                            onClearChat()
                        },
                        containerColor = surfaceCard,
                        iconColor = if (messages.isNotEmpty()) onBg else muted,
                        borderColor = borderCol,
                        visualSize = 40.dp,
                        iconSize = 20.dp,
                        useGlass = false,
                        iconAnimStyle = IconAnimStyle.PULSE,
                        testTag = "notes_chat_clear"
                    )
                }
            }

            // Center Chat Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                if (messages.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Glowing AI Orb
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = orbPulse
                                    scaleY = orbPulse
                                }
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(SolarYellow, CoralTerracotta.copy(alpha = 0.72f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Bentoki AI",
                                tint = Color(0xFF141416),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "How can I help\nwith your notes?",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 28.sp,
                                lineHeight = 34.sp
                            ),
                            color = onBg,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ask anything across your notes, checklists, shared spaces, and voice memos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(28.dp))

                        // 2×2 Flagship AI Starter Cards
                        STARTER_CARDS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { card ->
                                    Surface(
                                        onClick = { submit(card.prompt) },
                                        shape = RoundedCornerShape(22.dp),
                                        color = surfaceCard,
                                        border = BorderStroke(1.dp, borderCol),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(card.accent.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = card.icon,
                                                    contentDescription = null,
                                                    tint = card.accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = card.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = onBg
                                                )
                                                Text(
                                                    text = card.subtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = muted,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            if (msg.isUser) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 22.dp,
                                            topEnd = 22.dp,
                                            bottomStart = 22.dp,
                                            bottomEnd = 6.dp
                                        ),
                                        color = if (isDark) Color(0xFF23232C) else Color(0xFF141416),
                                        modifier = Modifier.widthIn(max = 310.dp)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (msg.isError) CoralTerracotta.copy(alpha = 0.22f)
                                                else SolarYellow.copy(alpha = 0.20f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (msg.isError) CoralTerracotta else SolarYellow,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 6.dp,
                                                topEnd = 22.dp,
                                                bottomStart = 22.dp,
                                                bottomEnd = 22.dp
                                            ),
                                            color = if (msg.isError) CoralTerracotta.copy(alpha = 0.14f) else surfaceCard,
                                            border = BorderStroke(
                                                1.dp,
                                                if (msg.isError) CoralTerracotta.copy(alpha = 0.4f) else borderCol
                                            )
                                        ) {
                                            if (msg.text.isEmpty() && isBusy) {
                                                // Animated 3-dot AI typing indicator
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    repeat(3) { idx ->
                                                        val dist = kotlin.math.abs(dotPhase - idx)
                                                        val activeAlpha = (1f - dist.coerceAtMost(1f)) * 0.72f + 0.28f
                                                        val lift = (1f - dist.coerceAtMost(1f)) * -4f
                                                        Box(
                                                            modifier = Modifier
                                                                .graphicsLayer { translationY = lift }
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(SolarYellow.copy(alpha = activeAlpha))
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                                                    color = if (msg.isError) CoralTerracotta else onBg,
                                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                                )
                                            }
                                        }
                                        if (msg.text.isNotEmpty() && !msg.isError) {
                                            val isCopied = copiedMessageId == msg.id
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            haptics.tick()
                                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                            cm?.setPrimaryClip(ClipData.newPlainText("Bentoki AI", msg.text))
                                                            copiedMessageId = msg.id
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                        contentDescription = "Copy response",
                                                        tint = if (isCopied) SageGreen else muted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (isCopied) "Copied" else "Copy",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isCopied) SageGreen else muted
                                                    )
                                                }
                                                if (onBuildNoteFromPrompt != null) {
                                                    Row(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(CircleShape)
                                                            .clickable {
                                                                haptics.success()
                                                                onBuildNoteFromPrompt(msg.text.take(900))
                                                                onDismiss()
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.NoteAdd,
                                                            contentDescription = "Create note from response",
                                                            tint = SolarYellow,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "Make Note",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = if (isDark) SolarYellow else Color(0xFF9A6A00)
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
                }
            }

            // Follow-up Suggestion Chips while chatting
            AnimatedVisibility(
                visible = messages.isNotEmpty() && !isBusy,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .align(Alignment.CenterHorizontally)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    STARTER_CARDS.forEach { card ->
                        Surface(
                            onClick = { submit(card.prompt) },
                            shape = CircleShape,
                            color = surfaceCard,
                            border = BorderStroke(1.dp, borderCol)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(card.icon, contentDescription = null, tint = card.accent, modifier = Modifier.size(14.dp))
                                Text(card.title, style = MaterialTheme.typography.labelMedium, color = onBg)
                            }
                        }
                    }
                }
            }

            // Floating Full-Width Pill Composer Bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = composerBg,
                border = BorderStroke(1.dp, if (input.isNotBlank()) SolarYellow.copy(alpha = 0.55f) else borderCol),
                shadowElevation = if (isDark) 0.dp else 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { input = it },
                        maxLines = 4,
                        textStyle = TextStyle(
                            color = onBg,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        ),
                        cursorBrush = SolidColor(SolarYellow),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submit(input) }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "Message Bentoki AI…",
                                        color = muted,
                                        fontSize = 16.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("notes_chat_input")
                    )

                    if (onBuildNoteFromPrompt != null && input.isNotBlank() && !isBusy) {
                        Surface(
                            onClick = {
                                val prompt = input.trim()
                                haptics.success()
                                input = ""
                                onBuildNoteFromPrompt(prompt)
                                onDismiss()
                            },
                            shape = CircleShape,
                            color = SolarYellow.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("notes_chat_build_note")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.NoteAdd,
                                    contentDescription = "Auto-build note with tasks, reminders & stickies",
                                    tint = if (isDark) SolarYellow else Color(0xFF8A6000),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            if (isBusy) {
                                haptics.tap()
                                onStopAi()
                            } else {
                                submit(input)
                            }
                        },
                        enabled = canSend || isBusy,
                        shape = CircleShape,
                        color = when {
                            isBusy -> CoralTerracotta
                            canSend -> SolarYellow
                            isDark -> Color(0xFF282832)
                            else -> Color(0xFFEBE7DD)
                        },
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = if (isBusy) 1f else sendScale
                                scaleY = if (isBusy) 1f else sendScale
                            }
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("notes_chat_send")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            androidx.compose.animation.AnimatedContent(
                                targetState = isBusy,
                                transitionSpec = {
                                    (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut())
                                },
                                label = "send_busy_icon"
                            ) { busy ->
                                if (busy) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Stop AI response",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send question",
                                        tint = if (canSend) Color(0xFF141416) else muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slide-over Chat History Overlay
        AnimatedVisibility(
            visible = showHistory,
            enter = fadeIn() + slideInVertically { -it / 6 },
            exit = fadeOut() + slideOutVertically { -it / 6 }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable { showHistory = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                    color = if (isDark) Color(0xFF14141A) else Color(0xFFFAF8F3),
                    border = BorderStroke(1.dp, borderCol),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Chat History",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = onBg
                            )
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    onClearChat()
                                    showHistory = false
                                },
                                shape = CircleShape,
                                color = SolarYellow,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "+ New Chat",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF141416),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        if (threads.isEmpty()) {
                            Text(
                                text = "No previous chats yet. Ask Bentoki AI anything about your notes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        } else {
                            val dateFmt = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((threads.size * 72).coerceAtMost(360).dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(threads, key = { it.id }) { thread ->
                                    val isCurrent = thread.id == activeThreadId
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            onSelectThread(thread.id)
                                            showHistory = false
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (isCurrent) SolarYellow.copy(alpha = if (isDark) 0.16f else 0.25f) else surfaceCard,
                                        border = BorderStroke(1.dp, if (isCurrent) SolarYellow.copy(alpha = 0.65f) else borderCol),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = thread.title.ifBlank { "Untitled Chat" },
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = onBg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${thread.messages.size} msgs · ${dateFmt.format(Date(thread.updatedAtMs))}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = muted
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptics.tap()
                                                    onDeleteThread(thread.id)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete chat",
                                                    tint = muted,
                                                    modifier = Modifier.size(18.dp)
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
        }
    }
}
