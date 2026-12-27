package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val accountStatus: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsernameEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val slug: String = "",
    val emoji: String = "📝",
    val colorHex: String = "#F5EED8",
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollaboratorSummary(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val role: String = "editor"
)

@Keep
@IgnoreExtraProperties
data class ChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val done: Boolean = false,
    val priority: String = "normal", // low, normal, high
    val dueLabel: String = "",
    val note: String = ""
)

@Keep
@IgnoreExtraProperties
data class TextFontSpan(
    val start: Int = 0,
    val end: Int = 0,
    val fontStyle: String = "sans"
)

@Keep
@IgnoreExtraProperties
data class NoteBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "paragraph", // paragraph, heading, quote, divider, image, image_slide, voice, reminder, timer, sticky, checklist_card
    val text: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontStyle: String = "sans", // sans, serif, mono, or bentoki font key
    val fontSpans: List<TextFontSpan> = emptyList(),
    val fontSize: Int = 16,
    val align: String = "left", // left, center, justify
    val textColorHex: String = "",
    val highlightColorHex: String = "",
    val highlightStart: Int = -1,
    val highlightEnd: Int = -1,
    val imageRefs: List<String> = emptyList(),
    val cropRatios: Map<String, Double> = emptyMap(),
    val imageEffect: String = "none", // none, warm, bw, vintage, vivid, soft_blur, polaroid
    val caption: String = "",
    val stickyColorHex: String = "#FFF3A1",
    val stickyRotation: Double = -1.5,
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val coverHeightDp: Double = 240.0,
    val isSticker: Boolean = false,
    val stickerEmoji: String = "",
    val stickerEdgePx: Double = 0.0,
    val stickerOpacity: Double = 1.0,
    val stickerPeeled: Boolean = false,
    val imageScale: Double = 1.0,
    val imageRotationDeg: Double = 0.0,
    val imageTiltX: Double = 0.0,
    val imageTiltY: Double = 0.0,
    val voiceDurationSec: Long = 0L,
    val transcript: String = "",
    val audioPath: String = "",
    val voiceLanguage: String = "en-US",
    val waveform: List<Double> = emptyList(),
    val reminderEpochMs: Long = 0L,
    val reminderLabel: String = "",
    val reminderDone: Boolean = false,
    val timerDurationSec: Long = 300L,
    val timerLabel: String = "",
    val pageIndex: Int = 0
)

@Keep
@IgnoreExtraProperties
data class StrokePoint(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val p: Double = 0.6
)

@Keep
@IgnoreExtraProperties
data class StrokeData(
    val id: String = UUID.randomUUID().toString(),
    val colorHex: String = "#1A1A1A",
    val widthPx: Double = 5.0,
    val tip: String = "pen", // pen, marker, fountain, pencil, highlighter, eraser
    val opacity: Double = 1.0,
    val pageIndex: Int = 0,
    val points: List<StrokePoint> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class ShapeData(
    val id: String = UUID.randomUUID().toString(),
    val type: String = "rect", // line, arrow, rect, circle, triangle
    val x1: Double = 0.15,
    val y1: Double = 0.25,
    val x2: Double = 0.55,
    val y2: Double = 0.45,
    val colorHex: String = "#1A1A1A",
    val strokePx: Double = 3.5,
    val filled: Boolean = false,
    val pageIndex: Int = 0
)

@Keep
@IgnoreExtraProperties
data class NoteDocument(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val editorUids: List<String> = emptyList(),
    val viewerUids: List<String> = emptyList(),
    val collaboratorProfiles: List<CollaboratorSummary> = emptyList(),
    val parentCollectionId: String? = null,
    val categoryId: String? = null,
    val title: String = "Untitled Note",
    val noteType: String = "text", // text, checklist, image, collection, voice
    val paperStyle: String = "default", // default, a4_unruled, a4_ruled, dotted_32, dotted_64, graph_big, graph_small
    val colorTheme: String = "#F5EED8",
    val emojiBadge: String? = null,
    val coverImageRef: String? = null,
    val customCoverHeightDp: Double = 0.0,
    val aiSummary: String? = null,
    val aiConfidence: Double? = null,
    val favorite: Boolean = false,
    val important: Boolean = false,
    val pinned: Boolean = false,
    val slidePagesEnabled: Boolean = false,
    val pageCount: Int = 1,
    val blocks: List<NoteBlock> = emptyList(),
    val checklistItems: List<ChecklistItem> = emptyList(),
    val strokes: List<StrokeData> = emptyList(),
    val shapes: List<ShapeData> = emptyList(),
    val shareToken: String? = null,
    val deletedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isSharedWithOthers(): Boolean = memberUids.size > 1
    fun isTrashed(): Boolean = deletedAt != null
}

@Keep
@IgnoreExtraProperties
data class ShareInvite(
    @DocumentId val id: String = "",
    val noteId: String = "",
    val ownerId: String = "",
    val role: String = "viewer",
    val noteTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val role: String = "admin",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminConfig(
    val codeHash: String = "",
    val codeHint: String = "",
    val active: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WhatsNewAnnouncement(
    val version: String = "",
    val title: String = "",
    val message: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Safe Map conversion helpers matching firestore.rules strictly
fun ChecklistItem.toFirestoreMap(): Map<String, Any> = mapOf(
    "id" to id,
    "text" to text,
    "done" to done,
    "priority" to priority,
    "dueLabel" to dueLabel,
    "note" to note
)

fun NoteBlock.toFirestoreMap(): Map<String, Any> = mapOf(
    "id" to id,
    "type" to type,
    "text" to text,
    "bold" to bold,
    "italic" to italic,
    "underline" to underline,
    "strikethrough" to strikethrough,
    "fontStyle" to fontStyle,
    "fontSpans" to fontSpans.take(100).map { mapOf("start" to it.start, "end" to it.end, "fontStyle" to it.fontStyle) },
    "fontSize" to fontSize,
    "align" to align,
    "textColorHex" to textColorHex,
    "highlightColorHex" to highlightColorHex,
    "highlightStart" to highlightStart,
    "highlightEnd" to highlightEnd,
    "imageRefs" to imageRefs,
    "cropRatios" to cropRatios,
    "imageEffect" to imageEffect,
    "caption" to caption,
    "stickyColorHex" to stickyColorHex,
    "stickyRotation" to stickyRotation,
    "posX" to posX,
    "posY" to posY,
    "coverHeightDp" to coverHeightDp,
    "isSticker" to isSticker,
    "stickerEmoji" to stickerEmoji,
    "stickerEdgePx" to stickerEdgePx,
    "stickerOpacity" to stickerOpacity,
    "stickerPeeled" to stickerPeeled,
    "imageScale" to imageScale,
    "imageRotationDeg" to imageRotationDeg,
    "imageTiltX" to imageTiltX,
    "imageTiltY" to imageTiltY,
    "voiceDurationSec" to voiceDurationSec,
    "transcript" to transcript,
    "audioPath" to audioPath,
    "voiceLanguage" to voiceLanguage,
    "waveform" to waveform,
    "reminderEpochMs" to reminderEpochMs,
    "reminderLabel" to reminderLabel,
    "reminderDone" to reminderDone,
    "timerDurationSec" to timerDurationSec,
    "timerLabel" to timerLabel,
    "pageIndex" to pageIndex
)

fun StrokeData.toFirestoreMap(): Map<String, Any> = mapOf(
    "id" to id,
    "colorHex" to colorHex,
    "widthPx" to widthPx,
    "tip" to tip,
    "opacity" to opacity,
    "pageIndex" to pageIndex,
    "points" to points.map { mapOf("x" to it.x, "y" to it.y, "p" to it.p) }
)

fun ShapeData.toFirestoreMap(): Map<String, Any> = mapOf(
    "id" to id,
    "type" to type,
    "x1" to x1,
    "y1" to y1,
    "x2" to x2,
    "y2" to y2,
    "colorHex" to colorHex,
    "strokePx" to strokePx,
    "filled" to filled,
    "pageIndex" to pageIndex
)

fun CollaboratorSummary.toFirestoreMap(): Map<String, Any> = mapOf(
    "uid" to uid,
    "displayName" to displayName,
    "username" to username,
    "photoUrl" to photoUrl,
    "role" to role
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
