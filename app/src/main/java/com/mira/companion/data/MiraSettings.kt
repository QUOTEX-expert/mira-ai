package com.mira.companion.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.miraPreferences by preferencesDataStore(name = "mira_settings")

data class CompanionPreferences(
    val personality: String = "Girlfriend",
    val endpoint: String = "https://api.openai.com/v1/chat/completions",
    val model: String = "gpt-4o-mini",
    val language: String = "English",
    val voiceSpeed: Float = 1f,
)

class MiraSettings(private val context: Context) {
    private object Keys {
        val personality = stringPreferencesKey("personality")
        val endpoint = stringPreferencesKey("endpoint")
        val model = stringPreferencesKey("model")
        val language = stringPreferencesKey("language")
        val voiceSpeed = floatPreferencesKey("voice_speed")
    }

    val preferences = context.miraPreferences.data.map { values ->
        CompanionPreferences(
            personality = values[Keys.personality] ?: "Girlfriend",
            endpoint = values[Keys.endpoint] ?: "https://api.openai.com/v1/chat/completions",
            model = values[Keys.model] ?: "gpt-4o-mini",
            language = values[Keys.language] ?: "English",
            voiceSpeed = values[Keys.voiceSpeed] ?: 1f,
        )
    }

    suspend fun setPersonality(value: String) = context.miraPreferences.edit { it[Keys.personality] = value }
    suspend fun setEndpoint(value: String) = context.miraPreferences.edit { it[Keys.endpoint] = value }
    suspend fun setModel(value: String) = context.miraPreferences.edit { it[Keys.model] = value }
    suspend fun setLanguage(value: String) = context.miraPreferences.edit { it[Keys.language] = value }
    suspend fun setVoiceSpeed(value: Float) = context.miraPreferences.edit { it[Keys.voiceSpeed] = value }
}
