package com.jarvis.assistant.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ready = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    var onDone: (() -> Unit)? = null

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (!ready) return
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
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
        preferFemale: Boolean = true
    ) {
        if (!ready || text.isBlank()) return
        val clean = text
            .replace(Regex("""```[\s\S]*?```"""), " Code block omitted. ")
            .replace(Regex("""[*_`#>]"""), "")
            .trim()
        if (clean.isEmpty()) return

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
                    (v.name.contains("female", true) || v.name.contains("f0", true) || v.name.contains("hia", true))
            }
            if (femaleVoice != null) tts?.voice = femaleVoice
        }

        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }

    private fun detectLocale(text: String): Locale {
        if (text.any { it in '\u0A80'..'\u0AFF' }) return Locale("gu", "IN")
        if (text.any { it in '\u0900'..'\u097F' }) return Locale("hi", "IN")
        return Locale("en", "IN")
    }
}
