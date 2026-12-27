package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val EMOJI_STICKER_PACKS: List<Pair<String, List<String>>> = listOf(
    "Moods" to listOf("😀", "🥳", "😍", "😎", "🤩", "🥰", "😂", "😌", "🤔", "😴", "😭", "🤯", "😇", "🥺", "🔥", "✨"),
    "Cute" to listOf("🐱", "🐶", "🐼", "🦊", "🐰", "🐸", "🦋", "🐝", "🌸", "🌺", "🌻", "🍓", "🍑", "🍵", "🧸", "🎀"),
    "Study" to listOf("📚", "✏️", "📝", "💡", "🧠", "📌", "📎", "🔖", "🎯", "🏆", "⏰", "📅", "✅", "⚡", "💻", "🎧"),
    "Vibes" to listOf("🌙", "⭐", "☀️", "🌈", "☁️", "💫", "🌊", "🍀", "🎵", "📸", "🎨", "☕", "🍕", "🚀", "💌", "💎")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickersMenuSheet(
    onSelectEmojiSticker: (emoji: String, edgePx: Float, opacity: Float, peeled: Boolean) -> Unit,
    onCreateCutoutSticker: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPack by remember { mutableStateOf("Moods") }

    val activeEmojis = remember(selectedPack) {
        EMOJI_STICKER_PACKS.firstOrNull { it.first == selectedPack }?.second.orEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF15151C),
        contentColor = WarmCream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Stickers",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = WarmCream
                    )
                    Text(
                        "Tap to paste onto your note",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9E9EAC)
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("stickers_close_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close stickers", tint = Color(0xFFB4B4C2))
                }
            }

            Button(
                onClick = {
                    onDismiss()
                    onCreateCutoutSticker()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_ai_sticker_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SolarYellow, contentColor = Color(0xFF141416))
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Make Photo Sticker (AI Cutout)", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EMOJI_STICKER_PACKS.forEach { (packName, _) ->
                    val active = selectedPack == packName
                    Surface(
                        shape = CircleShape,
                        color = if (active) WarmCream else Color(0xFF23232E),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { selectedPack = packName }
                    ) {
                        Text(
                            text = packName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) Color(0xFF141416) else WarmCream,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.fillMaxWidth().height(272.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(activeEmojis) { emoji ->
                    var previewBmp by remember(emoji) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(emoji) {
                        previewBmp = withContext(Dispatchers.Default) {
                            runCatching { renderDieCutEmojiBitmap(emoji, 8) }.getOrNull()
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectEmojiSticker(emoji, 4f, 1f, false)
                                onDismiss()
                            }
                    ) {
                        val bmp = previewBmp
                        if (bmp != null && !bmp.isRecycled) {
                            val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                            Image(
                                bitmap = imgBmp,
                                contentDescription = "Sticker $emoji",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(60.dp)
                            )
                        } else {
                            Text(text = emoji, fontSize = 34.sp)
                        }
                    }
                }
            }
        }
    }
}
