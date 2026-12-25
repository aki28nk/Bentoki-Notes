package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SolarYellow
import com.example.util.LocalHaptics

/**
 * Tactile in-app built-in keyboard matching Bentoki Notes' rounded aesthetic.
 * Provides real per-key haptic vibration, Shift/Caps lock, Symbols toggle (?123 / =\<),
 * Backspace, Space, Enter, quick punctuation strip, and Globe switch back to the device keyboard.
 */
@Composable
fun BentokiBuiltinKeyboard(
    isDark: Boolean,
    onInsertText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onSwitchToSystemKeyboard: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    // 0 = lower, 1 = shift once, 2 = caps lock
    var shiftState by remember { mutableIntStateOf(0) }
    // 0 = letters, 1 = numbers/symbols, 2 = extra symbols
    var layer by remember { mutableIntStateOf(0) }

    val kbBg = if (isDark) Color(0xFF0E0E12) else Color(0xFFE5E2DA)
    val keyBg = if (isDark) Color(0xFF222229) else Color(0xFFFFFFFF)
    val fnKeyBg = if (isDark) Color(0xFF18181E) else Color(0xFFD1CDC2)
    val keyInk = if (isDark) Color.White else Color(0xFF141416)
    val borderCol = if (isDark) Color(0x18FFFFFF) else Color(0x14000000)

    val lettersRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val lettersRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val lettersRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    val symRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val symRow2 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    val symRow3 = listOf("*", "\"", "'", ":", ";", "!", "?")

    val extraRow1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△")
    val extraRow2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
    val extraRow3 = listOf("%", "©", "®", "™", "✓", "[", "]")

    val quickBar = listOf("•", "—", "?", "!", ",", ".", "\"", "'", "→")

    Surface(
        color = kbBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("bentoki_builtin_keyboard")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 5.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Quick punctuation / switch / hide top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                quickBar.forEach { sym ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(fnKeyBg.copy(alpha = 0.72f))
                            .clickable {
                                haptics.tick()
                                onInsertText(sym)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sym, color = keyInk.copy(alpha = 0.88f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(fnKeyBg)
                        .clickable {
                            haptics.tap()
                            onDismiss()
                        }
                        .testTag("builtin_kb_hide"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardHide, contentDescription = "Hide keyboard", tint = keyInk, modifier = Modifier.size(18.dp))
                }
            }

            // Row 1
            val r1 = when (layer) {
                1 -> symRow1
                2 -> extraRow1
                else -> lettersRow1
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                r1.forEach { ch ->
                    val label = if (layer == 0 && shiftState > 0) ch.uppercase() else ch
                    KbCharKey(
                        label = label,
                        bg = keyBg,
                        ink = keyInk,
                        border = borderCol,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tick()
                            onInsertText(label)
                            if (shiftState == 1) shiftState = 0
                        }
                    )
                }
            }

            // Row 2
            val r2 = when (layer) {
                1 -> symRow2
                2 -> extraRow2
                else -> lettersRow2
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (layer == 0) 14.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                r2.forEach { ch ->
                    val label = if (layer == 0 && shiftState > 0) ch.uppercase() else ch
                    KbCharKey(
                        label = label,
                        bg = keyBg,
                        ink = keyInk,
                        border = borderCol,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tick()
                            onInsertText(label)
                            if (shiftState == 1) shiftState = 0
                        }
                    )
                }
            }

            // Row 3 (Shift / Symbols + keys + Backspace)
            val r3 = when (layer) {
                1 -> symRow3
                2 -> extraRow3
                else -> lettersRow3
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (layer == 0) {
                    val shiftActive = shiftState > 0
                    val shiftBg by animateColorAsState(
                        if (shiftState == 2) SolarYellow else if (shiftActive) SolarYellow.copy(alpha = 0.25f) else fnKeyBg,
                        label = "shift_bg"
                    )
                    Surface(
                        onClick = {
                            haptics.toggle()
                            shiftState = (shiftState + 1) % 3
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = shiftBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.weight(1.45f).height(46.dp).testTag("builtin_kb_shift")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = if (shiftState == 2) "Caps lock on" else if (shiftState == 1) "Shift on" else "Shift",
                                tint = if (shiftState == 2) Color(0xFF141416) else if (shiftActive) SolarYellow else keyInk,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = {
                            haptics.tap()
                            layer = if (layer == 1) 2 else 1
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = fnKeyBg,
                        border = BorderStroke(1.dp, borderCol),
                        modifier = Modifier.weight(1.45f).height(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (layer == 1) "=\\<" else "?123", color = keyInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                r3.forEach { ch ->
                    val label = if (layer == 0 && shiftState > 0) ch.uppercase() else ch
                    KbCharKey(
                        label = label,
                        bg = keyBg,
                        ink = keyInk,
                        border = borderCol,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tick()
                            onInsertText(label)
                            if (shiftState == 1) shiftState = 0
                        }
                    )
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        onBackspace()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = fnKeyBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.weight(1.45f).height(46.dp).testTag("builtin_kb_backspace")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace", tint = keyInk, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Row 4 (?123, Globe switch to Device Keyboard, Space, ., Enter)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        haptics.tap()
                        layer = if (layer == 0) 1 else 0
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = fnKeyBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.weight(1.5f).height(46.dp).testTag("builtin_kb_symbols")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (layer == 0) "?123" else "ABC", color = keyInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    onClick = {
                        haptics.toggle()
                        onSwitchToSystemKeyboard()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = fnKeyBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("builtin_kb_switch_system")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Language, contentDescription = "Switch to device keyboard", tint = keyInk, modifier = Modifier.size(20.dp))
                    }
                }

                Surface(
                    onClick = {
                        haptics.tick()
                        onInsertText(" ")
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = keyBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.weight(4.2f).height(46.dp).testTag("builtin_kb_space")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Bentoki",
                            style = MaterialTheme.typography.labelMedium,
                            color = keyInk.copy(alpha = 0.45f)
                        )
                    }
                }

                KbCharKey(
                    label = ".",
                    bg = fnKeyBg,
                    ink = keyInk,
                    border = borderCol,
                    modifier = Modifier.weight(0.95f),
                    onClick = {
                        haptics.tick()
                        onInsertText(".")
                    }
                )

                Surface(
                    onClick = {
                        haptics.success()
                        onEnter()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = SolarYellow,
                    modifier = Modifier.weight(1.5f).height(46.dp).testTag("builtin_kb_enter")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "New line",
                            tint = Color(0xFF141416),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KbCharKey(
    label: String,
    bg: Color,
    ink: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "kb_key_scale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) SolarYellow.copy(alpha = 0.35f) else bg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
