package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiRepository
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Custom vector-drawn Neko cat logo mark (sharp on all Android builds, no emoji dependency).
 */
@Composable
fun NekoLogoMark(
    size: Dp = 22.dp,
    furColor: Color = WarmCream,
    accentColor: Color = SolarYellow,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Cat head silhouette with pointed ears
        val headPath = Path().apply {
            moveTo(w * 0.16f, h * 0.44f)
            lineTo(w * 0.12f, h * 0.10f)
            lineTo(w * 0.36f, h * 0.28f)
            quadraticTo(w * 0.50f, h * 0.23f, w * 0.64f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.44f)
            cubicTo(w * 0.90f, h * 0.66f, w * 0.78f, h * 0.88f, w * 0.50f, h * 0.89f)
            cubicTo(w * 0.22f, h * 0.88f, w * 0.10f, h * 0.66f, w * 0.16f, h * 0.44f)
            close()
        }
        drawPath(path = headPath, color = furColor)

        // Inner ears
        val leftEar = Path().apply {
            moveTo(w * 0.19f, h * 0.36f)
            lineTo(w * 0.17f, h * 0.19f)
            lineTo(w * 0.30f, h * 0.30f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(w * 0.81f, h * 0.36f)
            lineTo(w * 0.83f, h * 0.19f)
            lineTo(w * 0.70f, h * 0.30f)
            close()
        }
        val innerEarColor = Color(0xFFF28B82)
        drawPath(path = leftEar, color = innerEarColor)
        drawPath(path = rightEar, color = innerEarColor)

        // Eyes
        val eyeColor = Color(0xFF18181F)
        drawCircle(color = eyeColor, radius = w * 0.068f, center = Offset(w * 0.35f, h * 0.53f))
        drawCircle(color = eyeColor, radius = w * 0.068f, center = Offset(w * 0.65f, h * 0.53f))
        // Eye highlights
        drawCircle(color = Color.White, radius = w * 0.024f, center = Offset(w * 0.33f, h * 0.505f))
        drawCircle(color = Color.White, radius = w * 0.024f, center = Offset(w * 0.63f, h * 0.505f))

        // Tiny triangle nose
        val nose = Path().apply {
            moveTo(w * 0.455f, h * 0.63f)
            lineTo(w * 0.545f, h * 0.63f)
            lineTo(w * 0.50f, h * 0.685f)
            close()
        }
        drawPath(path = nose, color = innerEarColor)

        // Cute mouth curve
        val mouthStroke = Stroke(width = (w * 0.036f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val mouth = Path().apply {
            moveTo(w * 0.40f, h * 0.72f)
            quadraticTo(w * 0.45f, h * 0.78f, w * 0.50f, h * 0.70f)
            quadraticTo(w * 0.55f, h * 0.78f, w * 0.60f, h * 0.72f)
        }
        drawPath(path = mouth, color = eyeColor, style = mouthStroke)

        // Whiskers
        val whiskerW = (w * 0.028f).coerceAtLeast(1f)
        drawLine(eyeColor.copy(alpha = 0.65f), Offset(w * 0.06f, h * 0.58f), Offset(w * 0.22f, h * 0.61f), strokeWidth = whiskerW, cap = StrokeCap.Round)
        drawLine(eyeColor.copy(alpha = 0.65f), Offset(w * 0.07f, h * 0.69f), Offset(w * 0.23f, h * 0.67f), strokeWidth = whiskerW, cap = StrokeCap.Round)
        drawLine(eyeColor.copy(alpha = 0.65f), Offset(w * 0.94f, h * 0.58f), Offset(w * 0.78f, h * 0.61f), strokeWidth = whiskerW, cap = StrokeCap.Round)
        drawLine(eyeColor.copy(alpha = 0.65f), Offset(w * 0.93f, h * 0.69f), Offset(w * 0.77f, h * 0.67f), strokeWidth = whiskerW, cap = StrokeCap.Round)

        // Mini AI sparkle dot on top right
        drawCircle(color = accentColor, radius = w * 0.052f, center = Offset(w * 0.91f, h * 0.16f))
    }
}

/**
 * Compact floating mini cat button ("Neko") placed inside notes so users
 * can tap to polish, rewrite, summarize, or translate a selected section with AI.
 */
@Composable
fun NekoCatButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    val inf = rememberInfiniteTransition(label = "neko_bob")
    val bob by inf.animateFloat(
        initialValue = 0f,
        targetValue = -2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    Surface(
        shape = CircleShape,
        color = Color(0xFF1F1F28),
        border = BorderStroke(1.2.dp, SolarYellow.copy(alpha = 0.72f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("neko_ai_button")
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (label != null) 12.dp else 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NekoLogoMark(
                size = 22.dp,
                modifier = Modifier.graphicsLayer { translationY = bob }
            )
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = WarmCream
                )
            }
        }
    }
}

private val NEKO_QUICK_ACTIONS = listOf(
    "Rewrite" to "Rewrite this clearly, concisely, and naturally while keeping the meaning.",
    "Fix Grammar" to "Fix spelling, punctuation, and grammar while keeping the exact tone and style.",
    "Summarize" to "Summarize this text into a tight, easy-to-read takeaway.",
    "Expand" to "Expand this idea with helpful detail and clearer structure.",
    "Bullet List" to "Convert this into concise, clean bullet points.",
    "Friendly Tone" to "Rewrite in a warm, friendly, conversational tone.",
    "Formal Tone" to "Rewrite in a crisp, professional tone.",
    "Translate → EN" to "Translate this text accurately into natural English."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NekoAiEditSheet(
    initialSelectedText: String,
    aiRepository: AiRepository,
    onApplyReplacement: (String) -> Unit,
    onInsertBelow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var sourceText by remember(initialSelectedText) { mutableStateOf(initialSelectedText) }
    var customPrompt by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    fun runNeko(instruction: String) {
        if (sourceText.isBlank()) {
            errorMsg = "Paste or select some text for Neko to edit."
            return
        }
        activeJob?.cancel()
        running = true
        errorMsg = null
        resultText = ""
        activeJob = scope.launch {
            val res = aiRepository.editSelectionWithNeko(
                selectedText = sourceText,
                instruction = instruction,
                onPartial = { partial -> resultText = partial }
            )
            running = false
            res.onSuccess { finalOut -> resultText = finalOut }
                .onFailure { err ->
                    errorMsg = err.message ?: "Neko couldn't edit this right now."
                }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            activeJob?.cancel()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = Color(0xFF15151C),
        contentColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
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
                    Surface(
                        shape = CircleShape,
                        color = SolarYellow.copy(alpha = 0.2f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            NekoLogoMark(size = 26.dp)
                        }
                    }
                    Column {
                        Text(
                            "Neko • AI Section Editor",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmCream
                        )
                        Text(
                            "Edit, polish, or rewrite just the selected text",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9E9EAC)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        activeJob?.cancel()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("neko_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Neko", tint = Color(0xFFB4B4C2))
                }
            }

            OutlinedTextField(
                value = sourceText,
                onValueChange = { sourceText = it },
                label = { Text("Selected text") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("neko_source_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WarmCream,
                    unfocusedTextColor = WarmCream,
                    focusedBorderColor = SolarYellow,
                    unfocusedBorderColor = Color(0x33FFFFFF)
                )
            )

            // One-tap quick cat actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NEKO_QUICK_ACTIONS.forEach { (title, prompt) ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF23232E),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { runNeko(prompt) }
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = WarmCream,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    placeholder = { Text("Ask Neko (e.g. 'make this poetic')") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("neko_custom_prompt"),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = WarmCream,
                        unfocusedTextColor = WarmCream,
                        focusedBorderColor = SolarYellow,
                        unfocusedBorderColor = Color(0x33FFFFFF)
                    )
                )
                Button(
                    onClick = {
                        if (running) {
                            activeJob?.cancel()
                            running = false
                        } else {
                            runNeko(customPrompt.ifBlank { "Improve clarity and flow of this text." })
                        }
                    },
                    modifier = Modifier.height(52.dp).testTag("neko_run_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (running) Color(0xFFE05A47) else SolarYellow,
                        contentColor = Color(0xFF141416)
                    )
                ) {
                    if (running) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop Neko", modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Run Neko", modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (running && resultText.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(
                        color = SolarYellow,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Neko is thinking…", color = Color(0xFFC5C5D2), style = MaterialTheme.typography.bodySmall)
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF3A1F1F),
                    border = BorderStroke(1.dp, Color(0xFFE05A47).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFC1BA),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (resultText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF1D2220),
                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Neko's Suggestion",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SageGreen
                        )
                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmCream
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onInsertBelow(resultText)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmCream)
                    ) {
                        Text("Insert Below", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            onApplyReplacement(resultText)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("neko_apply_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416))
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Replace", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
