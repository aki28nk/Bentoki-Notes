package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.NotoSansTamilFont
import com.example.ui.theme.SacramentoFont
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay
import kotlin.math.sin

private data class HelloGreeting(
    val text: String,
    val language: String,
    val useCursive: Boolean,
    val useTamil: Boolean = false,
    val fontSize: TextUnit = 86.sp,
    val accentColors: List<Color>
)

private val HELLO_GREETINGS = listOf(
    HelloGreeting(
        text = "hello",
        language = "English",
        useCursive = true,
        fontSize = 94.sp,
        accentColors = listOf(Color(0xFFFFFFFF), SkyBlue, Color(0xFFB794F4))
    ),
    HelloGreeting(
        text = "வணக்கம்",
        language = "தமிழ் • Tamil",
        useCursive = false,
        useTamil = true,
        fontSize = 52.sp,
        accentColors = listOf(SolarYellow, CoralTerracotta, Color(0xFFF5EED8))
    ),
    HelloGreeting(
        text = "こんにちは",
        language = "日本語 • Japanese",
        useCursive = false,
        fontSize = 56.sp,
        accentColors = listOf(Color(0xFFFF85A1), Color(0xFFFFFFFF), SkyBlue)
    ),
    HelloGreeting(
        text = "hallo",
        language = "Deutsch • German",
        useCursive = true,
        fontSize = 94.sp,
        accentColors = listOf(SolarYellow, SageGreen, Color(0xFFFFFFFF))
    ),
    HelloGreeting(
        text = "bonjour",
        language = "Français • French",
        useCursive = true,
        fontSize = 84.sp,
        accentColors = listOf(SkyBlue, Color(0xFFFFFFFF), Color(0xFFFF758F))
    ),
    HelloGreeting(
        text = "hola",
        language = "Español • Spanish",
        useCursive = true,
        fontSize = 94.sp,
        accentColors = listOf(CoralTerracotta, SolarYellow, Color(0xFFFFFFFF))
    ),
    HelloGreeting(
        text = "안녕하세요",
        language = "한국어 • Korean",
        useCursive = false,
        fontSize = 52.sp,
        accentColors = listOf(SkyBlue, Color(0xFFA78BFA), Color(0xFFFFFFFF))
    ),
    HelloGreeting(
        text = "नमस्ते",
        language = "हिन्दी • Hindi",
        useCursive = false,
        fontSize = 62.sp,
        accentColors = listOf(CoralTerracotta, SolarYellow, SageGreen)
    ),
    HelloGreeting(
        text = "ciao",
        language = "Italiano • Italian",
        useCursive = true,
        fontSize = 96.sp,
        accentColors = listOf(SageGreen, Color(0xFFFFFFFF), CoralTerracotta)
    ),
    HelloGreeting(
        text = "你好",
        language = "中文 • Chinese",
        useCursive = false,
        fontSize = 72.sp,
        accentColors = listOf(Color(0xFFFF5F6D), SolarYellow, Color(0xFFFFFFFF))
    ),
    HelloGreeting(
        text = "olá",
        language = "Português • Portuguese",
        useCursive = true,
        fontSize = 92.sp,
        accentColors = listOf(SageGreen, SolarYellow, SkyBlue)
    ),
    HelloGreeting(
        text = "مرحبا",
        language = "العربية • Arabic",
        useCursive = false,
        fontSize = 68.sp,
        accentColors = listOf(SolarYellow, Color(0xFFFFFFFF), SkyBlue)
    )
)

@Composable
fun MatrixIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    var showWelcome by remember { mutableStateOf(false) }
    val titleAlpha = remember { Animatable(0f) }
    var greetingIndex by remember { mutableIntStateOf(0) }
    val writeReveal = remember { Animatable(0f) }
    val strokeSweep = remember { Animatable(0f) }
    val continueInteraction = remember { MutableInteractionSource() }
    val continuePressed by continueInteraction.collectIsPressedAsState()
    val continueScale by animateFloatAsState(
        targetValue = if (continuePressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "intro_continue_scale"
    )

    val ambient = rememberInfiniteTransition(label = "hello_ambient")
    val haloPhase by ambient.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(5_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_phase"
    )
    val floatY by ambient.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hello_float"
    )

    // Full-screen white Japanese Matrix rain with bold app name for ~4.2 seconds
    LaunchedEffect(Unit) {
        titleAlpha.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        delay(3_350L)
        showWelcome = true
    }

    // Apple iPhone-style animated handwriting reveal cycling through multilingual greetings
    LaunchedEffect(showWelcome, greetingIndex) {
        if (showWelcome) {
            writeReveal.snapTo(0f)
            strokeSweep.snapTo(0f)
            writeReveal.animateTo(1f, tween(durationMillis = 1_150, easing = FastOutSlowInEasing))
            strokeSweep.animateTo(1f, tween(durationMillis = 700, easing = FastOutSlowInEasing))
            delay(1_350L)
            greetingIndex = (greetingIndex + 1) % HELLO_GREETINGS.size
        }
    }

    val currentGreeting = HELLO_GREETINGS[greetingIndex]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040406))
    ) {
        // Subtle ambient white Japanese Matrix rain (Intro ONLY)
        WhiteMatrixBackground(
            columnCount = 30,
            alphaMultiplier = if (showWelcome) 0.14f else 1.0f,
            speedMultiplier = if (showWelcome) 0.22f else 1.08f,
            glowEnabled = !showWelcome,
            inkColor = Color.White
        )

        // Atmospheric readability vignette / soft iridescent Apple-style aura on Welcome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (showWelcome) {
                        Brush.verticalGradient(
                            listOf(Color(0xF0040406), Color(0xD8040406), Color(0xF5040406))
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(Color(0xAD040406), Color(0x18040406), Color(0x55040406))
                        )
                    }
                )
        )

        AnimatedContent(
            targetState = showWelcome,
            transitionSpec = { fadeIn(tween(720)) togetherWith fadeOut(tween(420)) },
            label = "white_matrix_to_hello",
            modifier = Modifier.fillMaxSize()
        ) { isWelcome ->
            if (!isWelcome) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_bentoki_scratch_1798028715692),
                            contentDescription = "Bentoki Notes Logo",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "BENTOKI",
                            color = Color.White.copy(alpha = titleAlpha.value),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 6.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "NOTES",
                            color = Color.White.copy(alpha = (titleAlpha.value * 0.90f)),
                            fontFamily = JetBrainsMono,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    IosPillButton(
                        text = "Skip",
                        onClick = { showWelcome = true },
                        containerColor = Color(0x6616161B),
                        contentColor = Color.White,
                        borderColor = Color(0x40FFFFFF),
                        modifier = Modifier.align(Alignment.TopEnd),
                        testTag = "intro_skip_button"
                    )
                }
            } else {
                // Iconic Apple iPhone Setup "hello" screen — open OLED canvas, cycling cursive & global scripts
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    // Subtle breathing color aura behind the handwritten word
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pulseX = center.x + (sin(haloPhase.toDouble()).toFloat() * size.width * 0.08f)
                        val radius = size.minDimension * 0.56f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    currentGreeting.accentColors.first().copy(alpha = 0.14f),
                                    currentGreeting.accentColors.last().copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(pulseX, center.y * 0.94f),
                                radius = radius
                            ),
                            radius = radius,
                            center = Offset(pulseX, center.y * 0.94f)
                        )
                    }

                    // Minimal top brand emblem
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_bentoki_scratch_1798028715692),
                            contentDescription = "Bentoki Notes Logo",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "BENTOKI NOTES",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.5.sp,
                            color = WarmCream.copy(alpha = 0.72f)
                        )
                    }

                    // Center interactive multilingual handwritten "hello" stage
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .graphicsLayer { translationY = floatY }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptics.tick()
                                greetingIndex = (greetingIndex + 1) % HELLO_GREETINGS.size
                            }
                            .testTag("intro_hello_stage"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = currentGreeting,
                            transitionSpec = {
                                (fadeIn(tween(380)) + slideInVertically { it / 8 })
                                    .togetherWith(fadeOut(tween(300)) + slideOutVertically { -it / 8 })
                            },
                            label = "hello_language_switch"
                        ) { greet ->
                            val family: FontFamily = when {
                                greet.useCursive -> SacramentoFont
                                greet.useTamil -> NotoSansTamilFont
                                else -> FontFamily.SansSerif
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = greet.text,
                                        fontFamily = family,
                                        fontWeight = if (greet.useCursive) FontWeight.Normal else FontWeight.Light,
                                        fontSize = greet.fontSize,
                                        lineHeight = greet.fontSize * 1.18f,
                                        letterSpacing = if (greet.useCursive) 0.5.sp else (-0.5).sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .drawWithContent {
                                                val revealX = (size.width * writeReveal.value).coerceIn(0f, size.width)
                                                clipRect(left = 0f, top = 0f, right = revealX, bottom = size.height) {
                                                    this@drawWithContent.drawContent()
                                                }
                                            }
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Delicate animated handwriting ribbon flourish underneath
                                Canvas(
                                    modifier = Modifier
                                        .width(196.dp)
                                        .height(14.dp)
                                ) {
                                    val sweep = strokeSweep.value.coerceIn(0f, 1f)
                                    val startX = size.width * 0.08f
                                    val endX = startX + (size.width * 0.84f * sweep)
                                    if (sweep > 0.02f) {
                                        val p = Path().apply {
                                            moveTo(startX, size.height * 0.55f)
                                            quadraticTo(
                                                size.width * 0.5f,
                                                size.height * 1.05f,
                                                endX,
                                                size.height * 0.38f
                                            )
                                        }
                                        drawPath(
                                            p,
                                            brush = Brush.horizontalGradient(greet.accentColors),
                                            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    shape = CircleShape,
                                    color = Color(0x1FFFFFFF)
                                ) {
                                    Text(
                                        text = greet.language,
                                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                                        color = Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Subtle carousel dots showing global greetings cycle
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HELLO_GREETINGS.forEachIndexed { idx, _ ->
                                val active = idx == greetingIndex
                                Box(
                                    modifier = Modifier
                                        .height(4.dp)
                                        .width(if (active) 18.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White else Color.White.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }
                    }

                    // Bottom Apple-style clean action pill + tap hint
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tap the greeting to switch languages",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.45f)
                        )
                        Surface(
                            onClick = {
                                haptics.toggle()
                                onFinished()
                            },
                            interactionSource = continueInteraction,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = continueScale
                                    scaleY = continueScale
                                }
                                .width(224.dp)
                                .height(54.dp)
                                .testTag("intro_continue_button"),
                            shape = CircleShape,
                            color = Color.White,
                            contentColor = Color(0xFF141416),
                            shadowElevation = 10.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Continue",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
