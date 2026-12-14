package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ownerPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "swara_owner_prefs"
)

data class SwaraSettings(
    val isOwnerRegistered: Boolean = false,
    val ownerName: String = "Creator",
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = true,
    val autoLockMinutes: Int = 5,
    val requireAuthForSensitiveActions: Boolean = true,
    val emergencyDisabled: Boolean = false,
    val preferredLanguage: String = "Auto (English & Hinglish)",
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.05f,
    val selectedVoiceName: String = "",
    val autoSpeakResponses: Boolean = true,
    val continuousConversation: Boolean = false,
    val wakePhraseEnabled: Boolean = false,
    val wakePhrase: String = "Hey SWARA"
)

class OwnerPreferencesStore(private val context: Context) {

    private object Keys {
        val IS_REGISTERED = booleanPreferencesKey("is_owner_registered")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val REQUIRE_AUTH_SENSITIVE = booleanPreferencesKey("require_auth_sensitive")
        val EMERGENCY_DISABLED = booleanPreferencesKey("emergency_disabled")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_responses")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val WAKE_PHRASE_ENABLED = booleanPreferencesKey("wake_phrase_enabled")
        val WAKE_PHRASE = stringPreferencesKey("wake_phrase")
    }

    val settingsFlow: Flow<SwaraSettings> = context.ownerPrefsDataStore.data.map { prefs ->
        SwaraSettings(
            isOwnerRegistered = prefs[Keys.IS_REGISTERED] ?: false,
            ownerName = prefs[Keys.OWNER_NAME] ?: "Creator",
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            autoLockMinutes = prefs[Keys.AUTO_LOCK_MINUTES] ?: 5,
            requireAuthForSensitiveActions = prefs[Keys.REQUIRE_AUTH_SENSITIVE] ?: true,
            emergencyDisabled = prefs[Keys.EMERGENCY_DISABLED] ?: false,
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "Auto (English & Hinglish)",
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: true,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false,
            wakePhraseEnabled = prefs[Keys.WAKE_PHRASE_ENABLED] ?: false,
            wakePhrase = prefs[Keys.WAKE_PHRASE] ?: "Hey SWARA"
        )
    }

    suspend fun registerOwner(
        ownerName: String,
        pinHash: String,
        pinSalt: String,
        biometricEnabled: Boolean
    ) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.IS_REGISTERED] = true
            prefs[Keys.OWNER_NAME] = ownerName.ifBlank { "Creator" }
            prefs[Keys.PIN_HASH] = pinHash
            prefs[Keys.PIN_SALT] = pinSalt
            prefs[Keys.BIOMETRIC_ENABLED] = biometricEnabled
        }
    }

    suspend fun updatePin(pinHash: String, pinSalt: String) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = pinHash
            prefs[Keys.PIN_SALT] = pinSalt
        }
    }

    suspend fun updateOwnerName(name: String) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.OWNER_NAME] = name.ifBlank { "Creator" }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_LOCK_MINUTES] = minutes
        }
    }

    suspend fun setRequireAuthForSensitiveActions(required: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.REQUIRE_AUTH_SENSITIVE] = required
        }
    }

    suspend fun setEmergencyDisabled(disabled: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.EMERGENCY_DISABLED] = disabled
        }
    }

    suspend fun setPreferredLanguage(language: String) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language
        }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f)
        }
    }

    suspend fun setVoicePitch(pitch: Float) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.VOICE_PITCH] = pitch.coerceIn(0.7f, 1.4f)
        }
    }

    suspend fun setSelectedVoiceName(voiceName: String) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_NAME] = voiceName
        }
    }

    suspend fun setAutoSpeakResponses(enabled: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK] = enabled
        }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.CONTINUOUS_CONVERSATION] = enabled
        }
    }

    suspend fun setWakePhraseEnabled(enabled: Boolean) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.WAKE_PHRASE_ENABLED] = enabled
        }
    }

    suspend fun setWakePhrase(phrase: String) {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.WAKE_PHRASE] = phrase.ifBlank { "Hey SWARA" }
        }
    }

    suspend fun resetOwnerRegistration() {
        context.ownerPrefsDataStore.edit { prefs ->
            prefs[Keys.IS_REGISTERED] = false
            prefs[Keys.PIN_HASH] = ""
            prefs[Keys.PIN_SALT] = ""
            prefs[Keys.EMERGENCY_DISABLED] = false
        }
    }
}
