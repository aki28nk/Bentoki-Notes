package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Manages real local audio recording (.m4a AAC) and playback for voice notes,
 * with a clean TextToSpeech fallback when a voice note only has a transcript
 * (e.g. synced from another device without the local audio file).
 */
class VoiceAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    fun isRecording(): Boolean = recorder != null

    /** Returns normalized live microphone amplitude in [0.06f, 1.0f] during active recording. */
    fun maxAmplitudeNormalized(): Float {
        val r = recorder ?: return 0.06f
        return try {
            val raw = r.maxAmplitude // 0..32767
            val scaled = kotlin.math.sqrt((raw / 22000f).coerceIn(0f, 1f))
            scaled.coerceIn(0.06f, 1f)
        } catch (_: Exception) {
            0.06f
        }
    }

    fun startRecording(): String? {
        stopRecording()
        var r: MediaRecorder? = null
        return try {
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val file = File(dir, "voice_${UUID.randomUUID().toString().take(12)}.m4a")
            r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(96_000)
            r.setAudioSamplingRate(44_100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            activeFile = file
            file.absolutePath
        } catch (e: Exception) {
            Log.w("VoiceAudioRecorder", "Local audio capture unavailable: ${e.message}")
            try { r?.release() } catch (_: Exception) {}
            activeFile?.delete()
            activeFile = null
            recorder = null
            null
        }
    }

    fun stopRecording(): String? {
        val file = activeFile
        val r = recorder
        recorder = null
        activeFile = null
        if (r != null) {
            try {
                r.stop()
            } catch (e: Exception) {
                Log.w("VoiceAudioRecorder", "Stop ignored: ${e.message}")
                file?.delete()
                return null
            } finally {
                try {
                    r.release()
                } catch (_: Exception) {
                }
            }
        }
        return file?.takeIf { it.exists() && it.length() > 256L }?.absolutePath
    }

    fun cancel() {
        val path = stopRecording()
        if (path != null) {
            File(path).delete()
        }
    }
}

class VoiceNotePlayer(
    private val context: Context,
    private val onFinished: () -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var usingTts = false

    private fun notifyFinishedOnMain() {
        if (Looper.myLooper() == Looper.getMainLooper()) onFinished()
        else mainHandler.post { onFinished() }
    }

    fun hasRealAudio(audioPath: String): Boolean =
        audioPath.isNotBlank() && File(audioPath).let { it.exists() && it.length() > 256L }

    fun durationMs(audioPath: String): Int =
        if (mediaPlayer != null && !usingTts) {
            try {
                mediaPlayer?.duration ?: 0
            } catch (_: Exception) {
                0
            }
        } else 0

    fun currentPositionMs(): Int =
        if (mediaPlayer != null && !usingTts) {
            try {
                mediaPlayer?.currentPosition ?: 0
            } catch (_: Exception) {
                0
            }
        } else 0

    fun isPlaying(): Boolean =
        try {
            if (usingTts) tts?.isSpeaking == true else mediaPlayer?.isPlaying == true
        } catch (_: Exception) {
            false
        }

    fun play(
        audioPath: String,
        transcriptFallback: String,
        languageTag: String = "en-US",
        speed: Float = 1.0f
    ): Boolean {
        stop()
        if (hasRealAudio(audioPath)) {
            return try {
                usingTts = false
                val mp = MediaPlayer().apply {
                    setDataSource(audioPath)
                    prepare()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                        playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.5f))
                    }
                    setOnCompletionListener { notifyFinishedOnMain() }
                    setOnErrorListener { _, _, _ ->
                        notifyFinishedOnMain()
                        true
                    }
                    start()
                }
                mediaPlayer = mp
                true
            } catch (e: Exception) {
                Log.w("VoiceNotePlayer", "MediaPlayer failed, trying TTS fallback: ${e.message}")
                playTtsFallback(transcriptFallback, languageTag, speed)
            }
        }
        return playTtsFallback(transcriptFallback, languageTag, speed)
    }

    private fun playTtsFallback(text: String, languageTag: String, speed: Float): Boolean {
        val clean = text.trim()
        if (clean.isEmpty()) return false
        usingTts = true
        val startSpeak = {
            try {
                val engine = tts
                if (engine == null) {
                    notifyFinishedOnMain()
                } else {
                    val locale = Locale.forLanguageTag(languageTag.ifBlank { "en-US" })
                    engine.language = locale
                    engine.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
                    engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            notifyFinishedOnMain()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            notifyFinishedOnMain()
                        }
                    })
                    engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "bentoki_voice_${System.currentTimeMillis()}")
                }
            } catch (e: Exception) {
                Log.w("VoiceNotePlayer", "TTS speak failed: ${e.message}")
                notifyFinishedOnMain()
            }
        }
        return try {
            if (tts == null) {
                tts = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        ttsReady = true
                        startSpeak()
                    } else {
                        notifyFinishedOnMain()
                    }
                }
            } else if (ttsReady) {
                startSpeak()
            }
            true
        } catch (e: Exception) {
            Log.w("VoiceNotePlayer", "TTS init failed: ${e.message}")
            notifyFinishedOnMain()
            false
        }
    }

    fun seekTo(ms: Int) {
        if (!usingTts) {
            try {
                mediaPlayer?.seekTo(ms.coerceAtLeast(0))
            } catch (_: Exception) {
            }
        }
    }

    fun setSpeed(speed: Float) {
        if (usingTts) {
            try {
                tts?.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
            } catch (_: Exception) {
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                mediaPlayer?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.5f))
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun pause() {
        try {
            if (usingTts) {
                tts?.stop()
            } else {
                mediaPlayer?.takeIf { it.isPlaying }?.pause()
            }
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
    }
}
