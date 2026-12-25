package com.jarvis.assistant.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class JarvisSettingsState(
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "not set",
    val userName: String = "",
    val voice: String = JarvisConstants.DEFAULT_VOICE,
    val language: String = "auto",
    val personality: String = "jarvis",
    val liveModel: String = JarvisConstants.DEFAULT_LIVE_MODEL,
    val chatModel: String = JarvisConstants.DEFAULT_CHAT_MODEL,
    val imageModel: String = JarvisConstants.DEFAULT_IMAGE_MODEL,
    val videoModel: String = JarvisConstants.DEFAULT_VIDEO_MODEL,
    val speechSpeed: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val wakeWordEnabled: Boolean = false,
    val continuousMode: Boolean = true,
    val memoryEnabled: Boolean = true,
    val preferFemaleVoice: Boolean = true,
    val themeMode: JarvisThemeMode = JarvisThemeMode.DEEP_NAVY
)

class JarvisPreferences(context: Context) {

    private val appContext = context.applicationContext
    private val plainPrefs: SharedPreferences =
        appContext.getSharedPreferences(JarvisConstants.PLAIN_PREFS_NAME, Context.MODE_PRIVATE)

    private val secretPrefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                JarvisConstants.SECRET_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            appContext.getSharedPreferences("${JarvisConstants.SECRET_PREFS_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<JarvisSettingsState> = _state.asStateFlow()

    fun getApiKey(): String = secretPrefs.getString(KEY_API_KEY, "").orEmpty().trim()

    fun setApiKey(value: String) {
        val cleaned = value.trim()
        secretPrefs.edit().apply {
            if (cleaned.isEmpty()) remove(KEY_API_KEY) else putString(KEY_API_KEY, cleaned)
        }.apply()
        refresh()
    }

    fun setUserName(name: String) {
        plainPrefs.edit().putString(KEY_USER_NAME, name.trim()).apply()
        refresh()
    }

    fun setVoice(voiceName: String) {
        val matched = JarvisConstants.VOICES.firstOrNull {
            it.name.equals(voiceName, ignoreCase = true)
        }?.name ?: JarvisConstants.DEFAULT_VOICE
        plainPrefs.edit().putString(KEY_VOICE, matched).apply()
        refresh()
    }

    fun setLanguage(langCode: String) {
        plainPrefs.edit().putString(KEY_LANGUAGE, langCode).apply()
        refresh()
    }

    fun setPersonality(id: String) {
        plainPrefs.edit().putString(KEY_PERSONALITY, id).apply()
        refresh()
    }

    fun setLiveModel(model: String) {
        plainPrefs.edit().putString(KEY_LIVE_MODEL, model).apply()
        refresh()
    }

    fun setChatModel(model: String) {
        plainPrefs.edit().putString(KEY_CHAT_MODEL, model).apply()
        refresh()
    }

    fun setImageModel(model: String) {
        plainPrefs.edit().putString(KEY_IMAGE_MODEL, model).apply()
        refresh()
    }

    fun setVideoModel(model: String) {
        plainPrefs.edit().putString(KEY_VIDEO_MODEL, model).apply()
        refresh()
    }

    fun setSpeechSpeed(speed: Float) {
        plainPrefs.edit().putFloat(KEY_SPEECH_SPEED, speed.coerceIn(0.6f, 1.8f)).apply()
        refresh()
    }

    fun setSpeechPitch(pitch: Float) {
        plainPrefs.edit().putFloat(KEY_SPEECH_PITCH, pitch.coerceIn(0.6f, 1.5f)).apply()
        refresh()
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        plainPrefs.edit().putBoolean(KEY_WAKE_WORD, enabled).apply()
        refresh()
    }

    fun setContinuousMode(enabled: Boolean) {
        plainPrefs.edit().putBoolean(KEY_CONTINUOUS_MODE, enabled).apply()
        refresh()
    }

    fun setMemoryEnabled(enabled: Boolean) {
        plainPrefs.edit().putBoolean(KEY_MEMORY_ENABLED, enabled).apply()
        refresh()
    }

    fun setPreferFemaleVoice(enabled: Boolean) {
        plainPrefs.edit().putBoolean(KEY_PREFER_FEMALE, enabled).apply()
        refresh()
    }

    fun setThemeMode(mode: JarvisThemeMode) {
        plainPrefs.edit().putString(KEY_THEME_MODE, mode.id).apply()
        refresh()
    }

    fun refresh() {
        _state.value = readState()
    }

    private fun readState(): JarvisSettingsState {
        val key = getApiKey()
        val masked = if (key.isEmpty()) "not set" else "••••••${key.takeLast(4)}"
        val themeId = plainPrefs.getString(KEY_THEME_MODE, JarvisThemeMode.DEEP_NAVY.id)
        val themeMode = JarvisThemeMode.entries.firstOrNull { it.id == themeId } ?: JarvisThemeMode.DEEP_NAVY
        return JarvisSettingsState(
            hasApiKey = key.isNotEmpty(),
            maskedApiKey = masked,
            userName = plainPrefs.getString(KEY_USER_NAME, "").orEmpty(),
            voice = plainPrefs.getString(KEY_VOICE, JarvisConstants.DEFAULT_VOICE) ?: JarvisConstants.DEFAULT_VOICE,
            language = plainPrefs.getString(KEY_LANGUAGE, "auto") ?: "auto",
            personality = plainPrefs.getString(KEY_PERSONALITY, "jarvis") ?: "jarvis",
            liveModel = plainPrefs.getString(KEY_LIVE_MODEL, JarvisConstants.DEFAULT_LIVE_MODEL) ?: JarvisConstants.DEFAULT_LIVE_MODEL,
            chatModel = plainPrefs.getString(KEY_CHAT_MODEL, JarvisConstants.DEFAULT_CHAT_MODEL) ?: JarvisConstants.DEFAULT_CHAT_MODEL,
            imageModel = plainPrefs.getString(KEY_IMAGE_MODEL, JarvisConstants.DEFAULT_IMAGE_MODEL) ?: JarvisConstants.DEFAULT_IMAGE_MODEL,
            videoModel = plainPrefs.getString(KEY_VIDEO_MODEL, JarvisConstants.DEFAULT_VIDEO_MODEL) ?: JarvisConstants.DEFAULT_VIDEO_MODEL,
            speechSpeed = plainPrefs.getFloat(KEY_SPEECH_SPEED, 1.0f),
            speechPitch = plainPrefs.getFloat(KEY_SPEECH_PITCH, 1.0f),
            wakeWordEnabled = plainPrefs.getBoolean(KEY_WAKE_WORD, false),
            continuousMode = plainPrefs.getBoolean(KEY_CONTINUOUS_MODE, true),
            memoryEnabled = plainPrefs.getBoolean(KEY_MEMORY_ENABLED, true),
            preferFemaleVoice = plainPrefs.getBoolean(KEY_PREFER_FEMALE, true),
            themeMode = themeMode
        )
    }

    companion object {
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_VOICE = "selected_voice"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_PERSONALITY = "personality"
        private const val KEY_LIVE_MODEL = "live_model"
        private const val KEY_CHAT_MODEL = "chat_model"
        private const val KEY_IMAGE_MODEL = "image_model"
        private const val KEY_VIDEO_MODEL = "video_model"
        private const val KEY_SPEECH_SPEED = "speech_speed"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_WAKE_WORD = "wake_word_enabled"
        private const val KEY_CONTINUOUS_MODE = "continuous_mode"
        private const val KEY_MEMORY_ENABLED = "memory_enabled"
        private const val KEY_PREFER_FEMALE = "prefer_female_voice"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
