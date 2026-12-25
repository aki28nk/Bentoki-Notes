package com.example.ai

import android.util.Log
import com.example.data.NoteCategory
import com.example.data.NoteDocument
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.app
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

private const val TAG = "MoonshipAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class ResortAssignment(
    val noteId: String,
    val categoryName: String,
    val emoji: String,
    val summary: String,
    val confidence: Double
)

data class VoiceAiAnalysis(
    val title: String,
    val summary: String,
    val actionItems: List<String>,
    val categoryName: String,
    val emoji: String
)

data class BuiltNoteDraft(
    val title: String,
    val emoji: String,
    val colorTheme: String,
    val summary: String,
    val paragraphs: List<String>,
    val checklistItems: List<String>,
    val stickyNote: String
)

data class NotesChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

class AiRepository {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val resortSchema = Schema.obj(
        properties = mapOf(
            "assignments" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "noteId" to Schema.string(description = "Exact ID of the note"),
                        "categoryName" to Schema.string(description = "Short 1-2 word category name"),
                        "emoji" to Schema.string(description = "Single matching emoji"),
                        "summary" to Schema.string(description = "One-line summary"),
                        "confidence" to Schema.double(description = "Confidence between 0.0 and 1.0")
                    )
                ),
                description = "Categorization assignment for each note"
            )
        )
    )

    private fun resortConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = resortSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryResortModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = resortConfig(ThinkingLevel.LOW))
    }

    private val fallbackResortModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = resortConfig(ThinkingLevel.MINIMAL))
    }

    private val voiceSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short punchy note title, max 5 words"),
            "summary" to Schema.string(description = "Concise 1-2 sentence summary"),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "Extracted to-do items if any"
            ),
            "categoryName" to Schema.string(description = "Suggested 1-2 word category"),
            "emoji" to Schema.string(description = "Single emoji matching the topic")
        )
    )

    private fun voiceConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = voiceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVoiceModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = voiceConfig(ThinkingLevel.LOW))
    }

    private val fallbackVoiceModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = voiceConfig(ThinkingLevel.MINIMAL))
    }

    private val buildNoteSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clear catchy note title, max 6 words"),
            "emoji" to Schema.string(description = "Single matching emoji"),
            "colorTheme" to Schema.string(description = "One of #F5EED8, #E67550, #F8D856, #B8E068, #9EC5E5"),
            "summary" to Schema.string(description = "Brief 1-2 sentence overview"),
            "paragraphs" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 well-written body paragraphs"
            ),
            "checklistItems" to Schema.array(
                items = Schema.string(),
                description = "Actionable checklist steps if helpful (0 to 8 items)"
            ),
            "stickyNote" to Schema.string(description = "Short memorable tip or key takeaway for a sticky note")
        )
    )

    private fun buildNoteConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = buildNoteSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryBuildNoteModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildNoteConfig(ThinkingLevel.LOW))
    }

    private val fallbackBuildNoteModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildNoteConfig(ThinkingLevel.MINIMAL))
    }

    private fun ensureFirebaseReady() {
        if (FirebaseApp.getApps(Firebase.app.applicationContext).isEmpty()) {
            throw IllegalStateException("Firebase is not initialized in this build.")
        }
    }

    private fun friendlyAiError(e: Exception, contextLabel: String): Exception {
        val raw = e.localizedMessage ?: e.message ?: "Unknown AI error"
        val lower = raw.lowercase()
        val userMsg = when {
            "app check" in lower || "403" in lower || "attestation" in lower || "forbidden" in lower ->
                "$contextLabel blocked by App Check (403). Verify App Check debug token or use a signed release build."
            "401" in lower || "unauthenticated" in lower ->
                "$contextLabel authorization failed (401). Please reopen the app and try again."
            "429" in lower || "quota" in lower || "resource_exhausted" in lower ->
                "AI rate limit reached. Please wait a few seconds and try again."
            "network" in lower || "unable to resolve host" in lower || "failed to connect" in lower ->
                "No internet connection. Connect to Wi-Fi or mobile data for AI."
            "timeout" in lower || "deadline" in lower ->
                "$contextLabel timed out. Please try again."
            e is org.json.JSONException ->
                "$contextLabel received an unexpected response format. Please try again."
            else -> "$contextLabel failed: $raw"
        }
        return Exception(userMsg, e)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun summarizeNote(title: String, bodyText: String): Result<String> = try {
        ensureFirebaseReady()
        val prompt = """
            Summarize the following note cleanly in 2 concise sentences with key takeaways. Do not include markdown headers.
            Title: ${title.ifBlank { "Untitled Note" }}
            Content: ${bodyText.take(6000)}
        """.trimIndent()
        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString().trim()
        }
        if (text.isNotBlank()) Result.success(text)
        else Result.failure(IllegalStateException("AI returned an empty summary. Add more text and try again."))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Summary timed out", e)
        Result.failure(Exception("AI summarization timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Summary failed", e)
        Result.failure(friendlyAiError(e, "AI Summary"))
    }

    suspend fun resortAllNotes(
        notes: List<NoteDocument>,
        categories: List<NoteCategory>
    ): Result<List<ResortAssignment>> = try {
        val active = notes.filter { !it.isTrashed() && it.noteType != "collection" }.take(30)
        if (active.isEmpty()) return Result.success(emptyList())

        val catList = categories.joinToString(", ") { "${it.name} (${it.emoji})" }
        val noteDigest = active.joinToString("\n") { n ->
            val snippet = buildString {
                if (n.checklistItems.isNotEmpty()) append(n.checklistItems.joinToString("; ") { it.text })
                if (n.blocks.isNotEmpty()) append(" " + n.blocks.joinToString(" ") { it.text.ifBlank { it.transcript } })
            }.take(240).replace("\n", " ")
            "ID=${n.id} | Title=${n.title} | Type=${n.noteType} | Text=$snippet"
        }

        val prompt = """
            Organize these notes into clean, intuitive categories.
            Prefer reusing existing categories when they fit well: [$catList].
            Create concise new 1-2 word categories if needed.
            Notes:
            $noteDigest
        """.trimIndent()

        val rawJson = runWithFallback(primaryResortModel, fallbackResortModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("assignments")
        val results = mutableListOf<ResortAssignment>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            results.add(
                ResortAssignment(
                    noteId = obj.getString("noteId"),
                    categoryName = obj.getString("categoryName").take(32),
                    emoji = obj.optString("emoji", "📝").take(8),
                    summary = obj.optString("summary", "").take(200),
                    confidence = obj.optDouble("confidence", 0.85).coerceIn(0.0, 1.0)
                )
            )
        }
        Result.success(results)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI re-sort timed out", e)
        Result.failure(Exception("AI re-sort timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI re-sort failed", e)
        Result.failure(e)
    }

    suspend fun analyzeVoiceTranscript(transcript: String): Result<VoiceAiAnalysis> = try {
        require(transcript.isNotBlank()) { "Transcript is empty" }
        val prompt = """
            Analyze this live voice note transcript. Generate a short title, a clear summary,
            extract any actionable to-do items, and suggest a category with one emoji.
            Transcript: ${transcript.take(6000)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        val obj = JSONObject(rawJson)
        val actionsArr = obj.optJSONArray("actionItems")
        val actions = mutableListOf<String>()
        if (actionsArr != null) {
            for (i in 0 until actionsArr.length()) {
                val item = actionsArr.optString(i).trim()
                if (item.isNotEmpty()) actions.add(item)
            }
        }
        Result.success(
            VoiceAiAnalysis(
                title = obj.optString("title", "Voice Note").take(60),
                summary = obj.optString("summary", transcript.take(180)).take(500),
                actionItems = actions,
                categoryName = obj.optString("categoryName", "Voice").take(32),
                emoji = obj.optString("emoji", "🎙️").take(8)
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Voice AI timed out", e)
        Result.failure(Exception("Voice AI analysis timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Voice AI failed", e)
        Result.failure(e)
    }

    suspend fun translateText(text: String, targetLanguageName: String): Result<String> = try {
        ensureFirebaseReady()
        val clean = text.trim()
        require(clean.isNotEmpty()) { "Nothing to translate." }
        val prompt = """
            Automatically detect the source language of the following text, then translate it accurately and naturally into $targetLanguageName.
            Preserve line breaks, bullet points, and tone. Return ONLY the translated text without quotes or commentary.
            Text:
            ${clean.take(6000)}
        """.trimIndent()
        val output = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { sb.append(it) }
            }
            sb.toString().trim()
        }
        if (output.isNotBlank()) Result.success(output)
        else Result.failure(IllegalStateException("Translator returned empty output."))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Translation timed out", e)
        Result.failure(Exception("Translation timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Translation failed", e)
        Result.failure(friendlyAiError(e, "Translator"))
    }

    suspend fun buildNoteFromPrompt(instruction: String): Result<BuiltNoteDraft> = try {
        ensureFirebaseReady()
        val clean = instruction.trim()
        require(clean.isNotEmpty()) { "Please describe what note to build." }
        val prompt = """
            You are Bentoki Notes' creative note designer. Build a well-organized, genuinely useful note
            from this user request or voice transcript. Include clear paragraphs, actionable checklist items
            when relevant, a short sticky note takeaway, and pick a fitting color from:
            #F5EED8 (cream), #E67550 (terracotta), #F8D856 (yellow), #B8E068 (green), #9EC5E5 (blue).

            User input:
            ${clean.take(6000)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryBuildNoteModel, fallbackBuildNoteModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim()
        }
        if (rawJson.isBlank()) {
            return Result.failure(IllegalStateException("AI returned an empty note. Please try again."))
        }

        val obj = JSONObject(rawJson)
        val paras = mutableListOf<String>()
        obj.optJSONArray("paragraphs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.optString(i).trim()
                if (p.isNotEmpty()) paras.add(p)
            }
        }
        val items = mutableListOf<String>()
        obj.optJSONArray("checklistItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val it = arr.optString(i).trim()
                if (it.isNotEmpty()) items.add(it)
            }
        }
        val allowedColors = setOf("#F5EED8", "#E67550", "#F8D856", "#B8E068", "#9EC5E5")
        val theme = obj.optString("colorTheme", "#F5EED8").trim().uppercase().let {
            if (it in allowedColors) it else "#F5EED8"
        }

        Result.success(
            BuiltNoteDraft(
                title = obj.optString("title", "AI Note").take(80),
                emoji = obj.optString("emoji", "✨").take(8),
                colorTheme = theme,
                summary = obj.optString("summary", "").take(400),
                paragraphs = if (paras.isEmpty()) listOf(clean.take(400)) else paras,
                checklistItems = items.take(10),
                stickyNote = obj.optString("stickyNote", "").take(220)
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI note build timed out", e)
        Result.failure(Exception("AI note builder timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "AI note build failed", e)
        Result.failure(friendlyAiError(e, "AI Note Builder"))
    }

    suspend fun chatWithNotes(
        history: List<NotesChatMessage>,
        question: String,
        notes: List<NoteDocument>,
        onPartial: (String) -> Unit
    ): Result<String> = try {
        ensureFirebaseReady()
        val cleanQuestion = question.trim()
        require(cleanQuestion.isNotEmpty()) { "Ask a question about your notes." }

        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val activeNotes = notes.filter { !it.isTrashed() && it.noteType != "collection" }.take(60)
        val notesDigest = if (activeNotes.isEmpty()) {
            "(The user has no notes yet.)"
        } else {
            activeNotes.joinToString("\n\n") { n ->
                val dateStr = n.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: "unknown"
                val flags = buildList {
                    if (n.pinned) add("pinned")
                    if (n.important) add("important")
                    if (n.favorite) add("favorite")
                    if (n.isSharedWithOthers()) add("shared(${n.memberUids.size})")
                }.joinToString(", ")
                val body = buildString {
                    if (!n.aiSummary.isNullOrBlank()) appendLine("Summary: ${n.aiSummary}")
                    n.checklistItems.take(25).forEach { item ->
                        appendLine("- [${if (item.done) "x" else " "}] ${item.text}")
                    }
                    n.blocks.take(20).forEach { b ->
                        val t = b.text.ifBlank { b.transcript }.trim()
                        if (t.isNotEmpty()) appendLine(t.take(360))
                    }
                }.trim().take(900)
                "NOTE: \"${n.title.ifBlank { "Untitled" }}\" (type=${n.noteType}, updated=$dateStr" +
                    (if (flags.isNotBlank()) ", flags=$flags" else "") +
                    (if (!n.categoryId.isNullOrBlank()) ", category=${n.categoryId}" else "") +
                    ")\n${body.ifBlank { "(empty body)" }}"
            }.take(24_000)
        }

        val systemInstructionText = """
            You are Bentoki Notes Assistant, a concise, friendly personal assistant that answers the user's questions
            strictly using their real Bentoki Notes data provided below.
            Always cite exact note titles in quotes when referencing information.
            If the answer is not found in their notes, say so clearly and briefly without inventing facts.
            Keep answers crisp, well-structured, and easy to scan on a phone screen.

            USER NOTES DATA (${activeNotes.size} notes):
            $notesDigest
        """.trimIndent()

        val priorContents = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(10)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text.take(2000))
                }
            }

        val primaryChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(systemInstructionText) }
        )
        val fallbackChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(systemInstructionText) }
        )

        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = priorContents)
            val sb = StringBuilder()
            chat.sendMessageStream(cleanQuestion).collect { chunk ->
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    sb.append(piece)
                    onPartial(sb.toString())
                }
            }
            sb.toString().trim()
        }

        if (fullReply.isNotBlank()) Result.success(fullReply)
        else Result.failure(IllegalStateException("AI returned an empty answer. Please try rephrasing."))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Notes chat timed out", e)
        Result.failure(Exception("AI assistant timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Notes chat failed", e)
        Result.failure(friendlyAiError(e, "Notes AI"))
    }
}
