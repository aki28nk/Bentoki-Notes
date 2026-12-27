package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.WarmCream

@Composable
fun VoiceLanguageOutputDialog(
    detectedLanguageHint: String,
    onChooseOriginal: () -> Unit,
    onChooseEnglish: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF17171F),
            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, tint = SkyBlue)
                    Column {
                        Text(
                            "Summary Output Language",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = WarmCream
                        )
                        Text(
                            if (detectedLanguageHint.isNotBlank() && detectedLanguageHint != "Auto") {
                                "Detected: $detectedLanguageHint"
                            } else {
                                "Language will be auto-detected from your voice"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SageGreen
                        )
                    }
                }
                Text(
                    "Choose whether the summary, title, and action items should stay in the original spoken language or be translated into English.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFC5C5D2)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onChooseOriginal,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("voice_output_original_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = WarmCream, contentColor = Color(0xFF141416))
                    ) {
                        Text("Original Input Language", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onChooseEnglish,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("voice_output_english_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, SkyBlue.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SkyBlue)
                    ) {
                        Text("English Translation", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
