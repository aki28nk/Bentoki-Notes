package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.random.Random

private data class WhiteMatrixColumn(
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
fun WhiteMatrixBackground(
    modifier: Modifier = Modifier,
    columnCount: Int = 22,
    alphaMultiplier: Float = 1f,
    speedMultiplier: Float = 1f,
    glowEnabled: Boolean = true,
    inkColor: Color = Color.White
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }

    val columns = remember(columnCount) {
        List(columnCount) { idx ->
            val rng = Random(idx * 97 + 13)
            WhiteMatrixColumn(
                startOffsetRatio = -rng.nextFloat() * 1.15f,
                speedFactor = 0.58f + rng.nextFloat() * 1.0f,
                trailLength = 11 + rng.nextInt(14),
                streamChars = buildJapaneseStream(idx * 53 + 7),
                wordSeed = idx * 19
            )
        }
    }

    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            elapsedMs = (now - startNanos) / 1_000_000L
        }
    }

    val matrixPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val colW = size.width / columnCount
        val fontSize = (colW * 0.82f).coerceIn(20f, 38f)
        val stepY = fontSize * 1.26f
        val tSec = elapsedMs / 1000f

        matrixPaint.textSize = fontSize
        val paint = matrixPaint

        for (c in 0 until columnCount) {
            val col = columns[c]
            val x = c * colW + colW * 0.5f
            val travelSpan = size.height + col.trailLength * stepY + fontSize * 4f
            val baseSpeedPx = (size.height * 0.24f) * col.speedFactor * speedMultiplier
            val rawHead = (col.startOffsetRatio * size.height) + (tSec * baseSpeedPx)
            val headY = ((rawHead % travelSpan) + travelSpan) % travelSpan - fontSize * 2f

            val flickerStep = ((elapsedMs / 140L) + col.wordSeed).toInt()

            for (i in 0 until col.trailLength) {
                val y = headY - i * stepY
                if (y < -fontSize || y > size.height + fontSize) continue

                val ratio = 1f - (i.toFloat() / col.trailLength.toFloat())
                val baseAlpha = when {
                    i == 0 -> 0.96f
                    i == 1 -> 0.78f
                    i == 2 -> 0.62f
                    else -> ratio * ratio * 0.58f
                }
                val finalAlpha = (baseAlpha * alphaMultiplier).coerceIn(0f, 1f)
                paint.color = inkColor.copy(alpha = finalAlpha).toArgb()
                if (i == 0 && glowEnabled) {
                    paint.setShadowLayer(16f, 0f, 0f, inkColor.copy(alpha = (0.75f * alphaMultiplier).coerceIn(0f, 1f)).toArgb())
                } else {
                    paint.clearShadowLayer()
                }

                val charIndex = if (i == 0) {
                    ((flickerStep + i) % col.streamChars.size + col.streamChars.size) % col.streamChars.size
                } else {
                    ((col.wordSeed + i + (rawHead / stepY).toInt()) % col.streamChars.size + col.streamChars.size) % col.streamChars.size
                }
                drawContext.canvas.nativeCanvas.drawText(col.streamChars[charIndex], x, y, paint)
            }
        }
    }
}
