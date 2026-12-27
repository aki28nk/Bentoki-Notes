package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.VoiceAiAnalysis
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import com.example.util.UiSoundPlayer
import com.example.util.VoiceAudioRecorder
import com.example.util.VoiceLanguages
import com.example.util.VoiceNotePlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

private const val EQ_BAR_COUNT = 52

private enum class VoiceCaptureMode { DICTATION, AUDIO_MEMO }

private fun speechErrorMessage(error: Int): String = when (error) {
    SpeechRecognizer.ERROR_AUDIO -> "Microphone busy — try again or switch to Audio Memo."
    SpeechRecognizer.ERROR_CLIENT -> "Voice client reset — tap mic again."
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
    SpeechRecognizer.ERROR_NETWORK -> "Network needed for this language — try System Mic or Audio Memo."
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timed out — tap mic to retry."
    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — speak clearly closer to the mic."
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy — wait a moment and tap mic."
    SpeechRecognizer.ERROR_SERVER -> "Speech server error — try System Mic."
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — tap mic and start speaking."
    12 -> "Language pack not installed — try English or System Mic."
    13 -> "Language unavailable offline — try online or switch language."
    else -> "Voice paused (code $error) — tap mic or System Mic."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    aiAnalysis: VoiceAiAnalysis?,
    isAiBusy: Boolean,
    onAnalyzeWithAi: (String, Boolean) -> Unit,
    onBuildNoteWithAi: (String) -> Unit = {},
    onSaveVoiceNote: (
        transcript: String,
        durationSec: Long,
        waveform: List<Double>,
        analysis: VoiceAiAnalysis?,
        audioPath: String,
        languageCode: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var captureMode by remember { mutableStateOf(VoiceCaptureMode.DICTATION) }
    var isRecording by remember { mutableStateOf(false) }
    var wantContinuousListen by remember { mutableStateOf(false) }
    var committedTranscript by remember { mutableStateOf("") }
    var livePartial by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Tap mic for live voice recognition") }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var liveRms by remember { mutableFloatStateOf(0.08f) }
    var phase by remember { mutableFloatStateOf(0f) }

    var selectedLanguage by remember { mutableStateOf(VoiceLanguages.byCode("auto")) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showOutputLangPopup by remember { mutableStateOf(false) }
    var recordedAudioPath by remember { mutableStateOf("") }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    val bars = remember { mutableStateListOf<Float>().apply { repeat(EQ_BAR_COUNT) { add(0.08f) } } }
    val peaks = remember { mutableStateListOf<Float>().apply { repeat(EQ_BAR_COUNT) { add(0.08f) } } }
    val savedHistory = remember { mutableStateListOf<Double>() }

    val audioRecorder = remember(context) { VoiceAudioRecorder(context) }
    val previewPlayer = remember(context) {
        VoiceNotePlayer(context) { isPreviewPlaying = false }
    }

    // Create recognizer lazily & safely so missing Google app doesn't break the sheet
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val combinedTranscript = remember(committedTranscript, livePartial) {
        when {
            livePartial.isBlank() -> committedTranscript
            committedTranscript.isBlank() -> livePartial
            else -> "$committedTranscript $livePartial"
        }
    }

    fun commitPartialIfAny() {
        if (livePartial.isNotBlank()) {
            committedTranscript = if (committedTranscript.isBlank()) livePartial else "$committedTranscript $livePartial"
            livePartial = ""
        }
    }

    fun destroyRecognizer() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    fun stopAllRecording(userRequested: Boolean = true) {
        if (userRequested) wantContinuousListen = false
        commitPartialIfAny()
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        if (userRequested) destroyRecognizer()
        if (audioRecorder.isRecording()) {
            val path = audioRecorder.stopRecording()
            if (!path.isNullOrBlank()) {
                recordedAudioPath = path
            }
        }
        isRecording = false
    }

    fun buildSpeechIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        if (selectedLanguage.code == "auto") {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, java.util.Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
        } else {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguage.code)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLanguage.code)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
        }
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
    }

    // System Voice Input fallback launcher (works on Google/Samsung/MIUI even if inline recognizer fails)
    val systemVoiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                committedTranscript = if (committedTranscript.isBlank()) spoken else "$committedTranscript $spoken"
                statusText = "Voice recognized (${selectedLanguage.name})"
                haptics.success()
            }
        }
    }

    fun launchSystemVoiceDialog() {
        stopAllRecording(true)
        try {
            val intent = buildSpeechIntent().apply {
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now (${selectedLanguage.name})")
            }
            systemVoiceLauncher.launch(intent)
        } catch (_: Exception) {
            statusText = "System Voice Input unavailable — switch to Audio Memo or type below."
        }
    }

    fun startSpeechRecognition() {
        previewPlayer.stop()
        isPreviewPlaying = false
        if (audioRecorder.isRecording()) {
            val p = audioRecorder.stopRecording()
            if (!p.isNullOrBlank()) recordedAudioPath = p
        }

        val available = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
        if (!available) {
            statusText = "Inline speech service unavailable — opening System Mic…"
            launchSystemVoiceDialog()
            return
        }

        try {
            destroyRecognizer()
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    statusText = "Listening (${selectedLanguage.flag} ${selectedLanguage.name})…"
                    isRecording = true
                }

                override fun onBeginningOfSpeech() {
                    statusText = "Hearing speech in ${selectedLanguage.name}…"
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val norm = ((rmsdB + 2f) / 11f).coerceIn(0.08f, 1f)
                    liveRms = norm
                    if (savedHistory.size >= 40) savedHistory.removeAt(0)
                    savedHistory.add(norm.toDouble())
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    statusText = "Processing speech…"
                }

                override fun onError(error: Int) {
                    commitPartialIfAny()
                    if (wantContinuousListen && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        scope.launch {
                            delay(250L)
                            if (wantContinuousListen && recognizer != null) {
                                try {
                                    recognizer?.startListening(buildSpeechIntent())
                                    statusText = "Still listening (${selectedLanguage.name})…"
                                } catch (_: Exception) {
                                    stopAllRecording(true)
                                    statusText = speechErrorMessage(error)
                                }
                            }
                        }
                    } else {
                        stopAllRecording(true)
                        statusText = speechErrorMessage(error)
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    livePartial = ""
                    if (!text.isNullOrBlank()) {
                        committedTranscript = if (committedTranscript.isBlank()) text else "$committedTranscript $text"
                        haptics.tick()
                    }
                    if (wantContinuousListen && recognizer != null) {
                        scope.launch {
                            delay(200L)
                            if (wantContinuousListen && recognizer != null) {
                                try {
                                    recognizer?.startListening(buildSpeechIntent())
                                    statusText = "Listening continuously…"
                                } catch (_: Exception) {
                                    stopAllRecording(true)
                                    statusText = "Ready — tap mic to continue"
                                }
                            }
                        }
                    } else {
                        stopAllRecording(true)
                        statusText = "Ready to summarize, build note, or save"
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        livePartial = partial
                        statusText = "Transcribing live…"
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            wantContinuousListen = true
            isRecording = true
            statusText = "Starting microphone…"
            sr.startListening(buildSpeechIntent())
            haptics.toggle()
        } catch (e: Exception) {
            stopAllRecording(true)
            statusText = "Could not start speech recognizer — try System Mic or Audio Memo."
        }
    }

    fun startAudioMemoRecording() {
        previewPlayer.stop()
        isPreviewPlaying = false
        wantContinuousListen = false
        destroyRecognizer()

        val path = audioRecorder.startRecording()
        if (path != null) {
            recordedAudioPath = path
            isRecording = true
            statusText = "Recording real audio memo (.m4a)…"
            haptics.toggle()
        } else {
            isRecording = false
            statusText = "Microphone unavailable — check permissions or close other audio apps."
        }
    }

    fun startCapture() {
        if (captureMode == VoiceCaptureMode.DICTATION) startSpeechRecognition()
        else startAudioMemoRecording()
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        if (granted) startCapture() else statusText = "Microphone permission denied. You can type below."
    }

    // Real mic amplitude sampler when recording Audio Memo (.m4a)
    LaunchedEffect(isRecording, captureMode) {
        if (isRecording && captureMode == VoiceCaptureMode.AUDIO_MEMO) {
            while (isRecording && captureMode == VoiceCaptureMode.AUDIO_MEMO) {
                val amp = audioRecorder.maxAmplitudeNormalized()
                liveRms = amp
                if (savedHistory.size >= 40) savedHistory.removeAt(0)
                savedHistory.add(amp.toDouble())
                delay(65L)
            }
        }
    }

    // 60fps studio equalizer physics
    LaunchedEffect(isRecording) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNs = ns
                phase += dt * if (isRecording) 8.2f else 1.8f
                if (!isRecording) {
                    liveRms = (liveRms * (1f - dt * 5f)).coerceAtLeast(0.06f)
                }

                val center = (EQ_BAR_COUNT - 1) * 0.5f
                for (i in 0 until EQ_BAR_COUNT) {
                    val normPos = (i - center) / center
                    val envelope = exp(-normPos * normPos * 2.6f)
                    val target = if (isRecording) {
                        val h1 = abs(sin(phase + i * 0.44f))
                        val h2 = abs(sin(phase * 1.73f - i * 0.71f))
                        val h3 = abs(sin(phase * 0.58f + i * 1.18f))
                        val bandEnergy = (0.48f * h1 + 0.32f * h2 + 0.20f * h3)
                        (0.09f + liveRms * envelope * (0.35f + 0.85f * bandEnergy)).coerceIn(0.06f, 0.98f)
                    } else {
                        val idleWave = 0.045f + 0.055f * envelope * (0.5f + 0.5f * sin(phase + i * 0.32f))
                        idleWave.coerceIn(0.04f, 0.14f)
                    }

                    val current = bars[i]
                    val next = if (target > current) {
                        current + (target - current) * (dt * 18f).coerceAtMost(1f)
                    } else {
                        current + (target - current) * (dt * 6.5f).coerceAtMost(1f)
                    }
                    bars[i] = next

                    val pk = peaks[i]
                    peaks[i] = if (next >= pk) next else (pk - dt * 0.28f).coerceAtLeast(next)
                }
            }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            elapsedSec++
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            wantContinuousListen = false
            destroyRecognizer()
            if (audioRecorder.isRecording()) audioRecorder.stopRecording()
            previewPlayer.release()
        }
    }

    val closeSafely = {
        stopAllRecording(true)
        previewPlayer.stop()
        isPreviewPlaying = false
        onDismiss()
    }

    BackHandler {
        haptics.tap()
        closeSafely()
    }

    ModalBottomSheet(
        onDismissRequest = closeSafely,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Box(modifier = Modifier.fillMaxWidth()) {
                CircleIconActionButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = closeSafely,
                    containerColor = Color(0xFF23232A),
                    iconColor = Color.White,
                    borderColor = Color(0x28FFFFFF),
                    visualSize = 40.dp,
                    iconSize = 20.dp,
                    useGlass = false,
                    iconAnimStyle = IconAnimStyle.BOUNCE,
                    testTag = "voice_back_button",
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Text(
                    "Voice AI Studio",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Clean 2-mode pill toggle so SpeechRecognizer and MediaRecorder NEVER steal the mic from each other!
            Surface(
                shape = CircleShape,
                color = Color(0xFF1F1F27),
                border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(VoiceCaptureMode.DICTATION, "Live Voice-to-Text", Icons.Rounded.RecordVoiceOver),
                        Triple(VoiceCaptureMode.AUDIO_MEMO, "Audio Memo", Icons.Rounded.GraphicEq)
                    ).forEach { (mode, label, icon) ->
                        val selected = captureMode == mode
                        Surface(
                            shape = CircleShape,
                            color = if (selected) Color.White else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (captureMode != mode) {
                                        stopAllRecording(true)
                                        captureMode = mode
                                        elapsedSec = 0L
                                        statusText = if (mode == VoiceCaptureMode.DICTATION) {
                                            "Tap mic for live voice recognition"
                                        } else {
                                            "Tap mic to record playable .m4a memo"
                                        }
                                        haptics.tick()
                                        scope.launch { UiSoundPlayer.playClick() }
                                    }
                                }
                                .testTag("voice_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) Color(0xFF141418) else Color(0xFF9C9CA8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Color(0xFF141418) else Color(0xFFB5B5C2),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Text(statusText, style = MaterialTheme.typography.bodySmall, color = Color(0xFFB4B4C2))

            // Language selector + System Mic shortcut row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        showLanguagePicker = true
                    },
                    shape = CircleShape,
                    color = Color(0xFF23232A),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.height(44.dp).testTag("voice_language_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = "Language", tint = SolarYellow, modifier = Modifier.size(17.dp))
                        Text(
                            text = "${selectedLanguage.flag} ${selectedLanguage.name}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color.White
                        )
                    }
                }

                if (captureMode == VoiceCaptureMode.DICTATION) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            if (hasMicPermission) launchSystemVoiceDialog()
                            else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        shape = CircleShape,
                        color = SolarYellow.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SolarYellow.copy(alpha = 0.4f)),
                        modifier = Modifier.height(44.dp).testTag("voice_system_mic_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "System Voice Input", tint = SolarYellow, modifier = Modifier.size(16.dp))
                            Text(
                                text = "System Mic",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SolarYellow
                            )
                        }
                    }
                }
            }

            // Equalizer card
            Surface(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0E0E12),
                border = BorderStroke(
                    1.dp,
                    if (isRecording) CoralTerracotta.copy(alpha = 0.55f) else Color(0x22FFFFFF)
                )
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height * 0.5f
                        val maxHalfH = size.height * 0.44f
                        val step = size.width / EQ_BAR_COUNT.toFloat()
                        val barW = (step * 0.54f).coerceIn(2.dp.toPx(), 4.dp.toPx())

                        drawLine(
                            color = Color.White.copy(alpha = 0.10f),
                            start = Offset(0f, cy),
                            end = Offset(size.width, cy),
                            strokeWidth = 1.dp.toPx()
                        )

                        for (i in 0 until EQ_BAR_COUNT) {
                            val amp = bars[i]
                            val peak = peaks[i]
                            val x = i * step + (step - barW) * 0.5f
                            val halfH = (amp * maxHalfH).coerceAtLeast(2.dp.toPx())

                            val brush = if (isRecording) {
                                Brush.verticalGradient(
                                    colors = if (captureMode == VoiceCaptureMode.AUDIO_MEMO) {
                                        listOf(CoralTerracotta, Color(0xFFFF9F7D), WarmCream, Color(0xFFFF9F7D), CoralTerracotta)
                                    } else {
                                        listOf(SageGreen, SolarYellow, WarmCream, SolarYellow, SageGreen)
                                    },
                                    startY = cy - maxHalfH,
                                    endY = cy + maxHalfH
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF6B6B76), Color(0xFF8C8C96), Color(0xFF6B6B76)),
                                    startY = cy - halfH,
                                    endY = cy + halfH
                                )
                            }

                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(x, cy - halfH),
                                size = Size(barW, halfH * 2f),
                                cornerRadius = CornerRadius(barW, barW)
                            )

                            if (isRecording && peak > amp + 0.04f) {
                                val peakOffset = peak * maxHalfH
                                drawCircle(WarmCream.copy(alpha = 0.85f), barW * 0.42f, Offset(x + barW * 0.5f, cy - peakOffset))
                                drawCircle(WarmCream.copy(alpha = 0.45f), barW * 0.36f, Offset(x + barW * 0.5f, cy + peakOffset))
                            }
                        }
                    }
                }
            }

            Text(
                text = String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = WarmCream
            )

            // Record / Stop button
            val recInteraction = remember { MutableInteractionSource() }
            val recPressed by recInteraction.collectIsPressedAsState()
            val recScale by animateFloatAsState(
                targetValue = if (recPressed) 0.88f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                label = "rec_btn_scale"
            )
            val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.24f,
                animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
                label = "rec_pulse_scale"
            )
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.42f,
                targetValue = 0.08f,
                animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
                label = "rec_pulse_alpha"
            )

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
                if (isRecording) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                                alpha = pulseAlpha
                            }
                            .background(CoralTerracotta, CircleShape)
                    )
                }
                Surface(
                    onClick = {
                        if (isRecording) {
                            stopAllRecording(true)
                            statusText = if (previewPlayer.hasRealAudio(recordedAudioPath)) {
                                "Audio memo saved — tap Play to listen!"
                            } else {
                                "Stopped — tap mic to continue or Save below."
                            }
                            haptics.tap()
                        } else if (hasMicPermission) {
                            startCapture()
                        } else {
                            permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    interactionSource = recInteraction,
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = recScale
                            scaleY = recScale
                        }
                        .testTag("voice_record_toggle"),
                    shape = CircleShape,
                    color = if (isRecording) CoralTerracotta else Color.White,
                    contentColor = Color(0xFF141416),
                    border = BorderStroke(3.dp, if (isRecording) CoralTerracotta.copy(alpha = 0.35f) else Color(0x33FFFFFF))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isRecording) "Stop recording" else "Start recording",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Playback preview button
            val canPreview = !isRecording && (previewPlayer.hasRealAudio(recordedAudioPath) || combinedTranscript.isNotBlank())
            if (canPreview) {
                Surface(
                    onClick = {
                        haptics.tap()
                        if (isPreviewPlaying) {
                            previewPlayer.stop()
                            isPreviewPlaying = false
                        } else {
                            val ok = previewPlayer.play(
                                audioPath = recordedAudioPath,
                                transcriptFallback = combinedTranscript,
                                languageTag = selectedLanguage.code,
                                speed = 1.0f
                            )
                            isPreviewPlaying = ok
                        }
                    },
                    shape = CircleShape,
                    color = if (isPreviewPlaying) CoralTerracotta.copy(alpha = 0.2f) else Color(0xFF23232A),
                    border = BorderStroke(1.dp, if (isPreviewPlaying) CoralTerracotta else Color(0x33FFFFFF)),
                    modifier = Modifier.height(48.dp).testTag("voice_preview_play_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPreviewPlaying) "Stop playback" else "Play voice note",
                            tint = if (isPreviewPlaying) CoralTerracotta else SageGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = when {
                                isPreviewPlaying -> "Stop Preview"
                                previewPlayer.hasRealAudio(recordedAudioPath) -> "Play Audio Memo"
                                else -> "Play Transcript Preview"
                            },
                            color = WarmCream,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            OutlinedTextField(
                value = combinedTranscript,
                onValueChange = {
                    livePartial = ""
                    committedTranscript = it
                },
                label = { Text("Live transcript (editable)") },
                placeholder = { Text("Tap mic above and speak — words appear live here…") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("voice_transcript_input"),
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = WarmCream,
                    unfocusedBorderColor = Color(0xFF34343D)
                )
            )

            if (aiAnalysis != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SageGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${aiAnalysis.emoji} ${aiAnalysis.title}", style = MaterialTheme.typography.titleMedium, color = SageGreen)
                        if (aiAnalysis.detectedLanguage.isNotBlank() && aiAnalysis.detectedLanguage != "Auto") {
                            Text(
                                "Detected language: ${aiAnalysis.detectedLanguage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarYellow
                            )
                        }
                        Text(aiAnalysis.summary, style = MaterialTheme.typography.bodyMedium, color = WarmCream)
                        if (aiAnalysis.actionItems.isNotEmpty()) {
                            Text(
                                "Actions: ${aiAnalysis.actionItems.joinToString(" • ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarYellow
                            )
                        }
                    }
                }
            }

            // AI Build Full Note button
            Surface(
                onClick = {
                    val text = combinedTranscript.trim()
                    if (text.isNotBlank() && !isAiBusy) {
                        stopAllRecording(true)
                        previewPlayer.stop()
                        haptics.success()
                        onBuildNoteWithAi(text)
                    }
                },
                enabled = combinedTranscript.isNotBlank() && !isAiBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("voice_ai_build_note_button"),
                shape = CircleShape,
                color = SolarYellow.copy(alpha = if (combinedTranscript.isNotBlank()) 0.20f else 0.08f),
                border = BorderStroke(1.dp, SolarYellow.copy(alpha = if (combinedTranscript.isNotBlank()) 0.55f else 0.18f)),
                contentColor = SolarYellow
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Build Full Note from Voice Info", fontWeight = FontWeight.SemiBold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        showOutputLangPopup = true
                    },
                    enabled = combinedTranscript.isNotBlank() && !isAiBusy,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("voice_ai_summarize_button"),
                    shape = CircleShape,
                    color = Color(0xFF25252D),
                    contentColor = SolarYellow
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (isAiBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SolarYellow, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Summarize", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Surface(
                    onClick = {
                        stopAllRecording(true)
                        previewPlayer.stop()
                        haptics.success()
                        val wf = if (savedHistory.isNotEmpty()) savedHistory.toList() else bars.take(32).map { it.toDouble() }
                        val finalTranscript = combinedTranscript.trim().ifBlank {
                            if (previewPlayer.hasRealAudio(recordedAudioPath)) "Audio memo (${selectedLanguage.name})"
                            else "Voice memo (${selectedLanguage.name})"
                        }
                        onSaveVoiceNote(
                            finalTranscript,
                            elapsedSec.coerceAtLeast(1L),
                            wf,
                            aiAnalysis,
                            recordedAudioPath,
                            selectedLanguage.code
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("voice_save_button"),
                    shape = CircleShape,
                    color = Color.White,
                    contentColor = Color(0xFF141416)
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            selectedCode = selectedLanguage.code,
            title = "Voice Language (${VoiceLanguages.ALL.size})",
            onSelect = { lang ->
                selectedLanguage = lang
                showLanguagePicker = false
                haptics.tick()
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showOutputLangPopup) {
        VoiceLanguageOutputDialog(
            detectedLanguageHint = aiAnalysis?.detectedLanguage ?: selectedLanguage.name,
            onChooseOriginal = {
                showOutputLangPopup = false
                onAnalyzeWithAi(combinedTranscript.trim(), false)
            },
            onChooseEnglish = {
                showOutputLangPopup = false
                onAnalyzeWithAi(combinedTranscript.trim(), true)
            },
            onDismiss = { showOutputLangPopup = false }
        )
    }
}
