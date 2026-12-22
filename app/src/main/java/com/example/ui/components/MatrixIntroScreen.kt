package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralTerracotta
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlayfairDisplay
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SolarYellow
import com.example.ui.theme.WarmCream
import com.example.util.LocalHaptics
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class MatrixColumn(
    val startOffsetRatio: Float,
    val speedFactor: Float,
    val trailLength: Int,
    val streamChars: List<String>,
    val wordSeed: Int
)

private val JAPANESE_MATRIX_WORDS = listOf(
    "記憶", "記録", "思考", "創造", "未来", "希望", "静寂", "集中",
    "知識", "自由", "宇宙", "時間", "芸術", "言葉", "書道", "設計",
    "ノート", "アイデア", "デザイン", "光", "夢", "心", "風", "空",
    "星", "月", "影", "音", "波", "森", "技術", "無限", "調和", "哲学"
)

private val JAPANESE_MATRIX_GLYPHS = listOf(
    "ア", "イ", "ウ", "エ", "オ", "カ", "キ", "ク", "ケ", "コ",
    "サ", "シ", "ス", "セ", "ソ", "タ", "チ", "ツ", "テ", "ト",
    "ナ", "ニ", "ヌ", "ネ", "ノ", "ハ", "ヒ", "フ", "ヘ", "ホ",
    "マ", "ミ", "ム", "メ", "モ", "ヤ", "ユ", "ヨ", "ラ", "リ",
    "ル", "レ", "ロ", "ワ", "ヲ", "ン", "記", "録", "思", "考",
    "夢", "光", "心", "空", "月", "星", "創", "造", "知", "恵"
)

private fun buildJapaneseStream(seed: Int): List<String> {
    val rng = Random(seed)
    val result = mutableListOf<String>()
    while (result.size < 46) {
        if (rng.nextFloat() < 0.42f) {
            val word = JAPANESE_MATRIX_WORDS[rng.nextInt(JAPANESE_MATRIX_WORDS.size)]
            word.forEach { ch -> result.add(ch.toString()) }
        } else {
            result.add(JAPANESE_MATRIX_GLYPHS[rng.nextInt(JAPANESE_MATRIX_GLYPHS.size)])
        }
    }
    return result
}

@Composable
fun MatrixIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHaptics.current
    var showWelcome by remember { mutableStateOf(false) }
    val welcomeAlpha = remember { Animatable(0f) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    val columns = remember {
        List(24) { idx ->
            val rng = Random(idx * 97 + 13)
            MatrixColumn(
                startOffsetRatio = -rng.nextFloat() * 1.1f,
                speedFactor = 0.62f + rng.nextFloat() * 1.05f,
                trailLength = 12 + rng.nextInt(14),
                streamChars = buildJapaneseStream(idx * 53 + 7),
                wordSeed = idx * 19
            )
        }
    }

    // Smooth monotonic clock driving top-to-bottom Matrix cascade
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs = (now - startNanos) / 1_000_000L
        }
    }

    // Let the Japanese Matrix rain play for ~5 seconds before transitioning to ONLY "Welcome"
    LaunchedEffect(Unit) {
        delay(5_000L)
        showWelcome = true
    }

    LaunchedEffect(showWelcome) {
        if (showWelcome) {
            welcomeAlpha.animateTo(1f, tween(1_600, easing = LinearEasing))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030604))
    ) {
        // Full-screen top-to-bottom random Japanese Matrix rain
        Canvas(modifier = Modifier.fillMaxSize()) {
            val colCount = columns.size
            val colW = size.width / colCount
            val fontSize = (colW * 0.86f).coerceIn(22f, 40f)
            val stepY = fontSize * 1.24f
            val speedSlow = if (showWelcome) 0.28f else 1.0f
            val tSec = elapsedMs / 1000f

            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textSize = fontSize
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                textAlign = android.graphics.Paint.Align.CENTER
            }

            for (c in 0 until colCount) {
                val col = columns[c]
                val x = c * colW + colW * 0.5f
                val travelSpan = size.height + col.trailLength * stepY + fontSize * 4f
                val baseSpeedPx = (size.height * 0.26f) * col.speedFactor * speedSlow
                val rawHead = (col.startOffsetRatio * size.height) + (tSec * baseSpeedPx)
                val headY = ((rawHead % travelSpan) + travelSpan) % travelSpan - fontSize * 2f

                // Slowly shimmer glyphs as they cascade down
                val flickerStep = ((elapsedMs / 130L) + col.wordSeed).toInt()

                for (i in 0 until col.trailLength) {
                    val y = headY - i * stepY
                    if (y < -fontSize || y > size.height + fontSize) continue

                    val ratio = 1f - (i.toFloat() / col.trailLength.toFloat())
                    val globalDim = if (showWelcome) 0.22f else 1f
                    val color = when {
                        i == 0 -> Color(0xFFEFFFF4).copy(alpha = 0.98f * globalDim)
                        i == 1 -> Color(0xFF79FFAD).copy(alpha = 0.92f * globalDim)
                        i == 2 -> Color(0xFF2FF57B).copy(alpha = 0.82f * globalDim)
                        else -> Color(0xFF00D65C).copy(alpha = (ratio * ratio * 0.78f) * globalDim)
                    }

                    paint.color = color.toArgb()
                    if (i == 0 && !showWelcome) {
                        paint.setShadowLayer(18f, 0f, 0f, Color(0xFF00FF6A).toArgb())
                    } else {
                        paint.clearShadowLayer()
                    }

                    val charIndex = if (i == 0) {
                        ((flickerStep + i) % col.streamChars.size + col.streamChars.size) % col.streamChars.size
                    } else {
                        ((col.wordSeed + i + ((rawHead / stepY).toInt())) % col.streamChars.size + col.streamChars.size) % col.streamChars.size
                    }
                    drawContext.canvas.nativeCanvas.drawText(col.streamChars[charIndex], x, y, paint)
                }
            }
        }

        // Subtle vignette so characters pop without harsh edges
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (showWelcome) {
                            listOf(Color(0xD9050608), Color(0xA6050608), Color(0xE6050608))
                        } else {
                            listOf(Color(0x66030604), Color(0x14030604), Color(0x7A030604))
                        }
                    )
                )
        )

        AnimatedContent(
            targetState = showWelcome,
            transitionSpec = { fadeIn(tween(800)) togetherWith fadeOut(tween(500)) },
            label = "matrix_to_welcome",
            modifier = Modifier.fillMaxSize()
        ) { isWelcome ->
            if (!isWelcome) {
                // Keep the screen purely the Japanese Matrix rain with only a subtle skip link
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    TextButton(
                        onClick = {
                            haptics.tap()
                            showWelcome = true
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("intro_skip_button")
                    ) {
                        Text(
                            text = "Skip",
                            color = Color(0xAA9EFFBE),
                            fontFamily = JetBrainsMono,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                // ONLY the clean Welcome screen after the Matrix cascade
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 28.dp, vertical = 32.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_moonship),
                            contentDescription = "Bentoki Notes Logo",
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(30.dp))
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Welcome",
                                fontFamily = PlayfairDisplay,
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium,
                                fontSize = 68.sp,
                                color = Color.White.copy(alpha = welcomeAlpha.value.coerceIn(0f, 1f)),
                                letterSpacing = (-1.5).sp
                            )
                            Canvas(
                                modifier = Modifier
                                    .width(240.dp)
                                    .height(10.dp)
                                    .align(Alignment.BottomCenter)
                            ) {
                                val p = Path().apply {
                                    moveTo(0f, size.height * 0.55f)
                                    quadraticTo(
                                        size.width * 0.5f,
                                        size.height * 1.15f,
                                        size.width * welcomeAlpha.value,
                                        size.height * 0.35f
                                    )
                                }
                                drawPath(
                                    p,
                                    brush = Brush.horizontalGradient(
                                        listOf(CoralTerracotta, SolarYellow, SageGreen, SkyBlue)
                                    ),
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "BENTOKI NOTES",
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            letterSpacing = 4.sp,
                            color = WarmCream.copy(alpha = 0.85f)
                        )
                    }

                    Button(
                        onClick = {
                            haptics.toggle()
                            onFinished()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(220.dp)
                            .height(54.dp)
                            .testTag("intro_continue_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmCream,
                            contentColor = Color(0xFF141414)
                        )
                    ) {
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
