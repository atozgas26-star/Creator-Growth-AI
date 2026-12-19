package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.creatorPrefsDataStore by preferencesDataStore(name = "creator_growth_prefs")

class LocalPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
    }

    val themeModeFlow: Flow<String> = context.creatorPrefsDataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE] ?: "SYSTEM"
    }

    val languageCodeFlow: Flow<String> = context.creatorPrefsDataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_CODE] ?: "en"
    }

    val remindersEnabledFlow: Flow<Boolean> = context.creatorPrefsDataStore.data.map { prefs ->
        prefs[Keys.REMINDERS_ENABLED] ?: true
    }

    suspend fun setThemeMode(mode: String) {
        context.creatorPrefsDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setLanguageCode(code: String) {
        context.creatorPrefsDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.creatorPrefsDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }
}
