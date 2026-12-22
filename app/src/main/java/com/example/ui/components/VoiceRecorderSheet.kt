package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.VoiceAiAnalysis
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    aiAnalysis: VoiceAiAnalysis?,
    isAiBusy: Boolean,
    onAnalyzeWithAi: (String) -> Unit,
    onSaveVoiceNote: (transcript: String, durationSec: Long, waveform: List<Double>, analysis: VoiceAiAnalysis?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Tap mic for live transcription") }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    val bars = remember { mutableStateListOf<Double>().apply { repeat(22) { add(0.18) } } }

    val recognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    fun startListening() {
        if (recognizer == null) {
            statusText = "Live speech recognizer unavailable on this device — you can type below."
            isRecording = false
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { statusText = "Listening live…" }
            override fun onBeginningOfSpeech() { statusText = "Transcribing…" }
            override fun onRmsChanged(rmsdB: Float) {
                val norm = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1f).toDouble()
                if (bars.size >= 22) bars.removeAt(0)
                bars.add(norm)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isRecording = false; statusText = "Recording paused" }
            override fun onError(error: Int) {
                isRecording = false
                statusText = "Paused — tap mic to resume or edit transcript"
            }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    transcript = if (transcript.isBlank()) text else "$transcript $text"
                }
                isRecording = false
                statusText = "Ready for AI summary or save"
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    statusText = "Live: ${partial.take(48)}"
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(intent)
        isRecording = true
        haptics.toggle()
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPermission = granted
        if (granted) startListening() else statusText = "Microphone permission denied. Type transcript below."
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            delay(1000L)
            elapsedSec++
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recognizer?.stopListening()
                recognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Voice AI Studio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(statusText, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFAAAAB5))

            // Live animated equalizer bars
            Surface(
                modifier = Modifier.fillMaxWidth().height(84.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1E1E24),
                border = BorderStroke(1.dp, if (isRecording) CoralTerracotta.copy(alpha = 0.6f) else Color(0x22FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    bars.forEachIndexed { idx, amp ->
                        val animH by animateFloatAsState(
                            targetValue = (amp * 54f).toFloat().coerceIn(8f, 56f),
                            label = "eq_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(animH.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isRecording && idx % 3 == 0 -> CoralTerracotta
                                        isRecording -> SolarYellow
                                        else -> Color(0xFF555562)
                                    }
                                )
                        )
                    }
                }
            }

            Text(
                text = String.format("%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = WarmCream
            )

            // Big record/stop button
            Button(
                onClick = {
                    if (isRecording) {
                        recognizer?.stopListening()
                        isRecording = false
                        haptics.tap()
                    } else if (hasMicPermission) {
                        startListening()
                    } else {
                        permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(68.dp).testTag("voice_record_toggle"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) CoralTerracotta else WarmCream,
                    contentColor = Color(0xFF141414)
                )
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isRecording) "Stop recording" else "Start recording",
                    modifier = Modifier.size(28.dp)
                )
            }

            OutlinedTextField(
                value = transcript,
                onValueChange = { transcript = it },
                label = { Text("Live transcript (editable)") },
                placeholder = { Text("Speak or type your thoughts here…") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("voice_transcript_input"),
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = SolarYellow,
                    unfocusedBorderColor = Color(0xFF34343D)
                )
            )

            if (aiAnalysis != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SageGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${aiAnalysis.emoji} ${aiAnalysis.title}", style = MaterialTheme.typography.titleMedium, color = SageGreen)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        haptics.tap()
                        onAnalyzeWithAi(transcript)
                    },
                    enabled = transcript.isNotBlank() && !isAiBusy,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("voice_ai_summarize_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF282832), contentColor = SolarYellow)
                ) {
                    if (isAiBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SolarYellow, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Summarize")
                    }
                }
                Button(
                    onClick = {
                        haptics.success()
                        onSaveVoiceNote(transcript.ifBlank { "Voice memo" }, elapsedSec.coerceAtLeast(1L), bars.toList(), aiAnalysis)
                    },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("voice_save_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141414))
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Note")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
