package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteCategory
import com.example.ui.theme.MoonshipPagePalettes
import com.example.ui.theme.parseHexColor
import com.example.util.LocalHaptics

private val emojiSections: Map<String, List<String>> = linkedMapOf(
    "All" to listOf(
        "📝","💡","🎓","🎨","🚀","⚡","🔥","⭐","❤️","🤔","🧠","📚","💼","🛠️","🎯","✅",
        "🎵","🎬","📷","🎙️","🌙","☀️","🌈","🌿","🍀","🌸","🌊","🏔️","🏡","✈️","🚗","🗺️",
        "☕","🍕","🥗","🍰","🛒","💰","📊","📈","🔔","⏰","📅","📌","🔒","🔑","💬","👥",
        "🏆","🎁","🎉","🧩","🧪","💻","📱","🖥️","✍️","📐","📏","🖌️","🧾","🗂️","📦","🔮",
        "😀","😎","🥳","🤩","😌","🧘","🏃","🏋️","🚴","⚽","🏀","🎮","🐶","🐱","🦊","🦋",
        "🍎","🥑","🍋","🍓","🍣","🍜","🌮","🧁","🌍","⭐","💫","✨","🪐","🌌","💎","♻️"
    ),
    "Study" to listOf("🎓","📚","📖","✍️","📐","📏","🧪","🔬","🔭","🧠","📊","💡","🗂️","📌","✅","💻","⏰","🗓️","🏆","🎯"),
    "Mood" to listOf("😀","😄","😁","😎","🤩","🥳","😌","🤔","🧐","😴","🤯","🥲","❤️","🧡","💛","💚","💙","💜","🖤","🤍"),
    "Life" to listOf("🏡","🌿","☕","🍳","🥗","🛒","🏃","🏋️","🧘","😴","🎵","🎬","✈️","🚗","💰","🎁","🐶","🐱","☀️","🌙"),
    "Create" to listOf("🎨","🖌️","🖍️","📷","🎥","🎙️","🎧","🎭","🧩","🔮","✨","💫","🌈","🌸","🪐","🚀","💎","⚡","🔥","🛠️")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerSheet(
    categories: List<NoteCategory>,
    onCreateCategory: (name: String, emoji: String, colorHex: String) -> Unit,
    onDeleteCategory: (slug: String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("📝") }
    var selectedColorHex by remember { mutableStateOf("#F5EED8") }
    var activeEmojiTab by remember { mutableStateOf("All") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF141418),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Categories", style = MaterialTheme.typography.headlineMedium, color = Color.White)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(selectedColorHex)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(selectedEmoji, fontSize = 26.sp)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New category name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("category_name_input"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = parseHexColor(selectedColorHex),
                        unfocusedBorderColor = Color(0xFF34343C)
                    )
                )
            }

            // Color selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoonshipPagePalettes.take(10).forEach { pal ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pal.color)
                            .border(
                                width = if (selectedColorHex == pal.hex) 2.5.dp else 1.dp,
                                color = if (selectedColorHex == pal.hex) Color.White else Color(0x44FFFFFF),
                                shape = CircleShape
                            )
                            .clickable {
                                haptics.tick()
                                selectedColorHex = pal.hex
                            }
                    )
                }
            }

            // Emoji section chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                emojiSections.keys.forEach { tab ->
                    FilterChip(
                        selected = activeEmojiTab == tab,
                        onClick = {
                            haptics.tick()
                            activeEmojiTab = tab
                        },
                        label = { Text(tab) }
                    )
                }
            }

            // Spacious scrollable emoji picker grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier.fillMaxWidth().height(172.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(emojiSections[activeEmojiTab].orEmpty()) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selectedEmoji == emoji) Color(0x33F8D856) else Color(0xFF1F1F26))
                            .clickable {
                                haptics.tick()
                                selectedEmoji = emoji
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        haptics.success()
                        onCreateCategory(name.trim(), selectedEmoji, selectedColorHex)
                        name = ""
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("category_create_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5EED8), contentColor = Color(0xFF141414))
            ) {
                Text("Add Category")
            }

            if (categories.isNotEmpty()) {
                Text("Your Categories", style = MaterialTheme.typography.labelLarge, color = Color(0xFFA0A0AA))
                categories.take(8).forEach { cat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1E1E24))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(cat.emoji, fontSize = 18.sp)
                            Text(cat.name, color = Color.White, style = MaterialTheme.typography.bodyLarge)
                            if (cat.aiGenerated) {
                                Text("AI", color = Color(0xFFF8D856), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = {
                            haptics.tap()
                            onDeleteCategory(cat.slug)
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete category", tint = Color(0xFF9E9EA8))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
