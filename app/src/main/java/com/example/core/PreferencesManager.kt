package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "chantier_radar_prefs")

enum class AppLanguage(val code: String, val label: String, val tedCode: String) {
    FR("FR", "Français", "fra"),
    NL("NL", "Nederlands", "nld"),
    EN("EN", "English", "eng"),
    DE("DE", "Deutsch", "deu"),
    RO("RO", "Română", "ron"),
    PL("PL", "Polski", "pol"),
    PT("PT", "Português", "por"),
    ES("ES", "Español", "spa");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FR
    }
}

data class UserPrefs(
    val darkTheme: Boolean = true,
    val language: AppLanguage = AppLanguage.FR,
    val publishDraftJson: String = "",
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val LANGUAGE = stringPreferencesKey("language")
        val PUBLISH_DRAFT_JSON = stringPreferencesKey("publish_draft_json")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            publishDraftJson = prefs[Keys.PUBLISH_DRAFT_JSON] ?: "",
        )
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun savePublishDraft(json: String) {
        context.dataStore.edit { it[Keys.PUBLISH_DRAFT_JSON] = json }
    }

    suspend fun clearPublishDraft() {
        context.dataStore.edit { it.remove(Keys.PUBLISH_DRAFT_JSON) }
    }
}
