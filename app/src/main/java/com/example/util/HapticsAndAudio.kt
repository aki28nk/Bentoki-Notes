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
                val durationMs = 640
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val f1 = BiquadFormant()
                val f2 = BiquadFormant()
                val f3 = BiquadFormant()
                var phase = 0.0
                var lpNoise = 0f
                val raw = FloatArray(numSamples)
                var maxAbs = 0.001f

                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    // Real cat "Meee-aaa-owww" pitch inflection (~430 -> 790 -> 490 Hz) with vibrato
                    val f0 = when {
                        t < 0.16f -> 430f + (t / 0.16f) * 210f
                        t < 0.42f -> 640f + sin(((t - 0.16f) / 0.26f) * Math.PI * 0.5).toFloat() * 155f
                        else -> {
                            val u = (t - 0.42f) / 0.58f
                            795f - 305f * (u * u * (3f - 2f * u))
                        }
                    } + sin(2.0 * Math.PI * 6.2 * t).toFloat() * 13f

                    phase += f0 / sampleRate
                    val cyc = phase - kotlin.math.floor(phase)
                    // Asymmetric glottal pulse (rich harmonic source similar to LF glottal model)
                    val glottal = if (cyc < 0.72) {
                        val u = cyc / 0.72
                        sin(Math.PI * u).toFloat() * 0.85f + (0.5f - u.toFloat()) * 0.45f
                    } else {
                        -0.25f * sin(Math.PI * (cyc - 0.72) / 0.28).toFloat()
                    }

                    val breath = Random.nextFloat() * 2f - 1f
                    lpNoise = lpNoise * 0.65f + breath * 0.35f
                    val breathAmount = if (t < 0.14f) 0.16f else 0.05f
                    val excitation = glottal + (breath - lpNoise) * breathAmount

                    // Vowel articulation sweep: /m-i/ -> /a/ -> /o-u/
                    val form1 = when {
                        t < 0.16f -> 380f + (t / 0.16f) * 240f
                        t < 0.48f -> 620f + ((t - 0.16f) / 0.32f) * 390f
                        else -> 1010f - ((t - 0.48f) / 0.52f) * 530f
                    }
                    val form2 = when {
                        t < 0.16f -> 1850f + (t / 0.16f) * 220f
                        t < 0.48f -> 2070f - ((t - 0.16f) / 0.32f) * 720f
                        else -> 1350f - ((t - 0.48f) / 0.52f) * 440f
                    }
                    val form3 = 2850f - t * 320f

                    if (i % 16 == 0) {
                        f1.configureBandpass(form1, 6.2f, sampleRate.toFloat())
                        f2.configureBandpass(form2, 8.0f, sampleRate.toFloat())
                        f3.configureBandpass(form3, 10.5f, sampleRate.toFloat())
                    }

                    val filtered = f1.process(excitation) * 0.90f +
                        f2.process(excitation) * 0.56f +
                        f3.process(excitation) * 0.24f +
                        excitation * 0.10f

                    val attack = (t / 0.07f).coerceIn(0f, 1f)
                    val release = ((1f - t) / 0.22f).coerceIn(0f, 1f)
                    val env = sin(attack * Math.PI * 0.5).toFloat() *
                        sin(release * Math.PI * 0.5).toFloat() *
                        (1f - 0.18f * maxOf(0f, t - 0.45f))
                    val s = filtered * env
                    raw[i] = s
                    val a = kotlin.math.abs(s)
                    if (a > maxAbs) maxAbs = a
                }
                val norm = 0.84f / maxAbs
                for (i in 0 until numSamples) {
                    pcm[i] = (raw[i] * norm * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs, useMediaVolume = true)
            } catch (_: Exception) {
            }
        }
    }

    fun playCatGrrrr() {
        soundScope.launch {
            try {
                val sampleRate = 22050
                val durationMs = 680
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val f1 = BiquadFormant().apply { configureBandpass(280f, 4.5f, sampleRate.toFloat()) }
                val f2 = BiquadFormant().apply { configureBandpass(840f, 5.5f, sampleRate.toFloat()) }
                val hissFilter = BiquadFormant().apply { configureBandpass(2350f, 2.2f, sampleRate.toFloat()) }
                var phase = 0.0
                val raw = FloatArray(numSamples)
                var maxAbs = 0.001f

                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    // Throaty feline growl with 25Hz arytenoid trill + aspirated hiss edge
                    val trill = 0.55f + 0.45f * sin(2.0 * Math.PI * 25.0 * t).toFloat()
                    val f0 = 86f - 18f * t + sin(2.0 * Math.PI * 25.0 * t).toFloat() * 7f
                    phase += f0 / sampleRate
                    val cyc = phase - kotlin.math.floor(phase)
                    val glottal = (1.0 - 2.0 * cyc).toFloat() * 0.7f + sin(2.0 * Math.PI * cyc).toFloat() * 0.3f
                    val breath = Random.nextFloat() * 2f - 1f
                    val throaty = f1.process(glottal) * 0.95f + f2.process(glottal) * 0.55f
                    val snarlHiss = hissFilter.process(breath) * (0.28f + 0.25f * sin(Math.PI * t).toFloat())
                    val env = sin((t / 0.10f).coerceIn(0f, 1f) * Math.PI * 0.5).toFloat() *
                        sin(((1f - t) / 0.18f).coerceIn(0f, 1f) * Math.PI * 0.5).toFloat()
                    val s = (throaty * trill + snarlHiss) * env
                    raw[i] = s
                    val a = kotlin.math.abs(s)
                    if (a > maxAbs) maxAbs = a
                }
                val norm = 0.84f / maxAbs
                for (i in 0 until numSamples) {
                    pcm[i] = (raw[i] * norm * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs, useMediaVolume = true)
            } catch (_: Exception) {
            }
        }
    }

    fun playCatBigEye() {
        soundScope.launch {
            try {
                val sampleRate = 22050
                val durationMs = 460
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val f1 = BiquadFormant()
                val f2 = BiquadFormant()
                var phase = 0.0
                val raw = FloatArray(numSamples)
                var maxAbs = 0.001f

                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    // Classic feline rolled "mrrrp-OW?!" curious wide-eyed chirp
                    val isTrillPart = t < 0.30f
                    val f0 = if (isTrillPart) {
                        480f + (t / 0.30f) * 260f
                    } else {
                        val u = (t - 0.30f) / 0.70f
                        740f + 460f * sin(u * Math.PI * 0.65).toFloat()
                    }
                    phase += f0 / sampleRate
                    val cyc = phase - kotlin.math.floor(phase)
                    val glottal = if (cyc < 0.68) sin(Math.PI * cyc / 0.68).toFloat() else -0.35f
                    val trillMod = if (isTrillPart) (0.60f + 0.40f * sin(2.0 * Math.PI * 31.0 * t).toFloat()) else 1f
                    if (i % 16 == 0) {
                        val form1 = if (isTrillPart) 540f else 620f + ((t - 0.30f) / 0.70f) * 500f
                        val form2 = if (isTrillPart) 1650f else 1750f + ((t - 0.30f) / 0.70f) * 520f
                        f1.configureBandpass(form1, 6.5f, sampleRate.toFloat())
                        f2.configureBandpass(form2, 8.2f, sampleRate.toFloat())
                    }
                    val breath = (Random.nextFloat() * 2f - 1f) * 0.07f
                    val exc = glottal + breath
                    val shaped = f1.process(exc) * 0.90f + f2.process(exc) * 0.55f + exc * 0.10f
                    val env = sin((t / 0.06f).coerceIn(0f, 1f) * Math.PI * 0.5).toFloat() *
                        sin(((1f - t) / 0.20f).coerceIn(0f, 1f) * Math.PI * 0.5).toFloat()
                    val s = shaped * trillMod * env
                    raw[i] = s
                    val a = kotlin.math.abs(s)
                    if (a > maxAbs) maxAbs = a
                }
                val norm = 0.84f / maxAbs
                for (i in 0 until numSamples) {
                    pcm[i] = (raw[i] * norm * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writeAndPlay(pcm, sampleRate, durationMs, useMediaVolume = true)
            } catch (_: Exception) {
            }
        }
    }

    private class BiquadFormant {
        private var b0 = 1f
        private var b1 = 0f
        private var b2 = 0f
        private var a1 = 0f
        private var a2 = 0f
        private var x1 = 0f
        private var x2 = 0f
        private var y1 = 0f
        private var y2 = 0f

        fun configureBandpass(centerHz: Float, q: Float, sampleRate: Float) {
            val omega = (2.0 * Math.PI * centerHz.coerceIn(60f, sampleRate * 0.42f) / sampleRate)
            val sinW = sin(omega)
            val cosW = kotlin.math.cos(omega)
            val alpha = sinW / (2.0 * q.coerceAtLeast(0.5f))
            val a0 = 1.0 + alpha
            b0 = (alpha / a0).toFloat()
            b1 = 0f
            b2 = (-alpha / a0).toFloat()
            a1 = (-2.0 * cosW / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
        }

        fun process(input: Float): Float {
            val y = b0 * input + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = input
            y2 = y1
            y1 = if (y.isFinite()) y else 0f
            return y1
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

    private fun writeAndPlay(
        pcm: ShortArray,
        sampleRate: Int,
        durationMs: Int,
        useMediaVolume: Boolean = false
    ) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0 || pcm.isEmpty()) return
        val bufferBytes = maxOf(pcm.size * 2, minBuf)
        val usage = if (useMediaVolume) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        val contentType = if (useMediaVolume) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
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

