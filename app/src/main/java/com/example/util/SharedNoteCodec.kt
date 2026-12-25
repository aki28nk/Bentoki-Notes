package com.example.util

import android.util.Base64
import com.example.data.ChecklistItem
import com.example.data.NoteBlock
import com.example.data.NoteDocument
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Encodes and decodes real Bentoki Notes share codes (BENTOKI:<base64-json>)
 * so Guest users can share and import complete notes, checklists, stickies,
 * and reminders directly between devices with zero cloud account requirement.
 */
object SharedNoteCodec {
    private const val PREFIX = "BENTOKI:"

    fun encode(note: NoteDocument, senderGuestId: String): String {
        val root = JSONObject().apply {
            put("v", 1)
            put("from", senderGuestId.ifBlank { "G-100001" })
            put("title", note.title.ifBlank { "Shared Note" }.take(140))
            put("color", note.colorTheme.ifBlank { "#F5EED8" })
            put("paper", note.paperStyle.ifBlank { "default" })
            put("type", note.noteType.ifBlank { "text" })
            put("emoji", note.emojiBadge ?: "")
            val blocksArr = JSONArray()
            note.blocks.take(40).forEach { b ->
                blocksArr.put(
                    JSONObject().apply {
                        put("t", b.type)
                        put("txt", b.text.take(1500))
                        put("bold", b.bold)
                        put("italic", b.italic)
                        put("u", b.underline)
                        put("s", b.strikethrough)
                        put("fs", b.fontSize)
                        put("font", b.fontStyle)
                        put("sc", b.stickyColorHex)
                        put("rl", b.reminderLabel)
                        put("re", b.reminderEpochMs)
                        put("td", b.timerDurationSec)
                        put("tl", b.timerLabel)
                    }
                )
            }
            put("blocks", blocksArr)
            val checksArr = JSONArray()
            note.checklistItems.take(50).forEach { c ->
                checksArr.put(
                    JSONObject().apply {
                        put("txt", c.text.take(300))
                        put("done", c.done)
                        put("p", c.priority)
                    }
                )
            }
            put("checks", checksArr)
        }
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
        return PREFIX + Base64.encodeToString(bytes, Base64.NO_WRAP or Base64.URL_SAFE)
    }

    fun decode(rawCode: String, recipientOwnerId: String): Result<NoteDocument> = runCatching {
        val cleaned = rawCode.trim()
        val startIdx = cleaned.indexOf(PREFIX)
        require(startIdx >= 0) { "Not a valid Bentoki share code (expected BENTOKI:...)" }
        val payload = cleaned.substring(startIdx + PREFIX.length).trim().split(Regex("\\s+")).first()
        val bytes = Base64.decode(payload, Base64.NO_WRAP or Base64.URL_SAFE)
        val obj = JSONObject(String(bytes, Charsets.UTF_8))

        val blocks = mutableListOf<NoteBlock>()
        obj.optJSONArray("blocks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                blocks.add(
                    NoteBlock(
                        id = UUID.randomUUID().toString(),
                        type = b.optString("t", "paragraph"),
                        text = b.optString("txt", ""),
                        bold = b.optBoolean("bold", false),
                        italic = b.optBoolean("italic", false),
                        underline = b.optBoolean("u", false),
                        strikethrough = b.optBoolean("s", false),
                        fontSize = b.optInt("fs", 16).coerceIn(12, 40),
                        fontStyle = b.optString("font", "sans"),
                        stickyColorHex = b.optString("sc", "#FFF3A1"),
                        reminderLabel = b.optString("rl", ""),
                        reminderEpochMs = b.optLong("re", 0L),
                        timerDurationSec = b.optLong("td", 300L),
                        timerLabel = b.optString("tl", "")
                    )
                )
            }
        }
        val checks = mutableListOf<ChecklistItem>()
        obj.optJSONArray("checks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                checks.add(
                    ChecklistItem(
                        id = UUID.randomUUID().toString(),
                        text = c.optString("txt", ""),
                        done = c.optBoolean("done", false),
                        priority = c.optString("p", "normal")
                    )
                )
            }
        }
        val fromId = obj.optString("from", "Guest")
        NoteDocument(
            id = "guest_shared_${UUID.randomUUID().toString().take(10)}",
            ownerId = recipientOwnerId,
            memberUids = listOf(recipientOwnerId),
            editorUids = listOf(recipientOwnerId),
            title = obj.optString("title", "Shared Note"),
            noteType = obj.optString("type", "text"),
            paperStyle = obj.optString("paper", "default"),
            colorTheme = obj.optString("color", "#F5EED8"),
            emojiBadge = obj.optString("emoji", "").ifBlank { null },
            aiSummary = "Imported from $fromId",
            blocks = blocks,
            checklistItems = checks,
            createdAt = com.google.firebase.Timestamp.now(),
            updatedAt = com.google.firebase.Timestamp.now()
        )
    }
}
