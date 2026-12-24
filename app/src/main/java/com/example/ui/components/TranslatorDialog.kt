package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import com.example.util.VoiceLanguage
import com.example.util.VoiceLanguages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslatorSheet(
    initialText: String,
    translatedText: String?,
    isTranslating: Boolean,
    onTranslate: (text: String, targetLanguage: String) -> Unit,
    onInsertBelow: ((String) -> Unit)? = null,
    onReplaceText: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var sourceText by remember(initialText) { mutableStateOf(initialText) }
    var selectedLanguage by remember { mutableStateOf(VoiceLanguages.byCode("es-ES")) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var copiedFeedback by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 10.dp),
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
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = SolarYellow)
                    Text(
                        "AI Translator",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close translator", tint = Color(0xFFB5B5BE))
                }
            }

            // Language picker pill
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E1E26),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .clickable {
                        haptics.tap()
                        showLanguagePicker = true
                    }
                    .testTag("translator_language_picker")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedLanguage.flag}  Translate to ${selectedLanguage.name}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = WarmCream
                    )
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarYellow
                    )
                }
            }

            OutlinedTextField(
                value = sourceText,
                onValueChange = { sourceText = it },
                label = { Text("Source text") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("translator_source_input"),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = WarmCream,
                    unfocusedBorderColor = Color(0xFF34343D)
                )
            )

            Button(
                onClick = {
                    haptics.tap()
                    copiedFeedback = false
                    onTranslate(sourceText, "${selectedLanguage.name} (${selectedLanguage.nativeName})")
                },
                enabled = sourceText.isNotBlank() && !isTranslating,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("translator_run_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416))
            ) {
                if (isTranslating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF141416), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translating…")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Translate to ${selectedLanguage.name}", fontWeight = FontWeight.SemiBold)
                }
            }

            if (!translatedText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SageGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SageGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${selectedLanguage.flag} ${selectedLanguage.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SageGreen
                        )
                        Text(
                            text = translatedText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmCream
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Bentoki Translation", translatedText))
                                    copiedFeedback = true
                                    haptics.success()
                                },
                                shape = CircleShape,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = WarmCream)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (copiedFeedback) "Copied" else "Copy", color = WarmCream)
                            }
                            if (onInsertBelow != null) {
                                Button(
                                    onClick = {
                                        haptics.success()
                                        onInsertBelow(translatedText)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141416)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Insert")
                                }
                            }
                            if (onReplaceText != null) {
                                Button(
                                    onClick = {
                                        haptics.success()
                                        onReplaceText(translatedText)
                                        onDismiss()
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen, contentColor = Color(0xFF141416)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Replace")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            selectedCode = selectedLanguage.code,
            title = "Select Target Language",
            onSelect = {
                selectedLanguage = it
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePickerSheet(
    selectedCode: String,
    title: String = "Choose Language",
    onSelect: (VoiceLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val filtered = remember(search) { VoiceLanguages.filter(search) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text("${filtered.size} languages", style = MaterialTheme.typography.labelMedium, color = SolarYellow)
            }
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search language (e.g. Tamil, Hindi, Spanish)…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("language_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = SolarYellow,
                    unfocusedBorderColor = Color(0xFF34343D)
                )
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.code }) { lang ->
                    val isSelected = lang.code.equals(selectedCode, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) SolarYellow.copy(alpha = 0.2f) else Color(0xFF1C1C23),
                        border = if (isSelected) BorderStroke(1.dp, SolarYellow) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(lang) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(lang.flag, style = MaterialTheme.typography.titleMedium)
                                Column {
                                    Text(lang.name, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                                    Text(lang.nativeName, color = Color(0xFF9C9CA8), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Text(lang.code, color = if (isSelected) SolarYellow else Color(0xFF7B7B86), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
