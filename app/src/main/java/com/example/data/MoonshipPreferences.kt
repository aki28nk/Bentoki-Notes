package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.moonshipDataStore by preferencesDataStore(name = "moonship_prefs")

data class AppPreferences(
    val introSeen: Boolean = false,
    val darkTheme: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val gridView: Boolean = true,
    val draftNoteJson: String = "",
    val draftNoteId: String = "",
    val lastSyncedLabel: String = "Just now",
    val guestMode: Boolean = false,
    val guestId: String = "",
    val glassEnabled: Boolean = true,
    val glassTransparency: Float = 0.55f,
    val glassBlur: Float = 14f,
    val glassBorderGlow: Float = 0.65f,
    val glassColorMode: String = "white",
    val autoCheckUpdates: Boolean = true,
    val skippedUpdateVersion: String = "",
    val appFont: String = "jakarta",
    val noteSortOrder: String = "newest", // newest, oldest
    val developerModeEnabled: Boolean = false,
    val customFontStrokesJson: String = "",
    val coverHeightsJson: String = "",
    val manualNoteOrderJson: String = "",
    val aiChatHistoryJson: String = ""
)

class MoonshipPreferences(private val context: Context) {
    private object Keys {
        val INTRO_SEEN = booleanPreferencesKey("intro_seen_v4")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val DRAFT_NOTE_JSON = stringPreferencesKey("draft_note_json")
        val DRAFT_NOTE_ID = stringPreferencesKey("draft_note_id")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
        val GUEST_ID = stringPreferencesKey("guest_id_numeric")
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
        val GLASS_BLUR = floatPreferencesKey("glass_blur")
        val GLASS_BORDER_GLOW = floatPreferencesKey("glass_border_glow")
        val GLASS_COLOR_MODE = stringPreferencesKey("glass_color_mode_v2")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val SKIPPED_UPDATE_VERSION = stringPreferencesKey("skipped_update_version")
        val APP_FONT = stringPreferencesKey("app_font")
        val NOTE_SORT_ORDER = stringPreferencesKey("note_sort_order")
        val DEVELOPER_MODE = booleanPreferencesKey("developer_mode_enabled")
        val CUSTOM_FONT_STROKES_JSON = stringPreferencesKey("custom_font_strokes_json")
        val COVER_HEIGHTS_JSON = stringPreferencesKey("cover_heights_json")
        val MANUAL_NOTE_ORDER_JSON = stringPreferencesKey("manual_note_order_json")
        val AI_CHAT_HISTORY_JSON = stringPreferencesKey("ai_chat_history_json")
    }

    val preferencesFlow: Flow<AppPreferences> = context.moonshipDataStore.data.map { prefs ->
        AppPreferences(
            introSeen = prefs[Keys.INTRO_SEEN] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            gridView = prefs[Keys.GRID_VIEW] ?: true,
            draftNoteJson = prefs[Keys.DRAFT_NOTE_JSON] ?: "",
            draftNoteId = prefs[Keys.DRAFT_NOTE_ID] ?: "",
            guestMode = prefs[Keys.GUEST_MODE] ?: false,
            guestId = prefs[Keys.GUEST_ID] ?: "",
            glassEnabled = prefs[Keys.GLASS_ENABLED] ?: true,
            glassTransparency = prefs[Keys.GLASS_TRANSPARENCY] ?: 0.55f,
            glassBlur = prefs[Keys.GLASS_BLUR] ?: 14f,
            glassBorderGlow = prefs[Keys.GLASS_BORDER_GLOW] ?: 0.65f,
            glassColorMode = prefs[Keys.GLASS_COLOR_MODE] ?: "white",
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            skippedUpdateVersion = prefs[Keys.SKIPPED_UPDATE_VERSION] ?: "",
            appFont = prefs[Keys.APP_FONT] ?: "jakarta",
            noteSortOrder = prefs[Keys.NOTE_SORT_ORDER] ?: "newest",
            developerModeEnabled = prefs[Keys.DEVELOPER_MODE] ?: false,
            customFontStrokesJson = prefs[Keys.CUSTOM_FONT_STROKES_JSON] ?: "",
            coverHeightsJson = prefs[Keys.COVER_HEIGHTS_JSON] ?: "",
            manualNoteOrderJson = prefs[Keys.MANUAL_NOTE_ORDER_JSON] ?: "",
            aiChatHistoryJson = prefs[Keys.AI_CHAT_HISTORY_JSON] ?: ""
        )
    }

    suspend fun setIntroSeen(seen: Boolean) {
        context.moonshipDataStore.edit { it[Keys.INTRO_SEEN] = seen }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.moonshipDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.moonshipDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setGridView(grid: Boolean) {
        context.moonshipDataStore.edit { it[Keys.GRID_VIEW] = grid }
    }

    suspend fun saveDraftSummary(noteId: String, summary: String) {
        context.moonshipDataStore.edit {
            it[Keys.DRAFT_NOTE_ID] = noteId
            it[Keys.DRAFT_NOTE_JSON] = summary
        }
    }

    suspend fun clearDraftSummary() {
        context.moonshipDataStore.edit {
            it[Keys.DRAFT_NOTE_ID] = ""
            it[Keys.DRAFT_NOTE_JSON] = ""
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.moonshipDataStore.edit { it[Keys.GUEST_MODE] = enabled }
    }

    suspend fun ensureGuestId(): String {
        var assigned = ""
        context.moonshipDataStore.edit { prefs ->
            val existing = prefs[Keys.GUEST_ID].orEmpty()
            if (existing.isNotBlank()) {
                assigned = existing
            } else {
                val num = (100000..999999).random()
                assigned = "G-$num"
                prefs[Keys.GUEST_ID] = assigned
            }
        }
        return assigned
    }

    suspend fun setNoteSortOrder(order: String) {
        val safe = if (order in setOf("newest", "oldest", "manual")) order else "newest"
        context.moonshipDataStore.edit { it[Keys.NOTE_SORT_ORDER] = safe }
    }

    suspend fun setDeveloperModeEnabled(enabled: Boolean) {
        context.moonshipDataStore.edit { it[Keys.DEVELOPER_MODE] = enabled }
    }

    suspend fun setCustomFontStrokesJson(json: String) {
        context.moonshipDataStore.edit { it[Keys.CUSTOM_FONT_STROKES_JSON] = json }
    }

    suspend fun setCoverHeightsJson(json: String) {
        context.moonshipDataStore.edit { it[Keys.COVER_HEIGHTS_JSON] = json }
    }

    suspend fun setManualNoteOrderJson(json: String) {
        context.moonshipDataStore.edit { it[Keys.MANUAL_NOTE_ORDER_JSON] = json }
    }

    suspend fun setAiChatHistoryJson(json: String) {
        context.moonshipDataStore.edit { it[Keys.AI_CHAT_HISTORY_JSON] = json }
    }

    suspend fun setGlassEnabled(enabled: Boolean) {
        context.moonshipDataStore.edit { it[Keys.GLASS_ENABLED] = enabled }
    }

    suspend fun setGlassTransparency(value: Float) {
        context.moonshipDataStore.edit { it[Keys.GLASS_TRANSPARENCY] = value.coerceIn(0.15f, 0.95f) }
    }

    suspend fun setGlassBlur(value: Float) {
        context.moonshipDataStore.edit { it[Keys.GLASS_BLUR] = value.coerceIn(0f, 28f) }
    }

    suspend fun setGlassBorderGlow(value: Float) {
        context.moonshipDataStore.edit { it[Keys.GLASS_BORDER_GLOW] = value.coerceIn(0f, 1f) }
    }

    suspend fun setGlassColorMode(mode: String) {
        val safe = if (mode in setOf("grey", "white", "black")) mode else "white"
        context.moonshipDataStore.edit { it[Keys.GLASS_COLOR_MODE] = safe }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.moonshipDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setSkippedUpdateVersion(version: String) {
        context.moonshipDataStore.edit { it[Keys.SKIPPED_UPDATE_VERSION] = version.trim() }
    }

    suspend fun setAppFont(fontKey: String) {
        context.moonshipDataStore.edit { it[Keys.APP_FONT] = fontKey.trim().lowercase().ifBlank { "jakarta" } }
    }

    suspend fun resetGlassSettings() {
        context.moonshipDataStore.edit {
            it[Keys.GLASS_ENABLED] = true
            it[Keys.GLASS_TRANSPARENCY] = 0.55f
            it[Keys.GLASS_BLUR] = 14f
            it[Keys.GLASS_BORDER_GLOW] = 0.65f
            it[Keys.GLASS_COLOR_MODE] = "white"
        }
    }
}
