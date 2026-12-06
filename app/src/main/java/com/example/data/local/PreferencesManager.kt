package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "cast5_prefs")

enum class AppLanguage(val code: String) {
    HINDI("hi"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: HINDI
    }
}

class PreferencesManager(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyDefaultPrivacy = stringPreferencesKey("default_privacy")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val defaultPrivacyFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyDefaultPrivacy] ?: "private"
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun setDefaultPrivacy(privacy: String) {
        context.dataStore.edit { prefs ->
            prefs[keyDefaultPrivacy] = privacy
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
