package com.jarvis.assistant.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ElevenLabsVoicePreset(
    val id: String,
    val name: String,
    val style: String
)

/**
 * Dual TTS Engine:
 * 1. ElevenLabs (`eleven_multilingual_v2`) for ultra-natural Hindi, Gujarati & English voices.
 * 2. Automatic seamless fallback to offline Android TextToSpeech when ElevenLabs is off,
 *    key is missing, offline, or errors.
 */
class TtsManager(private val context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gson = Gson()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var mediaPlayer: MediaPlayer? = null
    private var ready = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    var onStart: (() -> Unit)? = null
    var onDone: (() -> Unit)? = null
    var onStatus: ((String) -> Unit)? = null

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (!ready) return
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                onStart?.invoke()
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                onDone?.invoke()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                onDone?.invoke()
            }
        })
    }

    fun speak(
        text: String,
        languageCode: String = "auto",
        speed: Float = 1.0f,
        pitch: Float = 1.0f,
        preferFemale: Boolean = true,
        useElevenLabs: Boolean = false,
        elevenLabsApiKey: String = "",
        elevenLabsVoiceId: String = DEFAULT_ELEVEN_VOICE_ID
    ) {
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty()) return

        stop()

        if (useElevenLabs && elevenLabsApiKey.isNotBlank()) {
            val voiceId = elevenLabsVoiceId.trim().ifBlank { DEFAULT_ELEVEN_VOICE_ID }
            scope.launch {
                val ok = speakWithElevenLabs(clean, elevenLabsApiKey.trim(), voiceId, speed)
                if (!ok) {
                    onStatus?.invoke("ElevenLabs unavailable — using device voice.")
                    speakWithAndroidTts(clean, languageCode, speed, pitch, preferFemale)
                }
            }
        } else {
            speakWithAndroidTts(clean, languageCode, speed, pitch, preferFemale)
        }
    }

    private suspend fun speakWithElevenLabs(
        cleanText: String,
        apiKey: String,
        voiceId: String,
        speed: Float
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JsonObject().apply {
                addProperty("text", cleanText.take(1500))
                addProperty("model_id", "eleven_multilingual_v2")
                add("voice_settings", JsonObject().apply {
                    addProperty("stability", 0.45)
                    addProperty("similarity_boost", 0.78)
                    addProperty("style", 0.35)
                    addProperty("use_speaker_boost", true)
                    addProperty("speed", speed.coerceIn(0.7f, 1.2f))
                })
            }
            val url = "https://api.elevenlabs.io/v1/text-to-speech/$voiceId"
            val req = Request.Builder()
                .url(url)
                .addHeader("xi-api-key", apiKey)
                .addHeader("Accept", "audio/mpeg")
                .post(gson.toJson(payload).toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            val mp3Bytes = http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("ElevenLabs HTTP ${resp.code}")
                }
                resp.body?.bytes() ?: throw IllegalStateException("Empty audio")
            }

            val tmpFile = File(appContext.cacheDir, "jarvis_el_tts.mp3")
            tmpFile.writeBytes(mp3Bytes)

            withContext(Dispatchers.Main.immediate) {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(tmpFile.absolutePath)
                    setOnPreparedListener { mp ->
                        _isSpeaking.value = true
                        onStart?.invoke()
                        mp.start()
                    }
                    setOnCompletionListener { mp ->
                        mp.release()
                        if (mediaPlayer === mp) mediaPlayer = null
                        _isSpeaking.value = false
                        onDone?.invoke()
                    }
                    setOnErrorListener { mp, _, _ ->
                        mp.release()
                        if (mediaPlayer === mp) mediaPlayer = null
                        _isSpeaking.value = false
                        onDone?.invoke()
                        true
                    }
                    prepareAsync()
                }
                mediaPlayer = player
            }
            true
        }.getOrElse { false }
    }

    private fun speakWithAndroidTts(
        clean: String,
        languageCode: String,
        speed: Float,
        pitch: Float,
        preferFemale: Boolean
    ) {
        if (!ready) {
            onDone?.invoke()
            return
        }
        val locale = when (languageCode) {
            "hi" -> Locale("hi", "IN")
            "gu" -> Locale("gu", "IN")
            "en" -> Locale("en", "IN")
            else -> detectLocale(clean)
        }
        tts?.language = locale
        tts?.setSpeechRate(speed.coerceIn(0.6f, 1.8f))
        tts?.setPitch(pitch.coerceIn(0.6f, 1.5f))

        if (preferFemale) {
            val femaleVoice = tts?.voices?.firstOrNull { v ->
                v.locale.language == locale.language && !v.isNetworkConnectionRequired &&
                    (v.name.contains("female", true) || v.name.contains("f0", true) ||
                        v.name.contains("hia", true) || v.name.contains("gua", true) ||
                        v.name.contains("ene", true) || v.name.contains("sfg", true))
            }
            if (femaleVoice != null) tts?.voice = femaleVoice
        }

        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        runCatching { tts?.stop() }
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
        ready = false
    }

    private fun sanitizeForSpeech(text: String): String = text
        .replace(Regex("""```[\s\S]*?```"""), " Code block ready on screen. ")
        .replace(Regex("""[*_`#>]"""), "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private fun detectLocale(text: String): Locale {
        if (text.any { it in '\u0A80'..'\u0AFF' }) return Locale("gu", "IN")
        if (text.any { it in '\u0900'..'\u097F' }) return Locale("hi", "IN")
        return Locale("en", "IN")
    }

    companion object {
        const val DEFAULT_ELEVEN_VOICE_ID = "21m00Tcm4TlvDq8ikWAM"

        val PRESET_VOICES = listOf(
            ElevenLabsVoicePreset("21m00Tcm4TlvDq8ikWAM", "Rachel", "Sweet & calm female"),
            ElevenLabsVoicePreset("EXAVITQu4vr4xnSDxMaL", "Bella", "Warm & soft female"),
            ElevenLabsVoicePreset("9BWtsMINqrJLrRacOk9x", "Aria", "Expressive & bright female"),
            ElevenLabsVoicePreset("XB0fDUnXU5powFXDhCwa", "Charlotte", "Gentle & playful female"),
            ElevenLabsVoicePreset("ErXwobaYiN019PkySvjV", "Antoni", "Friendly male"),
            ElevenLabsVoicePreset("pNInz6obpgDQGcFmaJgB", "Adam", "Deep classic male")
        )
    }
}
