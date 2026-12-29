package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CuteVoicePreset
import com.example.data.model.PersonaStyle
import com.example.data.model.RakshaSettings
import com.example.data.model.VoiceLanguageOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rakshaDataStore: DataStore<Preferences> by preferencesDataStore(name = "raksha_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val PERSONA_ID = stringPreferencesKey("persona_id")
        val LANGUAGE_TAG = stringPreferencesKey("language_tag")
        val USE_CLOUD_VOICE = booleanPreferencesKey("use_realistic_cloud_voice")
        val CLOUD_VOICE_NAME = stringPreferencesKey("cloud_voice_name")
        val VOICE_NAME = stringPreferencesKey("preferred_voice_name")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val HANDS_FREE = booleanPreferencesKey("hands_free_loop")
        val SPOKEN_GREETING = booleanPreferencesKey("spoken_greeting")
    }

    val settingsFlow: Flow<RakshaSettings> = context.rakshaDataStore.data.map { prefs ->
        RakshaSettings(
            persona = PersonaStyle.fromId(prefs[Keys.PERSONA_ID] ?: PersonaStyle.WARM_FRIEND.id),
            language = VoiceLanguageOption.fromTag(prefs[Keys.LANGUAGE_TAG] ?: VoiceLanguageOption.ENGLISH_INDIA.tag),
            useRealisticCloudVoice = prefs[Keys.USE_CLOUD_VOICE] ?: true,
            cloudVoiceName = prefs[Keys.CLOUD_VOICE_NAME] ?: CuteVoicePreset.LEDA.voiceId,
            preferredVoiceName = prefs[Keys.VOICE_NAME] ?: "",
            voicePitch = (prefs[Keys.VOICE_PITCH] ?: 1.12f).coerceIn(0.75f, 1.35f),
            voiceRate = (prefs[Keys.VOICE_RATE] ?: 0.96f).coerceIn(0.75f, 1.35f),
            handsFreeLoop = prefs[Keys.HANDS_FREE] ?: true,
            spokenGreetingEnabled = prefs[Keys.SPOKEN_GREETING] ?: true,
        )
    }

    suspend fun updatePersona(persona: PersonaStyle) {
        context.rakshaDataStore.edit { it[Keys.PERSONA_ID] = persona.id }
    }

    suspend fun updateLanguage(language: VoiceLanguageOption) {
        context.rakshaDataStore.edit { it[Keys.LANGUAGE_TAG] = language.tag }
    }

    suspend fun updateUseCloudVoice(enabled: Boolean) {
        context.rakshaDataStore.edit { it[Keys.USE_CLOUD_VOICE] = enabled }
    }

    suspend fun updateCloudVoiceName(voiceName: String) {
        context.rakshaDataStore.edit { it[Keys.CLOUD_VOICE_NAME] = voiceName }
    }

    suspend fun updatePreferredVoice(voiceName: String) {
        context.rakshaDataStore.edit { it[Keys.VOICE_NAME] = voiceName }
    }

    suspend fun updatePitch(pitch: Float) {
        context.rakshaDataStore.edit { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.75f, 1.35f) }
    }

    suspend fun updateRate(rate: Float) {
        context.rakshaDataStore.edit { it[Keys.VOICE_RATE] = rate.coerceIn(0.75f, 1.35f) }
    }

    suspend fun updateHandsFree(enabled: Boolean) {
        context.rakshaDataStore.edit { it[Keys.HANDS_FREE] = enabled }
    }

    suspend fun updateSpokenGreeting(enabled: Boolean) {
        context.rakshaDataStore.edit { it[Keys.SPOKEN_GREETING] = enabled }
    }
}
