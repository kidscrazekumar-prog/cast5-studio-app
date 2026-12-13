package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

@Immutable
data class SavedDraft(
    val title: String = "",
    val description: String = "",
    val tagsCsv: String = "",
    val categoryId: String = "22",
    val privacyStatus: String = "private",
    val madeForKids: Boolean = false,
    val isShortMode: Boolean = false,
    val videoUriString: String? = null,
    val thumbnailUriString: String? = null
) {
    val hasContent: Boolean
        get() = title.isNotBlank() ||
            description.isNotBlank() ||
            tagsCsv.isNotBlank() ||
            !videoUriString.isNullOrBlank() ||
            !thumbnailUriString.isNullOrBlank() ||
            isShortMode
}

class PreferencesManager(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyDefaultPrivacy = stringPreferencesKey("default_privacy")
    private val keyWifiOnlyUpload = booleanPreferencesKey("wifi_only_upload")
    private val keyDarkMode = booleanPreferencesKey("dark_mode_enabled")

    private val keyDraftTitle = stringPreferencesKey("draft_title")
    private val keyDraftDescription = stringPreferencesKey("draft_description")
    private val keyDraftTags = stringPreferencesKey("draft_tags")
    private val keyDraftCategory = stringPreferencesKey("draft_category")
    private val keyDraftPrivacy = stringPreferencesKey("draft_privacy")
    private val keyDraftMadeForKids = booleanPreferencesKey("draft_made_for_kids")
    private val keyDraftIsShort = booleanPreferencesKey("draft_is_short")
    private val keyDraftVideoUri = stringPreferencesKey("draft_video_uri")
    private val keyDraftThumbUri = stringPreferencesKey("draft_thumb_uri")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val defaultPrivacyFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyDefaultPrivacy] ?: "private"
    }

    val wifiOnlyUploadFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyWifiOnlyUpload] ?: false
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDarkMode] ?: true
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

    suspend fun setWifiOnlyUpload(wifiOnly: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyWifiOnlyUpload] = wifiOnly
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyDarkMode] = enabled
        }
    }

    suspend fun readSavedDraft(): SavedDraft {
        val prefs = context.dataStore.data.first()
        return SavedDraft(
            title = prefs[keyDraftTitle].orEmpty(),
            description = prefs[keyDraftDescription].orEmpty(),
            tagsCsv = prefs[keyDraftTags].orEmpty(),
            categoryId = prefs[keyDraftCategory] ?: "22",
            privacyStatus = prefs[keyDraftPrivacy] ?: "private",
            madeForKids = prefs[keyDraftMadeForKids] ?: false,
            isShortMode = prefs[keyDraftIsShort] ?: false,
            videoUriString = prefs[keyDraftVideoUri]?.takeIf { it.isNotBlank() },
            thumbnailUriString = prefs[keyDraftThumbUri]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun saveDraft(draft: SavedDraft) {
        context.dataStore.edit { prefs ->
            prefs[keyDraftTitle] = draft.title
            prefs[keyDraftDescription] = draft.description
            prefs[keyDraftTags] = draft.tagsCsv
            prefs[keyDraftCategory] = draft.categoryId
            prefs[keyDraftPrivacy] = draft.privacyStatus
            prefs[keyDraftMadeForKids] = draft.madeForKids
            prefs[keyDraftIsShort] = draft.isShortMode
            if (!draft.videoUriString.isNullOrBlank()) {
                prefs[keyDraftVideoUri] = draft.videoUriString
            } else {
                prefs.remove(keyDraftVideoUri)
            }
            if (!draft.thumbnailUriString.isNullOrBlank()) {
                prefs[keyDraftThumbUri] = draft.thumbnailUriString
            } else {
                prefs.remove(keyDraftThumbUri)
            }
        }
    }

    suspend fun clearDraft() {
        context.dataStore.edit { prefs ->
            prefs.remove(keyDraftTitle)
            prefs.remove(keyDraftDescription)
            prefs.remove(keyDraftTags)
            prefs.remove(keyDraftCategory)
            prefs.remove(keyDraftPrivacy)
            prefs.remove(keyDraftMadeForKids)
            prefs.remove(keyDraftIsShort)
            prefs.remove(keyDraftVideoUri)
            prefs.remove(keyDraftThumbUri)
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
