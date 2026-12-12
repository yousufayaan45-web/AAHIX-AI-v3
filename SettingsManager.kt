package com.mohammedyousuf.aahix.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohammedyousuf.aahix.BuildConfig
import com.mohammedyousuf.aahix.model.AssistantSettings
import com.mohammedyousuf.aahix.model.LanguageOption
import com.mohammedyousuf.aahix.model.VoiceOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aahixDataStore: DataStore<Preferences> by preferencesDataStore(name = "aahix_settings")

class SettingsManager(private val context: Context) {

    private object Keys {
        val VOICE = stringPreferencesKey("voice_id")
        val LANGUAGE = stringPreferencesKey("language_code")
        val WAKE_WORD = booleanPreferencesKey("wake_word_enabled")
        val BACKGROUND_SERVICE = booleanPreferencesKey("background_service_enabled")
        val BACKEND_URL = stringPreferencesKey("backend_ws_url")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AssistantSettings> = context.aahixDataStore.data.map { prefs ->
        val voiceId = prefs[Keys.VOICE] ?: VoiceOption.ZEPHYR.id
        val langCode = prefs[Keys.LANGUAGE] ?: LanguageOption.AUTO.code
        val storedUrl = prefs[Keys.BACKEND_URL]?.takeIf { it.isNotBlank() }
            ?: BuildConfig.DEFAULT_BACKEND_URL

        AssistantSettings(
            voice = VoiceOption.entries.firstOrNull { it.id == voiceId } ?: VoiceOption.ZEPHYR,
            language = LanguageOption.entries.firstOrNull { it.code == langCode } ?: LanguageOption.AUTO,
            wakeWordEnabled = prefs[Keys.WAKE_WORD] ?: false,
            backgroundServiceEnabled = prefs[Keys.BACKGROUND_SERVICE] ?: false,
            backendWebSocketUrl = storedUrl,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun setVoice(voice: VoiceOption) {
        context.aahixDataStore.edit { it[Keys.VOICE] = voice.id }
    }

    suspend fun setLanguage(language: LanguageOption) {
        context.aahixDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.aahixDataStore.edit { it[Keys.WAKE_WORD] = enabled }
    }

    suspend fun setBackgroundServiceEnabled(enabled: Boolean) {
        context.aahixDataStore.edit { it[Keys.BACKGROUND_SERVICE] = enabled }
    }

    suspend fun setBackendUrl(url: String) {
        context.aahixDataStore.edit { it[Keys.BACKEND_URL] = url.trim() }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.aahixDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
