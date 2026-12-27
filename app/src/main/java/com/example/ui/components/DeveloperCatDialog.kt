package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.MintCream
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import com.example.util.UiSoundPlayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val DEVELOPER_UNLOCK_CODE = "nkiscute28"

private const val GRID_COLS = 48
private const val GRID_ROWS = 22

private enum class CatMood {
    IDLE,
    CURIOUS,
    PURRING,
    SLEEPY,
    SKEPTICAL,
    BIG_EYES,
    UNLOCKED
}

private data class AsciiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var glyph: Char,
    var age: Float,
    var maxAge: Float,
    var role: Byte
)

// Color roles for per-cell multi-tone CRT phosphor shading
private const val ROLE_EMPTY: Byte = 0
private const val ROLE_SHADOW: Byte = 1
private const val ROLE_FUR: Byte = 2
private const val ROLE_FUR_LIGHT: Byte = 3
private const val ROLE_NOSE_EAR: Byte = 4
private const val ROLE_EYE_IRIS: Byte = 5
private const val ROLE_SPARK: Byte = 6
private const val ROLE_WHISKER: Byte = 7
private const val ROLE_TAIL: Byte = 8
private const val ROLE_FLOOR: Byte = 9
private const val ROLE_PARTICLE: Byte = 10
private const val ROLE_ALERT: Byte = 11

@Composable
fun DeveloperCatDialog(
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()

    var codeInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var isUnlocked by remember { mutableStateOf(false) }
    var purrUntilSec by remember { mutableFloatStateOf(-1f) }
    var startledUntilSec by remember { mutableFloatStateOf(-1f) }
    var bigEyesUntilSec by remember { mutableFloatStateOf(-1f) }
    var typingUntilSec by remember { mutableFloatStateOf(-1f) }
    var lastInteractionSec by remember { mutableFloatStateOf(0f) }

    // Smooth gaze target (-1f..1f) driven by touch/drag or organic idle curiosity
    var gazeTargetX by remember { mutableFloatStateOf(0f) }
    var gazeTargetY by remember { mutableFloatStateOf(0f) }
    var isUserAiming by remember { mutableStateOf(false) }
    var smoothGazeX by remember { mutableFloatStateOf(0f) }
    var smoothGazeY by remember { mutableFloatStateOf(0f) }

    // Simulation clock driven by display refresh
    var simTime by remember { mutableFloatStateOf(0f) }
    var nextBlinkAt by remember { mutableFloatStateOf(2.4f) }
    var blinkStartAt by remember { mutableFloatStateOf(-10f) }
    var doubleBlinkPending by remember { mutableStateOf(false) }

    var leftEarTwitchStart by remember { mutableFloatStateOf(-10f) }
    var rightEarTwitchStart by remember { mutableFloatStateOf(-10f) }
    var nextEarTwitchAt by remember { mutableFloatStateOf(1.9f) }

    var lastParticleSpawn by remember { mutableFloatStateOf(0f) }
    var petCount by remember { mutableIntStateOf(0) }
    var catSoundStep by remember { mutableIntStateOf(0) }
    var statusRippleText by remember { mutableStateOf<String?>(null) }
    var statusRippleStamp by remember { mutableLongStateOf(0L) }

    val particles = remember { mutableStateListOf<AsciiParticle>() }

    val screenShakeX = remember { Animatable(0f) }
    val pulseScale = remember { Animatable(1f) }

    // Subtle background CRT scan & matrix shimmer phase
    val infiniteTransition = rememberInfiniteTransition(label = "neko_crt_bg")
    val scanOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_line"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    // Precompute muted vertical terminal rain columns
    val rainSeeds = remember {
        val rng = Random(2811)
        List(16) { idx ->
            floatArrayOf(
                if (idx < 8) idx * 0.055f + 0.015f else 0.985f - (idx - 8) * 0.055f,
                rng.nextFloat(),
                0.08f + rng.nextFloat() * 0.14f,
                (6 + rng.nextInt(9)).toFloat()
            )
        }
    }

    // 60fps real-time simulation loop (renders cat ASCII at smooth responsive cadence)
    LaunchedEffect(Unit) {
        var lastFrame = withFrameNanos { it }
        var lastRainTick = 0f
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrame = now
            simTime += dt

            // Organic blinking state machine
            if (simTime >= nextBlinkAt && simTime > blinkStartAt + 0.35f) {
                blinkStartAt = simTime
                if (doubleBlinkPending) {
                    doubleBlinkPending = false
                    nextBlinkAt = simTime + 2.8f + Random.nextFloat() * 3.2f
                } else {
                    val doDouble = Random.nextFloat() < 0.28f
                    if (doDouble) {
                        doubleBlinkPending = true
                        nextBlinkAt = simTime + 0.34f
                    } else {
                        nextBlinkAt = simTime + 2.6f + Random.nextFloat() * 3.4f
                    }
                }
            }

            // Independent ear twitches
            if (simTime >= nextEarTwitchAt) {
                val pick = Random.nextInt(3)
                if (pick == 0 || pick == 2) leftEarTwitchStart = simTime
                if (pick == 1 || pick == 2) rightEarTwitchStart = simTime + if (pick == 2) 0.08f else 0f
                nextEarTwitchAt = simTime + 2.2f + Random.nextFloat() * 3.8f
            }

            // Idle wandering gaze when user isn't dragging
            if (!isUserAiming) {
                if (simTime < typingUntilSec) {
                    gazeTargetX = sin(simTime * 2.1f) * 0.32f
                    gazeTargetY = 0.85f
                } else {
                    gazeTargetX = sin(simTime * 0.62f) * 0.65f + sin(simTime * 1.43f) * 0.25f
                    gazeTargetY = sin(simTime * 0.44f + 1.2f) * 0.42f
                }
            }

            // Smooth spring-like pupil interpolation
            val gazeLerp = (dt * 7.5f).coerceIn(0f, 1f)
            smoothGazeX += (gazeTargetX - smoothGazeX) * gazeLerp
            smoothGazeY += (gazeTargetY - smoothGazeY) * gazeLerp

            // Update floating ASCII particle pool
            val moodNow = when {
                isUnlocked -> CatMood.UNLOCKED
                simTime < bigEyesUntilSec -> CatMood.BIG_EYES
                simTime < startledUntilSec -> CatMood.SKEPTICAL
                simTime < purrUntilSec -> CatMood.PURRING
                simTime < typingUntilSec -> CatMood.CURIOUS
                simTime - lastInteractionSec > 8.5f -> CatMood.SLEEPY
                else -> CatMood.IDLE
            }

            val spawnInterval = when (moodNow) {
                CatMood.UNLOCKED -> 0.07f
                CatMood.BIG_EYES -> 0.14f
                CatMood.PURRING -> 0.16f
                CatMood.SKEPTICAL -> 0.18f
                CatMood.SLEEPY -> 0.85f
                else -> 0.65f
            }

            if (simTime - lastParticleSpawn >= spawnInterval && particles.size < 28) {
                lastParticleSpawn = simTime
                when (moodNow) {
                    CatMood.UNLOCKED -> {
                        val glyphs = charArrayOf('*', '+', '✦', 'o', '^', '♥', '♪')
                        particles.add(
                            AsciiParticle(
                                x = 8f + Random.nextFloat() * 32f,
                                y = 4f + Random.nextFloat() * 14f,
                                vx = (Random.nextFloat() - 0.5f) * 6.5f,
                                vy = -(4.5f + Random.nextFloat() * 5.0f),
                                glyph = glyphs[Random.nextInt(glyphs.size)],
                                age = 0f,
                                maxAge = 1.2f + Random.nextFloat() * 0.8f,
                                role = if (Random.nextBoolean()) ROLE_SPARK else ROLE_EYE_IRIS
                            )
                        )
                    }
                    CatMood.PURRING -> {
                        val glyphs = charArrayOf('♥', '~', '♪', '*', '°')
                        particles.add(
                            AsciiParticle(
                                x = 10f + Random.nextFloat() * 20f,
                                y = 5f + Random.nextFloat() * 6f,
                                vx = (Random.nextFloat() - 0.5f) * 2.2f,
                                vy = -(2.4f + Random.nextFloat() * 2.0f),
                                glyph = glyphs[Random.nextInt(glyphs.size)],
                                age = 0f,
                                maxAge = 1.6f + Random.nextFloat() * 0.8f,
                                role = if (Random.nextBoolean()) ROLE_NOSE_EAR else ROLE_EYE_IRIS
                            )
                        )
                    }
                    CatMood.SLEEPY -> {
                        particles.add(
                            AsciiParticle(
                                x = 27f + Random.nextFloat() * 3f,
                                y = 6f,
                                vx = 1.6f,
                                vy = -2.1f,
                                glyph = if (Random.nextBoolean()) 'z' else 'Z',
                                age = 0f,
                                maxAge = 2.4f,
                                role = ROLE_PARTICLE
                            )
                        )
                    }
                    CatMood.SKEPTICAL -> {
                        particles.add(
                            AsciiParticle(
                                x = 10f + Random.nextFloat() * 20f,
                                y = 4f,
                                vx = (Random.nextFloat() - 0.5f) * 4.0f,
                                vy = -3.0f,
                                glyph = if (Random.nextBoolean()) '!' else '#',
                                age = 0f,
                                maxAge = 0.9f,
                                role = ROLE_ALERT
                            )
                        )
                    }
                    CatMood.BIG_EYES -> {
                        val glyphs = charArrayOf('O', '✦', '!', '°', '*')
                        particles.add(
                            AsciiParticle(
                                x = 9f + Random.nextFloat() * 24f,
                                y = 5f + Random.nextFloat() * 4f,
                                vx = (Random.nextFloat() - 0.5f) * 4.8f,
                                vy = -(3.4f + Random.nextFloat() * 2.2f),
                                glyph = glyphs[Random.nextInt(glyphs.size)],
                                age = 0f,
                                maxAge = 1.1f,
                                role = ROLE_SPARK
                            )
                        )
                    }
                    else -> {
                        val glyphs = charArrayOf('·', '.', '˙', '*')
                        particles.add(
                            AsciiParticle(
                                x = 2f + Random.nextFloat() * 44f,
                                y = 18f + Random.nextFloat() * 3f,
                                vx = (Random.nextFloat() - 0.5f) * 0.8f,
                                vy = -(0.8f + Random.nextFloat() * 1.1f),
                                glyph = glyphs[Random.nextInt(glyphs.size)],
                                age = 0f,
                                maxAge = 2.8f + Random.nextFloat() * 2.0f,
                                role = ROLE_PARTICLE
                            )
                        )
                    }
                }
            }

            // Advance particles
            val iter = particles.listIterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.age += dt
                if (p.age >= p.maxAge || p.y < 0f || p.x < 0f || p.x >= GRID_COLS) {
                    iter.remove()
                } else {
                    p.x += p.vx * dt + sin(simTime * 2.8f + p.y) * 0.45f * dt
                    p.y += p.vy * dt
                }
            }

            // Soften stale status ripple
            if (statusRippleText != null && System.currentTimeMillis() - statusRippleStamp > 1600L) {
                statusRippleText = null
            }

            // Just keep a tiny reference to avoid compiler optimizing out
            if (simTime - lastRainTick > 0.2f) lastRainTick = simTime
        }
    }

    val activeMood = when {
        isUnlocked -> CatMood.UNLOCKED
        simTime < bigEyesUntilSec -> CatMood.BIG_EYES
        simTime < startledUntilSec -> CatMood.SKEPTICAL
        simTime < purrUntilSec -> CatMood.PURRING
        simTime < typingUntilSec -> CatMood.CURIOUS
        simTime - lastInteractionSec > 8.5f -> CatMood.SLEEPY
        else -> CatMood.IDLE
    }

    val primaryGlowColor by animateColorAsState(
        targetValue = when (activeMood) {
            CatMood.UNLOCKED -> MintCream
            CatMood.BIG_EYES -> Color(0xFF7CE8FF)
            CatMood.PURRING -> SolarYellow
            CatMood.SKEPTICAL -> CoralTerracotta
            CatMood.SLEEPY -> Color(0xFF8FB8D8)
            CatMood.CURIOUS -> Color(0xFFD2F57E)
            CatMood.IDLE -> SageGreen
        },
        animationSpec = tween(420),
        label = "mood_glow"
    )

    val moodBadgeText = when (activeMood) {
        CatMood.UNLOCKED -> "ACCESS GRANTED · CELEBRATING"
        CatMood.BIG_EYES -> "O_O BIG EYE · WIDE AWAKE!"
        CatMood.PURRING -> "*PURRRR…* · PETTED ×$petCount"
        CatMood.SKEPTICAL -> "ALERT · GRRRR!"
        CatMood.SLEEPY -> "NAP MODE · ZZZ"
        CatMood.CURIOUS -> "TRACKING · WATCHING INPUT"
        CatMood.IDLE -> "IDLE · TAP FOR CAT SOUND ♪"
    }

    fun triggerMoodSoundClick() {
        if (isUnlocked) return
        lastInteractionSec = simTime
        val currentStep = catSoundStep % 3
        catSoundStep = (catSoundStep + 1) % 3
        when (currentStep) {
            0 -> {
                startledUntilSec = -1f
                bigEyesUntilSec = -1f
                purrUntilSec = simTime + 2.2f
                statusRippleText = "MEOW~! ♪  ·  NEXT: GRRRR"
                UiSoundPlayer.playCatMeow()
                haptics.tap()
            }
            1 -> {
                purrUntilSec = -1f
                bigEyesUntilSec = -1f
                startledUntilSec = simTime + 2.0f
                statusRippleText = "GRRRR…!  ·  NEXT: BIG EYE"
                UiSoundPlayer.playCatGrrrr()
                haptics.snapDelete()
                scope.launch {
                    val offsets = listOf(-10f, 10f, -7f, 7f, -4f, 4f, 0f)
                    for (ox in offsets) {
                        screenShakeX.animateTo(ox, tween(35))
                    }
                }
            }
            else -> {
                purrUntilSec = -1f
                startledUntilSec = -1f
                bigEyesUntilSec = simTime + 2.4f
                statusRippleText = "O_O BIG EYE!!  ·  NEXT: MEOW"
                UiSoundPlayer.playCatBigEye()
                haptics.success()
            }
        }
        statusRippleStamp = System.currentTimeMillis()
        scope.launch {
            pulseScale.snapTo(0.91f)
            pulseScale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 440f))
        }
        repeat(6) { idx ->
            particles.add(
                AsciiParticle(
                    x = 11f + idx * 4f + Random.nextFloat() * 2f,
                    y = 5f + Random.nextFloat() * 3f,
                    vx = (Random.nextFloat() - 0.5f) * 5.2f,
                    vy = -(3.4f + Random.nextFloat() * 2.5f),
                    glyph = when (currentStep) {
                        0 -> if (idx % 2 == 0) '♪' else '♥'
                        1 -> if (idx % 2 == 0) '!' else '#'
                        else -> if (idx % 2 == 0) 'O' else '✦'
                    },
                    age = 0f,
                    maxAge = 1.3f,
                    role = when (currentStep) {
                        0 -> ROLE_NOSE_EAR
                        1 -> ROLE_ALERT
                        else -> ROLE_SPARK
                    }
                )
            )
        }
    }

    fun triggerPet() {
        if (isUnlocked) return
        petCount += 1
        lastInteractionSec = simTime
        bigEyesUntilSec = -1f
        startledUntilSec = -1f
        purrUntilSec = simTime + 2.6f
        when (petCount % 3) {
            1 -> {
                statusRippleText = "*mee-oww!* ♥"
                UiSoundPlayer.playCatMeow()
            }
            2 -> {
                statusRippleText = "*mrrrp-ow?!*"
                UiSoundPlayer.playCatBigEye()
            }
            else -> {
                statusRippleText = "*grrrr-purr…*"
                UiSoundPlayer.playCatGrrrr()
            }
        }
        statusRippleStamp = System.currentTimeMillis()
        haptics.tap()
        scope.launch {
            pulseScale.snapTo(0.95f)
            pulseScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
        }
        // Instant burst of hearts/sparkles
        repeat(5) { idx ->
            particles.add(
                AsciiParticle(
                    x = 12f + idx * 4f + Random.nextFloat() * 2f,
                    y = 6f + Random.nextFloat() * 3f,
                    vx = (Random.nextFloat() - 0.5f) * 5.0f,
                    vy = -(3.6f + Random.nextFloat() * 2.8f),
                    glyph = if (idx % 2 == 0) '♥' else '*',
                    age = 0f,
                    maxAge = 1.4f + Random.nextFloat() * 0.5f,
                    role = if (idx % 2 == 0) ROLE_NOSE_EAR else ROLE_SPARK
                )
            )
        }
    }

    fun attemptUnlock() {
        if (isUnlocked) return
        lastInteractionSec = simTime
        if (codeInput.trim() == DEVELOPER_UNLOCK_CODE) {
            isUnlocked = true
            errorMsg = null
            statusRippleText = "ACCESS GRANTED! MEOW!"
            statusRippleStamp = System.currentTimeMillis()
            haptics.success()
            scope.launch {
                pulseScale.snapTo(0.92f)
                pulseScale.animateTo(1.06f, spring(dampingRatio = 0.4f, stiffness = 360f))
                pulseScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 260f))
                delay(1150L)
                onUnlocked()
            }
        } else {
            startledUntilSec = simTime + 1.8f
            errorMsg = "Wrong code. The cat blinked skeptically."
            statusRippleText = "*hiss-blink*"
            statusRippleStamp = System.currentTimeMillis()
            haptics.tap()
            scope.launch {
                val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
                for (ox in offsets) {
                    screenShakeX.animateTo(ox, tween(40))
                }
            }
        }
    }

    // Compute blink amount: 0 = open, 1 = fully closed
    val blinkProgress = (simTime - blinkStartAt).let { t ->
        if (t < 0f || t > 0.24f) 0f
        else sin((t / 0.24f) * PI).toFloat()
    }
    val leftEarTwitch = (simTime - leftEarTwitchStart).let { t ->
        if (t < 0f || t > 0.26f) 0f else sin((t / 0.26f) * PI * 2f).toFloat()
    }
    val rightEarTwitch = (simTime - rightEarTwitchStart).let { t ->
        if (t < 0f || t > 0.26f) 0f else sin((t / 0.26f) * PI * 2f).toFloat()
    }

    val asciiFrameTick = (simTime * 24f).toInt()
    val renderedAscii = remember(
        asciiFrameTick,
        activeMood,
        (smoothGazeX * 10f).toInt(),
        (smoothGazeY * 10f).toInt(),
        (blinkProgress * 10f).toInt(),
        (leftEarTwitch * 10f).toInt(),
        (rightEarTwitch * 10f).toInt(),
        particles.size
    ) {
        buildRealisticCatAscii(
            time = simTime,
            mood = activeMood,
            gazeX = smoothGazeX,
            gazeY = smoothGazeY,
            blink = blinkProgress,
            leftEarTwitch = leftEarTwitch,
            rightEarTwitch = rightEarTwitch,
            particles = particles,
            accentColor = primaryGlowColor
        )
    }

    Dialog(
        onDismissRequest = { if (!isUnlocked) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF030507),
                            Color(0xFF060E0D),
                            Color(0xFF040709)
                        )
                    )
                )
        ) {
            val isLandscape = maxWidth > maxHeight
            val totalW = maxWidth
            val totalH = maxHeight

            // Layer 1: Ambient radial phosphor aura + subtle falling terminal rain + CRT scanlines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val glowCenter = if (isLandscape) {
                    Offset(w * 0.32f, h * 0.48f)
                } else {
                    Offset(w * 0.50f, h * 0.38f)
                }
                val glowRadius = minOf(w, h) * 0.62f * glowPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlowColor.copy(alpha = if (isUnlocked) 0.26f else 0.14f),
                            primaryGlowColor.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )

                // Soft far-edge matrix-like phosphor streaks for full-screen depth
                for (seed in rainSeeds) {
                    val x = seed[0] * w
                    val phase = (seed[1] + simTime * seed[2]) % 1.3f - 0.15f
                    val streakLen = seed[3] * (h * 0.018f)
                    val topY = phase * h - streakLen
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                primaryGlowColor.copy(alpha = 0.11f),
                                primaryGlowColor.copy(alpha = 0.22f)
                            ),
                            startY = topY,
                            endY = topY + streakLen
                        ),
                        start = Offset(x, topY),
                        end = Offset(x, topY + streakLen),
                        strokeWidth = 2f
                    )
                }

                // Subtle CRT scanlines
                val lineStep = 10f
                var y = (scanOffset * lineStep)
                while (y < h) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.022f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                    y += lineStep
                }

                // Moving faint CRT sweep band
                val sweepY = ((scanOffset * 1.15f) - 0.08f) * h
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryGlowColor.copy(alpha = 0.035f),
                            Color.Transparent
                        ),
                        startY = sweepY - 60f,
                        endY = sweepY + 60f
                    ),
                    topLeft = Offset(0f, sweepY - 60f),
                    size = androidx.compose.ui.geometry.Size(w, 120f)
                )
            }

            // Layer 2: Interactive main layout (portrait stacked or landscape split)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .offset { IntOffset(screenShakeX.value.roundToInt(), 0) }
            ) {
                // Top terminal header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color(0xFF0E1614).copy(alpha = 0.85f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, primaryGlowColor.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = primaryGlowColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "NEKO.SYS // DEV_HATCH",
                                color = WarmCream.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("developer_cat_close_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close developer cat screen",
                                tint = WarmCream,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (isLandscape) {
                    // Landscape side-by-side layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        AsciiCatStage(
                            annotatedAscii = renderedAscii,
                            moodBadge = moodBadgeText,
                            rippleText = statusRippleText,
                            accentColor = primaryGlowColor,
                            pulseScale = pulseScale.value,
                            availableWidth = totalW * 0.56f,
                            availableHeight = totalH * 0.72f,
                            onMoodBadgeClick = ::triggerMoodSoundClick,
                            onPet = ::triggerPet,
                            onGazeChange = { nx, ny, aiming ->
                                isUserAiming = aiming
                                if (aiming) {
                                    lastInteractionSec = simTime
                                    gazeTargetX = nx
                                    gazeTargetY = ny
                                }
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .fillMaxHeight()
                        )
                        DeveloperUnlockDock(
                            codeInput = codeInput,
                            onCodeChange = {
                                codeInput = it
                                errorMsg = null
                                lastInteractionSec = simTime
                                typingUntilSec = simTime + 2.5f
                            },
                            showPassword = showPassword,
                            onTogglePassword = { showPassword = !showPassword },
                            errorMsg = errorMsg,
                            isUnlocked = isUnlocked,
                            accentColor = primaryGlowColor,
                            onDismiss = onDismiss,
                            onUnlock = ::attemptUnlock,
                            modifier = Modifier
                                .weight(0.95f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    // Portrait full-screen hero layout
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        AsciiCatStage(
                            annotatedAscii = renderedAscii,
                            moodBadge = moodBadgeText,
                            rippleText = statusRippleText,
                            accentColor = primaryGlowColor,
                            pulseScale = pulseScale.value,
                            availableWidth = totalW - 24.dp,
                            availableHeight = (totalH * 0.50f).coerceAtLeast(240.dp),
                            onMoodBadgeClick = ::triggerMoodSoundClick,
                            onPet = ::triggerPet,
                            onGazeChange = { nx, ny, aiming ->
                                isUserAiming = aiming
                                if (aiming) {
                                    lastInteractionSec = simTime
                                    gazeTargetX = nx
                                    gazeTargetY = ny
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )

                        DeveloperUnlockDock(
                            codeInput = codeInput,
                            onCodeChange = {
                                codeInput = it
                                errorMsg = null
                                lastInteractionSec = simTime
                                typingUntilSec = simTime + 2.5f
                            },
                            showPassword = showPassword,
                            onTogglePassword = { showPassword = !showPassword },
                            errorMsg = errorMsg,
                            isUnlocked = isUnlocked,
                            accentColor = primaryGlowColor,
                            onDismiss = onDismiss,
                            onUnlock = ::attemptUnlock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .padding(bottom = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AsciiCatStage(
    annotatedAscii: AnnotatedString,
    moodBadge: String,
    rippleText: String?,
    accentColor: Color,
    pulseScale: Float,
    availableWidth: androidx.compose.ui.unit.Dp,
    availableHeight: androidx.compose.ui.unit.Dp,
    onMoodBadgeClick: () -> Unit,
    onPet: () -> Unit,
    onGazeChange: (Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Dynamically fit 48 monospace chars wide x 22 lines tall cleanly inside any screen ratio
    val fontSizeByWidth = (availableWidth.value / (GRID_COLS * 0.64f))
    val fontSizeByHeight = (availableHeight.value / (GRID_ROWS * 1.24f))
    val fontSizeSp: TextUnit = minOf(fontSizeByWidth, fontSizeByHeight).coerceIn(7.5f, 18.5f).sp
    val lineHeightSp: TextUnit = (fontSizeSp.value * 1.12f).sp

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { _ -> onPet() }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val nx = ((pos.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = ((pos.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        onGazeChange(nx, ny, true)
                    },
                    onDrag = { change, _ ->
                        val nx = ((change.position.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = ((change.position.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        onGazeChange(nx, ny, true)
                    },
                    onDragEnd = { onGazeChange(0f, 0f, false) },
                    onDragCancel = { onGazeChange(0f, 0f, false) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Live clickable state readout chip (cycles Meow -> Grrrr -> Big Eye sound)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color(0xFF0A1210).copy(alpha = 0.78f))
                    .border(1.dp, accentColor.copy(alpha = 0.44f), CircleShape)
                    .clickable(
                        onClickLabel = "Play ASCII cat sound effect",
                        onClick = onMoodBadgeClick
                    )
                    .testTag("developer_cat_mood_text")
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = rippleText ?: moodBadge,
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.7.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Huge ultra-animated multi-tone ASCII cat
            Box(
                modifier = Modifier
                    .offset(y = ((1f - pulseScale) * 16f).dp),
                contentAlignment = Alignment.Center
            ) {
                // Soft glow back-shadow copy for phosphor bloom
                Text(
                    text = annotatedAscii.text,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor.copy(alpha = 0.12f)
                    ),
                    softWrap = false,
                    maxLines = GRID_ROWS,
                    modifier = Modifier.offset(y = 1.5.dp)
                )
                // Crisp multi-colored foreground ASCII rig
                Text(
                    text = annotatedAscii,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    softWrap = false,
                    maxLines = GRID_ROWS
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Tap cat or mood above for real cat sounds  ·  Drag gaze",
                color = WarmCream.copy(alpha = 0.52f),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.3.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeveloperUnlockDock(
    codeInput: String,
    onCodeChange: (String) -> Unit,
    showPassword: Boolean,
    onTogglePassword: () -> Unit,
    errorMsg: String?,
    isUnlocked: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF0C1212).copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = if (isUnlocked) 0.78f else 0.32f)),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isUnlocked) "Developer Mode Unlocked!" else "Developer Mode Knocked!",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp
                ),
                color = if (isUnlocked) accentColor else SolarYellow
            )
            Text(
                text = if (isUnlocked) {
                    "Purrfect! Opening Developer Options right now…"
                } else {
                    "Meow! You found the secret cat hatch. Enter the developer code to reveal Developer Options."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFC9CDD3)
            )
            OutlinedTextField(
                value = codeInput,
                onValueChange = onCodeChange,
                enabled = !isUnlocked,
                label = { Text("Developer code") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = onTogglePassword) {
                        Icon(
                            imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showPassword) "Hide code" else "Show code",
                            tint = WarmCream.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onUnlock() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_code_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = WarmCream,
                    unfocusedTextColor = WarmCream,
                    disabledTextColor = accentColor,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedLabelColor = accentColor,
                    unfocusedLabelColor = Color(0x99FFFFFF),
                    cursorColor = accentColor
                )
            )
            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg,
                    color = Color(0xFFFF9E94),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isUnlocked,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .alpha(if (isUnlocked) 0.4f else 1f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WarmCream)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = onUnlock,
                    enabled = !isUnlocked,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("developer_code_unlock_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF0E1412),
                        disabledContainerColor = accentColor.copy(alpha = 0.85f),
                        disabledContentColor = Color(0xFF0E1412)
                    )
                ) {
                    Text(
                        text = if (isUnlocked) "Unlocked" else "Unlock",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Procedural 48x22 realistic ASCII cat rig with independent breathing chest,
 * articulated sine-wave tail, eye pupil gaze tracking, natural blinking,
 * ear twitches, swaying whiskers, kneading paws, mood reactions, and particles.
 */
private fun buildRealisticCatAscii(
    time: Float,
    mood: CatMood,
    gazeX: Float,
    gazeY: Float,
    blink: Float,
    leftEarTwitch: Float,
    rightEarTwitch: Float,
    particles: List<AsciiParticle>,
    accentColor: Color
): AnnotatedString {
    val chars = Array(GRID_ROWS) { CharArray(GRID_COLS) { ' ' } }
    val roles = Array(GRID_ROWS) { ByteArray(GRID_COLS) { ROLE_EMPTY } }

    fun putChar(x: Int, y: Int, c: Char, role: Byte) {
        if (x in 0 until GRID_COLS && y in 0 until GRID_ROWS && c != ' ') {
            chars[y][x] = c
            roles[y][x] = role
        }
    }

    fun putStr(x: Int, y: Int, s: String, role: Byte) {
        for (i in s.indices) {
            putChar(x + i, y, s[i], role)
        }
    }

    // Core kinematic motion signals
    val breath = sin(time * (if (mood == CatMood.PURRING) 4.2f else if (mood == CatMood.SLEEPY) 1.1f else 1.85f))
    val purrVib = if (mood == CatMood.PURRING) (sin(time * 42f) * 0.45f).roundToInt() else 0
    val jumpDy = when (mood) {
        CatMood.UNLOCKED -> -(abs(sin(time * 6.5f)) * 2.0f).roundToInt()
        CatMood.BIG_EYES -> -1
        else -> 0
    }
    val headShiftX = when (mood) {
        CatMood.SKEPTICAL -> (sin(time * 32f) * 0.7f).roundToInt()
        CatMood.CURIOUS -> (gazeX * 0.8f).roundToInt()
        else -> 0
    } + purrVib
    val headShiftY = (if (breath > 0.65f) -1 else 0) + jumpDy + if (mood == CatMood.SLEEPY) 1 else 0
    val bodyShiftY = jumpDy

    val cx = 19 // Horizontal center of the cat

    // 1. Soft floor shadow horizon (row 20-21)
    val shadowWidth = if (jumpDy < 0) 20 else 28
    val shadowLeft = cx - shadowWidth / 2
    for (sx in shadowLeft..(shadowLeft + shadowWidth)) {
        val edge = minOf(sx - shadowLeft, (shadowLeft + shadowWidth) - sx)
        val ch = when {
            edge < 2 -> '.'
            edge < 5 -> '_'
            else -> '˜'
        }
        putChar(sx, 20, if (ch == '˜') '~' else ch, ROLE_FLOOR)
    }

    // 2. Articulated sinuous tail behind/beside right haunch (parametric wave!)
    val tailSpeed = when (mood) {
        CatMood.UNLOCKED -> 5.8f
        CatMood.BIG_EYES -> 7.2f
        CatMood.PURRING -> 3.8f
        CatMood.SKEPTICAL -> 9.0f
        CatMood.SLEEPY -> 0.85f
        else -> 2.1f
    }
    val tailAmp = when (mood) {
        CatMood.UNLOCKED -> 2.6f
        CatMood.BIG_EYES -> 2.0f
        CatMood.PURRING -> 2.2f
        CatMood.SKEPTICAL -> 1.1f
        CatMood.SLEEPY -> 0.8f
        else -> 1.8f
    }
    val isPuffed = mood == CatMood.SKEPTICAL || mood == CatMood.BIG_EYES
    val tailRole = if (isPuffed) ROLE_ALERT else ROLE_TAIL
    val tailSamples = 30
    for (i in 0..tailSamples) {
        val u = i / tailSamples.toFloat() // 0 = root attached to hip, 1 = tip
        val baseX = cx + 8f + u * 13.5f
        val baseY = (18f + bodyShiftY) - (u * u) * 11.2f + sin(u * PI).toFloat() * 1.6f
        val wave = sin(time * tailSpeed - u * 4.4f) * tailAmp * (0.35f + u * 0.9f)
        val tx = (baseX + wave + cos(time * tailSpeed * 0.7f - u * 3f) * u * 1.3f).roundToInt()
        val ty = (baseY + sin(time * tailSpeed * 0.6f - u * 3.8f) * u * 1.1f).roundToInt()

        val glyph = when {
            isPuffed -> if (i % 2 == 0) '#' else '%'
            u < 0.25f -> '@'
            u < 0.62f -> '#'
            u < 0.86f -> ':'
            else -> if (sin(time * 4f) > 0f) '°' else '*'
        }
        putChar(tx, ty, glyph, tailRole)
        if (u < 0.68f || isPuffed) {
            putChar(tx + 1, ty, if (isPuffed) '%' else if (u < 0.4f) '#' else ':', ROLE_SHADOW)
        }
        if (isPuffed && u > 0.15f) {
            putChar(tx - 1, ty, '%', ROLE_SHADOW)
        }
    }

    // 3. Seated cat body with breathing chest expansion (symmetric around cx = 19)
    val expand = if (breath > 0.35f) 1 else 0
    val by = bodyShiftY
    putStr(cx - 10, 13 + by, "  ,-''::::::::::''-.  ", ROLE_FUR)
    putStr(
        cx - 11 - expand,
        14 + by,
        if (expand > 0) " /::::..  ::::::  ..::::\\ " else " /::::.. :::::: ..::::\\ ",
        ROLE_FUR
    )
    putStr(
        cx - 12 - expand,
        15 + by,
        if (expand > 0) "|:::::::  .::==::.  :::::::|" else "|::::::  .::==::.  ::::::|",
        ROLE_FUR
    )
    putStr(cx - 12, 16 + by, "|::::::  :::  :::  ::::::|", ROLE_FUR)
    putStr(cx - 12, 17 + by, "|:::::\\::| |  | |::/:::::|", ROLE_FUR)
    putStr(cx - 12, 18 + by, "|::::::\\:| |  | |:/::::::|", ROLE_FUR)

    // Subtle chest fur highlight
    putStr(cx - 2, 14 + by, "::::::", ROLE_FUR_LIGHT)
    putStr(cx - 2, 15 + by, ":*::*:", ROLE_FUR_LIGHT)
    putStr(cx - 1, 16 + by, "::::", ROLE_FUR_LIGHT)

    // Front paws with subtle alternating kneading animation
    val knead = if (mood == CatMood.PURRING || mood == CatMood.UNLOCKED) sin(time * 7.2f) else 0f
    val leftPawLift = if (knead > 0.45f) -1 else 0
    val rightPawLift = if (knead < -0.45f) -1 else 0
    putStr(cx - 11, 19 + by, "\\:::", ROLE_SHADOW)
    putStr(cx - 7, 19 + by + leftPawLift, "(m,m)", ROLE_WHISKER)
    putStr(cx + 3, 19 + by + rightPawLift, "(m,m)", ROLE_WHISKER)
    putStr(cx + 8, 19 + by, ":::/", ROLE_SHADOW)

    // 4. Ears (independently twitching + flattened airplane ears when skeptical)
    val hx = cx + headShiftX
    val hy = headShiftY
    val isAirplane = mood == CatMood.SKEPTICAL

    val lEarDx = if (isAirplane) -2 else (leftEarTwitch * 1.1f).roundToInt()
    val rEarDx = if (isAirplane) 2 else (rightEarTwitch * 1.1f).roundToInt()
    val lEarDy = if (isAirplane) 1 else if (abs(leftEarTwitch) > 0.4f) -1 else 0
    val rEarDy = if (isAirplane) 1 else if (abs(rightEarTwitch) > 0.4f) -1 else 0

    // Left ear (centered above hx - 7)
    if (isAirplane) {
        putStr(hx - 11 + lEarDx, 2 + hy + lEarDy, "__/\\", ROLE_FUR)
        putStr(hx - 10, 3 + hy, "/:oo:\\", ROLE_NOSE_EAR)
    } else {
        putStr(hx - 8 + lEarDx, 1 + hy + lEarDy, "/\\", ROLE_FUR_LIGHT)
        putStr(hx - 9 + lEarDx, 2 + hy + lEarDy, "/::\\", ROLE_FUR)
        putStr(hx - 10, 3 + hy, "/:", ROLE_FUR)
        putStr(hx - 8, 3 + hy, "oo", ROLE_NOSE_EAR)
        putStr(hx - 6, 3 + hy, ":\\", ROLE_FUR)
        putStr(hx - 10, 4 + hy, "/:", ROLE_FUR)
        putStr(hx - 8, 4 + hy, "^^", ROLE_NOSE_EAR)
        putStr(hx - 6, 4 + hy, ":\\", ROLE_FUR)
    }

    // Right ear (centered above hx + 8)
    if (isAirplane) {
        putStr(hx + 8 + rEarDx, 2 + hy + rEarDy, "/\\__", ROLE_FUR)
        putStr(hx + 5, 3 + hy, "/:oo:\\", ROLE_NOSE_EAR)
    } else {
        putStr(hx + 7 + rEarDx, 1 + hy + rEarDy, "/\\", ROLE_FUR_LIGHT)
        putStr(hx + 6 + rEarDx, 2 + hy + rEarDy, "/::\\", ROLE_FUR)
        putStr(hx + 5, 3 + hy, "/:", ROLE_FUR)
        putStr(hx + 7, 3 + hy, "oo", ROLE_NOSE_EAR)
        putStr(hx + 9, 3 + hy, ":\\", ROLE_FUR)
        putStr(hx + 5, 4 + hy, "/:", ROLE_FUR)
        putStr(hx + 7, 4 + hy, "^^", ROLE_NOSE_EAR)
        putStr(hx + 9, 4 + hy, ":\\", ROLE_FUR)
    }

    // 5. Rounded head contour & tabby forehead markings (exact 28-char axis hx - 13 .. hx + 14)
    putStr(hx - 4, 4 + hy, "_________", ROLE_FUR_LIGHT)
    putStr(hx - 11, 5 + hy, "/::::..  '~~~~'  ..::::\\", ROLE_FUR)
    putStr(hx - 12, 6 + hy, "|::::..   ||  ||   ..::::|", ROLE_FUR)
    putStr(hx - 1, 5 + hy, "~~~~", ROLE_SHADOW)
    putStr(hx - 2, 6 + hy, "||  ||", ROLE_SHADOW)
    putStr(hx - 13, 7 + hy, "|::::  .----.  .----.  ::::|", ROLE_FUR)
    putStr(hx - 13, 8 + hy, "|:::  /      \\/      \\  :::|", ROLE_FUR)
    putStr(hx - 13, 9 + hy, "|::: |       ||       | :::|", ROLE_FUR)
    putStr(hx - 13, 10 + hy, "|:::: \\______/\\______/ ::::|", ROLE_FUR)
    putStr(hx - 12, 11 + hy, "\\::::..    /  \\    ..::::/", ROLE_FUR)
    putStr(hx - 11, 12 + hy, "\\:::::'._        _.'::::/", ROLE_FUR)

    // 6. Cheek fluff & asymmetrically swaying whiskers
    val wSway = sin(time * 2.4f)
    val wTop = if (wSway > 0.45f) "~" else "-"
    val wBot = if (wSway < -0.45f) "~" else "-"
    putStr(hx - 18, 8 + hy, "$wTop$wTop$wTop~~", ROLE_WHISKER)
    putStr(hx - 19, 9 + hy, "------", ROLE_WHISKER)
    putStr(hx - 18, 10 + hy, "$wBot$wBot$wBot~~", ROLE_WHISKER)

    putStr(hx + 15, 8 + hy, "~~$wTop$wTop$wTop", ROLE_WHISKER)
    putStr(hx + 15, 9 + hy, "------", ROLE_WHISKER)
    putStr(hx + 15, 10 + hy, "~~$wBot$wBot$wBot", ROLE_WHISKER)

    // 7. Expressive animated eyes inside 7-char sockets (left: hx-7..hx-1, right: hx+2..hx+8)
    val leftEyeCenterX = hx - 4
    val rightEyeCenterX = hx + 5
    val eyeY = 9 + hy
    val pDx = (gazeX * 1.4f).roundToInt().coerceIn(-1, 1)
    val pDy = if (gazeY < -0.55f) -1 else 0

    when {
        mood == CatMood.UNLOCKED || mood == CatMood.PURRING -> {
            // Joyful crescent cat eyes
            putStr(leftEyeCenterX - 2, eyeY - 1, " __ ", ROLE_EYE_IRIS)
            putStr(leftEyeCenterX - 2, eyeY, "/^^\\", ROLE_EYE_IRIS)

            putStr(rightEyeCenterX - 2, eyeY - 1, " __ ", ROLE_EYE_IRIS)
            putStr(rightEyeCenterX - 2, eyeY, "/^^\\", ROLE_EYE_IRIS)
            // Soft blushing cheeks!
            putStr(hx - 10, 10 + hy, "///", ROLE_NOSE_EAR)
            putStr(hx + 8, 10 + hy, "///", ROLE_NOSE_EAR)
        }
        mood == CatMood.BIG_EYES -> {
            // Giant wide-open startled glowing eyes!
            putStr(leftEyeCenterX - 2, eyeY - 1, "/OOO\\", ROLE_EYE_IRIS)
            putChar(leftEyeCenterX - 1, eyeY - 1, '*', ROLE_SPARK)
            putStr(leftEyeCenterX - 2, eyeY, "\\(O)/", ROLE_EYE_IRIS)
            putChar(leftEyeCenterX, eyeY, '✦', ROLE_SPARK)

            putStr(rightEyeCenterX - 2, eyeY - 1, "/OOO\\", ROLE_EYE_IRIS)
            putChar(rightEyeCenterX - 1, eyeY - 1, '*', ROLE_SPARK)
            putStr(rightEyeCenterX - 2, eyeY, "\\(O)/", ROLE_EYE_IRIS)
            putChar(rightEyeCenterX, eyeY, '✦', ROLE_SPARK)
        }
        mood == CatMood.SKEPTICAL -> {
            // Narrowed skeptical airplane-ear glare
            putStr(leftEyeCenterX - 2, eyeY - 1, "\\____", ROLE_ALERT)
            putStr(leftEyeCenterX - 2, eyeY, "(--) ", ROLE_ALERT)
            putStr(rightEyeCenterX - 2, eyeY - 1, "____/", ROLE_ALERT)
            putStr(rightEyeCenterX - 2, eyeY, " (--) ", ROLE_ALERT)
        }
        mood == CatMood.SLEEPY || blink > 0.72f -> {
            // Calm closed eyes (slow trust blink or nap)
            putStr(leftEyeCenterX - 2, eyeY, "~=== ", ROLE_FUR_LIGHT)
            putStr(rightEyeCenterX - 2, eyeY, " ===~", ROLE_FUR_LIGHT)
        }
        blink > 0.30f -> {
            // Half-closed mid-blink frame
            putStr(leftEyeCenterX - 2, eyeY - 1, " ____", ROLE_FUR_LIGHT)
            putStr(leftEyeCenterX - 2, eyeY, "(=oo=)", ROLE_EYE_IRIS)
            putStr(rightEyeCenterX - 2, eyeY - 1, "____ ", ROLE_FUR_LIGHT)
            putStr(rightEyeCenterX - 2, eyeY, "(=oo=)", ROLE_EYE_IRIS)
        }
        else -> {
            // Wide luminous eyes tracking user's finger or ambient fireflies!
            val irisStr = if (mood == CatMood.CURIOUS) "(@*@)" else "(o*o)"
            val lx = (leftEyeCenterX - 2 + pDx).coerceIn(hx - 7, hx - 5)
            val rx = (rightEyeCenterX - 2 + pDx).coerceIn(hx + 2, hx + 4)
            putStr(lx, eyeY + pDy, irisStr, ROLE_EYE_IRIS)
            putChar(lx + 2, eyeY + pDy, '*', ROLE_SPARK)
            putStr(rx, eyeY + pDy, irisStr, ROLE_EYE_IRIS)
            putChar(rx + 2, eyeY + pDy, '*', ROLE_SPARK)
        }
    }

    // 8. Pink triangular nose & animated mouth
    putStr(hx, 11 + hy, "▼", ROLE_NOSE_EAR)
    val mouthStr = when (mood) {
        CatMood.UNLOCKED -> "╰w╯"
        CatMood.BIG_EYES -> " O "
        CatMood.PURRING -> "╰ω╯"
        CatMood.SKEPTICAL -> "╭─╮"
        CatMood.SLEEPY -> " ─ "
        CatMood.CURIOUS -> if (sin(time * 3f) > 0.5f) " o " else " w "
        CatMood.IDLE -> " w "
    }
    putStr(hx - 1, 12 + hy, mouthStr, ROLE_NOSE_EAR)

    // 9. Overlay floating ASCII particle pool
    for (p in particles) {
        val px = p.x.roundToInt()
        val py = p.y.roundToInt()
        if (px in 0 until GRID_COLS && py in 0 until GRID_ROWS) {
            if (chars[py][px] == ' ' || p.role == ROLE_SPARK || p.role == ROLE_NOSE_EAR) {
                chars[py][px] = p.glyph
                roles[py][px] = p.role
            }
        }
    }

    // 10. Convert grid into multi-tone AnnotatedString with compact SpanStyle runs
    val palette = when (mood) {
        CatMood.UNLOCKED -> arrayOf(
            Color.Transparent,            // 0 empty
            Color(0xFF4D8A78),            // 1 shadow
            MintCream,                    // 2 fur
            Color(0xFFEFFFF9),            // 3 fur light
            Color(0xFFFF9B88),            // 4 nose/ear
            SolarYellow,                  // 5 eye iris
            Color.White,                  // 6 spark
            Color(0xFFD8FFF0),            // 7 whisker
            SageGreen,                    // 8 tail
            Color(0xFF285549),            // 9 floor
            accentColor.copy(alpha = 0.85f), // 10 particle
            CoralTerracotta               // 11 alert
        )
        CatMood.SKEPTICAL -> arrayOf(
            Color.Transparent,
            Color(0xFF6B3E3A),
            Color(0xFFDCA69E),
            Color(0xFFF5D0C9),
            Color(0xFFFF8878),
            Color(0xFFFFA870),
            Color(0xFFFFEFEA),
            Color(0xFFE5B4AC),
            CoralTerracotta,
            Color(0xFF452424),
            CoralTerracotta.copy(alpha = 0.8f),
            Color(0xFFFF7A6A)
        )
        CatMood.BIG_EYES -> arrayOf(
            Color.Transparent,
            Color(0xFF2B6073),
            Color(0xFF8BE2FA),
            Color(0xFFE6FAFF),
            Color(0xFFFF9B88),
            Color(0xFF7CE8FF),
            Color.White,
            Color(0xFFCFF4FF),
            Color(0xFF56C9EC),
            Color(0xFF1F3C47),
            Color(0xFF7CE8FF).copy(alpha = 0.85f),
            CoralTerracotta
        )
        else -> arrayOf(
            Color.Transparent,
            Color(0xFF486F4D),            // 1 shadow
            if (mood == CatMood.PURRING) Color(0xFFD7EB7A) else SageGreen, // 2 fur
            if (mood == CatMood.PURRING) Color(0xFFFFF4B8) else Color(0xFFDCF6A4), // 3 fur light
            Color(0xFFF1917B),            // 4 nose / inner ear / hearts
            if (mood == CatMood.SLEEPY) Color(0xFFA9CDE3) else SolarYellow, // 5 eye iris
            Color(0xFFFFFEF5),            // 6 bright catchlight
            Color(0xFFD0ECAC),            // 7 whiskers / paws
            if (mood == CatMood.PURRING) SolarYellow.copy(alpha = 0.9f) else Color(0xFFA2D96A), // 8 tail
            Color(0xFF2C4A36),            // 9 floor shadow
            accentColor.copy(alpha = 0.65f), // 10 ambient dust / zzz
            CoralTerracotta               // 11 alert
        )
    }

    return buildAnnotatedString {
        for (y in 0 until GRID_ROWS) {
            val rowChars = chars[y]
            val rowRoles = roles[y]
            var x = 0
            while (x < GRID_COLS) {
                val role = rowRoles[x]
                val start = x
                while (x < GRID_COLS && rowRoles[x] == role) x++
                val slice = String(rowChars, start, x - start)
                if (role == ROLE_EMPTY) {
                    append(slice)
                } else {
                    pushStyle(SpanStyle(color = palette[role.toInt()]))
                    append(slice)
                    pop()
                }
            }
            if (y < GRID_ROWS - 1) append('\n')
        }
    }
}
