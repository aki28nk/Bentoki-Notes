package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive Christmas Tree & Wish Letter dialog.
 * Writing a wish and tapping "Send to Santa" triggers the animated reindeer sleigh flight
 * and Elf confirmation popup!
 */
@Composable
fun SantaWishLetterDialog(
    snowEnabled: Boolean,
    onToggleSnow: () -> Unit,
    onSendWishToSanta: (String) -> Unit,
    onPreviewDec25Gift: () -> Unit,
    onDismiss: () -> Unit
) {
    var wishText by remember { mutableStateOf("") }
    val pulse by rememberInfiniteTransition(label = "tree_twinkle").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "twinkle_alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = Color(0xFF141822),
            border = BorderStroke(1.5.dp, Color(0x55FFE28A)),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("santa_wish_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Wish Tree",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmCream,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color(0xFFB5BAC8))
                    }
                }

                // Glowing illustrated Christmas Tree with twinkling lights
                Canvas(modifier = Modifier.size(width = 140.dp, height = 132.dp)) {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.5f

                    // Soft golden star halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x88FDE047).copy(alpha = pulse), Color.Transparent),
                            center = Offset(cx, h * 0.14f),
                            radius = w * 0.25f
                        ),
                        center = Offset(cx, h * 0.14f),
                        radius = w * 0.25f
                    )
                    // Trunk
                    drawRoundRect(
                        Color(0xFF78350F),
                        Offset(cx - w * 0.08f, h * 0.80f),
                        Size(w * 0.16f, h * 0.16f),
                        CornerRadius(4.dp.toPx())
                    )
                    // 3 Pine tiers
                    drawPath(Path().apply {
                        moveTo(cx, h * 0.36f); lineTo(w * 0.84f, h * 0.82f); lineTo(w * 0.16f, h * 0.82f); close()
                    }, Color(0xFF14532D))
                    drawPath(Path().apply {
                        moveTo(cx, h * 0.22f); lineTo(w * 0.74f, h * 0.60f); lineTo(w * 0.26f, h * 0.60f); close()
                    }, Color(0xFF166534))
                    drawPath(Path().apply {
                        moveTo(cx, h * 0.12f); lineTo(w * 0.64f, h * 0.40f); lineTo(w * 0.36f, h * 0.40f); close()
                    }, Color(0xFF15803D))

                    // Golden star
                    val star = Path()
                    for (i in 0 until 10) {
                        val ang = Math.toRadians((i * 36 - 90).toDouble())
                        val r = if (i % 2 == 0) 14.dp.toPx() else 6.dp.toPx()
                        val sx = cx + (cos(ang) * r).toFloat()
                        val sy = h * 0.12f + (sin(ang) * r).toFloat()
                        if (i == 0) star.moveTo(sx, sy) else star.lineTo(sx, sy)
                    }
                    star.close()
                    drawPath(star, Color(0xFFFACC15))

                    // Twinkling lights & baubles
                    val lights = listOf(
                        Triple(0.42f, 0.32f, Color(0xFFEF4444)),
                        Triple(0.58f, 0.36f, Color(0xFFFDE047)),
                        Triple(0.36f, 0.50f, Color(0xFF38BDF8)),
                        Triple(0.52f, 0.48f, Color(0xFFFB7185)),
                        Triple(0.66f, 0.54f, Color(0xFFFDE047)),
                        Triple(0.30f, 0.70f, Color(0xFFFACC15)),
                        Triple(0.46f, 0.66f, Color(0xFFEF4444)),
                        Triple(0.60f, 0.72f, Color(0xFF38BDF8)),
                        Triple(0.72f, 0.74f, Color(0xFFFB7185))
                    )
                    lights.forEachIndexed { idx, (fx, fy, col) ->
                        val glow = if (idx % 2 == 0) pulse else (1.55f - pulse).coerceIn(0.45f, 1f)
                        drawCircle(col.copy(alpha = glow * 0.45f), 8.dp.toPx(), Offset(w * fx, h * fy))
                        drawCircle(col, 4.dp.toPx(), Offset(w * fx, h * fy))
                    }

                    // Mini wrapped gifts under tree
                    drawRoundRect(Color(0xFFDC2626), Offset(w * 0.18f, h * 0.84f), Size(20.dp.toPx(), 16.dp.toPx()), CornerRadius(3.dp.toPx()))
                    drawRect(Color(0xFFFACC15), Offset(w * 0.18f + 8.dp.toPx(), h * 0.84f), Size(4.dp.toPx(), 16.dp.toPx()))
                    drawRoundRect(Color(0xFF2563EB), Offset(w * 0.68f, h * 0.85f), Size(22.dp.toPx(), 15.dp.toPx()), CornerRadius(3.dp.toPx()))
                    drawRect(Color(0xFFFDE047), Offset(w * 0.68f + 9.dp.toPx(), h * 0.85f), Size(4.dp.toPx(), 15.dp.toPx()))
                }

                // Cozy Wish Letter card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFFCF7E8),
                    border = BorderStroke(1.dp, Color(0xFFE7D6AD)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Dear Santa,",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF991B1B)
                        )
                        OutlinedTextField(
                            value = wishText,
                            onValueChange = { wishText = it },
                            placeholder = { Text("Write your Christmas wish here…", color = Color(0xFF8B7D65)) },
                            minLines = 3,
                            maxLines = 4,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFF1F1B16),
                                unfocusedTextColor = Color(0xFF1F1B16),
                                focusedBorderColor = Color(0xFFB91C1C),
                                unfocusedBorderColor = Color(0xFFD6C49A),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color(0xFFFFFDF7)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("santa_wish_input")
                        )
                    }
                }

                Button(
                    onClick = {
                        onSendWishToSanta(wishText.ifBlank { "A joyful Christmas filled with surprises!" })
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("send_to_santa_button")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send to Santa", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                // Helpful quick controls: toggle Home snow & preview Dec 25 gift box!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onToggleSnow) {
                        Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (snowEnabled) "Snow: ON" else "Snow: OFF", color = Color(0xFFE2E8F0))
                    }
                    TextButton(onClick = onPreviewDec25Gift) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = SolarYellow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dec 25 Gift", color = SolarYellow)
                    }
                }
            }
        }
    }
}

/**
 * Full-screen GPU-smooth animation:
 * 1) Reindeer sleigh with Santa flies in from the left
 * 2) Picks up the sealed Wish Letter at center
 * 3) Flies off screen to the right with sparkling stardust
 * 4) Cute Elf popup confirms you will receive a gift on Christmas!
 */
@Composable
fun SantaChariotFlightOverlay(
    active: Boolean,
    wishText: String,
    onComplete: () -> Unit
) {
    if (!active) return

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var showElfPopup by remember { mutableStateOf(false) }

    // Deep jolly Santa voice via TextToSpeech with synthesized Ho-Ho-Ho fallback
    var santaTts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(active) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        var disposed = false
        val ttsHolder = arrayOfNulls<TextToSpeech>(1)
        val fallbackPlay = {
            mainHandler.post {
                if (!disposed) {
                    scope.launch { com.example.util.UiSoundPlayer.playSantaHoHoHo() }
                }
            }
        }
        try {
            val created = TextToSpeech(context.applicationContext) { status ->
                if (disposed) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    mainHandler.post {
                        if (disposed) return@post
                        val tts = ttsHolder[0] ?: return@post
                        try {
                            tts.language = Locale.US
                            tts.setPitch(0.58f)
                            tts.setSpeechRate(0.84f)
                            tts.speak(
                                "Ho! Ho! Ho! Merry Christmas! I got your wish letter!",
                                TextToSpeech.QUEUE_FLUSH,
                                null,
                                "santa_hohoho"
                            )
                        } catch (_: Exception) {
                            fallbackPlay()
                        }
                    }
                } else {
                    fallbackPlay()
                }
            }
            ttsHolder[0] = created
            santaTts = created
        } catch (_: Exception) {
            fallbackPlay()
        }
        onDispose {
            disposed = true
            val tts = ttsHolder[0]
            ttsHolder[0] = null
            try { tts?.stop() } catch (_: Exception) {}
            try { tts?.shutdown() } catch (_: Exception) {}
            santaTts = null
        }
    }

    LaunchedEffect(active) {
        progress.snapTo(0f)
        showElfPopup = false
        launch { com.example.util.UiSoundPlayer.playSleighBells() }
        progress.animateTo(1f, animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing))
        showElfPopup = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (showElfPopup) 0.50f else 0.28f))
    ) {
        if (!showElfPopup) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val w = size.width
                val h = size.height
                val sleighX = -w * 0.42f + (w * 1.92f) * p
                val bob = sin(p * Math.PI * 6.0).toFloat() * 14.dp.toPx()
                val sleighY = h * 0.38f + bob

                // Sparkling golden trail behind the sleigh
                for (i in 1..14) {
                    val tx = sleighX - i * 18.dp.toPx()
                    val ty = sleighY + sin((p - i * 0.02f) * Math.PI * 6.0).toFloat() * 10.dp.toPx()
                    val ta = (1f - i / 15f) * 0.85f
                    if (tx > -20f && tx < w + 20f) {
                        drawCircle(Color(0xFFFDE047).copy(alpha = ta), (5.5f - i * 0.3f).coerceAtLeast(1.5f).dp.toPx(), Offset(tx, ty))
                    }
                }

                // Wish letter envelope waiting at center (before Santa reaches p = 0.48), then carried inside the sleigh!
                val envX = if (p < 0.48f) w * 0.5f else sleighX - 6.dp.toPx()
                val envY = if (p < 0.48f) {
                    h * 0.56f - ((p / 0.48f).coerceIn(0f, 1f) * 0.14f * h)
                } else {
                    sleighY - 14.dp.toPx()
                }
                val envScale = if (p < 0.48f) 1f else 0.72f
                val ew = 44.dp.toPx() * envScale
                val eh = 30.dp.toPx() * envScale
                drawRoundRect(
                    Color(0xFFFCF7E8),
                    Offset(envX - ew * 0.5f, envY - eh * 0.5f),
                    Size(ew, eh),
                    CornerRadius(4.dp.toPx())
                )
                drawLine(Color(0xFFD4B98A), Offset(envX - ew * 0.45f, envY - eh * 0.45f), Offset(envX, envY + 2.dp.toPx()), 1.5.dp.toPx())
                drawLine(Color(0xFFD4B98A), Offset(envX + ew * 0.45f, envY - eh * 0.45f), Offset(envX, envY + 2.dp.toPx()), 1.5.dp.toPx())
                drawCircle(Color(0xFFDC2626), 4.5.dp.toPx() * envScale, Offset(envX, envY + 2.dp.toPx()))

                // --- Reindeer (pulling sleigh ahead to the right) ---
                val deerX = sleighX + 96.dp.toPx()
                val deerY = sleighY + 6.dp.toPx()
                // Gold reins
                drawLine(Color(0xFFFACC15), Offset(sleighX + 26.dp.toPx(), sleighY - 2.dp.toPx()), Offset(deerX - 8.dp.toPx(), deerY - 6.dp.toPx()), 2.dp.toPx())
                // Deer body
                drawRoundRect(Color(0xFF92400E), Offset(deerX - 18.dp.toPx(), deerY - 8.dp.toPx()), Size(34.dp.toPx(), 16.dp.toPx()), CornerRadius(8.dp.toPx()))
                // Deer legs (animated gallop!)
                val stride = sin(p * Math.PI * 16.0).toFloat() * 8.dp.toPx()
                drawLine(Color(0xFF78350F), Offset(deerX - 12.dp.toPx(), deerY + 6.dp.toPx()), Offset(deerX - 16.dp.toPx() - stride, deerY + 20.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF78350F), Offset(deerX + 10.dp.toPx(), deerY + 6.dp.toPx()), Offset(deerX + 14.dp.toPx() + stride, deerY + 20.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                // Neck + head
                drawRoundRect(Color(0xFF92400E), Offset(deerX + 10.dp.toPx(), deerY - 22.dp.toPx()), Size(10.dp.toPx(), 18.dp.toPx()), CornerRadius(5.dp.toPx()))
                drawCircle(Color(0xFF92400E), 8.dp.toPx(), Offset(deerX + 20.dp.toPx(), deerY - 20.dp.toPx()))
                // Antlers
                drawLine(Color(0xFF451A03), Offset(deerX + 17.dp.toPx(), deerY - 26.dp.toPx()), Offset(deerX + 12.dp.toPx(), deerY - 38.dp.toPx()), 2.2.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF451A03), Offset(deerX + 21.dp.toPx(), deerY - 27.dp.toPx()), Offset(deerX + 25.dp.toPx(), deerY - 38.dp.toPx()), 2.2.dp.toPx(), StrokeCap.Round)
                // Rudolph glowing red nose!
                drawCircle(Color(0xFFEF4444), 3.6.dp.toPx(), Offset(deerX + 28.dp.toPx(), deerY - 19.dp.toPx()))

                // --- Santa's Chariot / Sleigh ---
                drawPath(Path().apply {
                    moveTo(sleighX - 42.dp.toPx(), sleighY - 12.dp.toPx())
                    lineTo(sleighX - 24.dp.toPx(), sleighY + 12.dp.toPx())
                    lineTo(sleighX + 34.dp.toPx(), sleighY + 12.dp.toPx())
                    lineTo(sleighX + 42.dp.toPx(), sleighY - 2.dp.toPx())
                    lineTo(sleighX + 24.dp.toPx(), sleighY - 2.dp.toPx())
                    lineTo(sleighX + 18.dp.toPx(), sleighY + 4.dp.toPx())
                    lineTo(sleighX - 18.dp.toPx(), sleighY + 4.dp.toPx())
                    lineTo(sleighX - 26.dp.toPx(), sleighY - 12.dp.toPx())
                    close()
                }, Color(0xFFB91C1C))
                // Gold runner blade
                drawLine(Color(0xFFFACC15), Offset(sleighX - 36.dp.toPx(), sleighY + 18.dp.toPx()), Offset(sleighX + 44.dp.toPx(), sleighY + 18.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
                // Santa sitting inside sleigh
                drawCircle(Color(0xFFDC2626), 12.dp.toPx(), Offset(sleighX - 6.dp.toPx(), sleighY - 6.dp.toPx()))
                drawCircle(Color(0xFFFDE6C4), 9.dp.toPx(), Offset(sleighX - 6.dp.toPx(), sleighY - 22.dp.toPx()))
                // Fluffy white beard
                drawCircle(Color.White, 7.dp.toPx(), Offset(sleighX - 3.dp.toPx(), sleighY - 16.dp.toPx()))
                // Santa hat
                drawPath(Path().apply {
                    moveTo(sleighX - 16.dp.toPx(), sleighY - 27.dp.toPx())
                    lineTo(sleighX + 4.dp.toPx(), sleighY - 27.dp.toPx())
                    lineTo(sleighX - 14.dp.toPx(), sleighY - 40.dp.toPx())
                    close()
                }, Color(0xFFDC2626))
                drawCircle(Color.White, 3.5.dp.toPx(), Offset(sleighX - 15.dp.toPx(), sleighY - 40.dp.toPx()))
            }
        }

        // Cute Elf Confirmation Pop-Up!
        AnimatedVisibility(
            visible = showElfPopup,
            enter = fadeIn() + scaleIn(spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            LaunchedEffect(Unit) {
                com.example.util.UiSoundPlayer.playElfChime()
            }
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = Color(0xFF14261E),
                border = BorderStroke(1.5.dp, Color(0xAAFFE28A)),
                shadowElevation = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .testTag("elf_confirmation_popup")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Illustrated smiling Christmas Elf
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.56f
                        // Pointy ears
                        drawPath(Path().apply {
                            moveTo(cx - 22.dp.toPx(), cy - 2.dp.toPx())
                            lineTo(cx - 34.dp.toPx(), cy - 8.dp.toPx())
                            lineTo(cx - 20.dp.toPx(), cy + 6.dp.toPx())
                            close()
                        }, Color(0xFFFDE2C4))
                        drawPath(Path().apply {
                            moveTo(cx + 22.dp.toPx(), cy - 2.dp.toPx())
                            lineTo(cx + 34.dp.toPx(), cy - 8.dp.toPx())
                            lineTo(cx + 20.dp.toPx(), cy + 6.dp.toPx())
                            close()
                        }, Color(0xFFFDE2C4))
                        // Face
                        drawCircle(Color(0xFFFDE2C4), 22.dp.toPx(), Offset(cx, cy))
                        // Rosy cheeks
                        drawCircle(Color(0x66FB7185), 5.dp.toPx(), Offset(cx - 11.dp.toPx(), cy + 4.dp.toPx()))
                        drawCircle(Color(0x66FB7185), 5.dp.toPx(), Offset(cx + 11.dp.toPx(), cy + 4.dp.toPx()))
                        // Eyes
                        drawCircle(Color(0xFF1F2937), 2.5.dp.toPx(), Offset(cx - 7.dp.toPx(), cy - 3.dp.toPx()))
                        drawCircle(Color(0xFF1F2937), 2.5.dp.toPx(), Offset(cx + 7.dp.toPx(), cy - 3.dp.toPx()))
                        // Smile
                        drawArc(Color(0xFF991B1B), 15f, 150f, false, Offset(cx - 7.dp.toPx(), cy + 2.dp.toPx()), Size(14.dp.toPx(), 10.dp.toPx()), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                        // Elf green hat + red trim + gold bell
                        drawPath(Path().apply {
                            moveTo(cx - 24.dp.toPx(), cy - 14.dp.toPx())
                            lineTo(cx + 24.dp.toPx(), cy - 14.dp.toPx())
                            lineTo(cx + 4.dp.toPx(), cy - 44.dp.toPx())
                            close()
                        }, Color(0xFF16A34A))
                        drawRoundRect(Color(0xFFDC2626), Offset(cx - 24.dp.toPx(), cy - 18.dp.toPx()), Size(48.dp.toPx(), 7.dp.toPx()), CornerRadius(4.dp.toPx()))
                        drawCircle(Color(0xFFFACC15), 5.dp.toPx(), Offset(cx + 4.dp.toPx(), cy - 44.dp.toPx()))
                    }

                    Text(
                        text = "Message from Santa's Elf",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SolarYellow,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ho ho ho! Santa picked up your wish letter on his sleigh — you will receive a gift on Christmas!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmCream,
                        textAlign = TextAlign.Center
                    )
                    if (wishText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0x22FFFFFF)
                        ) {
                            Text(
                                text = "“${wishText.take(80)}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Button(
                        onClick = onComplete,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E), contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("elf_popup_ok_button")
                    ) {
                        Text("Can't wait!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private data class BurstParticle(
    val angle: Float,
    val speed: Float,
    val sizeDp: Float,
    val isCookie: Boolean,
    val spin: Float
)

/**
 * Dec 25 interactive wrapped Gift Box pop-up!
 * Clicking opens the lid and launches a burst of snow + chocolate-chip cookies across the screen,
 * then smoothly fades away and disappears.
 */
@Composable
fun Dec25GiftBoxOverlay(
    visible: Boolean,
    onOpenedSound: () -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return

    var opened by remember { mutableStateOf(false) }
    var burstT by remember { mutableFloatStateOf(0f) }

    val particles = remember {
        val rng = Random(12252026)
        List(52) { idx ->
            BurstParticle(
                angle = rng.nextFloat() * Math.PI.toFloat() * 2f,
                speed = 0.25f + rng.nextFloat() * 0.72f,
                sizeDp = if (idx % 2 == 0) 9f + rng.nextFloat() * 9f else 4f + rng.nextFloat() * 5f,
                isCookie = idx % 2 == 0,
                spin = (rng.nextFloat() - 0.5f) * 8f
            )
        }
    }

    val bounce by rememberInfiniteTransition(label = "gift_bounce").animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gift_scale"
    )

    LaunchedEffect(opened) {
        if (opened) {
            onOpenedSound()
            var lastNs = 0L
            while (burstT < 1f) {
                withFrameNanos { ns ->
                    if (lastNs != 0L) {
                        burstT = (burstT + ((ns - lastNs) / 1_000_000_000f) * 0.58f).coerceAtMost(1f)
                    }
                    lastNs = ns
                }
            }
            delay(260L)
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (opened) 0.30f * (1f - burstT) else 0.52f))
            .clickable(enabled = !opened, onClick = { opened = true }),
        contentAlignment = Alignment.Center
    ) {
        if (!opened) {
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = Color(0xFF1A151B),
                border = BorderStroke(1.5.dp, Color(0xAAFFE28A)),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .graphicsLayer {
                        scaleX = bounce
                        scaleY = bounce
                    }
                    .clickable { opened = true }
                    .testTag("dec25_gift_box_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Merry Christmas! 25 Dec",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SolarYellow
                    )
                    // Wrapped Gift Box
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val w = size.width
                        val h = size.height
                        val cx = w * 0.5f
                        // Box body
                        drawRoundRect(Color(0xFFDC2626), Offset(w * 0.16f, h * 0.40f), Size(w * 0.68f, h * 0.50f), CornerRadius(10.dp.toPx()))
                        drawRect(Color(0xFFFACC15), Offset(cx - 8.dp.toPx(), h * 0.40f), Size(16.dp.toPx(), h * 0.50f))
                        drawRect(Color(0xFFFACC15), Offset(w * 0.16f, h * 0.60f), Size(w * 0.68f, 12.dp.toPx()))
                        // Lid
                        drawRoundRect(Color(0xFFB91C1C), Offset(w * 0.11f, h * 0.28f), Size(w * 0.78f, h * 0.16f), CornerRadius(8.dp.toPx()))
                        drawRect(Color(0xFFFDE047), Offset(cx - 8.dp.toPx(), h * 0.28f), Size(16.dp.toPx(), h * 0.16f))
                        // Golden ribbon bow
                        drawCircle(Color(0xFFFACC15), 11.dp.toPx(), Offset(cx - 12.dp.toPx(), h * 0.22f), style = Stroke(4.5.dp.toPx()))
                        drawCircle(Color(0xFFFACC15), 11.dp.toPx(), Offset(cx + 12.dp.toPx(), h * 0.22f), style = Stroke(4.5.dp.toPx()))
                        drawCircle(Color(0xFFFDE047), 6.dp.toPx(), Offset(cx, h * 0.24f))
                    }
                    Text(
                        text = "Tap to open your gift!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = WarmCream
                    )
                }
            }
        } else {
            // Burst of snowflakes AND delicious chocolate-chip cookies across the entire screen!
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val maxR = size.maxDimension * 0.65f
                val alpha = (1f - burstT * 0.92f).coerceIn(0f, 1f)
                particles.forEach { p ->
                    val dist = p.speed * maxR * burstT
                    val gravity = 180.dp.toPx() * burstT * burstT
                    val px = cx + cos(p.angle) * dist
                    val py = cy + sin(p.angle) * dist + gravity * 0.45f
                    val r = p.sizeDp.dp.toPx()
                    if (p.isCookie) {
                        // Cute chocolate chip cookie!
                        drawCircle(Color(0xFFD99B52).copy(alpha = alpha), r, Offset(px, py))
                        drawCircle(Color(0xFF925E28).copy(alpha = alpha), r * 0.82f, Offset(px, py), style = Stroke(1.4.dp.toPx()))
                        drawCircle(Color(0xFF451A03).copy(alpha = alpha), r * 0.20f, Offset(px - r * 0.34f, py - r * 0.20f))
                        drawCircle(Color(0xFF451A03).copy(alpha = alpha), r * 0.18f, Offset(px + r * 0.32f, py - r * 0.10f))
                        drawCircle(Color(0xFF451A03).copy(alpha = alpha), r * 0.19f, Offset(px - r * 0.06f, py + r * 0.36f))
                    } else {
                        drawCircle(Color.White.copy(alpha = alpha), r, Offset(px, py))
                    }
                }
            }
        }
    }
}
