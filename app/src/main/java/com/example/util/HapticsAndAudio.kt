package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class HapticFeedbackManager(
    private val context: Context,
    var enabled: Boolean = true
) {
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun tick() = vibrate(10L, 65)
    fun tap() = vibrate(16L, 95)
    fun toggle() = vibrate(22L, 120)
    fun success() = vibratePattern(longArrayOf(0L, 18L, 45L, 28L), intArrayOf(0, 110, 0, 175))
    fun snapDelete() = vibratePattern(longArrayOf(0L, 30L, 35L, 18L, 25L, 12L), intArrayOf(0, 210, 0, 130, 0, 70))

    private fun vibrate(ms: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    private fun vibratePattern(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }
}

val LocalHaptics = staticCompositionLocalOf<HapticFeedbackManager> {
    error("LocalHaptics not provided")
}

object PageFlipSoundPlayer {
    suspend fun playPageFlip() = withContext(Dispatchers.IO) {
        try {
            val sampleRate = 22050
            val durationMs = 155
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            var lastFiltered = 0f
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val env = (sin(Math.PI * t).toFloat() * exp(-t * 2.1f))
                val white = Random.nextFloat() * 2f - 1f
                // Smooth band-pass feel resembling paper sliding across paper
                lastFiltered = lastFiltered * 0.72f + white * 0.28f
                val high = white - lastFiltered
                val sample = (high * 0.42f + lastFiltered * 0.58f) * env * 0.48f
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@withContext
            val bufferBytes = maxOf(pcm.size * 2, minBuf)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 30L)
            } finally {
                try { track.stop() } catch (_: Exception) {}
                try { track.release() } catch (_: Exception) {}
            }
        } catch (_: Exception) {
        }
    }
}

/**
 * Lightweight synthesized UI micro-sound effects (no external audio assets required).
 * Plays asynchronously on Dispatchers.IO and respects user preference toggle.
 */
object UiSoundPlayer {
    @Volatile
    var enabled: Boolean = true
    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun playClick() = playTone(freqStart = 760f, freqEnd = 420f, durationMs = 42, gain = 0.24f)

    suspend fun playBrushSelect() = playTone(freqStart = 440f, freqEnd = 680f, durationMs = 58, gain = 0.22f)

    suspend fun playStickyPop() = playTone(freqStart = 520f, freqEnd = 920f, durationMs = 82, gain = 0.28f)

    suspend fun playAiChime() = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext
        playNotes(
            notes = listOf(
                523.25f to 85,   // C5
                659.25f to 85,   // E5
                783.99f to 130   // G5
            ),
            gain = 0.20f
        )
    }

    fun playSaveChime(context: Context) {
        if (!enabled) return
        soundScope.launch {
            playNotes(
                notes = listOf(
                    523.25f to 70,  // C5
                    659.25f to 70,  // E5
                    1046.50f to 160 // C6
                ),
                gapMs = 14,
                gain = 0.22f
            )
        }
    }

    fun playLikePop() {
        if (!enabled) return
        soundScope.launch {
            playNotes(
                notes = listOf(
                    698.46f to 52,  // F5 quick pop
                    1046.50f to 62, // C6 sparkle
                    1318.51f to 110 // E6 shimmer
                ),
                gapMs = 10,
                gain = 0.20f
            )
        }
    }

    fun playTrashCrumple(context: Context) {
        if (!enabled) return
        soundScope.launch {
            playTrashCrumple()
        }
    }

    fun playCatMeow() {
        soundScope.launch {
            try {
                val sampleRate = 22050
                val durationMs = 410
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    // Melodic "mee-oww" formant contour: 460Hz -> 930Hz peak -> 490Hz glide
                    val pitch = when {
                        t < 0.28f -> {
                            val u = t / 0.28f
                            460f + 470f * sin(u * Math.PI * 0.5).toFloat()
                        }
                        else -> {
                            val u = (t - 0.28f) / 0.72f
                            930f - 440f * (u * u * (3f - 2f * u))
                        }
                    } + sin(2.0 * Math.PI * 6.5 * t).toFloat() * 14f
                    val env = sin(Math.PI * (t / 0.08f).coerceAtMost(1f)).toFloat() *
                        exp(-maxOf(0f, t - 0.22f) * 2.5f) *
                        (1f - t * 0.25f)
                    phase += (2.0 * Math.PI * pitch) / sampleRate
                    val nasal = sin(phase) * 0.54 + sin(phase * 2.0) * 0.30 + sin(phase * 3.0) * 0.16
                    val sample = nasal.toFloat() * env * 0.42f
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    fun playCatGrrrr() {
        soundScope.launch {
            try {
                val sampleRate = 22050
                val durationMs = 460
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                var phase = 0.0
                var lpNoise = 0f
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    val baseFreq = 92f - 16f * t
                    phase += (2.0 * Math.PI * baseFreq) / sampleRate
                    // 26 Hz feline trill flutter + gritty upper harmonics
                    val trill = 0.58f + 0.42f * sin(2.0 * Math.PI * 26.0 * t).toFloat()
                    val env = sin(Math.PI * (t / 0.12f).coerceAtMost(1f)).toFloat() *
                        exp(-maxOf(0f, t - 0.35f) * 2.8f)
                    val white = Random.nextFloat() * 2f - 1f
                    lpNoise = lpNoise * 0.80f + white * 0.20f
                    val growlHarm = sin(phase) * 0.45 + sin(phase * 2.0) * 0.32 + sin(phase * 3.0) * 0.18
                    val sample = ((growlHarm.toFloat() * 0.78f + lpNoise * 0.26f) * trill * env * 0.46f)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    fun playCatBigEye() {
        soundScope.launch {
            try {
                val sampleRate = 22050
                val durationMs = 270
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                var phase = 0.0
                var sparklePhase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    // Wide-eyed cartoon "BWOING-POP!" upward pitch jump + bright eye-shine sparkle
                    val popFreq = if (t < 0.55f) {
                        val u = t / 0.55f
                        320f + 1180f * (u * u)
                    } else {
                        1500f - 140f * ((t - 0.55f) / 0.45f)
                    }
                    phase += (2.0 * Math.PI * popFreq) / sampleRate
                    sparklePhase += (2.0 * Math.PI * 1975.5) / sampleRate
                    val popEnv = sin(Math.PI * (t / 0.06f).coerceAtMost(1f)).toFloat() * exp(-t * 3.6f)
                    val sparkleEnv = if (t > 0.42f) exp(-(t - 0.42f) * 9.5f) else 0f
                    val popWave = (sin(phase) * 0.74 + sin(phase * 2.0) * 0.26).toFloat() * popEnv
                    val sparkleWave = (sin(sparklePhase) * 0.65 + sin(sparklePhase * 1.5) * 0.35).toFloat() * sparkleEnv
                    val sample = (popWave * 0.38f + sparkleWave * 0.28f)
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun playTrashCrumple() = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext
        try {
            val sampleRate = 22050
            val durationMs = 180
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            var lp = 0f
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                // Three quick crinkle bursts like crumpled paper dropping into a can
                val burst = when {
                    t < 0.28f -> sin(Math.PI * (t / 0.28f)).toFloat()
                    t < 0.62f -> sin(Math.PI * ((t - 0.28f) / 0.34f)).toFloat() * 0.8f
                    else -> exp(-(t - 0.62f) * 8f) * 0.55f
                }
                val noise = Random.nextFloat() * 2f - 1f
                lp = lp * 0.55f + noise * 0.45f
                val crinkle = (noise - lp) * 0.68f + lp * 0.32f
                val thud = if (t > 0.6f) sin(2.0 * Math.PI * 115.0 * (t - 0.6f)).toFloat() * exp(-(t - 0.6f) * 14f) * 0.45f else 0f
                val sample = (crinkle * burst * 0.36f + thud)
                pcm[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeAndPlay(pcm, sampleRate, durationMs)
        } catch (_: Exception) {
        }
    }

    private suspend fun playTone(
        freqStart: Float,
        freqEnd: Float,
        durationMs: Int,
        gain: Float
    ) = withContext(Dispatchers.IO) {
        if (!enabled) return@withContext
        try {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val freq = freqStart + (freqEnd - freqStart) * t
                val env = (1f - t) * exp(-t * 3.8f)
                phase += (2.0 * Math.PI * freq) / sampleRate
                val sample = sin(phase).toFloat() * env * gain
                pcm[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writeAndPlay(pcm, sampleRate, durationMs)
        } catch (_: Exception) {
        }
    }

    private fun playNotes(notes: List<Pair<Float, Int>>, gapMs: Int = 22, gain: Float) {
        try {
            val sampleRate = 22050
            val totalMs = notes.sumOf { it.second + gapMs }
            val totalSamples = (sampleRate * totalMs) / 1000
            val pcm = ShortArray(totalSamples)
            var cursor = 0
            for ((freq, durMs) in notes) {
                val count = (sampleRate * durMs) / 1000
                var phase = 0.0
                for (i in 0 until count) {
                    if (cursor >= pcm.size) break
                    val t = i.toFloat() / count.coerceAtLeast(1)
                    val env = sin(Math.PI * t.coerceAtMost(0.15f) / 0.15f).toFloat().coerceAtMost(1f) *
                        exp(-t * 3.2f)
                    phase += (2.0 * Math.PI * freq) / sampleRate
                    val bell = (sin(phase) * 0.72 + sin(phase * 2.0) * 0.28).toFloat()
                    val sample = bell * env * gain
                    pcm[cursor++] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                cursor += (sampleRate * gapMs) / 1000
            }
            writeAndPlay(pcm, sampleRate, totalMs)
        } catch (_: Exception) {
        }
    }

    private fun writeAndPlay(pcm: ShortArray, sampleRate: Int, durationMs: Int) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0 || pcm.isEmpty()) return
        val bufferBytes = maxOf(pcm.size * 2, minBuf)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
        } finally {
            try { track.stop() } catch (_: Exception) {}
            try { track.release() } catch (_: Exception) {}
        }
    }
}

