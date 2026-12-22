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
import kotlinx.coroutines.Dispatchers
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 30L)
            track.release()
        } catch (_: Exception) {
        }
    }
}
