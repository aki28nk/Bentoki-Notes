package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    val guestMode: Boolean = false
)

class MoonshipPreferences(private val context: Context) {
    private object Keys {
        val INTRO_SEEN = booleanPreferencesKey("intro_seen_v2")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val DRAFT_NOTE_JSON = stringPreferencesKey("draft_note_json")
        val DRAFT_NOTE_ID = stringPreferencesKey("draft_note_id")
        val GUEST_MODE = booleanPreferencesKey("guest_mode")
    }

    val preferencesFlow: Flow<AppPreferences> = context.moonshipDataStore.data.map { prefs ->
        AppPreferences(
            introSeen = prefs[Keys.INTRO_SEEN] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            gridView = prefs[Keys.GRID_VIEW] ?: true,
            draftNoteJson = prefs[Keys.DRAFT_NOTE_JSON] ?: "",
            draftNoteId = prefs[Keys.DRAFT_NOTE_ID] ?: "",
            guestMode = prefs[Keys.GUEST_MODE] ?: false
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
}
