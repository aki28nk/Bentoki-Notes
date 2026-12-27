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
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.tasks.await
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
    val emoji: String,
    val detectedLanguage: String = "Auto"
)

data class BuiltReminderDraft(
    val label: String,
    val offsetMinutes: Long
)

data class BuiltNoteDraft(
    val title: String,
    val emoji: String,
    val colorTheme: String,
    val summary: String,
    val paragraphs: List<String>,
    val checklistItems: List<String>,
    val stickyNote: String,
    val stickyNotes: List<String> = emptyList(),
    val reminders: List<BuiltReminderDraft> = emptyList()
)

data class NotesChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

data class NotesChatThread(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val messages: List<NotesChatMessage> = emptyList()
)

class AiRepository {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    // Fast normal-effort primary model for snappy UX; fallback to deeper model on transient error
    private val primaryTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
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
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryResortModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = resortConfig(ThinkingLevel.MINIMAL))
    }

    private val fallbackResortModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = resortConfig(ThinkingLevel.LOW))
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
            "emoji" to Schema.string(description = "Single emoji matching the topic"),
            "detectedLanguage" to Schema.string(description = "Detected spoken language name, e.g. English, Tamil, Japanese, Spanish")
        )
    )

    private fun voiceConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = voiceSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVoiceModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = voiceConfig(ThinkingLevel.MINIMAL))
    }

    private val fallbackVoiceModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = voiceConfig(ThinkingLevel.LOW))
    }

    private val buildNoteSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Clear catchy note title, max 6 words"),
            "emoji" to Schema.string(description = "Single matching emoji"),
            "colorTheme" to Schema.string(description = "One of #F5EED8, #E67550, #F8D856, #B8E068, #9EC5E5"),
            "summary" to Schema.string(description = "Brief 1-2 sentence overview"),
            "paragraphs" to Schema.array(
                items = Schema.string(),
                description = "1 to 4 well-written body paragraphs"
            ),
            "checklistItems" to Schema.array(
                items = Schema.string(),
                description = "Actionable checklist/to-do steps (0 to 12 items)"
            ),
            "stickyNote" to Schema.string(description = "Short memorable takeaway for a sticky note"),
            "stickyNotes" to Schema.array(
                items = Schema.string(),
                description = "Optional extra sticky notes (0 to 3 short tips)"
            ),
            "reminders" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short reminder name"),
                        "offsetMinutes" to Schema.integer(description = "Minutes from now, e.g. 60, 180, 1440")
                    )
                ),
                description = "Optional reminders extracted from the request (0 to 4 items)"
            )
        )
    )

    private fun buildNoteConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = buildNoteSchema
        maxOutputTokens = 3072
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryBuildNoteModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = buildNoteConfig(ThinkingLevel.MINIMAL))
    }

    private val fallbackBuildNoteModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = buildNoteConfig(ThinkingLevel.LOW))
    }

    private val cutoutImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(com.google.firebase.ai.type.ResponseModality.IMAGE)
            }
        )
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

    private fun isAppCheckOr403Error(e: Exception): Boolean {
        val raw = (e.localizedMessage ?: e.message ?: "").lowercase()
        return "app check" in raw || "403" in raw || "attestation" in raw || "forbidden" in raw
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
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isAppCheckOr403Error(e)) {
                Log.w(TAG, "403/App Check error on primary; attempting forced token refresh and retry")
                try {
                    FirebaseAppCheck.getInstance().getAppCheckToken(true).await()
                    return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (retryErr: Exception) {
                    Log.w(TAG, "Retry after App Check refresh failed", retryErr)
                    throw retryErr
                }
            }
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to fallback", e)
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

    suspend fun analyzeVoiceTranscript(
        transcript: String,
        outputInEnglish: Boolean = false
    ): Result<VoiceAiAnalysis> = try {
        ensureFirebaseReady()
        require(transcript.isNotBlank()) { "Transcript is empty" }
        val langRule = if (outputInEnglish) {
            "Automatically detect the spoken input language, report it in detectedLanguage, and write the title, summary, actionItems, and categoryName translated naturally into English."
        } else {
            "Automatically detect the spoken input language, report it in detectedLanguage, and write the title, summary, actionItems, and categoryName in THAT exact same original spoken language."
        }
        val prompt = """
            Analyze this multilingual voice note transcript.
            $langRule
            Generate a short title, a clear 1-2 sentence summary, extract any actionable to-do items, and suggest a category with one emoji.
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
                emoji = obj.optString("emoji", "🎙️").take(8),
                detectedLanguage = obj.optString("detectedLanguage", "Auto").take(40)
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Voice AI timed out", e)
        Result.failure(Exception("Voice AI analysis timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Voice AI failed", e)
        Result.failure(friendlyAiError(e, "Voice AI"))
    }

    suspend fun detectLanguage(text: String): Result<String> = try {
        ensureFirebaseReady()
        val clean = text.trim()
        if (clean.isBlank()) return Result.success("English")
        val prompt = """
            Identify the primary language of this text in 1-2 words only (e.g. English, Tamil, Japanese, German, Spanish, Hindi). No punctuation.
            Text: ${clean.take(500)}
        """.trimIndent()
        val out = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            sb.toString().trim().take(30)
        }
        Result.success(out.ifBlank { "Auto" })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(friendlyAiError(e, "Language Detection"))
    }

    suspend fun editSelectionWithNeko(
        selectedText: String,
        instruction: String,
        onPartial: ((String) -> Unit)? = null
    ): Result<String> = try {
        ensureFirebaseReady()
        val cleanText = selectedText.trim()
        val cleanInst = instruction.trim()
        require(cleanText.isNotEmpty()) { "Select some text for Neko to edit." }
        require(cleanInst.isNotEmpty()) { "Tell Neko how to edit this text." }
        val prompt = """
            You are Neko, a clever mini cat writing assistant inside Bentoki Notes.
            Follow the user's editing instruction on the provided note excerpt.
            Preserve the original language unless the instruction asks to translate.
            Output ONLY the edited text itself with zero preamble, quotes, or commentary.

            Instruction: ${cleanInst.take(600)}
            Selected text:
            ${cleanText.take(5000)}
        """.trimIndent()
        val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                currentCoroutineContext().ensureActive()
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    sb.append(piece)
                    onPartial?.invoke(sb.toString())
                }
            }
            sb.toString().trim()
        }
        if (result.isNotBlank()) Result.success(result)
        else Result.failure(IllegalStateException("Neko returned an empty edit. Please try again."))
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Neko took too long to respond. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Neko edit failed", e)
        Result.failure(friendlyAiError(e, "Neko AI"))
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
            when relevant, sticky note takeaways, and any reminders with offsetMinutes from now if a time
            or follow-up is mentioned. Pick a fitting color from:
            #F5EED8 (cream), #E67550 (terracotta), #F8D856 (yellow), #B8E068 (green), #9EC5E5 (blue).

            User input:
            ${clean.take(4000)}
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
        val extraStickies = mutableListOf<String>()
        obj.optJSONArray("stickyNotes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) extraStickies.add(s.take(220))
            }
        }
        val reminders = mutableListOf<BuiltReminderDraft>()
        obj.optJSONArray("reminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                val lbl = r.optString("label", "").trim().take(80)
                val offset = r.optLong("offsetMinutes", 60L).coerceIn(1L, 525_600L)
                if (lbl.isNotEmpty()) reminders.add(BuiltReminderDraft(lbl, offset))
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
                checklistItems = items.take(12),
                stickyNote = obj.optString("stickyNote", "").take(220),
                stickyNotes = extraStickies.take(3),
                reminders = reminders.take(4)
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
                    n.checklistItems.take(20).forEach { item ->
                        appendLine("- [${if (item.done) "x" else " "}] ${item.text}")
                    }
                    n.blocks.take(15).forEach { b ->
                        val t = b.text.ifBlank { b.transcript }.trim()
                        if (t.isNotEmpty()) appendLine(t.take(240))
                    }
                }.trim().take(650)
                "NOTE: \"${n.title.ifBlank { "Untitled" }}\" (type=${n.noteType}, updated=$dateStr" +
                    (if (flags.isNotBlank()) ", flags=$flags" else "") +
                    (if (!n.categoryId.isNullOrBlank()) ", category=${n.categoryId}" else "") +
                    ")\n${body.ifBlank { "(empty body)" }}"
            }.take(14_000)
        }

        val systemInstructionText = """
            You are Bentoki Notes Assistant. Answer concisely and fast strictly using the user's notes below.
            Quote note titles when referencing them. If not found in their notes, say so briefly.

            USER NOTES (${activeNotes.size}):
            $notesDigest
        """.trimIndent()

        val priorContents = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(8)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text.take(1200))
                }
            }

        val primaryChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content { text(systemInstructionText) }
        )
        val fallbackChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 1536
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(systemInstructionText) }
        )

        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = priorContents)
            val sb = StringBuilder()
            chat.sendMessageStream(cleanQuestion).collect { chunk ->
                currentCoroutineContext().ensureActive()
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

    /**
     * Uses Gemini image editing (gemini-nano-banana-2.1) via Firebase AI Logic to cleanly isolate
     * the main subject onto a pure flat white background for crisp sticker cutouts.
     * Fails visibly with real backend errors — never returns a mock drawing.
     */
    suspend fun generateGeminiCutout(
        inputBitmap: android.graphics.Bitmap,
        stylePrompt: String = "Perform precision studio foreground subject segmentation. Keep 100% of the main subject intact including hair, fine edges, transparent/delicate details, and exact original colors. Completely erase the entire background, shadows, floor, and clutter, placing only the clean isolated subject centered with generous breathing room on a perfectly flat uniform solid #FFFFFF pure white background. Zero artifacts, zero halo, zero border, zero drop shadow, crisp die-cut sticker ready edges."
    ): Result<android.graphics.Bitmap> = try {
        ensureFirebaseReady()
        val resultBitmap = withTimeout(60_000L) {
            val response = try {
                cutoutImageModel.generateContent(
                    content {
                        image(inputBitmap)
                        text(stylePrompt)
                    }
                )
            } catch (e: Exception) {
                if (isAppCheckOr403Error(e)) {
                    FirebaseAppCheck.getInstance().getAppCheckToken(true).await()
                    cutoutImageModel.generateContent(
                        content {
                            image(inputBitmap)
                            text(stylePrompt)
                        }
                    )
                } else throw e
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<com.google.firebase.ai.type.ImagePart>()
                ?.firstOrNull()?.image
        }
        if (resultBitmap != null) {
            Result.success(resultBitmap)
        } else {
            Result.failure(IllegalStateException("No cutout image was returned by Nano Banana."))
        }
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("AI cutout timed out after 60 seconds."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Gemini cutout failed", e)
        Result.failure(friendlyAiError(e, "AI Sticker Cutout"))
    }
}
